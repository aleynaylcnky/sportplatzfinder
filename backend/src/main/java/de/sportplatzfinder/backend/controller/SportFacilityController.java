package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import de.sportplatzfinder.backend.services.SportFacilityService;
import de.sportplatzfinder.backend.services.SportFacilityService.SportFacilityDetailResponse;
import de.sportplatzfinder.backend.services.SportFacilityService.SportFacilityRequest;
import de.sportplatzfinder.backend.services.SportFacilityService.SportFacilityResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/sport-facilities")
public class SportFacilityController {

    private final SportFacilityService sportFacilityService;

    public SportFacilityController(SportFacilityService sportFacilityService) {
        this.sportFacilityService = sportFacilityService;
    }

    /** Alle Filter sind optional; für die Umkreissuche werden latitude, longitude und radius (Meter) benötigt. */
    @GetMapping
    public List<SportFacilityResponse> search(@RequestParam(required = false) String name,
                                              @RequestParam(required = false) String sportType,
                                              @RequestParam(required = false) Double latitude,
                                              @RequestParam(required = false) Double longitude,
                                              @RequestParam(required = false) Double radius) {
        return sportFacilityService.search(name, sportType, latitude, longitude, radius);
    }

    @GetMapping("/{id}")
    public SportFacilityDetailResponse getDetails(@PathVariable long id) {
        return sportFacilityService.getDetails(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SportFacilityResponse submit(@Valid @RequestBody SportFacilityRequest request,
                                        @AuthenticationPrincipal Jwt jwt) {
        return sportFacilityService.submit(request, jwt.getSubject());
    }

}
