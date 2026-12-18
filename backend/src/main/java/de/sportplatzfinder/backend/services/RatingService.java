package de.sportplatzfinder.backend.services;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.model.Rating;
import de.sportplatzfinder.backend.model.SportFacility;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.model.User;
import de.sportplatzfinder.backend.repository.RatingRepository;
import de.sportplatzfinder.backend.repository.SportFacilityRepository;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Service
public class RatingService {

    private final RatingRepository ratingRepository;
    private final SportFacilityRepository sportFacilityRepository;
    private final CurrentUserResolver currentUserResolver;

    public RatingService(RatingRepository ratingRepository,
                         SportFacilityRepository sportFacilityRepository,
                         CurrentUserResolver currentUserResolver) {
        this.ratingRepository = ratingRepository;
        this.sportFacilityRepository = sportFacilityRepository;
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
    public List<RatingResponse> list(long sportFacilityId, String keycloakId) {
        loadApprovedSportFacility(sportFacilityId);
        User currentUser = currentUserResolver.resolve(keycloakId);
        return ratingRepository.findBySportFacilityId(sportFacilityId).stream()
                .map(r -> toResponse(r, currentUser))
                .toList();
    }

    /** Pro Benutzer und Sportplatz ist nur eine Bewertung erlaubt. */
    @Transactional
    public RatingResponse create(long sportFacilityId, RatingRequest request, String keycloakId) {
        SportFacility sportFacility = loadApprovedSportFacility(sportFacilityId);
        User currentUser = currentUserResolver.resolve(keycloakId);

        boolean alreadyRated = ratingRepository.findByUserId(currentUser.getId()).stream()
                .anyMatch(r -> r.getSportFacility().getId() == sportFacilityId);
        if (alreadyRated) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Du hast diesen Sportplatz bereits bewertet");
        }

        Rating rating = new Rating(currentUser, sportFacility, request.stars(), request.text());
        return toResponse(ratingRepository.save(rating), currentUser);
    }

    /** Nur die eigene Bewertung darf bearbeitet werden. */
    @Transactional
    public RatingResponse update(long sportFacilityId, long ratingId, RatingRequest request,
                                 String keycloakId) {
        Rating rating = ratingRepository.findById(ratingId)
                .filter(r -> r.getSportFacility().getId() == sportFacilityId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bewertung nicht gefunden"));

        User currentUser = currentUserResolver.resolve(keycloakId);
        if (rating.getUser().getId() != currentUser.getId()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Nur eigene Bewertungen dürfen bearbeitet werden");
        }

        rating.setStars(request.stars());
        rating.setText(request.text());
        return toResponse(ratingRepository.save(rating), currentUser);
    }

    // ---------- Hilfsmethoden ----------

    private SportFacility loadApprovedSportFacility(long sportFacilityId) {
        return sportFacilityRepository.findById(sportFacilityId)
                .filter(s -> s.getStatus() == Status.APPROVED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sportplatz nicht gefunden"));
    }

    private static RatingResponse toResponse(Rating rating, User currentUser) {
        return new RatingResponse(rating.getId(), rating.getStars(), rating.getText(),
                rating.getCreatedAt(), rating.getUser().getId() == currentUser.getId());
    }

}
