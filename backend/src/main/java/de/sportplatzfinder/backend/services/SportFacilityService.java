package de.sportplatzfinder.backend.services;

import java.util.HashSet;
import java.util.List;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.dto.SportFacilityDetailResponse;
import de.sportplatzfinder.backend.dto.SportFacilityRequest;
import de.sportplatzfinder.backend.dto.SportFacilityResponse;
import de.sportplatzfinder.backend.model.SportFacility;
import de.sportplatzfinder.backend.model.SportType;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.RatingRepository;
import de.sportplatzfinder.backend.repository.SportFacilityRepository;
import de.sportplatzfinder.backend.repository.SportTypeRepository;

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

        // Alle Filter werden in einer Datenbankabfrage kombiniert, leere Filter werden als null übergeben.
        List<SportFacility> results = sportFacilityRepository.searchApproved(
                toContainsPattern(name), blankToNull(sportType), latitude, longitude, radius);

        return results.stream()
                .map(SportFacilityService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SportFacilityDetailResponse getDetails(long id) {
        // Status-Filter und Zählung passieren in der Datenbank
        SportFacility sportFacility = sportFacilityRepository.findByIdAndStatus(id, Status.APPROVED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sportplatz nicht gefunden"));

        Double averageRating = ratingRepository.findAverageStars(id);
        int ratingCount = Math.toIntExact(ratingRepository.countBySportFacilityId(id));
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

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    /** Baut ein LIKE-Muster "%name%"; %, _ und \ aus der Eingabe werden maskiert, damit sie wörtlich gesucht werden. */
    private static String toContainsPattern(String name) {
        String trimmed = blankToNull(name);
        if (trimmed == null) {
            return null;
        }
        String escaped = trimmed.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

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
