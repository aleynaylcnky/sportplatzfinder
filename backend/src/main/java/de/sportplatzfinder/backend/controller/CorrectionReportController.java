package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import de.sportplatzfinder.backend.services.CorrectionReportService;
import de.sportplatzfinder.backend.services.CorrectionReportService.CorrectionReportRequest;
import de.sportplatzfinder.backend.services.CorrectionReportService.CorrectionReportResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class CorrectionReportController {

    private final CorrectionReportService correctionReportService;

    public CorrectionReportController(CorrectionReportService correctionReportService) {
        this.correctionReportService = correctionReportService;
    }

    // Create a correction report for a sports facility
    @PostMapping("/sportplaetze/{sportsFacilityId}/korrekturmeldungen")
    @ResponseStatus(HttpStatus.CREATED)
    public CorrectionReportResponse create(
            @PathVariable long sportsFacilityId,
            @Valid @RequestBody CorrectionReportRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return correctionReportService.create(
                sportsFacilityId, request, jwt.getSubject());
    }

    // List the logged-in user's own correction reports
    @GetMapping("/korrekturmeldungen")
    public List<CorrectionReportResponse> listOwn(
            @AuthenticationPrincipal Jwt jwt) {

        return correctionReportService.listOwn(jwt.getSubject());
    }

}
