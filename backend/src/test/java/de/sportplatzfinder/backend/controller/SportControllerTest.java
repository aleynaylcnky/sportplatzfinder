package de.sportplatzfinder.backend.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import de.sportplatzfinder.backend.config.SecurityConfig;
import de.sportplatzfinder.backend.services.SportService;
import de.sportplatzfinder.backend.services.SportService.SportResponse;

@WebMvcTest(SportController.class)
@Import(SecurityConfig.class)
class SportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SportService sportService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void listReturnsSportsWithoutToken() throws Exception {
        when(sportService.findAll()).thenReturn(List.of(
                new SportResponse(2, "Basketball"),
                new SportResponse(1, "Fußball")));

        mockMvc.perform(get("/api/sportarten"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].name").value("Basketball"))
                .andExpect(jsonPath("$[1].name").value("Fußball"));
    }

}
