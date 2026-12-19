package de.sportplatzfinder.backend.services;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.sportplatzfinder.backend.exception.BadRequestException;
import de.sportplatzfinder.backend.exception.NotFoundException;
import de.sportplatzfinder.backend.model.Sport;
import de.sportplatzfinder.backend.model.SportsFacility;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.CorrectionReportRepository;
import de.sportplatzfinder.backend.repository.PhotoRepository;
import de.sportplatzfinder.backend.repository.ReviewRepository;
import de.sportplatzfinder.backend.repository.SportRepository;
import de.sportplatzfinder.backend.repository.SportsFacilityRepository;
import jakarta.validation.constraints.*;

@Service
public class SportsFacilityService {

    // SRID 4326 = WGS84 (longitude/latitude)
    private static final GeometryFactory GEOMETRY_FACTORY = new GeometryFactory(new PrecisionModel(), 4326);

    private final SportsFacilityRepository sportsFacilityRepository;
    private final SportRepository sportRepository;
    private final ReviewRepository reviewRepository;
    private final PhotoRepository photoRepository;
    private final CorrectionReportRepository correctionReportRepository;
    private final CurrentUserResolver currentUserResolver;

    public SportsFacilityService(SportsFacilityRepository sportsFacilityRepository,
                                 SportRepository sportRepository,
                                 ReviewRepository reviewRepository,
                                 PhotoRepository photoRepository,
                                 CorrectionReportRepository correctionReportRepository,
                                 CurrentUserResolver currentUserResolver) {
        this.sportsFacilityRepository = sportsFacilityRepository;
        this.sportRepository = sportRepository;
        this.reviewRepository = reviewRepository;
        this.photoRepository = photoRepository;
        this.correctionReportRepository = correctionReportRepository;
        this.currentUserResolver = currentUserResolver;
    }

    // ---------- Request / Response DTOs ----------

    /** Payload for submitting a new sports facility or editing an existing one (admin). */
    public record SportsFacilityRequest(
            @NotBlank @Size(max = 150) String name,
            String description,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
            @Size(max = 100) String surface,
            Boolean lighting,
            @PositiveOrZero Integer hoopCount,
            @PositiveOrZero Integer goalCount,
            @PositiveOrZero Integer pitchCount,
            Boolean isFree,
            @NotEmpty Set<Long> sportIds) {
    }

    /** Payload for updating a sports facility's moderation status (admin only). */
    public record UpdateSportsFacilityStatusRequest(
            @NotNull Status status) {
    }

    /** Public representation of a sports facility returned by the API. */
    public record SportsFacilityResponse(
            long id,
            String name,
            String description,
            double latitude,
            double longitude,
            String surface,
            Boolean lighting,
            Integer hoopCount,
            Integer goalCount,
            Integer pitchCount,
            Boolean isFree,
            Status status,
            List<String> sports) {
    }

    /** Detailed view combining facility attributes with aggregated rating statistics. */
    public record SportsFacilityDetailResponse(
            SportsFacilityResponse sportsFacility,
            Double averageRating,
            int reviewCount) {
    }

    // ---------- Public / User operations ----------

    /**
     * Searches approved sports facilities. All filters are optional and combined.
     * For radius search, latitude, longitude, and radius (in meters) must all be provided together.
     */
    @Transactional(readOnly = true)
    public List<SportsFacilityResponse> search(String name, String sport, Double latitude, Double longitude,
                                               Double radius) {
        boolean isRadiusSearch = latitude != null || longitude != null || radius != null;
        if (isRadiusSearch && (latitude == null || longitude == null || radius == null || radius <= 0)) {
            throw new BadRequestException(
                    "Für die Umkreissuche werden Breitengrad, Längengrad und ein positiver Radius benötigt");
        }

        List<SportsFacility> results;
        if (isRadiusSearch) {
            results = sportsFacilityRepository.findApprovedInRadius(latitude, longitude, radius);
        } else if (name != null && !name.isBlank()) {
            results = sportsFacilityRepository.findByNameContainingIgnoreCaseAndStatus(name.trim(), Status.APPROVED);
        } else {
            results = sportsFacilityRepository.findByStatus(Status.APPROVED);
        }

        return results.stream()
                .filter(s -> name == null || name.isBlank()
                        || s.getName().toLowerCase().contains(name.trim().toLowerCase()))
                .filter(s -> sport == null || sport.isBlank()
                        || s.getSports().stream().anyMatch(a -> a.getName().equalsIgnoreCase(sport.trim())))
                .map(SportsFacilityService::toResponse)
                .toList();
    }

    /** Returns details and rating statistics for an approved sports facility. */
    @Transactional(readOnly = true)
    public SportsFacilityDetailResponse getDetails(long id) {
        SportsFacility sportsFacility = sportsFacilityRepository.findById(id)
                .filter(s -> s.getStatus() == Status.APPROVED)
                .orElseThrow(() -> new NotFoundException("Sportplatz nicht gefunden"));

        Double averageRating = reviewRepository.findAverageStars(id);
        // Count directly in SQL instead of loading all review entities into memory
        int reviewCount = Math.toIntExact(reviewRepository.countBySportsFacilityId(id));
        return new SportsFacilityDetailResponse(toResponse(sportsFacility), averageRating, reviewCount);
    }

