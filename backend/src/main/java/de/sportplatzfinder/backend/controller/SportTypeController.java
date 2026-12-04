package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import de.sportplatzfinder.backend.services.SportTypeService;
import de.sportplatzfinder.backend.services.SportTypeService.SportTypeResponse;

@RestController
@RequestMapping("/api/sportarten")
public class SportTypeController {

    private final SportTypeService sportTypeService;

    public SportTypeController(SportTypeService sportTypeService) {
        this.sportTypeService = sportTypeService;
    }

    @GetMapping
    public List<SportTypeResponse> list() {
        return sportTypeService.findAll();
    }

}
