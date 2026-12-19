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
import org.springframework.test.util.ReflectionTestUtils;

import de.sportplatzfinder.backend.exception.ForbiddenException;
import de.sportplatzfinder.backend.exception.NotFoundException;
import de.sportplatzfinder.backend.model.AppUser;
import de.sportplatzfinder.backend.model.Review;
import de.sportplatzfinder.backend.model.SportsFacility;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.ReviewRepository;
import de.sportplatzfinder.backend.repository.SportsFacilityRepository;
import de.sportplatzfinder.backend.services.ReviewService.ReviewRequest;
import de.sportplatzfinder.backend.services.ReviewService.ReviewResponse;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReviewServiceTest {

    private static final String KEYCLOAK_ID = "kc-current";

    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private SportsFacilityRepository sportsFacilityRepository;
    @Mock
    private CurrentUserResolver currentUserResolver;

    @InjectMocks
    private ReviewService reviewService;

    private AppUser currentUser;
    private AppUser otherUser;
    private SportsFacility sportsFacility;

    private static AppUser user(long id, String keycloakId) {
        AppUser user = new AppUser(keycloakId);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private Review review(long id, AppUser author, int stars) {
        Review review = new Review(author, sportsFacility, stars, "Text");
        ReflectionTestUtils.setField(review, "id", id);
        return review;
    }

    @BeforeEach
    void setUp() {
        currentUser = user(1, KEYCLOAK_ID);
        otherUser = user(2, "kc-other");
        sportsFacility = new SportsFacility(otherUser, "Bolzplatz", null,
                new GeometryFactory(new PrecisionModel(), 4326).createPoint(new Coordinate(8.68, 50.11)),
                null, null, null, null, null, null);
        ReflectionTestUtils.setField(sportsFacility, "id", 10L);
        sportsFacility.setStatus(Status.APPROVED);

        when(sportsFacilityRepository.findById(10L)).thenReturn(Optional.of(sportsFacility));
        when(currentUserResolver.resolve(KEYCLOAK_ID)).thenReturn(currentUser);
        when(reviewRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void listForGuestSetsIsOwnReviewAndCanDeleteFalse() {
        when(reviewRepository.findBySportsFacilityId(10L))
                .thenReturn(List.of(review(1, currentUser, 5), review(2, otherUser, 3)));

        List<ReviewResponse> result = reviewService.list(10L, null, false);

        assertThat(result).extracting(ReviewResponse::isOwnReview).containsExactly(false, false);
        assertThat(result).extracting(ReviewResponse::canDelete).containsExactly(false, false);
        verifyNoInteractions(currentUserResolver);
    }

    @Test
    void listMarksOwnReviewAndAdminCanDeleteAll() {
        when(reviewRepository.findBySportsFacilityId(10L))
                .thenReturn(List.of(review(1, currentUser, 5), review(2, otherUser, 3)));

        List<ReviewResponse> userView = reviewService.list(10L, KEYCLOAK_ID, false);
        assertThat(userView).extracting(ReviewResponse::isOwnReview).containsExactly(true, false);
        assertThat(userView).extracting(ReviewResponse::canDelete).containsExactly(true, false);

        List<ReviewResponse> adminView = reviewService.list(10L, "kc-admin", true);
        assertThat(adminView).extracting(ReviewResponse::isOwnReview).containsExactly(false, false);
        assertThat(adminView).extracting(ReviewResponse::canDelete).containsExactly(true, true);
        verifyNoInteractions(currentUserResolver);
    }

    @Test
    void createSavesReviewOfCurrentUser() {
        ReviewResponse result = reviewService.create(10L, new ReviewRequest(4, "Gut"), KEYCLOAK_ID);

        assertThat(result.stars()).isEqualTo(4);
        assertThat(result.isOwnReview()).isTrue();
        assertThat(result.canDelete()).isTrue();
        verify(reviewRepository).save(any(Review.class));
    }

    @Test
    void createAllowsMultipleReviewsBySameUser() {
        reviewService.create(10L, new ReviewRequest(5, "Top"), KEYCLOAK_ID);
        reviewService.create(10L, new ReviewRequest(3, "Nach dem Regen rutschig"), KEYCLOAK_ID);

        verify(reviewRepository, never()).findByUserId(anyLong());
        verify(reviewRepository, times(2)).save(any(Review.class));
    }

    @Test
    void reviewForUnapprovedSportsFacilityReturnsNotFound() {
        sportsFacility.setStatus(Status.PENDING);

        assertThatThrownBy(() -> reviewService.create(10L, new ReviewRequest(3, null), KEYCLOAK_ID))
                .isInstanceOf(NotFoundException.class);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void updateOwnReview() {
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review(1, currentUser, 2)));

        ReviewResponse result = reviewService.update(10L, 1L, new ReviewRequest(5, "Doch super"),
                KEYCLOAK_ID);

        assertThat(result.stars()).isEqualTo(5);
        assertThat(result.text()).isEqualTo("Doch super");
        assertThat(result.isOwnReview()).isTrue();
        assertThat(result.canDelete()).isTrue();
    }

    @Test
    void updateForeignReviewIsForbidden() {
        when(reviewRepository.findById(2L)).thenReturn(Optional.of(review(2, otherUser, 1)));

        assertThatThrownBy(() -> reviewService.update(10L, 2L, new ReviewRequest(5, null), KEYCLOAK_ID))
                .isInstanceOf(ForbiddenException.class);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void updateReviewOfDifferentSportsFacilityReturnsNotFound() {
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review(1, currentUser, 2)));

        assertThatThrownBy(() -> reviewService.update(99L, 1L, new ReviewRequest(5, null), KEYCLOAK_ID))
                .isInstanceOf(NotFoundException.class);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void deleteOwnReview() {
        Review ownReview = review(1, currentUser, 4);
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(ownReview));

        reviewService.delete(10L, 1L, KEYCLOAK_ID, false);

        verify(reviewRepository).delete(ownReview);
    }

    @Test
    void deleteForeignReviewAllowedForAdminAndForbiddenForRegularUser() {
        Review foreignReview = review(2, otherUser, 1);
        when(reviewRepository.findById(2L)).thenReturn(Optional.of(foreignReview));

        assertThatThrownBy(() -> reviewService.delete(10L, 2L, KEYCLOAK_ID, false))
                .isInstanceOf(ForbiddenException.class);
        verify(reviewRepository, never()).delete(any());

        reviewService.delete(10L, 2L, "kc-admin", true);
        verify(reviewRepository).delete(foreignReview);
    }

    @Test
    void deleteReviewOfDifferentSportsFacilityReturnsNotFound() {
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review(1, currentUser, 2)));

        assertThatThrownBy(() -> reviewService.delete(99L, 1L, KEYCLOAK_ID, true))
                .isInstanceOf(NotFoundException.class);
        verify(reviewRepository, never()).delete(any());
    }

}
