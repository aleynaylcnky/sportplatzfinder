package de.sportplatzfinder.backend.services;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.model.Photo;
import de.sportplatzfinder.backend.model.SportFacility;
import de.sportplatzfinder.backend.model.User;
import de.sportplatzfinder.backend.repository.PhotoRepository;
import de.sportplatzfinder.backend.repository.SportFacilityRepository;

@Service
public class PhotoService {

    private final PhotoRepository photoRepository;
    private final SportFacilityRepository sportFacilityRepository;
    private final CurrentUserResolver currentUserResolver;

    public PhotoService(PhotoRepository photoRepository,
                        SportFacilityRepository sportFacilityRepository,
                        CurrentUserResolver currentUserResolver) {
        this.photoRepository = photoRepository;
        this.sportFacilityRepository = sportFacilityRepository;
        this.currentUserResolver = currentUserResolver;
    }

    // ---------- Fotos ----------

    /** Foto zu einem Sportplatz hochladen. */
    @Transactional
    public Photo upload(long sportFacilityId, MultipartFile file, String keycloakId) {

        SportFacility sportFacility = sportFacilityRepository.findById(sportFacilityId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sportplatz nicht gefunden"));

        User currentUser = currentUserResolver.resolve(keycloakId);

        // Prüfen, ob der Benutzer Besitzer des Sportplatzes ist
        if (!Objects.equals(sportFacility.getUser().getId(), currentUser.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Keine Berechtigung für diesen Sportplatz");
        }

        // Prüfen, ob eine Datei vorhanden ist
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Keine Datei ausgewählt");
        }

        // Prüfen, ob es sich um ein Bild handelt
        if (file.getContentType() == null ||
                !file.getContentType().startsWith("image/")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Datei muss ein Bild sein");
        }

        try {
            Photo photo = new Photo(sportFacility, file.getBytes());
            return photoRepository.save(photo);
        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Bild konnte nicht gelesen werden");
        }
    }

    /** Alle Fotos eines Sportplatzes abrufen. */
    @Transactional(readOnly = true)
    public List<Photo> list(long sportFacilityId) {

        if (!sportFacilityRepository.existsById(sportFacilityId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Sportplatz nicht gefunden");
        }

        return photoRepository.findBySportFacilityId(sportFacilityId);
    }

    /** Einzelnes Foto anhand seiner ID abrufen. */
    @Transactional(readOnly = true)
    public byte[] get(long photoId) {

        Photo photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Foto nicht gefunden"));

        return photo.getImage();
    }

    /** Foto löschen. Nur der Besitzer des Sportplatzes darf das. */
    @Transactional
    public void delete(long photoId, String keycloakId) {

        Photo photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Foto nicht gefunden"));

        User currentUser = currentUserResolver.resolve(keycloakId);

        if (!Objects.equals(
                photo.getSportFacility().getUser().getId(),
                currentUser.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Keine Berechtigung zum Löschen dieses Fotos");
        }

        photoRepository.delete(photo);
    }

}
