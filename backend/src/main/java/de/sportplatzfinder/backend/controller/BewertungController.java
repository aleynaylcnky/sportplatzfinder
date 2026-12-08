package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import de.sportplatzfinder.backend.services.BewertungService;
import de.sportplatzfinder.backend.services.BewertungService.BewertungAnfrage;
import de.sportplatzfinder.backend.services.BewertungService.BewertungAntwort;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/sportplaetze/{sportplatzId}/bewertungen")
public class BewertungController {

    private final BewertungService bewertungService;

    public BewertungController(BewertungService bewertungService) {
        this.bewertungService = bewertungService;
    }

    @GetMapping
    public List<BewertungAntwort> auflisten(@PathVariable long sportplatzId,
                                            @AuthenticationPrincipal Jwt jwt) {
        return bewertungService.auflisten(sportplatzId, jwt.getSubject());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BewertungAntwort erstellen(@PathVariable long sportplatzId,
                                      @Valid @RequestBody BewertungAnfrage anfrage,
                                      @AuthenticationPrincipal Jwt jwt) {
        return bewertungService.erstellen(sportplatzId, anfrage, jwt.getSubject());
    }

    @PutMapping("/{bewertungId}")
    public BewertungAntwort bearbeiten(@PathVariable long sportplatzId,
                                       @PathVariable long bewertungId,
                                       @Valid @RequestBody BewertungAnfrage anfrage,
                                       @AuthenticationPrincipal Jwt jwt) {
        return bewertungService.bearbeiten(sportplatzId, bewertungId, anfrage, jwt.getSubject());
    }

}
