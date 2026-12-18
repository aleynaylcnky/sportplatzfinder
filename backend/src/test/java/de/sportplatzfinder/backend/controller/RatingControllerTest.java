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

import de.sportplatzfinder.backend.services.RatingService;
import de.sportplatzfinder.backend.services.RatingService.RatingRequest;
import de.sportplatzfinder.backend.services.RatingService.RatingResponse;

@WebMvcTest(RatingController.class)
class RatingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RatingService ratingService;

    private static RatingResponse response(long id, int stars, String text, boolean own) {
        return new RatingResponse(id, stars, text, LocalDateTime.now(), own);
    }

    @Test
    void listPassesKeycloakIdToService() throws Exception {
        when(ratingService.list(10L, "kc-current"))
                .thenReturn(List.of(response(1, 5, "Top", true), response(2, 3, null, false)));

        mockMvc.perform(get("/api/sport-facilities/10/ratings").with(jwt().jwt(j -> j.subject("kc-current"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ownRating").value(true))
                .andExpect(jsonPath("$[1].ownRating").value(false));
    }

    @Test
    void createReturns201() throws Exception {
        when(ratingService.create(eq(10L), eq(new RatingRequest(4, "Gut")), eq("kc-current")))
                .thenReturn(response(1, 4, "Gut", true));

        mockMvc.perform(post("/api/sport-facilities/10/ratings").with(jwt().jwt(j -> j.subject("kc-current")))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stars\":4,\"text\":\"Gut\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stars").value(4))
                .andExpect(jsonPath("$.ownRating").value(true));
    }

    @Test
    void conflictFromServiceReturns409() throws Exception {
        when(ratingService.create(anyLong(), any(), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "bereits bewertet"));

        mockMvc.perform(post("/api/sport-facilities/10/ratings").with(jwt()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stars\":3}"))
                .andExpect(status().isConflict());
    }

    @Test
    void starsOutsideOneToFiveReturn400() throws Exception {
        mockMvc.perform(post("/api/sport-facilities/10/ratings").with(jwt()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stars\":6}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(ratingService);
    }

    @Test
    void updateReturns200() throws Exception {
        when(ratingService.update(eq(10L), eq(1L), eq(new RatingRequest(5, "Doch super")),
                eq("kc-current")))
                .thenReturn(response(1, 5, "Doch super", true));

        mockMvc.perform(put("/api/sport-facilities/10/ratings/1").with(jwt().jwt(j -> j.subject("kc-current")))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stars\":5,\"text\":\"Doch super\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stars").value(5))
                .andExpect(jsonPath("$.text").value("Doch super"));
    }

    @Test
    void forbiddenFromServiceReturns403() throws Exception {
        when(ratingService.update(anyLong(), anyLong(), any(), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "nicht erlaubt"));

        mockMvc.perform(put("/api/sport-facilities/10/ratings/2").with(jwt()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stars\":5}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/sport-facilities/10/ratings")).andExpect(status().isUnauthorized());
        verifyNoInteractions(ratingService);
    }

}
