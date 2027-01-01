package de.sportplatzfinder.backend.dto;

import java.util.Set;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Anfrage zum Einreichen eines neuen Sportplatzes. */
public record SportFacilityRequest(
        @NotBlank @Size(max = 150) String name,
        String description,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        @Size(max = 100) String surface,
        Boolean lighting,
        @PositiveOrZero Integer numberOfHoops,
        @PositiveOrZero Integer numberOfGoals,
        @PositiveOrZero Integer numberOfPitches,
        Boolean freeOfCharge,
        @NotEmpty Set<Long> sportTypeIds) {
}
