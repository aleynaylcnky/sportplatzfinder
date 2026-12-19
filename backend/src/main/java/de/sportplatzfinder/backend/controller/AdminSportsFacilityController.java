package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.services.SportsFacilityService;
import de.sportplatzfinder.backend.services.SportsFacilityService.SportsFacilityRequest;
import de.sportplatzfinder.backend.services.SportsFacilityService.SportsFacilityResponse;
import de.sportplatzfinder.backend.services.SportsFacilityService.UpdateSportsFacilityStatusRequest;
import jakarta.validation.Valid;

/**
 * Admin endpoints for moderating, editing, and deleting sports facilities.
 * Access to /api/admin/** is restricted to ROLE_ADMIN by SecurityConfig.
 */
@RestController
@RequestMapping("/api/admin/sportplaetze")
public class AdminSportsFacilityController {

    private final SportsFacilityService sportsFacilityService;

    public AdminSportsFacilityController(SportsFacilityService sportsFacilityService) {
        this.sportsFacilityService = sportsFacilityService;
    }

    /** Lists all sports facilities, optionally filtered by ?status=PENDING|APPROVED|REJECTED. */
    @GetMapping
    public List<SportsFacilityResponse> listAll(@RequestParam(required = false) Status status) {
        return sportsFacilityService.listAll(status);
    }

    /** Updates a sports facility's status (e.g. approve with APPROVED or reject with REJECTED). */
    @PatchMapping("/{id}/status")
    public SportsFacilityResponse updateStatus(
            @PathVariable long id,
            @Valid @RequestBody UpdateSportsFacilityStatusRequest request) {
        return sportsFacilityService.updateStatus(id, request.status());
    }

    /** Edits an existing sports facility's attributes and assigned sports. */
    @PutMapping("/{id}")
    public SportsFacilityResponse update(
            @PathVariable long id,
            @Valid @RequestBody SportsFacilityRequest request) {
        return sportsFacilityService.update(id, request);
    }

    /** Permanently deletes a sports facility and all dependent records. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        sportsFacilityService.delete(id);
    }

}
