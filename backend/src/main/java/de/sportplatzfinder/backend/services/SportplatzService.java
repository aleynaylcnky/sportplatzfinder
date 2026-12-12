package de.sportplatzfinder.backend.services;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.model.Sportart;
import de.sportplatzfinder.backend.model.Sportplatz;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.BewertungRepository;
import de.sportplatzfinder.backend.repository.SportartRepository;
import de.sportplatzfinder.backend.repository.SportplatzRepository;
import jakarta.validation.constraints.*;

@Service
public class SportplatzService {

    // SRID 4326 = WGS84 (Längen-/Breitengrad)
    private static final GeometryFactory GEOMETRIE_FABRIK = new GeometryFactory(new PrecisionModel(), 4326);

    private final SportplatzRepository sportplatzRepository;
    private final SportartRepository sportartRepository;
    private final BewertungRepository bewertungRepository;
    private final AktuellerBenutzerErmittler aktuellerBenutzerErmittler;

    public SportplatzService(SportplatzRepository sportplatzRepository,
                             SportartRepository sportartRepository,
                             BewertungRepository bewertungRepository,
                             AktuellerBenutzerErmittler aktuellerBenutzerErmittler) {
        this.sportplatzRepository = sportplatzRepository;
        this.sportartRepository = sportartRepository;
        this.bewertungRepository = bewertungRepository;
        this.aktuellerBenutzerErmittler = aktuellerBenutzerErmittler;
    }

    // ---------- Anfrage / Antwort ----------

    public record SportplatzAnfrage(
            @NotBlank @Size(max = 150) String name,
            String beschreibung,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double breitengrad,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double laengengrad,
            @Size(max = 100) String untergrund,
            Boolean beleuchtung,
            @PositiveOrZero Integer anzahlKoerbe,
            @PositiveOrZero Integer anzahlTore,
            @PositiveOrZero Integer anzahlSpielfelder,
            Boolean kostenlos,
            @NotEmpty Set<Long> sportartIds) {
    }

    public record SportplatzAntwort(
            long id,
            String name,
            String beschreibung,
            double breitengrad,
            double laengengrad,
            String untergrund,
            Boolean beleuchtung,
            Integer anzahlKoerbe,
            Integer anzahlTore,
            Integer anzahlSpielfelder,
            Boolean kostenlos,
            Status status,
            List<String> sportarten) {
    }

    public record SportplatzDetailAntwort(
            SportplatzAntwort sportplatz,
            Double durchschnittBewertung,
            int anzahlBewertungen) {
    }

    /**
     * Suche nach freigegebenen Sportplätzen. Alle Filter sind optional und werden kombiniert.
     * Für die Umkreissuche müssen breitengrad, laengengrad und radius (in Metern) zusammen angegeben werden.
     */
    @Transactional(readOnly = true)
    public List<SportplatzAntwort> suchen(String name, String sportart, Double breitengrad, Double laengengrad,
                                          Double radius) {
        boolean umkreissuche = breitengrad != null || laengengrad != null || radius != null;
        if (umkreissuche && (breitengrad == null || laengengrad == null || radius == null || radius <= 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Für die Umkreissuche werden breitengrad, laengengrad und ein positiver radius benötigt");
        }

        List<Sportplatz> ergebnisse;
        if (umkreissuche) {
            ergebnisse = sportplatzRepository.findActiveInRadius(breitengrad, laengengrad, radius);
        } else if (name != null && !name.isBlank()) {
            ergebnisse = sportplatzRepository.findByNameContainingIgnoreCaseAndStatus(name.trim(), Status.APPROVED);
        } else {
            ergebnisse = sportplatzRepository.findByStatus(Status.APPROVED);
        }

        return ergebnisse.stream()
                .filter(s -> name == null || name.isBlank()
                        || s.getName().toLowerCase().contains(name.trim().toLowerCase()))
                .filter(s -> sportart == null || sportart.isBlank()
                        || s.getSportarten().stream().anyMatch(a -> a.getBezeichnung().equalsIgnoreCase(sportart.trim())))
                .map(SportplatzService::zuAntwort)
                .toList();
    }

    @Transactional(readOnly = true)
    public SportplatzDetailAntwort detailsLaden(long id) {
        Sportplatz sportplatz = sportplatzRepository.findById(id)
                .filter(s -> s.getStatus() == Status.APPROVED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sportplatz nicht gefunden"));

        Double durchschnittBewertung = bewertungRepository.findDurchschnittSterne(id);
        int anzahlBewertungen = bewertungRepository.findBySportplatzId(id).size();
        return new SportplatzDetailAntwort(zuAntwort(sportplatz), durchschnittBewertung, anzahlBewertungen);
    }

    /** Neuer Sportplatz wird als PENDING gespeichert und erscheint erst nach Freigabe durch einen Admin. */
    @Transactional
    public SportplatzAntwort einreichen(SportplatzAnfrage anfrage, String keycloakId) {
        List<Sportart> sportarten = sportartRepository.findAllById(anfrage.sportartIds());
        if (sportarten.size() != anfrage.sportartIds().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unbekannte Sportart angegeben");
        }

        Point standort = GEOMETRIE_FABRIK.createPoint(new Coordinate(anfrage.laengengrad(), anfrage.breitengrad()));
        Sportplatz sportplatz = new Sportplatz(aktuellerBenutzerErmittler.ermitteln(keycloakId),
                anfrage.name().trim(), anfrage.beschreibung(), standort, anfrage.untergrund(),
                anfrage.beleuchtung(), anfrage.anzahlKoerbe(), anfrage.anzahlTore(), anfrage.anzahlSpielfelder(), anfrage.kostenlos());
        sportplatz.setStatus(Status.PENDING);
        sportplatz.setSportarten(new HashSet<>(sportarten));

        return zuAntwort(sportplatzRepository.save(sportplatz));
    }

    // ---------- Hilfsmethoden ----------

    private static SportplatzAntwort zuAntwort(Sportplatz sportplatz) {
        List<String> sportarten = sportplatz.getSportarten().stream()
                .map(Sportart::getBezeichnung)
                .sorted()
                .toList();
        // JTS: x = Längengrad, y = Breitengrad
        return new SportplatzAntwort(sportplatz.getId(), sportplatz.getName(), sportplatz.getBeschreibung(),
                sportplatz.getStandort().getY(), sportplatz.getStandort().getX(), sportplatz.getUntergrund(),
                sportplatz.getBeleuchtung(), sportplatz.getAnzahlKoerbe(), sportplatz.getAnzahlTore(), sportplatz.getAnzahlSpielfelder(), sportplatz.getKostenlos(),
                sportplatz.getStatus(), sportarten);
    }

}
