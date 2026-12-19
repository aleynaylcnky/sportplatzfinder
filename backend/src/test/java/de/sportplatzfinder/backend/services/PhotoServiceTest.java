package de.sportplatzfinder.backend.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import de.sportplatzfinder.backend.exception.BadRequestException;
import de.sportplatzfinder.backend.exception.ForbiddenException;
import de.sportplatzfinder.backend.exception.NotFoundException;
import de.sportplatzfinder.backend.model.AppUser;
import de.sportplatzfinder.backend.model.Photo;
import de.sportplatzfinder.backend.model.SportsFacility;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.PhotoRepository;
import de.sportplatzfinder.backend.repository.PhotoRepository.PhotoMetadata;
import de.sportplatzfinder.backend.repository.SportsFacilityRepository;
import de.sportplatzfinder.backend.services.PhotoService.PhotoContent;
import de.sportplatzfinder.backend.services.PhotoService.PhotoResponse;

@ExtendWith(MockitoExtension.class)
class PhotoServiceTest {

    private static final byte[] JPEG_BYTES = new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00 };
    private static final byte[] PNG_BYTES = new byte[] {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00
    };
    private static final byte[] WEBP_BYTES = new byte[] {
            'R', 'I', 'F', 'F', 0x00, 0x00, 0x00, 0x00, 'W', 'E', 'B', 'P'
    };

    @Mock
    private PhotoRepository photoRepository;
    @Mock
    private SportsFacilityRepository sportsFacilityRepository;
    @Mock
    private CurrentUserResolver currentUserResolver;

    @InjectMocks
    private PhotoService photoService;

    private AppUser owner;
    private AppUser otherUser;
    private SportsFacility facility;

    private static AppUser user(long id, String keycloakId) {
        AppUser user = new AppUser(keycloakId);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private static PhotoMetadata metadata(long id, String contentType, String uploaderKeycloakId) {
        LocalDateTime now = LocalDateTime.now();
        return new PhotoMetadata() {
            @Override
            public long getId() {
                return id;
            }

            @Override
            public String getContentType() {
                return contentType;
            }

            @Override
            public String getUploaderKeycloakId() {
                return uploaderKeycloakId;
            }

            @Override
            public LocalDateTime getCreatedAt() {
                return now;
            }
        };
    }

    private Photo photo(long id, AppUser uploader, byte[] bytes, String contentType) {
        Photo photo = new Photo(facility, uploader, bytes, contentType);
        ReflectionTestUtils.setField(photo, "id", id);
        return photo;
    }

    @BeforeEach
    void setUp() {
        owner = user(1, "kc-owner");
        otherUser = user(2, "kc-other");
        facility = new SportsFacility(owner, "Bolzplatz", null,
                new GeometryFactory(new PrecisionModel(), 4326).createPoint(new Coordinate(8.68, 50.11)),
                null, null, null, null, null, null);
        ReflectionTestUtils.setField(facility, "id", 10L);
        facility.setStatus(Status.APPROVED);
    }

    @Test
    void uploadToApprovedFacilityAllowedForAnyAuthenticatedUser() {
        when(sportsFacilityRepository.findById(10L)).thenReturn(Optional.of(facility));
        when(currentUserResolver.resolve("kc-other")).thenReturn(otherUser);
        when(photoRepository.save(any())).thenAnswer(inv -> {
            Photo p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", 5L);
            return p;
        });

        MockMultipartFile file = new MockMultipartFile("file", "court.png", "image/png", PNG_BYTES);
        PhotoResponse response = photoService.upload(10L, file, "kc-other", false);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.url()).isEqualTo("/api/fotos/5");
        assertThat(response.contentType()).isEqualTo("image/png");
        assertThat(response.canDelete()).isTrue();

        ArgumentCaptor<Photo> captor = ArgumentCaptor.forClass(Photo.class);
        verify(photoRepository).save(captor.capture());
        assertThat(captor.getValue().getUploadedBy()).isEqualTo(otherUser);
    }

    @Test
    void uploadDetectsWebpAndJpegViaMagicBytesIgnoringWrongHeader() {
        when(sportsFacilityRepository.findById(10L)).thenReturn(Optional.of(facility));
        when(currentUserResolver.resolve("kc-other")).thenReturn(otherUser);
        when(photoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        MockMultipartFile webp = new MockMultipartFile("file", "court.webp", "application/octet-stream", WEBP_BYTES);
        assertThat(photoService.upload(10L, webp, "kc-other", false).contentType()).isEqualTo("image/webp");

        MockMultipartFile jpeg = new MockMultipartFile("file", "court.jpg", "image/png", JPEG_BYTES);
        assertThat(photoService.upload(10L, jpeg, "kc-other", false).contentType()).isEqualTo("image/jpeg");
    }

    @Test
    void uploadRejectsSvgEvenWithSpoofedJpegContentType() {
        when(sportsFacilityRepository.findById(10L)).thenReturn(Optional.of(facility));
        when(currentUserResolver.resolve("kc-other")).thenReturn(otherUser);

        byte[] svgBytes = "<svg xmlns=\"http://www.w3.org/2000/svg\"></svg>".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "evil.jpg", "image/jpeg", svgBytes);

        assertThatThrownBy(() -> photoService.upload(10L, file, "kc-other", false))
                .isInstanceOf(BadRequestException.class);
        verify(photoRepository, never()).save(any());
    }

    @Test
    void uploadRejectsFileLargerThanMaxSize() {
        when(sportsFacilityRepository.findById(10L)).thenReturn(Optional.of(facility));
        when(currentUserResolver.resolve("kc-other")).thenReturn(otherUser);

        byte[] oversized = new byte[(int) PhotoService.MAX_FILE_SIZE_BYTES + 1];
        oversized[0] = (byte) 0xFF;
        oversized[1] = (byte) 0xD8;
        oversized[2] = (byte) 0xFF;
        MockMultipartFile file = new MockMultipartFile("file", "huge.jpg", "image/jpeg", oversized);

        assertThatThrownBy(() -> photoService.upload(10L, file, "kc-other", false))
                .isInstanceOf(BadRequestException.class);
        verify(photoRepository, never()).save(any());
    }

    @Test
    void uploadToPendingFacilityAllowedForOwnerAndForbiddenForOtherUser() {
        facility.setStatus(Status.PENDING);
        when(sportsFacilityRepository.findById(10L)).thenReturn(Optional.of(facility));
        when(currentUserResolver.resolve("kc-owner")).thenReturn(owner);
        when(currentUserResolver.resolve("kc-other")).thenReturn(otherUser);
        when(photoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        MockMultipartFile file = new MockMultipartFile("file", "court.jpg", "image/jpeg", JPEG_BYTES);

        assertThat(photoService.upload(10L, file, "kc-owner", false).contentType()).isEqualTo("image/jpeg");
        assertThatThrownBy(() -> photoService.upload(10L, file, "kc-other", false))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void listSetsCanDeleteBasedOnUploaderAndAdminRole() {
        when(sportsFacilityRepository.findById(10L)).thenReturn(Optional.of(facility));
        when(photoRepository.findMetadataBySportsFacilityId(10L)).thenReturn(List.of(
                metadata(1, "image/jpeg", "kc-owner"),
                metadata(2, "image/png", "kc-other")
        ));

        List<PhotoResponse> guestView = photoService.list(10L, null, false);
        assertThat(guestView).extracting(PhotoResponse::canDelete).containsExactly(false, false);

        List<PhotoResponse> otherUserView = photoService.list(10L, "kc-other", false);
        assertThat(otherUserView).extracting(PhotoResponse::canDelete).containsExactly(false, true);

        List<PhotoResponse> adminView = photoService.list(10L, "kc-admin", true);
        assertThat(adminView).extracting(PhotoResponse::canDelete).containsExactly(true, true);
    }

    @Test
    void listAndGetHidePendingFacilityPhotosFromGuests() {
        facility.setStatus(Status.PENDING);
        when(sportsFacilityRepository.findById(10L)).thenReturn(Optional.of(facility));
        when(photoRepository.findById(1L)).thenReturn(Optional.of(photo(1L, owner, PNG_BYTES, "image/png")));

        assertThatThrownBy(() -> photoService.list(10L, null, false))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> photoService.getPhoto(1L, null, false))
                .isInstanceOf(NotFoundException.class);

        PhotoContent ownerContent = photoService.getPhoto(1L, "kc-owner", false);
        assertThat(ownerContent.contentType()).isEqualTo("image/png");
    }

    @Test
    void deleteAllowedForUploaderOrAdminAndForbiddenForOthers() {
        Photo p = photo(1L, otherUser, JPEG_BYTES, "image/jpeg");
        when(photoRepository.findById(1L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> photoService.delete(1L, "kc-owner", false))
                .isInstanceOf(ForbiddenException.class);
        verify(photoRepository, never()).delete(any());

        photoService.delete(1L, "kc-other", false);
        photoService.delete(1L, "kc-admin", true);
        verify(photoRepository, times(2)).delete(p);
    }

}
