package de.sportplatzfinder.backend.services;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.sportplatzfinder.backend.exception.NotFoundException;
import de.sportplatzfinder.backend.model.AppUser;
import de.sportplatzfinder.backend.model.CorrectionReport;
import de.sportplatzfinder.backend.model.SportsFacility;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.AppUserRepository;
import de.sportplatzfinder.backend.repository.CorrectionReportRepository;
import de.sportplatzfinder.backend.repository.SportsFacilityRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Service
public class CorrectionReportService {

    private final CorrectionReportRepository correctionReportRepository;
    private final SportsFacilityRepository sportsFacilityRepository;
    private final AppUserRepository appUserRepository;
    private final CurrentUserResolver currentUserResolver;

    public CorrectionReportService(
            CorrectionReportRepository correctionReportRepository,
            SportsFacilityRepository sportsFacilityRepository,
            AppUserRepository appUserRepository,
            CurrentUserResolver currentUserResolver) {
        this.correctionReportRepository = correctionReportRepository;
        this.sportsFacilityRepository = sportsFacilityRepository;
        this.appUserRepository = appUserRepository;
        this.currentUserResolver = currentUserResolver;
    }

    // ---------- Request / Response DTOs ----------

    /** Payload for submitting a free-text correction report. */
    public record CorrectionReportRequest(
            @NotBlank @Size(max = 2000) String description) {
    }

    /** Payload for updating a report's moderation status (admin only). */
    public record UpdateCorrectionReportStatusRequest(
            @NotNull Status status) {
    }

    /** Returned representation of a correction report including the facility name. */
    public record CorrectionReportResponse(
            long id,
            long sportsFacilityId,
            String sportsFacilityName,
            String description,
            Status status,
            LocalDateTime createdAt) {
    }

    // ---------- User operations ----------

    /** Creates a correction report for an approved sports facility. */
    @Transactional
    public CorrectionReportResponse create(
            long sportsFacilityId,
            CorrectionReportRequest request,
            String keycloakId) {

        // Only approved facilities can be reported by users
        SportsFacility sportsFacility = sportsFacilityRepository.findById(sportsFacilityId)
                .filter(s -> s.getStatus() == Status.APPROVED)
                .orElseThrow(() -> new NotFoundException("Sportplatz nicht gefunden"));

        AppUser currentUser = currentUserResolver.resolve(keycloakId);

        CorrectionReport report = new CorrectionReport(
                currentUser,
                sportsFacility,
                request.description().trim());

        return toResponse(correctionReportRepository.save(report));
    }

    /**
     * Lists the logged-in user's own correction reports.
     * Queries AppUserRepository directly so new users return an empty list instead of
     * triggering an insert inside a read-only transaction.
     */
    @Transactional(readOnly = true)
    public List<CorrectionReportResponse> listOwn(String keycloakId) {
        return appUserRepository.findByKeycloakId(keycloakId)
                .map(user -> correctionReportRepository
                        .findByUserIdOrderByCreatedAtDesc(user.getId())
                        .stream()
                        .map(CorrectionReportService::toResponse)
                        .toList())
                .orElseGet(List::of);
    }

    // ---------- Admin operations ----------

    /** Lists all correction reports (newest first), optionally filtered by status. */
    @Transactional(readOnly = true)
    public List<CorrectionReportResponse> listAll(Status status) {
        List<CorrectionReport> reports = status != null
                ? correctionReportRepository.findByStatusOrderByCreatedAtDesc(status)
                : correctionReportRepository.findAllByOrderByCreatedAtDesc();

        return reports.stream()
                .map(CorrectionReportService::toResponse)
                .toList();
    }

    /** Updates the status of a correction report (e.g. PENDING, APPROVED, REJECTED). */
    @Transactional
    public CorrectionReportResponse updateStatus(long reportId, Status status) {
        CorrectionReport report = correctionReportRepository.findById(reportId)
                .orElseThrow(() -> new NotFoundException("Korrekturmeldung nicht gefunden"));

        report.setStatus(status);
        return toResponse(correctionReportRepository.save(report));
    }

    /** Deletes a correction report permanently. */
    @Transactional
    public void delete(long reportId) {
        CorrectionReport report = correctionReportRepository.findById(reportId)
                .orElseThrow(() -> new NotFoundException("Korrekturmeldung nicht gefunden"));

        correctionReportRepository.delete(report);
    }

    // ---------- Helper methods ----------

    /** Maps a CorrectionReport entity to its API response DTO. */
    private static CorrectionReportResponse toResponse(CorrectionReport report) {
        return new CorrectionReportResponse(
                report.getId(),
                report.getSportsFacility().getId(),
                report.getSportsFacility().getName(),
                report.getDescription(),
                report.getStatus(),
                report.getCreatedAt());
    }

}
