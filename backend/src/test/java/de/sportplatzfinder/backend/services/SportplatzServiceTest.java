package de.sportplatzfinder.backend.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.model.Benutzer;
import de.sportplatzfinder.backend.model.Sportart;
import de.sportplatzfinder.backend.model.Sportplatz;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.BewertungRepository;
import de.sportplatzfinder.backend.repository.SportartRepository;
import de.sportplatzfinder.backend.repository.SportplatzRepository;
import de.sportplatzfinder.backend.services.SportplatzService.SportplatzAnfrage;
import de.sportplatzfinder.backend.services.SportplatzService.SportplatzAntwort;
import de.sportplatzfinder.backend.services.SportplatzService.SportplatzDetailAntwort;

@ExtendWith(MockitoExtension.class)
class SportplatzServiceTest {

    private static final GeometryFactory GEOMETRIE_FABRIK = new GeometryFactory(new PrecisionModel(), 4326);

    @Mock
    private SportplatzRepository sportplatzRepository;
    @Mock
    private SportartRepository sportartRepository;
    @Mock
    private BewertungRepository bewertungRepository;
    @Mock
    private AktuellerBenutzerErmittler aktuellerBenutzerErmittler;

    @InjectMocks
    private SportplatzService sportplatzService;

    private Sportplatz sportplatz(long id, String name, Status status, String... sportarten) {
        Sportplatz sportplatz = new Sportplatz(new Benutzer("kc-1"), name, "Beschreibung",
                GEOMETRIE_FABRIK.createPoint(new Coordinate(8.68, 50.11)), "Asphalt", true, 2, 2, 1, true);
        ReflectionTestUtils.setField(sportplatz, "id", id);
        sportplatz.setStatus(status);
        for (String sportart : sportarten) {
            sportplatz.getSportarten().add(new Sportart(sportart));
        }
        return sportplatz;
    }

    private static HttpStatus statusVon(Throwable e) {
        return (HttpStatus) ((ResponseStatusException) e).getStatusCode();
    }

    @Test
    void suchenOhneFilterGibtFreigegebeneSportplaetzeZurueck() {
        when(sportplatzRepository.findByStatus(Status.APPROVED))
                .thenReturn(List.of(sportplatz(1, "Bolzplatz", Status.APPROVED, "Fußball")));

        List<SportplatzAntwort> ergebnis = sportplatzService.suchen(null, null, null, null, null);

        assertThat(ergebnis).hasSize(1);
        SportplatzAntwort erster = ergebnis.get(0);
        assertThat(erster.name()).isEqualTo("Bolzplatz");
        assertThat(erster.breitengrad()).isEqualTo(50.11);
        assertThat(erster.laengengrad()).isEqualTo(8.68);
        assertThat(erster.sportarten()).containsExactly("Fußball");
    }

    @Test
    void suchenKombiniertUmkreisNameUndSportart() {
        when(sportplatzRepository.findActiveInRadius(50.1, 8.6, 5000))
                .thenReturn(List.of(
                        sportplatz(1, "Bolzplatz Nord", Status.APPROVED, "Fußball"),
                        sportplatz(2, "Bolzplatz Süd", Status.APPROVED, "Basketball"),
                        sportplatz(3, "Halle", Status.APPROVED, "Fußball")));

        List<SportplatzAntwort> ergebnis = sportplatzService.suchen("bolz", "fußball", 50.1, 8.6, 5000.0);

        assertThat(ergebnis).extracting(SportplatzAntwort::id).containsExactly(1L);
    }

    @Test
    void unvollstaendigeUmkreissucheWirdAbgelehnt() {
        assertThatThrownBy(() -> sportplatzService.suchen(null, null, 50.1, null, null))
                .satisfies(e -> assertThat(statusVon(e)).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(sportplatzRepository);
    }

    @Test
    void detailsEinesNichtFreigegebenenSportplatzesGebenNichtGefunden() {
        when(sportplatzRepository.findById(5L)).thenReturn(Optional.of(sportplatz(5, "Neu", Status.PENDING)));

        assertThatThrownBy(() -> sportplatzService.detailsLaden(5L))
                .satisfies(e -> assertThat(statusVon(e)).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void detailsEnthaltenBewertungsstatistik() {
        when(sportplatzRepository.findById(1L)).thenReturn(Optional.of(sportplatz(1, "Bolzplatz", Status.APPROVED)));
        when(bewertungRepository.findDurchschnittSterne(1L)).thenReturn(4.5);
        when(bewertungRepository.findBySportplatzId(1L)).thenReturn(List.of(mock(), mock()));

        SportplatzDetailAntwort ergebnis = sportplatzService.detailsLaden(1L);

        assertThat(ergebnis.sportplatz().name()).isEqualTo("Bolzplatz");
        assertThat(ergebnis.durchschnittBewertung()).isEqualTo(4.5);
        assertThat(ergebnis.anzahlBewertungen()).isEqualTo(2);
    }

    @Test
    void einreichenSpeichertSportplatzAlsPending() {
        Sportart fussball = new Sportart("Fußball");
        ReflectionTestUtils.setField(fussball, "id", 1L);
        when(sportartRepository.findAllById(Set.of(1L))).thenReturn(List.of(fussball));
        when(aktuellerBenutzerErmittler.ermitteln("kc-1")).thenReturn(new Benutzer("kc-1"));
        when(sportplatzRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SportplatzAnfrage anfrage = new SportplatzAnfrage(" Neuer Platz ", null, 50.11, 8.68,
                null, null, null, null, null, null, Set.of(1L));
        SportplatzAntwort ergebnis = sportplatzService.einreichen(anfrage, "kc-1");

        assertThat(ergebnis.status()).isEqualTo(Status.PENDING);
        ArgumentCaptor<Sportplatz> captor = ArgumentCaptor.forClass(Sportplatz.class);
        verify(sportplatzRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Neuer Platz");
        assertThat(captor.getValue().getStandort().getX()).isEqualTo(8.68);
        assertThat(captor.getValue().getStandort().getY()).isEqualTo(50.11);
    }

    @Test
    void einreichenMitUnbekannterSportartWirdAbgelehnt() {
        when(sportartRepository.findAllById(Set.of(99L))).thenReturn(List.of());

        SportplatzAnfrage anfrage = new SportplatzAnfrage("Platz", null, 50.0, 8.0,
                null, null, null, null, null, null, Set.of(99L));

        assertThatThrownBy(() -> sportplatzService.einreichen(anfrage, "kc-1"))
                .satisfies(e -> assertThat(statusVon(e)).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(sportplatzRepository, never()).save(any());
    }

}
