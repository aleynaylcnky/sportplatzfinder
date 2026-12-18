package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import de.sportplatzfinder.backend.services.RatingService;
import de.sportplatzfinder.backend.services.RatingService.RatingRequest;
import de.sportplatzfinder.backend.services.RatingService.RatingResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/sport-facilities/{sportFacilityId}/ratings")
public class RatingController {

    private final RatingService ratingService;

    public RatingController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    @GetMapping
    public List<RatingResponse> list(@PathVariable long sportFacilityId,
                                     @AuthenticationPrincipal Jwt jwt) {
        return ratingService.list(sportFacilityId, jwt.getSubject());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RatingResponse create(@PathVariable long sportFacilityId,
                                 @Valid @RequestBody RatingRequest request,
                                 @AuthenticationPrincipal Jwt jwt) {
        return ratingService.create(sportFacilityId, request, jwt.getSubject());
    }

    @PutMapping("/{ratingId}")
    public RatingResponse update(@PathVariable long sportFacilityId,
                                 @PathVariable long ratingId,
                                 @Valid @RequestBody RatingRequest request,
                                 @AuthenticationPrincipal Jwt jwt) {
        return ratingService.update(sportFacilityId, ratingId, request, jwt.getSubject());
    }

}
