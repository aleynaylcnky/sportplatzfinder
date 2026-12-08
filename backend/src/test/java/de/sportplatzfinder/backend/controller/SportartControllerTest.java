package de.sportplatzfinder.backend.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import de.sportplatzfinder.backend.services.SportartService;
import de.sportplatzfinder.backend.services.SportartService.SportartAntwort;

@WebMvcTest(SportartController.class)
class SportartControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SportartService sportartService;

    @Test
    void auflistenGibtSportartenZurueck() throws Exception {
        when(sportartService.alleLaden()).thenReturn(List.of(
                new SportartAntwort(2, "Basketball"),
                new SportartAntwort(1, "Fußball")));

        mockMvc.perform(get("/api/sportarten").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].name").value("Basketball"))
                .andExpect(jsonPath("$[1].name").value("Fußball"));
    }

    @Test
    void ohneTokenGibt401Zurueck() throws Exception {
        mockMvc.perform(get("/api/sportarten")).andExpect(status().isUnauthorized());
        verifyNoInteractions(sportartService);
    }

}
