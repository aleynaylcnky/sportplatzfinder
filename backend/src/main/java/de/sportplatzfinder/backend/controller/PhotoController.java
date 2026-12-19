package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import de.sportplatzfinder.backend.services.PhotoService;
import de.sportplatzfinder.backend.services.PhotoService.PhotoContent;
import de.sportplatzfinder.backend.services.PhotoService.PhotoResponse;

@RestController
@RequestMapping("/api")
public class PhotoController {

    private final PhotoService photoService;

    public PhotoController(PhotoService photoService) {
        this.photoService = photoService;
    }

    // Upload a photo for a sports facility
    @PostMapping(value = "/sportplaetze/{sportsFacilityId}/fotos",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PhotoResponse upload(@PathVariable long sportsFacilityId,
                                @RequestParam("file") MultipartFile file,
                                @AuthenticationPrincipal Jwt jwt,
                                Authentication authentication) {
        return photoService.upload(sportsFacilityId, file, jwt.getSubject(), isAdmin(authentication));
    }

    // Retrieve metadata for all photos of a sports facility
    @GetMapping("/sportplaetze/{sportsFacilityId}/fotos")
    public List<PhotoResponse> list(@PathVariable long sportsFacilityId,
                                    @AuthenticationPrincipal Jwt jwt,
                                    Authentication authentication) {
        String keycloakId = jwt != null ? jwt.getSubject() : null;
        return photoService.list(sportsFacilityId, keycloakId, isAdmin(authentication));
    }

    // Retrieve a single photo with its detected MediaType
    @GetMapping("/fotos/{photoId}")
    public ResponseEntity<byte[]> get(@PathVariable long photoId,
                                      @AuthenticationPrincipal Jwt jwt,
                                      Authentication authentication) {
        String keycloakId = jwt != null ? jwt.getSubject() : null;
        PhotoContent content = photoService.getPhoto(photoId, keycloakId, isAdmin(authentication));

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.contentType()))
                .body(content.image());
    }

    // Delete a photo (uploader or admin)
    @DeleteMapping("/fotos/{photoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long photoId,
                       @AuthenticationPrincipal Jwt jwt,
                       Authentication authentication) {
        photoService.delete(photoId, jwt.getSubject(), isAdmin(authentication));
    }

    private static boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

}
