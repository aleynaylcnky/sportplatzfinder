package de.sportplatzfinder.backend.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import de.sportplatzfinder.backend.config.SecurityConfig;
import de.sportplatzfinder.backend.exception.ForbiddenException;
import de.sportplatzfinder.backend.services.ReviewService;
import de.sportplatzfinder.backend.services.ReviewService.ReviewRequest;
import de.sportplatzfinder.backend.services.ReviewService.ReviewResponse;

@WebMvcTest(ReviewController.class)
@Import(SecurityConfig.class)
class ReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReviewService reviewService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static ReviewResponse response(long id, int stars, String text, boolean isOwn, boolean canDelete) {
        return new ReviewResponse(id, stars, text, LocalDateTime.now(), isOwn, canDelete);
    }

    @Test
    void listWithoutTokenPassesNullToService() throws Exception {
        when(reviewService.list(10L, null, false))
                .thenReturn(List.of(response(1, 5, "Top", false, false)));

        mockMvc.perform(get("/api/sportplaetze/10/bewertungen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].isOwnReview").value(false))
                .andExpect(jsonPath("$[0].canDelete").value(false));
        verify(reviewService).list(10L, null, false);
    }

    @Test
    void listPassesKeycloakIdAndAdminFlagToService() throws Exception {
        when(reviewService.list(10L, "kc-admin", true))
                .thenReturn(List.of(response(1, 5, "Top", false, true)));

        mockMvc.perform(get("/api/sportplaetze/10/bewertungen")
                        .with(jwt()
                                .jwt(j -> j.subject("kc-admin"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].isOwnReview").value(false))
                .andExpect(jsonPath("$[0].canDelete").value(true));
        verify(reviewService).list(10L, "kc-admin", true);
    }

    @Test
    void createWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/api/sportplaetze/10/bewertungen")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stars\":4,\"text\":\"Gut\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(reviewService);
    }

    @Test
    void createReturns201() throws Exception {
        when(reviewService.create(eq(10L), eq(new ReviewRequest(4, "Gut")), eq("kc-current")))
                .thenReturn(response(1, 4, "Gut", true, true));

        mockMvc.perform(post("/api/sportplaetze/10/bewertungen").with(jwt().jwt(j -> j.subject("kc-current")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stars\":4,\"text\":\"Gut\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stars").value(4))
                .andExpect(jsonPath("$.isOwnReview").value(true))
                .andExpect(jsonPath("$.canDelete").value(true));
    }

    @Test
    void starsOutsideOneToFiveReturn400() throws Exception {
        mockMvc.perform(post("/api/sportplaetze/10/bewertungen").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stars\":6}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.stars").exists());
        verifyNoInteractions(reviewService);
    }

    @Test
    void updateReturns200() throws Exception {
        when(reviewService.update(eq(10L), eq(1L), eq(new ReviewRequest(5, "Doch super")),
                eq("kc-current")))
                .thenReturn(response(1, 5, "Doch super", true, true));

        mockMvc.perform(put("/api/sportplaetze/10/bewertungen/1").with(jwt().jwt(j -> j.subject("kc-current")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stars\":5,\"text\":\"Doch super\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stars").value(5))
                .andExpect(jsonPath("$.text").value("Doch super"));
    }

    @Test
    void forbiddenFromServiceReturns403() throws Exception {
        when(reviewService.update(anyLong(), anyLong(), any(), any()))
                .thenThrow(new ForbiddenException("nicht erlaubt"));

        mockMvc.perform(put("/api/sportplaetze/10/bewertungen/2").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stars\":5}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void deleteWithoutTokenReturns401() throws Exception {
        mockMvc.perform(delete("/api/sportplaetze/10/bewertungen/1"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(reviewService);
    }

    @Test
    void deleteReturns204AndPassesAdminFlag() throws Exception {
        mockMvc.perform(delete("/api/sportplaetze/10/bewertungen/1")
                        .with(jwt().jwt(j -> j.subject("kc-user"))))
                .andExpect(status().isNoContent());
        verify(reviewService).delete(10L, 1L, "kc-user", false);

        mockMvc.perform(delete("/api/sportplaetze/10/bewertungen/2")
                        .with(jwt()
                                .jwt(j -> j.subject("kc-admin"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNoContent());
        verify(reviewService).delete(10L, 2L, "kc-admin", true);
    }

    @Test
    void deleteForbiddenReturns403() throws Exception {
        doThrow(new ForbiddenException("Keine Berechtigung zum Löschen dieser Bewertung"))
                .when(reviewService).delete(10L, 2L, "kc-user", false);

        mockMvc.perform(delete("/api/sportplaetze/10/bewertungen/2")
                        .with(jwt().jwt(j -> j.subject("kc-user"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

}
