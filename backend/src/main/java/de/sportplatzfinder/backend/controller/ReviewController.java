package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import de.sportplatzfinder.backend.services.ReviewService;
import de.sportplatzfinder.backend.services.ReviewService.ReviewRequest;
import de.sportplatzfinder.backend.services.ReviewService.ReviewResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/sportplaetze/{sportsFacilityId}/bewertungen")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    /** Lists all reviews for a sports facility (publicly accessible for guests). */
    @GetMapping
    public List<ReviewResponse> list(@PathVariable long sportsFacilityId,
                                     @AuthenticationPrincipal Jwt jwt,
                                     Authentication authentication) {
        // Guests do not have a JWT; pass null so ownership flags default to false
        String keycloakId = jwt != null ? jwt.getSubject() : null;
        return reviewService.list(sportsFacilityId, keycloakId, isAdmin(authentication));
    }

    /** Creates a new review for an approved sports facility (requires login). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponse create(@PathVariable long sportsFacilityId,
                                 @Valid @RequestBody ReviewRequest request,
                                 @AuthenticationPrincipal Jwt jwt) {
        return reviewService.create(sportsFacilityId, request, jwt.getSubject());
    }

    /** Updates an existing review (author only). */
    @PutMapping("/{reviewId}")
    public ReviewResponse update(@PathVariable long sportsFacilityId,
                                 @PathVariable long reviewId,
                                 @Valid @RequestBody ReviewRequest request,
                                 @AuthenticationPrincipal Jwt jwt) {
        return reviewService.update(sportsFacilityId, reviewId, request, jwt.getSubject());
    }

    /** Deletes a review (author or admin). */
    @DeleteMapping("/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long sportsFacilityId,
                       @PathVariable long reviewId,
                       @AuthenticationPrincipal Jwt jwt,
                       Authentication authentication) {
        reviewService.delete(sportsFacilityId, reviewId, jwt.getSubject(), isAdmin(authentication));
    }

    /** Checks whether the current authentication holds the mapped Keycloak ADMIN role. */
    private static boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

}
