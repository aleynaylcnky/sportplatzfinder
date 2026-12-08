package de.sportplatzfinder.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.services.BewertungService;
import de.sportplatzfinder.backend.services.BewertungService.BewertungAnfrage;
import de.sportplatzfinder.backend.services.BewertungService.BewertungAntwort;

@WebMvcTest(BewertungController.class)
class BewertungControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BewertungService bewertungService;

    private static BewertungAntwort antwort(long id, int sterne, String text, boolean eigene) {
        return new BewertungAntwort(id, sterne, text, LocalDateTime.now(), eigene);
    }

    @Test
    void auflistenGibtKeycloakIdAnServiceWeiter() throws Exception {
        when(bewertungService.auflisten(10L, "kc-current"))
                .thenReturn(List.of(antwort(1, 5, "Top", true), antwort(2, 3, null, false)));

        mockMvc.perform(get("/api/sportplaetze/10/bewertungen").with(jwt().jwt(j -> j.subject("kc-current"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eigeneBewertung").value(true))
                .andExpect(jsonPath("$[1].eigeneBewertung").value(false));
    }

    @Test
    void erstellenGibt201Zurueck() throws Exception {
        when(bewertungService.erstellen(eq(10L), eq(new BewertungAnfrage(4, "Gut")), eq("kc-current")))
                .thenReturn(antwort(1, 4, "Gut", true));

        mockMvc.perform(post("/api/sportplaetze/10/bewertungen").with(jwt().jwt(j -> j.subject("kc-current")))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"sterne\":4,\"text\":\"Gut\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sterne").value(4))
                .andExpect(jsonPath("$.eigeneBewertung").value(true));
    }

    @Test
    void konfliktAusServiceGibt409Zurueck() throws Exception {
        when(bewertungService.erstellen(anyLong(), any(), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "bereits bewertet"));

        mockMvc.perform(post("/api/sportplaetze/10/bewertungen").with(jwt()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"sterne\":3}"))
                .andExpect(status().isConflict());
    }

    @Test
    void sterneAusserhalbEinsBisFuenfGeben400Zurueck() throws Exception {
        mockMvc.perform(post("/api/sportplaetze/10/bewertungen").with(jwt()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"sterne\":6}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(bewertungService);
    }

    @Test
    void bearbeitenGibt200Zurueck() throws Exception {
        when(bewertungService.bearbeiten(eq(10L), eq(1L), eq(new BewertungAnfrage(5, "Doch super")),
                eq("kc-current")))
                .thenReturn(antwort(1, 5, "Doch super", true));

        mockMvc.perform(put("/api/sportplaetze/10/bewertungen/1").with(jwt().jwt(j -> j.subject("kc-current")))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"sterne\":5,\"text\":\"Doch super\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sterne").value(5))
                .andExpect(jsonPath("$.text").value("Doch super"));
    }

    @Test
    void verbotenAusServiceGibt403Zurueck() throws Exception {
        when(bewertungService.bearbeiten(anyLong(), anyLong(), any(), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "nicht erlaubt"));

        mockMvc.perform(put("/api/sportplaetze/10/bewertungen/2").with(jwt()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"sterne\":5}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void ohneTokenGibt401Zurueck() throws Exception {
        mockMvc.perform(get("/api/sportplaetze/10/bewertungen")).andExpect(status().isUnauthorized());
        verifyNoInteractions(bewertungService);
    }

}
