package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import de.sportplatzfinder.backend.services.SportplatzService;
import de.sportplatzfinder.backend.services.SportplatzService.SportplatzAnfrage;
import de.sportplatzfinder.backend.services.SportplatzService.SportplatzAntwort;
import de.sportplatzfinder.backend.services.SportplatzService.SportplatzDetailAntwort;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/sportplaetze")
public class SportplatzController {

    private final SportplatzService sportplatzService;

    public SportplatzController(SportplatzService sportplatzService) {
        this.sportplatzService = sportplatzService;
    }

    /** Alle Filter sind optional; für die Umkreissuche werden breitengrad, laengengrad und radius (Meter) benötigt. */
    @GetMapping
    public List<SportplatzAntwort> suchen(@RequestParam(required = false) String name,
                                          @RequestParam(required = false) String sportart,
                                          @RequestParam(required = false) Double breitengrad,
                                          @RequestParam(required = false) Double laengengrad,
                                          @RequestParam(required = false) Double radius) {
        return sportplatzService.suchen(name, sportart, breitengrad, laengengrad, radius);
    }

    @GetMapping("/{id}")
    public SportplatzDetailAntwort detailsLaden(@PathVariable long id) {
        return sportplatzService.detailsLaden(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SportplatzAntwort einreichen(@Valid @RequestBody SportplatzAnfrage anfrage,
                                        @AuthenticationPrincipal Jwt jwt) {
        return sportplatzService.einreichen(anfrage, jwt.getSubject());
    }

}
