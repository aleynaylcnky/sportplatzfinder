
package de.sportplatzfinder.backend.services;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.model.CorrectionReport;
import de.sportplatzfinder.backend.model.SportFacility;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.model.User;
import de.sportplatzfinder.backend.repository.CorrectionReportRepository;
import de.sportplatzfinder.backend.repository.SportFacilityRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Service
public class CorrectionReportService {

    private final CorrectionReportRepository correctionReportRepository;
    private final SportFacilityRepository sportFacilityRepository;
    private final CurrentUserResolver currentUserResolver;

    public CorrectionReportService(
            CorrectionReportRepository correctionReportRepository,
            SportFacilityRepository sportFacilityRepository,
            CurrentUserResolver currentUserResolver) {
        this.correctionReportRepository = correctionReportRepository;
        this.sportFacilityRepository = sportFacilityRepository;
        this.currentUserResolver = currentUserResolver;
    }

    // ---------- Request / Response ----------

    public record CorrectionReportRequest(
            @NotBlank @Size(max = 2000) String description) {
    }

    public record CorrectionReportResponse(
            long id,
            long sportFacilityId,
            String description,
            Status status,
            LocalDateTime createdAt) {
    }

    // ---------- Korrekturmeldungen ----------

    /** Korrekturmeldung für einen Sportplatz erstellen. */
    @Transactional
    public CorrectionReportResponse create(
            long sportFacilityId,
            CorrectionReportRequest request,
            String keycloakId) {

        SportFacility sportFacility = sportFacilityRepository.findById(sportFacilityId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sportplatz nicht gefunden"));

        User currentUser =
                currentUserResolver.resolve(keycloakId);

        CorrectionReport correctionReport = new CorrectionReport(
                currentUser,
                sportFacility,
                request.description());

        return toResponse(correctionReportRepository.save(correctionReport));
    }

    /** Eigene Korrekturmeldungen des angemeldeten Benutzers auflisten. */
    @Transactional(readOnly = true)
    public List<CorrectionReportResponse> listOwn(String keycloakId) {

        User currentUser =
                currentUserResolver.resolve(keycloakId);

        return correctionReportRepository
                .findByUserIdOrderByCreatedAtDesc(currentUser.getId())
                .stream()
                .map(CorrectionReportService::toResponse)
                .toList();
    }

    // ---------- Hilfsmethoden ----------

    private static CorrectionReportResponse toResponse(
            CorrectionReport correctionReport) {

        return new CorrectionReportResponse(
                correctionReport.getId(),
                correctionReport.getSportFacility().getId(),
                correctionReport.getDescription(),
                correctionReport.getStatus(),
                correctionReport.getCreatedAt());
    }

}
