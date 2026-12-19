package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import de.sportplatzfinder.backend.services.SportsFacilityService;
import de.sportplatzfinder.backend.services.SportsFacilityService.SportsFacilityDetailResponse;
import de.sportplatzfinder.backend.services.SportsFacilityService.SportsFacilityRequest;
import de.sportplatzfinder.backend.services.SportsFacilityService.SportsFacilityResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/sportplaetze")
public class SportsFacilityController {

    private final SportsFacilityService sportsFacilityService;

    public SportsFacilityController(SportsFacilityService sportsFacilityService) {
        this.sportsFacilityService = sportsFacilityService;
    }

    /** All filters are optional; radius search requires latitude, longitude, and radius (in meters). */
    @GetMapping
    public List<SportsFacilityResponse> search(@RequestParam(required = false) String name,
                                               @RequestParam(required = false) String sport,
                                               @RequestParam(required = false) Double latitude,
                                               @RequestParam(required = false) Double longitude,
                                               @RequestParam(required = false) Double radius) {
        return sportsFacilityService.search(name, sport, latitude, longitude, radius);
    }

    @GetMapping("/{id}")
    public SportsFacilityDetailResponse getDetails(@PathVariable long id) {
        return sportsFacilityService.getDetails(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SportsFacilityResponse submit(@Valid @RequestBody SportsFacilityRequest request,
                                         @AuthenticationPrincipal Jwt jwt) {
        return sportsFacilityService.submit(request, jwt.getSubject());
    }

}
