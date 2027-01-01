package de.sportplatzfinder.backend.dto;

import java.time.LocalDateTime;

/** "ownRating" zeigt dem Frontend, ob die Bewertung vom eingeloggten Benutzer stammt (Bearbeiten-Button). */
public record RatingResponse(
        long id,
        int stars,
        String text,
        LocalDateTime createdAt,
        boolean ownRating) {
}
