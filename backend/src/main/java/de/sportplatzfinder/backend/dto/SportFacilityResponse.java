package de.sportplatzfinder.backend.dto;

import java.util.List;

import de.sportplatzfinder.backend.model.Status;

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
