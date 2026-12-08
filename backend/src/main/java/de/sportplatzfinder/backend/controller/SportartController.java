package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import de.sportplatzfinder.backend.services.SportartService;
import de.sportplatzfinder.backend.services.SportartService.SportartAntwort;

@RestController
@RequestMapping("/api/sportarten")
public class SportartController {

    private final SportartService sportartService;

    public SportartController(SportartService sportartService) {
        this.sportartService = sportartService;
    }

    @GetMapping
    public List<SportartAntwort> auflisten() {
        return sportartService.alleLaden();
    }

}
