package de.sportplatzfinder.backend.dto;

import java.time.LocalDateTime;

import de.sportplatzfinder.backend.model.Status;

public record CorrectionReportResponse(
        long id,
        long sportFacilityId,
        String description,
        Status status,
        LocalDateTime createdAt) {
}
