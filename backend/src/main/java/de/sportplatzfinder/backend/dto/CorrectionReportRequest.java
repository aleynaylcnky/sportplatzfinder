package de.sportplatzfinder.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CorrectionReportRequest(
        @NotBlank @Size(max = 2000) String description) {
}
