
package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import de.sportplatzfinder.backend.services.KorrekturmeldungService;
import de.sportplatzfinder.backend.services.KorrekturmeldungService.KorrekturmeldungAnfrage;
import de.sportplatzfinder.backend.services.KorrekturmeldungService.KorrekturmeldungAntwort;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class KorrekturmeldungController {

    private final KorrekturmeldungService korrekturmeldungService;

    public KorrekturmeldungController(KorrekturmeldungService korrekturmeldungService) {
        this.korrekturmeldungService = korrekturmeldungService;
    }

    // Korrekturmeldung für einen Sportplatz erstellen
    @PostMapping("/sportplaetze/{sportplatzId}/korrekturmeldungen")
    @ResponseStatus(HttpStatus.CREATED)
    public KorrekturmeldungAntwort erstellen(
            @PathVariable long sportplatzId,
            @Valid @RequestBody KorrekturmeldungAnfrage anfrage,
            @AuthenticationPrincipal Jwt jwt) {

        return korrekturmeldungService.erstellen(
                sportplatzId, anfrage, jwt.getSubject());
    }

    // Eigene Korrekturmeldungen auflisten
    @GetMapping("/korrekturmeldungen")
    public List<KorrekturmeldungAntwort> eigeneAuflisten(
            @AuthenticationPrincipal Jwt jwt) {

        return korrekturmeldungService.eigeneAuflisten(jwt.getSubject());
    }

}