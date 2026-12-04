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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.services.SportFacilityService.SportFacilityDetailResponse;
import de.sportplatzfinder.backend.services.SportFacilityService.SportFacilityRequest;
import de.sportplatzfinder.backend.services.SportFacilityService.SportFacilityResponse;
import de.sportplatzfinder.backend.model.Benutzer;
import de.sportplatzfinder.backend.model.Sportart;
import de.sportplatzfinder.backend.model.Sportplatz;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.BewertungRepository;
import de.sportplatzfinder.backend.repository.SportartRepository;
import de.sportplatzfinder.backend.repository.SportplatzRepository;

@ExtendWith(MockitoExtension.class)
class SportFacilityServiceTest {

    private static final GeometryFactory GEOMETRY_FACTORY = new GeometryFactory(new PrecisionModel(), 4326);

    @Mock
    private SportplatzRepository facilityRepository;
    @Mock
    private SportartRepository sportTypeRepository;
    @Mock
    private BewertungRepository ratingRepository;
    @Mock
    private CurrentUserResolver currentUserResolver;

    @InjectMocks
    private SportFacilityService facilityService;

    private Sportplatz facility(long id, String name, Status status, String... sportTypes) {
        Sportplatz facility = new Sportplatz(new Benutzer("kc-1"), name, "Beschreibung",
                GEOMETRY_FACTORY.createPoint(new Coordinate(8.68, 50.11)), "Asphalt", true, 2, true);
        ReflectionTestUtils.setField(facility, "id", id);
        facility.setStatus(status);
        for (String type : sportTypes) {
            facility.getSportarten().add(new Sportart(type));
        }
        return facility;
    }

    private static HttpStatus statusOf(Throwable e) {
        return (HttpStatus) ((ResponseStatusException) e).getStatusCode();
    }

    @Test
    void searchWithoutFiltersReturnsApprovedFacilities() {
        when(facilityRepository.findByStatus(Status.APPROVED))
                .thenReturn(List.of(facility(1, "Bolzplatz", Status.APPROVED, "Fußball")));

        List<SportFacilityResponse> result = facilityService.search(null, null, null, null, null);

        assertThat(result).hasSize(1);
        SportFacilityResponse first = result.get(0);
        assertThat(first.name()).isEqualTo("Bolzplatz");
        assertThat(first.latitude()).isEqualTo(50.11);
        assertThat(first.longitude()).isEqualTo(8.68);
        assertThat(first.sportTypes()).containsExactly("Fußball");
    }

    @Test
    void searchCombinesRadiusNameAndSportType() {
        when(facilityRepository.findActiveInRadius(50.1, 8.6, 5000))
                .thenReturn(List.of(
                        facility(1, "Bolzplatz Nord", Status.APPROVED, "Fußball"),
                        facility(2, "Bolzplatz Süd", Status.APPROVED, "Basketball"),
                        facility(3, "Halle", Status.APPROVED, "Fußball")));

        List<SportFacilityResponse> result = facilityService.search("bolz", "fußball", 50.1, 8.6, 5000.0);

        assertThat(result).extracting(SportFacilityResponse::id).containsExactly(1L);
    }

    @Test
    void incompleteRadiusSearchIsRejected() {
        assertThatThrownBy(() -> facilityService.search(null, null, 50.1, null, null))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(facilityRepository);
    }

    @Test
    void detailsOfPendingFacilityReturnNotFound() {
        when(facilityRepository.findById(5L)).thenReturn(Optional.of(facility(5, "Neu", Status.PENDING)));

        assertThatThrownBy(() -> facilityService.getDetails(5L))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void detailsContainRatingStatistics() {
        when(facilityRepository.findById(1L)).thenReturn(Optional.of(facility(1, "Bolzplatz", Status.APPROVED)));
        when(ratingRepository.findDurchschnittSterne(1L)).thenReturn(4.5);
        when(ratingRepository.findBySportplatzId(1L)).thenReturn(List.of(mock(), mock()));

        SportFacilityDetailResponse result = facilityService.getDetails(1L);

        assertThat(result.facility().name()).isEqualTo("Bolzplatz");
        assertThat(result.averageRating()).isEqualTo(4.5);
        assertThat(result.ratingCount()).isEqualTo(2);
    }

    @Test
    void submitStoresFacilityAsPending() {
        Sportart football = new Sportart("Fußball");
        ReflectionTestUtils.setField(football, "id", 1L);
        when(sportTypeRepository.findAllById(Set.of(1L))).thenReturn(List.of(football));
        when(currentUserResolver.resolve("kc-1")).thenReturn(new Benutzer("kc-1"));
        when(facilityRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SportFacilityRequest request = new SportFacilityRequest(" Neuer Platz ", null, 50.11, 8.68,
                null, null, null, null, Set.of(1L));
        SportFacilityResponse result = facilityService.submit(request, "kc-1");

        assertThat(result.status()).isEqualTo(Status.PENDING);
        ArgumentCaptor<Sportplatz> captor = ArgumentCaptor.forClass(Sportplatz.class);
        verify(facilityRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Neuer Platz");
        assertThat(captor.getValue().getStandort().getX()).isEqualTo(8.68);
        assertThat(captor.getValue().getStandort().getY()).isEqualTo(50.11);
    }

    @Test
    void submitWithUnknownSportTypeIsRejected() {
        when(sportTypeRepository.findAllById(Set.of(99L))).thenReturn(List.of());

        SportFacilityRequest request = new SportFacilityRequest("Platz", null, 50.0, 8.0,
                null, null, null, null, Set.of(99L));

        assertThatThrownBy(() -> facilityService.submit(request, "kc-1"))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(facilityRepository, never()).save(any());
    }

}
