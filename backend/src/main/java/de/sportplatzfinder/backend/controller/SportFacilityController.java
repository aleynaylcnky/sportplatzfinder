package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import de.sportplatzfinder.backend.services.SportFacilityService.SportFacilityDetailResponse;
import de.sportplatzfinder.backend.services.SportFacilityService.SportFacilityRequest;
import de.sportplatzfinder.backend.services.SportFacilityService.SportFacilityResponse;
import de.sportplatzfinder.backend.services.SportFacilityService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/sportplaetze")
public class SportFacilityController {

    private final SportFacilityService facilityService;

    public SportFacilityController(SportFacilityService facilityService) {
        this.facilityService = facilityService;
    }

    /** Alle Filter sind optional; für die Umkreissuche werden lat, lon und radius (Meter) benötigt. */
    @GetMapping
    public List<SportFacilityResponse> search(@RequestParam(required = false) String name,
                                              @RequestParam(required = false) String sportType,
                                              @RequestParam(required = false) Double lat,
                                              @RequestParam(required = false) Double lon,
                                              @RequestParam(required = false) Double radius) {
        return facilityService.search(name, sportType, lat, lon, radius);
    }

    @GetMapping("/{id}")
    public SportFacilityDetailResponse getDetails(@PathVariable long id) {
        return facilityService.getDetails(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SportFacilityResponse submit(@Valid @RequestBody SportFacilityRequest request,
                                        @AuthenticationPrincipal Jwt jwt) {
        return facilityService.submit(request, jwt.getSubject());
    }

}
