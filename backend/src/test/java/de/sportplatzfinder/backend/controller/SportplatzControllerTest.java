package de.sportplatzfinder.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.services.SportplatzService;
import de.sportplatzfinder.backend.services.SportplatzService.SportplatzAntwort;
import de.sportplatzfinder.backend.services.SportplatzService.SportplatzDetailAntwort;

@WebMvcTest(SportplatzController.class)
class SportplatzControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SportplatzService sportplatzService;

    private static SportplatzAntwort antwort(long id, String name, Status status) {
        return new SportplatzAntwort(id, name, "Beschreibung", 50.11, 8.68, "Asphalt", true, 2, 2, 1, true,
                status, List.of("Fußball"));
    }

    @Test
    void ohneTokenGibt401Zurueck() throws Exception {
        mockMvc.perform(get("/api/sportplaetze")).andExpect(status().isUnauthorized());
        verifyNoInteractions(sportplatzService);
    }

    @Test
    void suchenGibtFilterAnServiceWeiter() throws Exception {
        when(sportplatzService.suchen("bolz", "fußball", 50.1, 8.6, 5000.0))
                .thenReturn(List.of(antwort(1, "Bolzplatz", Status.APPROVED)));

        mockMvc.perform(get("/api/sportplaetze").with(jwt())
                        .param("breitengrad", "50.1").param("laengengrad", "8.6").param("radius", "5000")
                        .param("name", "bolz").param("sportart", "fußball"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Bolzplatz"))
                .andExpect(jsonPath("$[0].breitengrad").value(50.11))
                .andExpect(jsonPath("$[0].laengengrad").value(8.68))
                .andExpect(jsonPath("$[0].sportarten[0]").value("Fußball"));
    }

    @Test
    void ungueltigeAnfrageAusServiceGibt400Zurueck() throws Exception {
        when(sportplatzService.suchen(null, null, 50.1, null, null))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "unvollständig"));

        mockMvc.perform(get("/api/sportplaetze").with(jwt()).param("breitengrad", "50.1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void nichtGefundenAusServiceGibt404Zurueck() throws Exception {
        when(sportplatzService.detailsLaden(5L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "nicht gefunden"));

        mockMvc.perform(get("/api/sportplaetze/5").with(jwt()))
                .andExpect(status().isNotFound());
    }

    @Test
    void detailsEnthaltenBewertungsstatistik() throws Exception {
        when(sportplatzService.detailsLaden(1L))
                .thenReturn(new SportplatzDetailAntwort(antwort(1, "Bolzplatz", Status.APPROVED), 4.5, 2));

        mockMvc.perform(get("/api/sportplaetze/1").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sportplatz.name").value("Bolzplatz"))
                .andExpect(jsonPath("$.durchschnittBewertung").value(4.5))
                .andExpect(jsonPath("$.anzahlBewertungen").value(2));
    }

    @Test
    void einreichenGibt201Zurueck() throws Exception {
        when(sportplatzService.einreichen(any(), eq("kc-1")))
                .thenReturn(antwort(7, "Neuer Platz", Status.PENDING));

        String inhalt = """
                {"name":"Neuer Platz","breitengrad":50.11,"laengengrad":8.68,"sportartIds":[1]}
                """;
        mockMvc.perform(post("/api/sportplaetze").with(jwt().jwt(j -> j.subject("kc-1"))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(inhalt))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void einreichenMitUngueltigenDatenGibt400Zurueck() throws Exception {
        String inhalt = """
                {"name":"","breitengrad":95,"laengengrad":8.68,"sportartIds":[]}
                """;
        mockMvc.perform(post("/api/sportplaetze").with(jwt()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(inhalt))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(sportplatzService);
    }

}
