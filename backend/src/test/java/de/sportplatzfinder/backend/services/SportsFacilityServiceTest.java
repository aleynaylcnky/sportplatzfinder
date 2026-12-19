package de.sportplatzfinder.backend.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import de.sportplatzfinder.backend.exception.BadRequestException;
import de.sportplatzfinder.backend.exception.NotFoundException;
import de.sportplatzfinder.backend.model.AppUser;
import de.sportplatzfinder.backend.model.Sport;
import de.sportplatzfinder.backend.model.SportsFacility;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.CorrectionReportRepository;
import de.sportplatzfinder.backend.repository.PhotoRepository;
import de.sportplatzfinder.backend.repository.ReviewRepository;
import de.sportplatzfinder.backend.repository.SportRepository;
import de.sportplatzfinder.backend.repository.SportsFacilityRepository;
import de.sportplatzfinder.backend.services.SportsFacilityService.SportsFacilityDetailResponse;
import de.sportplatzfinder.backend.services.SportsFacilityService.SportsFacilityRequest;
import de.sportplatzfinder.backend.services.SportsFacilityService.SportsFacilityResponse;

@ExtendWith(MockitoExtension.class)
class SportsFacilityServiceTest {

    private static final GeometryFactory GEOMETRY_FACTORY = new GeometryFactory(new PrecisionModel(), 4326);

    @Mock
    private SportsFacilityRepository sportsFacilityRepository;
    @Mock
    private SportRepository sportRepository;
    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private PhotoRepository photoRepository;
    @Mock
    private CorrectionReportRepository correctionReportRepository;
    @Mock
    private CurrentUserResolver currentUserResolver;

    @InjectMocks
    private SportsFacilityService sportsFacilityService;

    private SportsFacility sportsFacility(long id, String name, Status status, String... sports) {
        SportsFacility sportsFacility = new SportsFacility(new AppUser("kc-1"), name, "Beschreibung",
                GEOMETRY_FACTORY.createPoint(new Coordinate(8.68, 50.11)), "Asphalt", true, 2, 2, 1, true);
        ReflectionTestUtils.setField(sportsFacility, "id", id);
        sportsFacility.setStatus(status);
        for (String sport : sports) {
            sportsFacility.getSports().add(new Sport(sport));
        }
        return sportsFacility;
    }

    @Test
    void searchWithoutFilterReturnsApprovedSportsFacilities() {
        when(sportsFacilityRepository.findByStatus(Status.APPROVED))
                .thenReturn(List.of(sportsFacility(1, "Bolzplatz", Status.APPROVED, "Fußball")));

        List<SportsFacilityResponse> result = sportsFacilityService.search(null, null, null, null, null);

        assertThat(result).hasSize(1);
        SportsFacilityResponse first = result.get(0);
        assertThat(first.name()).isEqualTo("Bolzplatz");
        assertThat(first.latitude()).isEqualTo(50.11);
        assertThat(first.longitude()).isEqualTo(8.68);
        assertThat(first.sports()).containsExactly("Fußball");
    }

    @Test
    void searchCombinesRadiusNameAndSport() {
        when(sportsFacilityRepository.findApprovedInRadius(50.1, 8.6, 5000))
                .thenReturn(List.of(
                        sportsFacility(1, "Bolzplatz Nord", Status.APPROVED, "Fußball"),
                        sportsFacility(2, "Bolzplatz Süd", Status.APPROVED, "Basketball"),
                        sportsFacility(3, "Halle", Status.APPROVED, "Fußball")));

        List<SportsFacilityResponse> result = sportsFacilityService.search("bolz", "fußball", 50.1, 8.6, 5000.0);

        assertThat(result).extracting(SportsFacilityResponse::id).containsExactly(1L);
    }

    @Test
    void incompleteRadiusSearchIsRejected() {
        assertThatThrownBy(() -> sportsFacilityService.search(null, null, 50.1, null, null))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(sportsFacilityRepository);
    }

