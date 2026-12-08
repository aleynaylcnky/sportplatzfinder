package de.sportplatzfinder.backend.services;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.model.Benutzer;
import de.sportplatzfinder.backend.model.Bewertung;
import de.sportplatzfinder.backend.model.Sportplatz;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.BewertungRepository;
import de.sportplatzfinder.backend.repository.SportplatzRepository;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Service
public class BewertungService {

    private final BewertungRepository bewertungRepository;
    private final SportplatzRepository sportplatzRepository;
    private final AktuellerBenutzerErmittler aktuellerBenutzerErmittler;

    public BewertungService(BewertungRepository bewertungRepository,
                            SportplatzRepository sportplatzRepository,
                            AktuellerBenutzerErmittler aktuellerBenutzerErmittler) {
        this.bewertungRepository = bewertungRepository;
        this.sportplatzRepository = sportplatzRepository;
        this.aktuellerBenutzerErmittler = aktuellerBenutzerErmittler;
    }

    // ---------- Anfrage / Antwort ----------

    public record BewertungAnfrage(
            @NotNull @Min(1) @Max(5) Integer sterne,
            @Size(max = 2000) String text) {
    }

    /** "eigeneBewertung" zeigt dem Frontend, ob die Bewertung vom eingeloggten Benutzer stammt (Bearbeiten-Button). */
    public record BewertungAntwort(
            long id,
            int sterne,
            String text,
            LocalDateTime erstelltAm,
            boolean eigeneBewertung) {
    }

    @Transactional
    public List<BewertungAntwort> auflisten(long sportplatzId, String keycloakId) {
        ladeFreigegebenenSportplatz(sportplatzId);
        Benutzer aktuellerBenutzer = aktuellerBenutzerErmittler.ermitteln(keycloakId);
        return bewertungRepository.findBySportplatzId(sportplatzId).stream()
                .map(b -> zuAntwort(b, aktuellerBenutzer))
                .toList();
    }

    /** Pro Benutzer und Sportplatz ist nur eine Bewertung erlaubt. */
    @Transactional
    public BewertungAntwort erstellen(long sportplatzId, BewertungAnfrage anfrage, String keycloakId) {
        Sportplatz sportplatz = ladeFreigegebenenSportplatz(sportplatzId);
        Benutzer aktuellerBenutzer = aktuellerBenutzerErmittler.ermitteln(keycloakId);

        boolean bereitsBewertet = bewertungRepository.findByBenutzerId(aktuellerBenutzer.getId()).stream()
                .anyMatch(b -> b.getSportplatz().getId() == sportplatzId);
        if (bereitsBewertet) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Du hast diesen Sportplatz bereits bewertet");
        }

        Bewertung bewertung = new Bewertung(aktuellerBenutzer, sportplatz, anfrage.sterne(), anfrage.text());
        return zuAntwort(bewertungRepository.save(bewertung), aktuellerBenutzer);
    }

    /** Nur die eigene Bewertung darf bearbeitet werden. */
    @Transactional
    public BewertungAntwort bearbeiten(long sportplatzId, long bewertungId, BewertungAnfrage anfrage,
                                       String keycloakId) {
        Bewertung bewertung = bewertungRepository.findById(bewertungId)
                .filter(b -> b.getSportplatz().getId() == sportplatzId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bewertung nicht gefunden"));

        Benutzer aktuellerBenutzer = aktuellerBenutzerErmittler.ermitteln(keycloakId);
        if (bewertung.getBenutzer().getId() != aktuellerBenutzer.getId()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Nur eigene Bewertungen dürfen bearbeitet werden");
        }

        bewertung.setSterne(anfrage.sterne());
        bewertung.setText(anfrage.text());
        return zuAntwort(bewertungRepository.save(bewertung), aktuellerBenutzer);
    }

    // ---------- Hilfsmethoden ----------

    private Sportplatz ladeFreigegebenenSportplatz(long sportplatzId) {
        return sportplatzRepository.findById(sportplatzId)
                .filter(s -> s.getStatus() == Status.APPROVED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sportplatz nicht gefunden"));
    }

    private static BewertungAntwort zuAntwort(Bewertung bewertung, Benutzer aktuellerBenutzer) {
        return new BewertungAntwort(bewertung.getId(), bewertung.getSterne(), bewertung.getText(),
                bewertung.getErstelltAm(), bewertung.getBenutzer().getId() == aktuellerBenutzer.getId());
    }

}
