package de.sportplatzfinder.backend.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import de.sportplatzfinder.backend.config.SecurityConfig;
import de.sportplatzfinder.backend.exception.NotFoundException;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.services.CorrectionReportService;
import de.sportplatzfinder.backend.services.CorrectionReportService.CorrectionReportRequest;
import de.sportplatzfinder.backend.services.CorrectionReportService.CorrectionReportResponse;

@WebMvcTest(CorrectionReportController.class)
@Import(SecurityConfig.class)
class CorrectionReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CorrectionReportService correctionReportService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static CorrectionReportResponse response(long id, Status status) {
        return new CorrectionReportResponse(id, 10L, "Neckarwiese", "Korb kaputt", status, LocalDateTime.now());
    }

    @Test
    void createWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/api/sportplaetze/10/korrekturmeldungen")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"description\":\"Korb kaputt\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(correctionReportService);
    }

    @Test
    void createReturns201() throws Exception {
        when(correctionReportService.create(eq(10L), eq(new CorrectionReportRequest("Korb kaputt")), eq("kc-user")))
                .thenReturn(response(1L, Status.PENDING));

        mockMvc.perform(post("/api/sportplaetze/10/korrekturmeldungen")
                        .with(jwt().jwt(j -> j.subject("kc-user")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"description\":\"Korb kaputt\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.sportsFacilityName").value("Neckarwiese"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void createWithBlankDescriptionReturns400() throws Exception {
        mockMvc.perform(post("/api/sportplaetze/10/korrekturmeldungen")
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"description\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.description").exists());
        verifyNoInteractions(correctionReportService);
    }

    @Test
    void createForMissingFacilityReturns404() throws Exception {
        when(correctionReportService.create(eq(99L), any(), eq("kc-user")))
                .thenThrow(new NotFoundException("Sportplatz nicht gefunden"));

        mockMvc.perform(post("/api/sportplaetze/99/korrekturmeldungen")
                        .with(jwt().jwt(j -> j.subject("kc-user")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"description\":\"Fehlt\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void listOwnWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/korrekturmeldungen"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(correctionReportService);
    }

    @Test
    void listOwnReturns200() throws Exception {
        when(correctionReportService.listOwn("kc-user")).thenReturn(List.of(response(2L, Status.PENDING)));

        mockMvc.perform(get("/api/korrekturmeldungen").with(jwt().jwt(j -> j.subject("kc-user"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].sportsFacilityName").value("Neckarwiese"));
    }

}
