package de.sportplatzfinder.backend.dto;

/** Sportplatz-Details inklusive Bewertungsstatistik. */
public record SportFacilityDetailResponse(
        SportFacilityResponse sportFacility,
        Double averageRating,
        int ratingCount) {
}
