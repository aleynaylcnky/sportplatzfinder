package de.sportplatzfinder.backend.services;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.model.Benutzer;
import de.sportplatzfinder.backend.model.Foto;
import de.sportplatzfinder.backend.model.Sportplatz;
import de.sportplatzfinder.backend.repository.FotoRepository;
import de.sportplatzfinder.backend.repository.SportplatzRepository;

@Service
public class FotoService {

    private final FotoRepository fotoRepository;
    private final SportplatzRepository sportplatzRepository;
    private final AktuellerBenutzerErmittler aktuellerBenutzerErmittler;

    public FotoService(FotoRepository fotoRepository,
                       SportplatzRepository sportplatzRepository,
                       AktuellerBenutzerErmittler aktuellerBenutzerErmittler) {
        this.fotoRepository = fotoRepository;
        this.sportplatzRepository = sportplatzRepository;
        this.aktuellerBenutzerErmittler = aktuellerBenutzerErmittler;
    }

    // ---------- Fotos ----------

    /** Foto zu einem Sportplatz hochladen. */
    @Transactional
    public Foto hochladen(long sportplatzId, MultipartFile file, String keycloakId) {

        Sportplatz sportplatz = sportplatzRepository.findById(sportplatzId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sportplatz nicht gefunden"));

        Benutzer aktuellerBenutzer = aktuellerBenutzerErmittler.ermitteln(keycloakId);

        // Prüfen, ob der Benutzer Besitzer des Sportplatzes ist
        if (!Objects.equals(sportplatz.getBenutzer().getId(), aktuellerBenutzer.getId())) {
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
            Foto foto = new Foto(sportplatz, file.getBytes());
            return fotoRepository.save(foto);
        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Bild konnte nicht gelesen werden");
        }
    }

    /** Alle Fotos eines Sportplatzes abrufen. */
    @Transactional(readOnly = true)
    public List<Foto> auflisten(long sportplatzId) {

        if (!sportplatzRepository.existsById(sportplatzId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Sportplatz nicht gefunden");
        }

        return fotoRepository.findBySportplatzId(sportplatzId);
    }

    /** Einzelnes Foto anhand seiner ID abrufen. */
    @Transactional(readOnly = true)
    public byte[] abrufen(long fotoId) {

        Foto foto = fotoRepository.findById(fotoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Foto nicht gefunden"));

        return foto.getBild();
    }

    /** Foto löschen. Nur der Besitzer des Sportplatzes darf das. */
    @Transactional
    public void loeschen(long fotoId, String keycloakId) {

        Foto foto = fotoRepository.findById(fotoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Foto nicht gefunden"));

        Benutzer aktuellerBenutzer = aktuellerBenutzerErmittler.ermitteln(keycloakId);

        if (!Objects.equals(
                foto.getSportplatz().getBenutzer().getId(),
                aktuellerBenutzer.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Keine Berechtigung zum Löschen dieses Fotos");
        }

        fotoRepository.delete(foto);
    }

}
