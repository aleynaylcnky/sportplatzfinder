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
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.services.RatingService.RatingRequest;
import de.sportplatzfinder.backend.services.RatingService.RatingResponse;
import de.sportplatzfinder.backend.model.Benutzer;
import de.sportplatzfinder.backend.model.Bewertung;
import de.sportplatzfinder.backend.model.Sportplatz;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.BewertungRepository;
import de.sportplatzfinder.backend.repository.SportplatzRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RatingServiceTest {

    private static final String KEYCLOAK_ID = "kc-current";

    @Mock
    private BewertungRepository ratingRepository;
    @Mock
    private SportplatzRepository facilityRepository;
    @Mock
    private CurrentUserResolver currentUserResolver;

    @InjectMocks
    private RatingService ratingService;

    private Benutzer currentUser;
    private Benutzer otherUser;
    private Sportplatz facility;

    private static Benutzer user(long id, String keycloakId) {
        Benutzer user = new Benutzer(keycloakId);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private Bewertung rating(long id, Benutzer author, int stars) {
        Bewertung rating = new Bewertung(author, facility, stars, "Text");
        ReflectionTestUtils.setField(rating, "id", id);
        return rating;
    }

    private static HttpStatus statusOf(Throwable e) {
        return (HttpStatus) ((ResponseStatusException) e).getStatusCode();
    }

    @BeforeEach
    void setUp() {
        currentUser = user(1, KEYCLOAK_ID);
        otherUser = user(2, "kc-other");
        facility = new Sportplatz(otherUser, "Bolzplatz", null,
                new GeometryFactory(new PrecisionModel(), 4326).createPoint(new Coordinate(8.68, 50.11)),
                null, null, null, null);
        ReflectionTestUtils.setField(facility, "id", 10L);
        facility.setStatus(Status.APPROVED);

        when(facilityRepository.findById(10L)).thenReturn(Optional.of(facility));
        when(currentUserResolver.resolve(KEYCLOAK_ID)).thenReturn(currentUser);
        when(ratingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void listMarksOwnRating() {
        when(ratingRepository.findBySportplatzId(10L))
                .thenReturn(List.of(rating(1, currentUser, 5), rating(2, otherUser, 3)));

        List<RatingResponse> result = ratingService.list(10L, KEYCLOAK_ID);

        assertThat(result).extracting(RatingResponse::ownRating).containsExactly(true, false);
    }

    @Test
    void createSavesRatingOfCurrentUser() {
        when(ratingRepository.findByBenutzerId(1L)).thenReturn(List.of());

        RatingResponse result = ratingService.create(10L, new RatingRequest(4, "Gut"), KEYCLOAK_ID);

        assertThat(result.stars()).isEqualTo(4);
        assertThat(result.ownRating()).isTrue();
        verify(ratingRepository).save(any(Bewertung.class));
    }

    @Test
    void secondRatingBySameUserIsRejectedWithConflict() {
        when(ratingRepository.findByBenutzerId(1L)).thenReturn(List.of(rating(1, currentUser, 5)));

        assertThatThrownBy(() -> ratingService.create(10L, new RatingRequest(3, null), KEYCLOAK_ID))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.CONFLICT));
        verify(ratingRepository, never()).save(any());
    }

    @Test
    void ratingPendingFacilityIsRejectedWithNotFound() {
        facility.setStatus(Status.PENDING);

        assertThatThrownBy(() -> ratingService.create(10L, new RatingRequest(3, null), KEYCLOAK_ID))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.NOT_FOUND));
        verify(ratingRepository, never()).save(any());
    }

    @Test
    void updateOwnRating() {
        when(ratingRepository.findById(1L)).thenReturn(Optional.of(rating(1, currentUser, 2)));

        RatingResponse result = ratingService.update(10L, 1L, new RatingRequest(5, "Doch super"), KEYCLOAK_ID);

        assertThat(result.stars()).isEqualTo(5);
        assertThat(result.text()).isEqualTo("Doch super");
    }

    @Test
    void updatingOtherUsersRatingIsForbidden() {
        when(ratingRepository.findById(2L)).thenReturn(Optional.of(rating(2, otherUser, 1)));

        assertThatThrownBy(() -> ratingService.update(10L, 2L, new RatingRequest(5, null), KEYCLOAK_ID))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.FORBIDDEN));
        verify(ratingRepository, never()).save(any());
    }

    @Test
    void updatingRatingOfOtherFacilityReturnsNotFound() {
        when(ratingRepository.findById(1L)).thenReturn(Optional.of(rating(1, currentUser, 2)));

        assertThatThrownBy(() -> ratingService.update(99L, 1L, new RatingRequest(5, null), KEYCLOAK_ID))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.NOT_FOUND));
        verify(ratingRepository, never()).save(any());
    }

}