    @Test
    void detailsOfUnapprovedSportsFacilityReturnNotFound() {
        when(sportsFacilityRepository.findById(5L)).thenReturn(Optional.of(sportsFacility(5, "Neu", Status.PENDING)));

        assertThatThrownBy(() -> sportsFacilityService.getDetails(5L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void detailsContainRatingStatisticsUsingCountQuery() {
        when(sportsFacilityRepository.findById(1L)).thenReturn(Optional.of(sportsFacility(1, "Bolzplatz", Status.APPROVED)));
        when(reviewRepository.findAverageStars(1L)).thenReturn(4.5);
        when(reviewRepository.countBySportsFacilityId(1L)).thenReturn(2L);

        SportsFacilityDetailResponse result = sportsFacilityService.getDetails(1L);

        assertThat(result.sportsFacility().name()).isEqualTo("Bolzplatz");
        assertThat(result.averageRating()).isEqualTo(4.5);
        assertThat(result.reviewCount()).isEqualTo(2);
        verify(reviewRepository, never()).findBySportsFacilityId(anyLong());
    }

    @Test
    void submitSavesSportsFacilityAsPending() {
        Sport football = new Sport("Fußball");
        ReflectionTestUtils.setField(football, "id", 1L);
        when(sportRepository.findAllById(Set.of(1L))).thenReturn(List.of(football));
        when(currentUserResolver.resolve("kc-1")).thenReturn(new AppUser("kc-1"));
        when(sportsFacilityRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SportsFacilityRequest request = new SportsFacilityRequest(" Neuer Platz ", null, 50.11, 8.68,
                null, null, null, null, null, null, Set.of(1L));
        SportsFacilityResponse result = sportsFacilityService.submit(request, "kc-1");

        assertThat(result.status()).isEqualTo(Status.PENDING);
        ArgumentCaptor<SportsFacility> captor = ArgumentCaptor.forClass(SportsFacility.class);
        verify(sportsFacilityRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Neuer Platz");
        assertThat(captor.getValue().getLocation().getX()).isEqualTo(8.68);
        assertThat(captor.getValue().getLocation().getY()).isEqualTo(50.11);
    }

    @Test
    void submitWithUnknownSportIsRejected() {
        when(sportRepository.findAllById(Set.of(99L))).thenReturn(List.of());

        SportsFacilityRequest request = new SportsFacilityRequest("Platz", null, 50.0, 8.0,
                null, null, null, null, null, null, Set.of(99L));

        assertThatThrownBy(() -> sportsFacilityService.submit(request, "kc-1"))
                .isInstanceOf(BadRequestException.class);
        verify(sportsFacilityRepository, never()).save(any());
    }

    // ---------- Admin operations ----------

    @Test
    void listAllReturnsAllOrFiltersByStatus() {
        when(sportsFacilityRepository.findAll()).thenReturn(List.of(
                sportsFacility(1, "Platz A", Status.APPROVED, "Fußball"),
                sportsFacility(2, "Platz B", Status.PENDING, "Basketball")));
        when(sportsFacilityRepository.findByStatus(Status.PENDING)).thenReturn(List.of(
                sportsFacility(2, "Platz B", Status.PENDING, "Basketball")));

        assertThat(sportsFacilityService.listAll(null)).hasSize(2);
        assertThat(sportsFacilityService.listAll(Status.PENDING))
                .extracting(SportsFacilityResponse::id)
                .containsExactly(2L);
    }

    @Test
    void updateStatusChangesFacilityStatus() {
        SportsFacility existing = sportsFacility(10L, "Neuer Platz", Status.PENDING, "Basketball");
        when(sportsFacilityRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(sportsFacilityRepository.save(existing)).thenReturn(existing);

        SportsFacilityResponse result = sportsFacilityService.updateStatus(10L, Status.APPROVED);

        assertThat(result.status()).isEqualTo(Status.APPROVED);
        verify(sportsFacilityRepository).save(existing);
    }

    @Test
    void updateStatusThrowsNotFoundForUnknownFacility() {
        when(sportsFacilityRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sportsFacilityService.updateStatus(99L, Status.APPROVED))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateReplacesFieldsLocationAndSports() {
        SportsFacility existing = sportsFacility(10L, "Alt", Status.PENDING, "Fußball");
        Sport basketball = new Sport("Basketball");
        ReflectionTestUtils.setField(basketball, "id", 2L);

        when(sportsFacilityRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(sportRepository.findAllById(Set.of(2L))).thenReturn(List.of(basketball));
        when(sportsFacilityRepository.save(existing)).thenReturn(existing);

        SportsFacilityRequest request = new SportsFacilityRequest(" Neu ", "Neue Beschreibung",
                48.74, 9.32, "Tartan", false, 4, 0, 2, false, Set.of(2L));
        SportsFacilityResponse result = sportsFacilityService.update(10L, request);

        assertThat(result.name()).isEqualTo("Neu");
        assertThat(result.description()).isEqualTo("Neue Beschreibung");
        assertThat(result.latitude()).isEqualTo(48.74);
        assertThat(result.longitude()).isEqualTo(9.32);
        assertThat(result.surface()).isEqualTo("Tartan");
        assertThat(result.lighting()).isFalse();
        assertThat(result.hoopCount()).isEqualTo(4);
        assertThat(result.goalCount()).isZero();
        assertThat(result.pitchCount()).isEqualTo(2);
        assertThat(result.isFree()).isFalse();
        assertThat(result.sports()).containsExactly("Basketball");
    }

    @Test
    void updateWithUnknownSportThrowsBadRequest() {
        SportsFacility existing = sportsFacility(10L, "Alt", Status.APPROVED, "Fußball");
        when(sportsFacilityRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(sportRepository.findAllById(Set.of(99L))).thenReturn(List.of());

        SportsFacilityRequest request = new SportsFacilityRequest("Neu", null, 48.74, 9.32,
                null, null, null, null, null, null, Set.of(99L));

        assertThatThrownBy(() -> sportsFacilityService.update(10L, request))
                .isInstanceOf(BadRequestException.class);
        verify(sportsFacilityRepository, never()).save(any());
    }

    @Test
    void deleteRemovesDependentRecordsBeforeFacility() {
        SportsFacility existing = sportsFacility(10L, "Platz", Status.APPROVED, "Fußball");
        when(sportsFacilityRepository.findById(10L)).thenReturn(Optional.of(existing));

        sportsFacilityService.delete(10L);

        // Verify child tables are cleared before deleting the parent row
        InOrder inOrder = inOrder(photoRepository, reviewRepository, correctionReportRepository, sportsFacilityRepository);
        inOrder.verify(photoRepository).deleteBySportsFacilityId(10L);
        inOrder.verify(reviewRepository).deleteBySportsFacilityId(10L);
        inOrder.verify(correctionReportRepository).deleteBySportsFacilityId(10L);
        inOrder.verify(sportsFacilityRepository).delete(existing);
    }

    @Test
    void deleteThrowsNotFoundForUnknownFacility() {
        when(sportsFacilityRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sportsFacilityService.delete(99L))
                .isInstanceOf(NotFoundException.class);
        verifyNoInteractions(photoRepository, reviewRepository, correctionReportRepository);
    }

}
