package de.sportplatzfinder.backend.services;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.sportplatzfinder.backend.exception.ForbiddenException;
import de.sportplatzfinder.backend.exception.NotFoundException;
import de.sportplatzfinder.backend.model.AppUser;
import de.sportplatzfinder.backend.model.Review;
import de.sportplatzfinder.backend.model.SportsFacility;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.ReviewRepository;
import de.sportplatzfinder.backend.repository.SportsFacilityRepository;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final SportsFacilityRepository sportsFacilityRepository;
    private final CurrentUserResolver currentUserResolver;

    public ReviewService(ReviewRepository reviewRepository,
                         SportsFacilityRepository sportsFacilityRepository,
                         CurrentUserResolver currentUserResolver) {
        this.reviewRepository = reviewRepository;
        this.sportsFacilityRepository = sportsFacilityRepository;
        this.currentUserResolver = currentUserResolver;
    }

    // ---------- Request / Response DTOs ----------

    /** Payload for creating or updating a review (1 to 5 stars, optional text). */
    public record ReviewRequest(
            @NotNull @Min(1) @Max(5) Integer stars,
            @Size(max = 2000) String text) {
    }

    /**
     * Public review view returned by the API.
     * "isOwnReview" controls the edit button; "canDelete" is true for the author or an admin.
     */
    public record ReviewResponse(
            long id,
            int stars,
            String text,
            LocalDateTime createdAt,
            boolean isOwnReview,
            boolean canDelete) {
    }

    // ---------- Review operations ----------

    /**
     * Lists all reviews for an approved sports facility.
     * Safe for guests (keycloakId may be null) and avoids DB writes in read-only mode.
     */
    @Transactional(readOnly = true)
    public List<ReviewResponse> list(long sportsFacilityId, String keycloakId, boolean isAdmin) {
        loadApprovedSportsFacility(sportsFacilityId);
        return reviewRepository.findBySportsFacilityId(sportsFacilityId).stream()
                .map(r -> toResponse(r, keycloakId, isAdmin))
                .toList();
    }

    /** Creates a new review. Multiple reviews per user and sports facility are allowed. */
    @Transactional
    public ReviewResponse create(long sportsFacilityId, ReviewRequest request, String keycloakId) {
        SportsFacility sportsFacility = loadApprovedSportsFacility(sportsFacilityId);
        AppUser currentUser = currentUserResolver.resolve(keycloakId);

        Review review = new Review(currentUser, sportsFacility, request.stars(), request.text());
        // The author can always delete their own review, so isAdmin is not needed here
        return toResponse(reviewRepository.save(review), keycloakId, false);
    }

    /** Updates an existing review. Only the original author may edit it. */
    @Transactional
    public ReviewResponse update(long sportsFacilityId, long reviewId, ReviewRequest request,
                                 String keycloakId) {
        Review review = findReviewForFacility(sportsFacilityId, reviewId);

        // Compare Keycloak ID directly so unauthorized requests never create a new AppUser record
        if (keycloakId == null || !keycloakId.equals(review.getUser().getKeycloakId())) {
            throw new ForbiddenException("Nur eigene Bewertungen dürfen bearbeitet werden");
        }

        review.setStars(request.stars());
        review.setText(request.text());
        return toResponse(reviewRepository.save(review), keycloakId, false);
    }

    /** Deletes a review. Allowed for the original author or an admin. */
    @Transactional
    public void delete(long sportsFacilityId, long reviewId, String keycloakId, boolean isAdmin) {
        Review review = findReviewForFacility(sportsFacilityId, reviewId);

        boolean isOwner = keycloakId != null && keycloakId.equals(review.getUser().getKeycloakId());
        if (!isOwner && !isAdmin) {
            throw new ForbiddenException("Keine Berechtigung zum Löschen dieser Bewertung");
        }

        reviewRepository.delete(review);
    }

    // ---------- Helper methods ----------

    /** Loads the sports facility only if it exists and is already approved. */
    private SportsFacility loadApprovedSportsFacility(long sportsFacilityId) {
        return sportsFacilityRepository.findById(sportsFacilityId)
                .filter(s -> s.getStatus() == Status.APPROVED)
                .orElseThrow(() -> new NotFoundException("Sportplatz nicht gefunden"));
    }

    /** Finds a review and ensures it belongs to the sports facility specified in the URL. */
    private Review findReviewForFacility(long sportsFacilityId, long reviewId) {
        return reviewRepository.findById(reviewId)
                .filter(r -> r.getSportsFacility().getId() == sportsFacilityId)
                .orElseThrow(() -> new NotFoundException("Bewertung nicht gefunden"));
    }

    /** Maps a Review entity to its DTO without exposing the author's Keycloak ID. */
    private static ReviewResponse toResponse(Review review, String keycloakId, boolean isAdmin) {
        boolean isOwn = keycloakId != null && keycloakId.equals(review.getUser().getKeycloakId());
        return new ReviewResponse(
                review.getId(),
                review.getStars(),
                review.getText(),
                review.getCreatedAt(),
                isOwn,
                isOwn || isAdmin);
    }

}
