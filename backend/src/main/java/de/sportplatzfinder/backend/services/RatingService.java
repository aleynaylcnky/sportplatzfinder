package de.sportplatzfinder.backend.services;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.model.Benutzer;
import de.sportplatzfinder.backend.model.Bewertung;
import de.sportplatzfinder.backend.model.Sportplatz;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.BewertungRepository;
import de.sportplatzfinder.backend.repository.SportplatzRepository;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Service
public class RatingService {

    private final BewertungRepository ratingRepository;
    private final SportplatzRepository facilityRepository;
    private final CurrentUserResolver currentUserResolver;

    public RatingService(BewertungRepository ratingRepository,
                         SportplatzRepository facilityRepository,
                         CurrentUserResolver currentUserResolver) {
        this.ratingRepository = ratingRepository;
        this.facilityRepository = facilityRepository;
        this.currentUserResolver = currentUserResolver;
    }

    // ---------- Request / Response ----------

    public record RatingRequest(
            @NotNull @Min(1) @Max(5) Integer stars,
            @Size(max = 2000) String text) {
    }

    /** "ownRating" zeigt dem Frontend, ob die Bewertung vom eingeloggten Benutzer stammt (Bearbeiten-Button). */
    public record RatingResponse(
            long id,
            int stars,
            String text,
            LocalDateTime createdAt,
            boolean ownRating) {
    }

    @Transactional
    public List<RatingResponse> list(long facilityId, String keycloakId) {
        loadApprovedFacility(facilityId);
        Benutzer currentUser = currentUserResolver.resolve(keycloakId);
        return ratingRepository.findBySportplatzId(facilityId).stream()
                .map(r -> toResponse(r, currentUser))
                .toList();
    }

    /** Pro Benutzer und Sportplatz ist nur eine Bewertung erlaubt. */
    @Transactional
    public RatingResponse create(long facilityId, RatingRequest request, String keycloakId) {
        Sportplatz facility = loadApprovedFacility(facilityId);
        Benutzer currentUser = currentUserResolver.resolve(keycloakId);

        boolean alreadyRated = ratingRepository.findByBenutzerId(currentUser.getId()).stream()
                .anyMatch(r -> r.getSportplatz().getId() == facilityId);
        if (alreadyRated) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Du hast diesen Sportplatz bereits bewertet");
        }

        Bewertung rating = new Bewertung(currentUser, facility, request.stars(), request.text());
        return toResponse(ratingRepository.save(rating), currentUser);
    }

    /** Nur die eigene Bewertung darf bearbeitet werden. */
    @Transactional
    public RatingResponse update(long facilityId, long ratingId, RatingRequest request, String keycloakId) {
        Bewertung rating = ratingRepository.findById(ratingId)
                .filter(r -> r.getSportplatz().getId() == facilityId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bewertung nicht gefunden"));

        Benutzer currentUser = currentUserResolver.resolve(keycloakId);
        if (rating.getBenutzer().getId() != currentUser.getId()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Nur eigene Bewertungen dürfen bearbeitet werden");
        }

        rating.setSterne(request.stars());
        rating.setText(request.text());
        return toResponse(ratingRepository.save(rating), currentUser);
    }

    // ---------- Hilfsmethoden ----------

    private Sportplatz loadApprovedFacility(long facilityId) {
        return facilityRepository.findById(facilityId)
                .filter(f -> f.getStatus() == Status.APPROVED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sportplatz nicht gefunden"));
    }

    private static RatingResponse toResponse(Bewertung rating, Benutzer currentUser) {
        return new RatingResponse(rating.getId(), rating.getSterne(), rating.getText(), rating.getErstelltAm(),
                rating.getBenutzer().getId() == currentUser.getId());
    }

}