    /** New sports facilities are saved as PENDING and only appear after admin approval. */
    @Transactional
    public SportsFacilityResponse submit(SportsFacilityRequest request, String keycloakId) {
        List<Sport> sports = loadAndValidateSports(request.sportIds());

        Point location = GEOMETRY_FACTORY.createPoint(new Coordinate(request.longitude(), request.latitude()));
        SportsFacility sportsFacility = new SportsFacility(
                currentUserResolver.resolve(keycloakId),
                request.name().trim(),
                request.description(),
                location,
                request.surface(),
                request.lighting(),
                request.hoopCount(),
                request.goalCount(),
                request.pitchCount(),
                request.isFree());
        sportsFacility.setStatus(Status.PENDING);
        sportsFacility.setSports(new HashSet<>(sports));

        return toResponse(sportsFacilityRepository.save(sportsFacility));
    }

    // ---------- Admin operations ----------

    /** Lists all sports facilities, optionally filtered by moderation status (e.g. PENDING). */
    @Transactional(readOnly = true)
    public List<SportsFacilityResponse> listAll(Status status) {
        List<SportsFacility> facilities = status != null
                ? sportsFacilityRepository.findByStatus(status)
                : sportsFacilityRepository.findAll();

        return facilities.stream()
                .map(SportsFacilityService::toResponse)
                .toList();
    }

    /** Updates a sports facility's moderation status (e.g. approve with APPROVED or reject with REJECTED). */
    @Transactional
    public SportsFacilityResponse updateStatus(long id, Status status) {
        SportsFacility sportsFacility = sportsFacilityRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Sportplatz nicht gefunden"));

        sportsFacility.setStatus(status);
        return toResponse(sportsFacilityRepository.save(sportsFacility));
    }

    /** Updates all editable attributes and assigned sports of an existing sports facility. */
    @Transactional
    public SportsFacilityResponse update(long id, SportsFacilityRequest request) {
        SportsFacility sportsFacility = sportsFacilityRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Sportplatz nicht gefunden"));

        List<Sport> sports = loadAndValidateSports(request.sportIds());
        Point location = GEOMETRY_FACTORY.createPoint(new Coordinate(request.longitude(), request.latitude()));

        sportsFacility.setName(request.name().trim());
        sportsFacility.setDescription(request.description());
        sportsFacility.setLocation(location);
        sportsFacility.setSurface(request.surface());
        sportsFacility.setLighting(request.lighting());
        sportsFacility.setHoopCount(request.hoopCount());
        sportsFacility.setGoalCount(request.goalCount());
        sportsFacility.setPitchCount(request.pitchCount());
        sportsFacility.setIsFree(request.isFree());
        sportsFacility.setSports(new HashSet<>(sports));

        return toResponse(sportsFacilityRepository.save(sportsFacility));
    }

    /**
     * Permanently deletes a sports facility along with its dependent photos, reviews,
     * and correction reports to avoid foreign-key constraint errors.
     */
    @Transactional
    public void delete(long id) {
        SportsFacility sportsFacility = sportsFacilityRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Sportplatz nicht gefunden"));

        // Delete child rows via bulk SQL before removing the parent facility
        photoRepository.deleteBySportsFacilityId(id);
        reviewRepository.deleteBySportsFacilityId(id);
        correctionReportRepository.deleteBySportsFacilityId(id);
        sportsFacilityRepository.delete(sportsFacility);
    }

    // ---------- Helper methods ----------

    /** Loads all requested sports and rejects the request if any ID does not exist. */
    private List<Sport> loadAndValidateSports(Set<Long> sportIds) {
        List<Sport> sports = sportRepository.findAllById(sportIds);
        if (sports.size() != sportIds.size()) {
            throw new BadRequestException("Unbekannte Sportart angegeben");
        }
        return sports;
    }

    /** Maps a SportsFacility entity to its API response DTO. */
    private static SportsFacilityResponse toResponse(SportsFacility sportsFacility) {
        List<String> sports = sportsFacility.getSports().stream()
                .map(Sport::getName)
                .sorted()
                .toList();
        // JTS: x = longitude, y = latitude
        return new SportsFacilityResponse(
                sportsFacility.getId(),
                sportsFacility.getName(),
                sportsFacility.getDescription(),
                sportsFacility.getLocation().getY(),
                sportsFacility.getLocation().getX(),
                sportsFacility.getSurface(),
                sportsFacility.getLighting(),
                sportsFacility.getHoopCount(),
                sportsFacility.getGoalCount(),
                sportsFacility.getPitchCount(),
                sportsFacility.getIsFree(),
                sportsFacility.getStatus(),
                sports);
    }

}
