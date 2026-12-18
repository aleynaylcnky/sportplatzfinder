package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import de.sportplatzfinder.backend.model.Photo;
import de.sportplatzfinder.backend.services.PhotoService;

@RestController
@RequestMapping("/api")
public class PhotoController {

    private final PhotoService photoService;

    public PhotoController(PhotoService photoService) {
        this.photoService = photoService;
    }

    // Foto zu einem Sportplatz hochladen
    @PostMapping(value = "/sport-facilities/{sportFacilityId}/photos",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Photo upload(@PathVariable long sportFacilityId,
                        @RequestParam("file") MultipartFile file,
                        @AuthenticationPrincipal Jwt jwt) {

        return photoService.upload(sportFacilityId, file, jwt.getSubject());
    }

    // Alle Fotos eines Sportplatzes abrufen
    @GetMapping("/sport-facilities/{sportFacilityId}/photos")
    public List<Photo> list(@PathVariable long sportFacilityId) {

        return photoService.list(sportFacilityId);
    }

    // Einzelnes Foto abrufen
    @GetMapping("/photos/{photoId}")
    public ResponseEntity<byte[]> get(@PathVariable long photoId) {

        byte[] image = photoService.get(photoId);

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(image);
    }

    // Foto löschen
    @DeleteMapping("/photos/{photoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long photoId,
                       @AuthenticationPrincipal Jwt jwt) {

        photoService.delete(photoId, jwt.getSubject());
    }

}
