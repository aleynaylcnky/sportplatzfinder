package de.sportplatzfinder.backend.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.model.Benutzer;
import de.sportplatzfinder.backend.model.Bewertung;
import de.sportplatzfinder.backend.model.Sportplatz;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.repository.BewertungRepository;
import de.sportplatzfinder.backend.repository.SportplatzRepository;
import de.sportplatzfinder.backend.services.BewertungService.BewertungAnfrage;
import de.sportplatzfinder.backend.services.BewertungService.BewertungAntwort;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BewertungServiceTest {

    private static final String KEYCLOAK_ID = "kc-current";

    @Mock
    private BewertungRepository bewertungRepository;
    @Mock
    private SportplatzRepository sportplatzRepository;
    @Mock
    private AktuellerBenutzerErmittler aktuellerBenutzerErmittler;

    @InjectMocks
    private BewertungService bewertungService;

    private Benutzer aktuellerBenutzer;
    private Benutzer andererBenutzer;
    private Sportplatz sportplatz;

    private static Benutzer benutzer(long id, String keycloakId) {
        Benutzer benutzer = new Benutzer(keycloakId);
        ReflectionTestUtils.setField(benutzer, "id", id);
        return benutzer;
    }

    private Bewertung bewertung(long id, Benutzer autor, int sterne) {
        Bewertung bewertung = new Bewertung(autor, sportplatz, sterne, "Text");
        ReflectionTestUtils.setField(bewertung, "id", id);
        return bewertung;
    }

    private static HttpStatus statusVon(Throwable e) {
        return (HttpStatus) ((ResponseStatusException) e).getStatusCode();
    }

    @BeforeEach
    void vorbereiten() {
        aktuellerBenutzer = benutzer(1, KEYCLOAK_ID);
        andererBenutzer = benutzer(2, "kc-other");
        sportplatz = new Sportplatz(andererBenutzer, "Bolzplatz", null,
                new GeometryFactory(new PrecisionModel(), 4326).createPoint(new Coordinate(8.68, 50.11)),
                null, null, null, null, null, null);
        ReflectionTestUtils.setField(sportplatz, "id", 10L);
        sportplatz.setStatus(Status.APPROVED);

        when(sportplatzRepository.findById(10L)).thenReturn(Optional.of(sportplatz));
        when(aktuellerBenutzerErmittler.ermitteln(KEYCLOAK_ID)).thenReturn(aktuellerBenutzer);
        when(bewertungRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void auflistenMarkiertEigeneBewertung() {
        when(bewertungRepository.findBySportplatzId(10L))
                .thenReturn(List.of(bewertung(1, aktuellerBenutzer, 5), bewertung(2, andererBenutzer, 3)));

        List<BewertungAntwort> ergebnis = bewertungService.auflisten(10L, KEYCLOAK_ID);

        assertThat(ergebnis).extracting(BewertungAntwort::eigeneBewertung).containsExactly(true, false);
    }

    @Test
    void erstellenSpeichertBewertungDesAktuellenBenutzers() {
        when(bewertungRepository.findByBenutzerId(1L)).thenReturn(List.of());

        BewertungAntwort ergebnis = bewertungService.erstellen(10L, new BewertungAnfrage(4, "Gut"), KEYCLOAK_ID);

        assertThat(ergebnis.sterne()).isEqualTo(4);
        assertThat(ergebnis.eigeneBewertung()).isTrue();
        verify(bewertungRepository).save(any(Bewertung.class));
    }

    @Test
    void zweiteBewertungDesselbenBenutzersWirdMitKonfliktAbgelehnt() {
        when(bewertungRepository.findByBenutzerId(1L)).thenReturn(List.of(bewertung(1, aktuellerBenutzer, 5)));

        assertThatThrownBy(() -> bewertungService.erstellen(10L, new BewertungAnfrage(3, null), KEYCLOAK_ID))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statusVon(e)).isEqualTo(HttpStatus.CONFLICT));
        verify(bewertungRepository, never()).save(any());
    }

    @Test
    void bewertungEinesNichtFreigegebenenSportplatzesGibtNichtGefunden() {
        sportplatz.setStatus(Status.PENDING);

        assertThatThrownBy(() -> bewertungService.erstellen(10L, new BewertungAnfrage(3, null), KEYCLOAK_ID))
                .satisfies(e -> assertThat(statusVon(e)).isEqualTo(HttpStatus.NOT_FOUND));
        verify(bewertungRepository, never()).save(any());
    }

    @Test
    void eigeneBewertungBearbeiten() {
        when(bewertungRepository.findById(1L)).thenReturn(Optional.of(bewertung(1, aktuellerBenutzer, 2)));

        BewertungAntwort ergebnis = bewertungService.bearbeiten(10L, 1L, new BewertungAnfrage(5, "Doch super"),
                KEYCLOAK_ID);

        assertThat(ergebnis.sterne()).isEqualTo(5);
        assertThat(ergebnis.text()).isEqualTo("Doch super");
    }

    @Test
    void bearbeitenFremderBewertungIstVerboten() {
        when(bewertungRepository.findById(2L)).thenReturn(Optional.of(bewertung(2, andererBenutzer, 1)));

        assertThatThrownBy(() -> bewertungService.bearbeiten(10L, 2L, new BewertungAnfrage(5, null), KEYCLOAK_ID))
                .satisfies(e -> assertThat(statusVon(e)).isEqualTo(HttpStatus.FORBIDDEN));
        verify(bewertungRepository, never()).save(any());
    }

    @Test
    void bearbeitenBewertungEinesAnderenSportplatzesGibtNichtGefunden() {
        when(bewertungRepository.findById(1L)).thenReturn(Optional.of(bewertung(1, aktuellerBenutzer, 2)));

        assertThatThrownBy(() -> bewertungService.bearbeiten(99L, 1L, new BewertungAnfrage(5, null), KEYCLOAK_ID))
                .satisfies(e -> assertThat(statusVon(e)).isEqualTo(HttpStatus.NOT_FOUND));
        verify(bewertungRepository, never()).save(any());
    }

}
