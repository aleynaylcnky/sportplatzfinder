
package de.sportplatzfinder.backend.services;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.model.Benutzer;
import de.sportplatzfinder.backend.model.Korrekturmeldung;
import de.sportplatzfinder.backend.model.Sportplatz;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.KorrekturmeldungRepository;
import de.sportplatzfinder.backend.repository.SportplatzRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Service
public class KorrekturmeldungService {

    private final KorrekturmeldungRepository korrekturmeldungRepository;
    private final SportplatzRepository sportplatzRepository;
    private final AktuellerBenutzerErmittler aktuellerBenutzerErmittler;

    public KorrekturmeldungService(
            KorrekturmeldungRepository korrekturmeldungRepository,
            SportplatzRepository sportplatzRepository,
            AktuellerBenutzerErmittler aktuellerBenutzerErmittler) {
        this.korrekturmeldungRepository = korrekturmeldungRepository;
        this.sportplatzRepository = sportplatzRepository;
        this.aktuellerBenutzerErmittler = aktuellerBenutzerErmittler;
    }

    // ---------- Anfrage / Antwort ----------

    public record KorrekturmeldungAnfrage(
            @NotBlank @Size(max = 2000) String beschreibung) {
    }

    public record KorrekturmeldungAntwort(
            long id,
            long sportplatzId,
            String beschreibung,
            Status status,
            LocalDateTime erstelltAm) {
    }

    // ---------- Korrekturmeldungen ----------

    /** Korrekturmeldung für einen Sportplatz erstellen. */
    @Transactional
    public KorrekturmeldungAntwort erstellen(
            long sportplatzId,
            KorrekturmeldungAnfrage anfrage,
            String keycloakId) {

        Sportplatz sportplatz = sportplatzRepository.findById(sportplatzId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sportplatz nicht gefunden"));

        Benutzer aktuellerBenutzer =
                aktuellerBenutzerErmittler.ermitteln(keycloakId);

        Korrekturmeldung korrekturmeldung = new Korrekturmeldung(
                aktuellerBenutzer,
                sportplatz,
                anfrage.beschreibung());

        return zuAntwort(korrekturmeldungRepository.save(korrekturmeldung));
    }

    /** Eigene Korrekturmeldungen des angemeldeten Benutzers auflisten. */
    @Transactional(readOnly = true)
    public List<KorrekturmeldungAntwort> eigeneAuflisten(String keycloakId) {

        Benutzer aktuellerBenutzer =
                aktuellerBenutzerErmittler.ermitteln(keycloakId);

        return korrekturmeldungRepository
                .findByBenutzerIdOrderByErstelltAmDesc(aktuellerBenutzer.getId())
                .stream()
                .map(KorrekturmeldungService::zuAntwort)
                .toList();
    }

    // ---------- Hilfsmethoden ----------

    private static KorrekturmeldungAntwort zuAntwort(
            Korrekturmeldung korrekturmeldung) {

        return new KorrekturmeldungAntwort(
                korrekturmeldung.getId(),
                korrekturmeldung.getSportplatz().getId(),
                korrekturmeldung.getBeschreibung(),
                korrekturmeldung.getStatus(),
                korrekturmeldung.getErstelltAm());
    }

}
