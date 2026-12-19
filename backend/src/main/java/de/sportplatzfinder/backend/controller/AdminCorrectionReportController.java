package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.services.CorrectionReportService;
import de.sportplatzfinder.backend.services.CorrectionReportService.CorrectionReportResponse;
import de.sportplatzfinder.backend.services.CorrectionReportService.UpdateCorrectionReportStatusRequest;
import jakarta.validation.Valid;

/**
 * Admin endpoints for moderating correction reports.
 * Access to /api/admin/** is restricted to ROLE_ADMIN by SecurityConfig.
 */
@RestController
@RequestMapping("/api/admin/korrekturmeldungen")
public class AdminCorrectionReportController {

    private final CorrectionReportService correctionReportService;

    public AdminCorrectionReportController(CorrectionReportService correctionReportService) {
        this.correctionReportService = correctionReportService;
    }

    /** Lists all correction reports, optionally filtered by ?status=PENDING|APPROVED|REJECTED. */
    @GetMapping
    public List<CorrectionReportResponse> listAll(@RequestParam(required = false) Status status) {
        return correctionReportService.listAll(status);
    }

    /** Updates the status of a correction report (e.g. mark as APPROVED or REJECTED). */
    @PatchMapping("/{reportId}/status")
    public CorrectionReportResponse updateStatus(
            @PathVariable long reportId,
            @Valid @RequestBody UpdateCorrectionReportStatusRequest request) {
        return correctionReportService.updateStatus(reportId, request.status());
    }

    /** Deletes a correction report permanently. */
    @DeleteMapping("/{reportId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long reportId) {
        correctionReportService.delete(reportId);
    }

}
