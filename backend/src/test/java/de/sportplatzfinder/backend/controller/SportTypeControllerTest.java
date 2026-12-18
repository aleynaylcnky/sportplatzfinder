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

import de.sportplatzfinder.backend.services.SportTypeService;
import de.sportplatzfinder.backend.services.SportTypeService.SportTypeResponse;

@WebMvcTest(SportTypeController.class)
class SportTypeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SportTypeService sportTypeService;

    @Test
    void listReturnsSportTypes() throws Exception {
        when(sportTypeService.getAll()).thenReturn(List.of(
                new SportTypeResponse(2, "Basketball"),
                new SportTypeResponse(1, "Fußball")));

        mockMvc.perform(get("/api/sport-types").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].name").value("Basketball"))
                .andExpect(jsonPath("$[1].name").value("Fußball"));
    }

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/sport-types")).andExpect(status().isUnauthorized());
        verifyNoInteractions(sportTypeService);
    }

}
