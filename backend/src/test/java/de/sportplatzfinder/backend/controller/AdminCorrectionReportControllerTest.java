package de.sportplatzfinder.backend.controller;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.services.CorrectionReportService;
import de.sportplatzfinder.backend.services.CorrectionReportService.CorrectionReportResponse;

@WebMvcTest(AdminCorrectionReportController.class)
@Import(SecurityConfig.class)
class AdminCorrectionReportControllerTest {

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
    void listWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/admin/korrekturmeldungen"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(correctionReportService);
    }

    @Test
    void listWithRegularUserReturns403() throws Exception {
        mockMvc.perform(get("/api/admin/korrekturmeldungen")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(correctionReportService);
    }

    @Test
    void listAllAndFilteredAsAdminReturns200() throws Exception {
        when(correctionReportService.listAll(null)).thenReturn(List.of(response(1L, Status.PENDING)));
        when(correctionReportService.listAll(Status.PENDING)).thenReturn(List.of(response(1L, Status.PENDING)));

        mockMvc.perform(get("/api/admin/korrekturmeldungen")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sportsFacilityName").value("Neckarwiese"));

        mockMvc.perform(get("/api/admin/korrekturmeldungen")
                        .param("status", "PENDING")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
        verify(correctionReportService).listAll(Status.PENDING);
    }

    @Test
    void listWithInvalidStatusReturns400() throws Exception {
        mockMvc.perform(get("/api/admin/korrekturmeldungen")
                        .param("status", "UNKNOWN")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(correctionReportService);
    }

    @Test
    void updateStatusAsAdminReturns200() throws Exception {
        when(correctionReportService.updateStatus(1L, Status.APPROVED)).thenReturn(response(1L, Status.APPROVED));

        mockMvc.perform(patch("/api/admin/korrekturmeldungen/1/status")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void updateStatusWithRegularUserReturns403() throws Exception {
        mockMvc.perform(patch("/api/admin/korrekturmeldungen/1/status")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(correctionReportService);
    }

    @Test
    void updateStatusWithMissingStatusReturns400() throws Exception {
        mockMvc.perform(patch("/api/admin/korrekturmeldungen/1/status")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.status").exists());
        verifyNoInteractions(correctionReportService);
    }

    @Test
    void deleteAsAdminReturns204() throws Exception {
        mockMvc.perform(delete("/api/admin/korrekturmeldungen/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNoContent());
        verify(correctionReportService).delete(1L);
    }

    @Test
    void deleteWithRegularUserReturns403() throws Exception {
        mockMvc.perform(delete("/api/admin/korrekturmeldungen/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(correctionReportService);
    }

}
