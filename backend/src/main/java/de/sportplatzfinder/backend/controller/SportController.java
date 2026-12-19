package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import de.sportplatzfinder.backend.services.SportService;
import de.sportplatzfinder.backend.services.SportService.SportResponse;

@RestController
@RequestMapping("/api/sportarten")
public class SportController {

    private final SportService sportService;

    public SportController(SportService sportService) {
        this.sportService = sportService;
    }

    @GetMapping
    public List<SportResponse> list() {
        return sportService.findAll();
    }

}
