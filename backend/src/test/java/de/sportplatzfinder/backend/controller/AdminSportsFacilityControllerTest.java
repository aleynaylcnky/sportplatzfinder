package de.sportplatzfinder.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import de.sportplatzfinder.backend.exception.NotFoundException;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.services.SportsFacilityService;
import de.sportplatzfinder.backend.services.SportsFacilityService.SportsFacilityResponse;

@WebMvcTest(AdminSportsFacilityController.class)
@Import(SecurityConfig.class)
class AdminSportsFacilityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SportsFacilityService sportsFacilityService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static SportsFacilityResponse response(long id, String name, Status status) {
        return new SportsFacilityResponse(id, name, "Beschreibung", 48.74, 9.32, "Tartan", true, 2, 2, 1, true,
                status, List.of("Basketball"));
    }

    @Test
    void listWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/admin/sportplaetze"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(sportsFacilityService);
    }

    @Test
    void listWithRegularUserReturns403() throws Exception {
        mockMvc.perform(get("/api/admin/sportplaetze")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(sportsFacilityService);
    }

    @Test
    void listAllAndFilteredAsAdminReturns200() throws Exception {
        when(sportsFacilityService.listAll(null)).thenReturn(List.of(response(10L, "Neckarwiese", Status.PENDING)));
        when(sportsFacilityService.listAll(Status.PENDING))
                .thenReturn(List.of(response(10L, "Neckarwiese", Status.PENDING)));

        mockMvc.perform(get("/api/admin/sportplaetze")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Neckarwiese"));

        mockMvc.perform(get("/api/admin/sportplaetze")
                        .param("status", "PENDING")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PENDING"));
        verify(sportsFacilityService).listAll(Status.PENDING);
    }

    @Test
    void listWithInvalidStatusReturns400() throws Exception {
        mockMvc.perform(get("/api/admin/sportplaetze")
                        .param("status", "INVALID")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(sportsFacilityService);
    }

    @Test
    void updateStatusAsAdminReturns200() throws Exception {
        when(sportsFacilityService.updateStatus(10L, Status.APPROVED))
                .thenReturn(response(10L, "Neckarwiese", Status.APPROVED));

        mockMvc.perform(patch("/api/admin/sportplaetze/10/status")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void updateStatusWithRegularUserReturns403() throws Exception {
        mockMvc.perform(patch("/api/admin/sportplaetze/10/status")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(sportsFacilityService);
    }

    @Test
    void updateStatusWithMissingStatusReturns400() throws Exception {
        mockMvc.perform(patch("/api/admin/sportplaetze/10/status")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.status").exists());
        verifyNoInteractions(sportsFacilityService);
    }

    @Test
    void updateAsAdminReturns200() throws Exception {
        when(sportsFacilityService.update(eq(10L), any()))
                .thenReturn(response(10L, "Aktualisierter Platz", Status.APPROVED));

        String body = """
                {"name":"Aktualisierter Platz","latitude":48.74,"longitude":9.32,"sportIds":[1]}
                """;
        mockMvc.perform(put("/api/admin/sportplaetze/10")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Aktualisierter Platz"));
    }

    @Test
    void updateWithInvalidDataReturns400() throws Exception {
        String body = """
                {"name":"","latitude":95,"longitude":9.32,"sportIds":[]}
                """;
        mockMvc.perform(put("/api/admin/sportplaetze/10")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.latitude").exists())
                .andExpect(jsonPath("$.fieldErrors.sportIds").exists());
        verifyNoInteractions(sportsFacilityService);
    }

    @Test
    void updateWithRegularUserReturns403() throws Exception {
        String body = """
                {"name":"Platz","latitude":48.74,"longitude":9.32,"sportIds":[1]}
                """;
        mockMvc.perform(put("/api/admin/sportplaetze/10")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        verifyNoInteractions(sportsFacilityService);
    }

    @Test
    void deleteAsAdminReturns204() throws Exception {
        mockMvc.perform(delete("/api/admin/sportplaetze/10")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNoContent());
        verify(sportsFacilityService).delete(10L);
    }

    @Test
    void deleteWithRegularUserReturns403() throws Exception {
        mockMvc.perform(delete("/api/admin/sportplaetze/10")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(sportsFacilityService);
    }

    @Test
    void deleteMissingFacilityReturns404() throws Exception {
        doThrow(new NotFoundException("Sportplatz nicht gefunden"))
                .when(sportsFacilityService).delete(99L);

        mockMvc.perform(delete("/api/admin/sportplaetze/99")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

}
