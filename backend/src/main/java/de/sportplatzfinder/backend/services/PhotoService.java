package de.sportplatzfinder.backend.services;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import de.sportplatzfinder.backend.exception.BadRequestException;
import de.sportplatzfinder.backend.exception.ForbiddenException;
import de.sportplatzfinder.backend.exception.NotFoundException;
import de.sportplatzfinder.backend.model.AppUser;
import de.sportplatzfinder.backend.model.Photo;
import de.sportplatzfinder.backend.model.SportsFacility;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.PhotoRepository;
import de.sportplatzfinder.backend.repository.SportsFacilityRepository;

@Service
public class PhotoService {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB

    private final PhotoRepository photoRepository;
    private final SportsFacilityRepository sportsFacilityRepository;
    private final CurrentUserResolver currentUserResolver;

    public PhotoService(PhotoRepository photoRepository,
                        SportsFacilityRepository sportsFacilityRepository,
                        CurrentUserResolver currentUserResolver) {
        this.photoRepository = photoRepository;
        this.sportsFacilityRepository = sportsFacilityRepository;
        this.currentUserResolver = currentUserResolver;
    }

    // ---------- Response DTOs ----------

    public record PhotoResponse(
            long id,
            String url,
            String contentType,
            LocalDateTime createdAt,
            boolean canDelete) {
    }

    public record PhotoContent(
            byte[] image,
            String contentType) {
    }

    // ---------- Photos ----------

    /**
     * Uploads a photo for a sports facility.
     * Approved facilities accept uploads from any authenticated user;
     * pending facilities only accept uploads from their creator or an admin.
     */
    @Transactional
    public PhotoResponse upload(long sportsFacilityId, MultipartFile file, String keycloakId, boolean isAdmin) {
        SportsFacility sportsFacility = sportsFacilityRepository.findById(sportsFacilityId)
                .orElseThrow(() -> new NotFoundException("Sportplatz nicht gefunden"));

        AppUser currentUser = currentUserResolver.resolve(keycloakId);

        boolean isFacilityOwner = Objects.equals(sportsFacility.getUser().getId(), currentUser.getId());
        boolean canUpload = sportsFacility.getStatus() == Status.APPROVED
                || (sportsFacility.getStatus() == Status.PENDING && isFacilityOwner)
                || isAdmin;
        if (!canUpload) {
            throw new ForbiddenException("Keine Berechtigung zum Hochladen eines Fotos für diesen Sportplatz");
        }

        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Keine Datei ausgewählt");
        }

        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("Das Bild darf maximal 5 MB groß sein");
        }

        byte[] imageBytes;
        try {
            imageBytes = file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Bild konnte nicht gelesen werden", e);
        }

        if (imageBytes.length == 0) {
            throw new BadRequestException("Keine Datei ausgewählt");
        }

        if (imageBytes.length > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("Das Bild darf maximal 5 MB groß sein");
        }

        String detectedContentType = detectImageContentType(imageBytes);
        if (detectedContentType == null) {
            throw new BadRequestException("Nur JPG-, PNG- oder WebP-Bilder sind erlaubt");
        }

        Photo saved = photoRepository.save(new Photo(sportsFacility, currentUser, imageBytes, detectedContentType));
        return new PhotoResponse(saved.getId(), buildPhotoUrl(saved.getId()), saved.getContentType(),
                saved.getCreatedAt(), true);
    }

    /** Retrieves metadata for all photos of a sports facility without loading image bytes. */
    @Transactional(readOnly = true)
    public List<PhotoResponse> list(long sportsFacilityId, String keycloakId, boolean isAdmin) {
        SportsFacility sportsFacility = sportsFacilityRepository.findById(sportsFacilityId)
                .orElseThrow(() -> new NotFoundException("Sportplatz nicht gefunden"));

        if (!canViewFacility(sportsFacility, keycloakId, isAdmin)) {
            throw new NotFoundException("Sportplatz nicht gefunden");
        }

        return photoRepository.findMetadataBySportsFacilityId(sportsFacilityId).stream()
                .map(meta -> new PhotoResponse(
                        meta.getId(),
                        buildPhotoUrl(meta.getId()),
                        meta.getContentType(),
                        meta.getCreatedAt(),
                        isAdmin || (keycloakId != null && keycloakId.equals(meta.getUploaderKeycloakId()))))
                .toList();
    }

    /** Retrieves a single photo's raw bytes and stored content type by its ID. */
    @Transactional(readOnly = true)
    public PhotoContent getPhoto(long photoId, String keycloakId, boolean isAdmin) {
        Photo photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new NotFoundException("Foto nicht gefunden"));

        if (!canViewFacility(photo.getSportsFacility(), keycloakId, isAdmin)) {
            throw new NotFoundException("Foto nicht gefunden");
        }

        return new PhotoContent(photo.getImage(), photo.getContentType());
    }

    /** Deletes a photo. Allowed for the photo's uploader or an admin. */
    @Transactional
    public void delete(long photoId, String keycloakId, boolean isAdmin) {
        Photo photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new NotFoundException("Foto nicht gefunden"));

        if (!isAdmin && !Objects.equals(photo.getUploadedBy().getKeycloakId(), keycloakId)) {
            throw new ForbiddenException("Keine Berechtigung zum Löschen dieses Fotos");
        }

        photoRepository.delete(photo);
    }

    // ---------- Helper methods ----------

    private static boolean canViewFacility(SportsFacility sportsFacility, String keycloakId, boolean isAdmin) {
        if (sportsFacility.getStatus() == Status.APPROVED || isAdmin) {
            return true;
        }
        return keycloakId != null && keycloakId.equals(sportsFacility.getUser().getKeycloakId());
    }

    private static String buildPhotoUrl(long photoId) {
        return "/api/fotos/" + photoId;
    }

    /**
     * Detects allowed image formats via magic bytes (allowlist: JPEG, PNG, WebP).
     * Intentionally ignores the client-supplied Content-Type header and rejects SVG/other formats.
     */
    private static String detectImageContentType(byte[] data) {
        // JPEG: FF D8 FF
        if (data.length >= 3
                && (data[0] & 0xFF) == 0xFF
                && (data[1] & 0xFF) == 0xD8
                && (data[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }

        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (data.length >= 8
                && (data[0] & 0xFF) == 0x89
                && data[1] == 0x50
                && data[2] == 0x4E
                && data[3] == 0x47
                && data[4] == 0x0D
                && data[5] == 0x0A
                && data[6] == 0x1A
                && data[7] == 0x0A) {
            return "image/png";
        }

        // WebP: "RIFF" + 4-byte size + "WEBP"
        if (data.length >= 12
                && data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
                && data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P') {
            return "image/webp";
        }

        return null;
    }

}
