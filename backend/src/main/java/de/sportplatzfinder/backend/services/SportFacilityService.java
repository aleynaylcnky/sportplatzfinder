package de.sportplatzfinder.backend.services;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.model.SportFacility;
import de.sportplatzfinder.backend.model.SportType;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.RatingRepository;
import de.sportplatzfinder.backend.repository.SportFacilityRepository;
import de.sportplatzfinder.backend.repository.SportTypeRepository;
import jakarta.validation.constraints.*;

@Service
public class SportFacilityService {

    // SRID 4326 = WGS84 (Längen-/Breitengrad)
    private static final GeometryFactory GEOMETRY_FACTORY = new GeometryFactory(new PrecisionModel(), 4326);

    private final SportFacilityRepository sportFacilityRepository;
    private final SportTypeRepository sportTypeRepository;
    private final RatingRepository ratingRepository;
    private final CurrentUserResolver currentUserResolver;

    public SportFacilityService(SportFacilityRepository sportFacilityRepository,
                                SportTypeRepository sportTypeRepository,
                                RatingRepository ratingRepository,
                                CurrentUserResolver currentUserResolver) {
        this.sportFacilityRepository = sportFacilityRepository;
        this.sportTypeRepository = sportTypeRepository;
        this.ratingRepository = ratingRepository;
        this.currentUserResolver = currentUserResolver;
    }

    // ---------- Request / Response ----------

    public record SportFacilityRequest(
            @NotBlank @Size(max = 150) String name,
            String description,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
            @Size(max = 100) String surface,
            Boolean lighting,
            @PositiveOrZero Integer numberOfHoops,
            @PositiveOrZero Integer numberOfGoals,
            @PositiveOrZero Integer numberOfPitches,
            Boolean freeOfCharge,
            @NotEmpty Set<Long> sportTypeIds) {
    }

    public record SportFacilityResponse(
            long id,
            String name,
            String description,
            double latitude,
            double longitude,
            String surface,
            Boolean lighting,
            Integer numberOfHoops,
            Integer numberOfGoals,
            Integer numberOfPitches,
            Boolean freeOfCharge,
            Status status,
            List<String> sportTypes) {
    }

    public record SportFacilityDetailResponse(
            SportFacilityResponse sportFacility,
            Double averageRating,
            int ratingCount) {
    }

    /**
     * Suche nach freigegebenen Sportplätzen. Alle Filter sind optional und werden kombiniert.
     * Für die Umkreissuche müssen latitude, longitude und radius (in Metern) zusammen angegeben werden.
     */

    // Allgemein nicht alles den Service machen lassen.
    // Andere erweiterungen nutzen. Z.B : https://projectlombok.org/ für die Schichtentrennung. 
    @Transactional(readOnly = true)
    public List<SportFacilityResponse> search(String name, String sportType, Double latitude, Double longitude,
                                              Double radius) {
        boolean radiusSearch = latitude != null || longitude != null || radius != null;
        if (radiusSearch && (latitude == null || longitude == null || radius == null || radius <= 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Für die Umkreissuche werden latitude, longitude und ein positiver radius benötigt");
        }

        // Verbessern: Am besten suchen und filtern über datenbank weil unten nochmal gefilter wird.
        List<SportFacility> results;
        if (radiusSearch) { 
            results = sportFacilityRepository.findActiveInRadius(latitude, longitude, radius);
        } else if (name != null && !name.isBlank()) {
            results = sportFacilityRepository.findByNameContainingIgnoreCaseAndStatus(name.trim(), Status.APPROVED);
        } else {
            results = sportFacilityRepository.findByStatus(Status.APPROVED);
        }

        return results.stream()
                .filter(s -> name == null || name.isBlank()
                        || s.getName().toLowerCase().contains(name.trim().toLowerCase()))
                .filter(s -> sportType == null || sportType.isBlank()
                        || s.getSportTypes().stream().anyMatch(t -> t.getName().equalsIgnoreCase(sportType.trim())))
                .map(SportFacilityService::toResponse)
                .toList();
    }

    // Auch hier das gleiche verbessern.
    @Transactional(readOnly = true)
    public SportFacilityDetailResponse getDetails(long id) {
        SportFacility sportFacility = sportFacilityRepository.findById(id)
                .filter(s -> s.getStatus() == Status.APPROVED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sportplatz nicht gefunden"));

        Double averageRating = ratingRepository.findAverageStars(id);
        int ratingCount = ratingRepository.findBySportFacilityId(id).size();
        return new SportFacilityDetailResponse(toResponse(sportFacility), averageRating, ratingCount);
    }

    /** Neuer Sportplatz wird als PENDING gespeichert und erscheint erst nach Freigabe durch einen Admin. */
    @Transactional
    public SportFacilityResponse submit(SportFacilityRequest request, String keycloakId) {
        List<SportType> sportTypes = sportTypeRepository.findAllById(request.sportTypeIds());
        if (sportTypes.size() != request.sportTypeIds().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unbekannte Sportart angegeben");
        }

        Point location = GEOMETRY_FACTORY.createPoint(new Coordinate(request.longitude(), request.latitude()));
        SportFacility sportFacility = new SportFacility(currentUserResolver.resolve(keycloakId),
                request.name().trim(), request.description(), location, request.surface(),
                request.lighting(), request.numberOfHoops(), request.numberOfGoals(), request.numberOfPitches(), request.freeOfCharge());
        sportFacility.setStatus(Status.PENDING);
        sportFacility.setSportTypes(new HashSet<>(sportTypes));

        return toResponse(sportFacilityRepository.save(sportFacility));
    }

    // ---------- Hilfsmethoden ----------

    private static SportFacilityResponse toResponse(SportFacility sportFacility) {
        List<String> sportTypes = sportFacility.getSportTypes().stream()
                .map(SportType::getName)
                .sorted()
                .toList();
        // JTS: x = Längengrad, y = Breitengrad
        return new SportFacilityResponse(sportFacility.getId(), sportFacility.getName(), sportFacility.getDescription(),
                sportFacility.getLocation().getY(), sportFacility.getLocation().getX(), sportFacility.getSurface(),
                sportFacility.getLighting(), sportFacility.getNumberOfHoops(), sportFacility.getNumberOfGoals(), sportFacility.getNumberOfPitches(), sportFacility.getFreeOfCharge(),
                sportFacility.getStatus(), sportTypes);
    }

}
