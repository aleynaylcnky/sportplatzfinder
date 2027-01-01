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

import de.sportplatzfinder.backend.model.SportFacility;
import de.sportplatzfinder.backend.model.SportType;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.model.User;
import de.sportplatzfinder.backend.repository.RatingRepository;
import de.sportplatzfinder.backend.repository.SportFacilityRepository;
import de.sportplatzfinder.backend.repository.SportTypeRepository;
import de.sportplatzfinder.backend.dto.SportFacilityDetailResponse;
import de.sportplatzfinder.backend.dto.SportFacilityRequest;
import de.sportplatzfinder.backend.dto.SportFacilityResponse;

@ExtendWith(MockitoExtension.class)
class SportFacilityServiceTest {

    private static final GeometryFactory GEOMETRY_FACTORY = new GeometryFactory(new PrecisionModel(), 4326);

    @Mock
    private SportFacilityRepository sportFacilityRepository;
    @Mock
    private SportTypeRepository sportTypeRepository;
    @Mock
    private RatingRepository ratingRepository;
    @Mock
    private CurrentUserResolver currentUserResolver;

    @InjectMocks
    private SportFacilityService sportFacilityService;

    private SportFacility sportFacility(long id, String name, Status status, String... sportTypes) {
        SportFacility sportFacility = new SportFacility(new User("kc-1"), name, "Beschreibung",
                GEOMETRY_FACTORY.createPoint(new Coordinate(8.68, 50.11)), "Asphalt", true, 2, 2, 1, true);
        ReflectionTestUtils.setField(sportFacility, "id", id);
        sportFacility.setStatus(status);
        for (String sportType : sportTypes) {
            sportFacility.getSportTypes().add(new SportType(sportType));
        }
        return sportFacility;
    }

    private static HttpStatus statusOf(Throwable e) {
        return (HttpStatus) ((ResponseStatusException) e).getStatusCode();
    }

    @Test
    void searchWithoutFiltersReturnsApprovedSportFacilities() {
        when(sportFacilityRepository.searchApproved(null, null, null, null, null))
                .thenReturn(List.of(sportFacility(1, "Bolzplatz", Status.APPROVED, "Fußball")));

        List<SportFacilityResponse> result = sportFacilityService.search(null, null, null, null, null);

        assertThat(result).hasSize(1);
        SportFacilityResponse first = result.get(0);
        assertThat(first.name()).isEqualTo("Bolzplatz");
        assertThat(first.latitude()).isEqualTo(50.11);
        assertThat(first.longitude()).isEqualTo(8.68);
        assertThat(first.sportTypes()).containsExactly("Fußball");
    }

    @Test
    void searchPassesAllFiltersToOneDatabaseQuery() {
        when(sportFacilityRepository.searchApproved("%bolz%", "Fußball", 50.1, 8.6, 5000.0))
                .thenReturn(List.of(sportFacility(1, "Bolzplatz Nord", Status.APPROVED, "Fußball")));

        List<SportFacilityResponse> result = sportFacilityService.search(" bolz ", " Fußball ", 50.1, 8.6, 5000.0);

        assertThat(result).extracting(SportFacilityResponse::id).containsExactly(1L);
    }

    @Test
    void searchTreatsBlankFiltersAsNotSet() {
        when(sportFacilityRepository.searchApproved(null, null, null, null, null)).thenReturn(List.of());

        assertThat(sportFacilityService.search("  ", "", null, null, null)).isEmpty();
        verify(sportFacilityRepository).searchApproved(null, null, null, null, null);
    }

    @Test
    void searchEscapesLikeWildcardsInName() {
        when(sportFacilityRepository.searchApproved("%100\\%\\_platz%", null, null, null, null)).thenReturn(List.of());

        sportFacilityService.search("100%_platz", null, null, null, null);

        verify(sportFacilityRepository).searchApproved("%100\\%\\_platz%", null, null, null, null);
    }

    @Test
    void incompleteRadiusSearchIsRejected() {
        assertThatThrownBy(() -> sportFacilityService.search(null, null, 50.1, null, null))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(sportFacilityRepository);
    }

    @Test
    void detailsOfUnapprovedSportFacilityReturnNotFound() {
        // Nicht freigegebene Plätze findet die DB-Abfrage (Status = APPROVED) nicht
        when(sportFacilityRepository.findByIdAndStatus(5L, Status.APPROVED)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sportFacilityService.getDetails(5L))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.NOT_FOUND));
        verifyNoInteractions(ratingRepository);
    }

    @Test
    void detailsContainRatingStatistics() {
        when(sportFacilityRepository.findByIdAndStatus(1L, Status.APPROVED))
                .thenReturn(Optional.of(sportFacility(1, "Bolzplatz", Status.APPROVED)));
        when(ratingRepository.findAverageStars(1L)).thenReturn(4.5);
        when(ratingRepository.countBySportFacilityId(1L)).thenReturn(2L);

        SportFacilityDetailResponse result = sportFacilityService.getDetails(1L);

        assertThat(result.sportFacility().name()).isEqualTo("Bolzplatz");
        assertThat(result.averageRating()).isEqualTo(4.5);
        assertThat(result.ratingCount()).isEqualTo(2);
    }

    @Test
    void submitSavesSportFacilityAsPending() {
        SportType football = new SportType("Fußball");
        ReflectionTestUtils.setField(football, "id", 1L);
        when(sportTypeRepository.findAllById(Set.of(1L))).thenReturn(List.of(football));
        when(currentUserResolver.resolve("kc-1")).thenReturn(new User("kc-1"));
        when(sportFacilityRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SportFacilityRequest request = new SportFacilityRequest(" Neuer Platz ", null, 50.11, 8.68,
                null, null, null, null, null, null, Set.of(1L));
        SportFacilityResponse result = sportFacilityService.submit(request, "kc-1");

        assertThat(result.status()).isEqualTo(Status.PENDING);
        ArgumentCaptor<SportFacility> captor = ArgumentCaptor.forClass(SportFacility.class);
        verify(sportFacilityRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Neuer Platz");
        assertThat(captor.getValue().getLocation().getX()).isEqualTo(8.68);
        assertThat(captor.getValue().getLocation().getY()).isEqualTo(50.11);
    }

    @Test
    void submitWithUnknownSportTypeIsRejected() {
        when(sportTypeRepository.findAllById(Set.of(99L))).thenReturn(List.of());

        SportFacilityRequest request = new SportFacilityRequest("Platz", null, 50.0, 8.0,
                null, null, null, null, null, null, Set.of(99L));

        assertThatThrownBy(() -> sportFacilityService.submit(request, "kc-1"))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(sportFacilityRepository, never()).save(any());
    }

}
