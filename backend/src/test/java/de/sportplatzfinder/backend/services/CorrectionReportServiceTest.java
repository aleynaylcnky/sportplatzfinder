package de.sportplatzfinder.backend.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import de.sportplatzfinder.backend.exception.NotFoundException;
import de.sportplatzfinder.backend.model.AppUser;
import de.sportplatzfinder.backend.model.CorrectionReport;
import de.sportplatzfinder.backend.model.SportsFacility;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.AppUserRepository;
import de.sportplatzfinder.backend.repository.CorrectionReportRepository;
import de.sportplatzfinder.backend.repository.SportsFacilityRepository;
import de.sportplatzfinder.backend.services.CorrectionReportService.CorrectionReportRequest;
import de.sportplatzfinder.backend.services.CorrectionReportService.CorrectionReportResponse;

@ExtendWith(MockitoExtension.class)
class CorrectionReportServiceTest {

    @Mock
    private CorrectionReportRepository correctionReportRepository;
    @Mock
    private SportsFacilityRepository sportsFacilityRepository;
    @Mock
    private AppUserRepository appUserRepository;
    @Mock
    private CurrentUserResolver currentUserResolver;

    @InjectMocks
    private CorrectionReportService correctionReportService;

    private AppUser user;
    private SportsFacility facility;

    @BeforeEach
    void setUp() {
        user = new AppUser("kc-user");
        ReflectionTestUtils.setField(user, "id", 1L);

        facility = new SportsFacility(user, "Neckarwiese", null,
                new GeometryFactory(new PrecisionModel(), 4326).createPoint(new Coordinate(9.32, 48.74)),
                null, null, null, null, null, null);
        ReflectionTestUtils.setField(facility, "id", 10L);
        facility.setStatus(Status.APPROVED);
    }

    private CorrectionReport report(long id, String description, Status status) {
        CorrectionReport report = new CorrectionReport(user, facility, description);
        ReflectionTestUtils.setField(report, "id", id);
        report.setStatus(status);
        return report;
    }

    @Test
    void createSavesTrimmedReportForApprovedFacility() {
        when(sportsFacilityRepository.findById(10L)).thenReturn(Optional.of(facility));
        when(currentUserResolver.resolve("kc-user")).thenReturn(user);
        when(correctionReportRepository.save(any())).thenAnswer(inv -> {
            CorrectionReport saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 3L);
            return saved;
        });

        CorrectionReportResponse response = correctionReportService.create(
                10L, new CorrectionReportRequest("  Netz defekt  "), "kc-user");

        assertThat(response.id()).isEqualTo(3L);
        assertThat(response.sportsFacilityId()).isEqualTo(10L);
        assertThat(response.sportsFacilityName()).isEqualTo("Neckarwiese");
        assertThat(response.description()).isEqualTo("Netz defekt");
        assertThat(response.status()).isEqualTo(Status.PENDING);
    }

    @Test
    void createRejectsUnapprovedFacility() {
        facility.setStatus(Status.PENDING);
        when(sportsFacilityRepository.findById(10L)).thenReturn(Optional.of(facility));

        assertThatThrownBy(() -> correctionReportService.create(
                10L, new CorrectionReportRequest("Falsche Adresse"), "kc-user"))
                .isInstanceOf(NotFoundException.class);
        verify(correctionReportRepository, never()).save(any());
    }

    @Test
    void listOwnReturnsEmptyListForNewUserWithoutResolvingOrSaving() {
        when(appUserRepository.findByKeycloakId("kc-new")).thenReturn(Optional.empty());

        List<CorrectionReportResponse> result = correctionReportService.listOwn("kc-new");

        assertThat(result).isEmpty();
        verifyNoInteractions(currentUserResolver, correctionReportRepository);
    }

    @Test
    void listOwnReturnsReportsForExistingUser() {
        when(appUserRepository.findByKeycloakId("kc-user")).thenReturn(Optional.of(user));
        when(correctionReportRepository.findByUserIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(report(5L, "Flutlicht kaputt", Status.PENDING)));

        List<CorrectionReportResponse> result = correctionReportService.listOwn("kc-user");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).sportsFacilityName()).isEqualTo("Neckarwiese");
        assertThat(result.get(0).description()).isEqualTo("Flutlicht kaputt");
    }

    @Test
    void listAllFiltersByStatusWhenProvided() {
        when(correctionReportRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(report(1L, "A", Status.PENDING), report(2L, "B", Status.APPROVED)));
        when(correctionReportRepository.findByStatusOrderByCreatedAtDesc(Status.PENDING))
                .thenReturn(List.of(report(1L, "A", Status.PENDING)));

        assertThat(correctionReportService.listAll(null)).hasSize(2);
        assertThat(correctionReportService.listAll(Status.PENDING))
                .extracting(CorrectionReportResponse::id)
                .containsExactly(1L);
    }

    @Test
    void updateStatusChangesReportStatus() {
        CorrectionReport existing = report(7L, "Korb fehlt", Status.PENDING);
        when(correctionReportRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(correctionReportRepository.save(existing)).thenReturn(existing);

        CorrectionReportResponse response = correctionReportService.updateStatus(7L, Status.APPROVED);

        assertThat(response.status()).isEqualTo(Status.APPROVED);
        verify(correctionReportRepository).save(existing);
    }

    @Test
    void updateStatusThrowsNotFoundForUnknownReport() {
        when(correctionReportRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> correctionReportService.updateStatus(99L, Status.REJECTED))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteRemovesExistingReportAndThrowsNotFoundOtherwise() {
        CorrectionReport existing = report(7L, "Erledigt", Status.APPROVED);
        when(correctionReportRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(correctionReportRepository.findById(99L)).thenReturn(Optional.empty());

        correctionReportService.delete(7L);
        verify(correctionReportRepository).delete(existing);

        assertThatThrownBy(() -> correctionReportService.delete(99L))
                .isInstanceOf(NotFoundException.class);
    }

}
