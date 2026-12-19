package de.sportplatzfinder.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import de.sportplatzfinder.backend.exception.BadRequestException;
import de.sportplatzfinder.backend.exception.NotFoundException;
import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.services.SportsFacilityService;
import de.sportplatzfinder.backend.services.SportsFacilityService.SportsFacilityDetailResponse;
import de.sportplatzfinder.backend.services.SportsFacilityService.SportsFacilityResponse;

@WebMvcTest(SportsFacilityController.class)
@Import(SecurityConfig.class)
class SportsFacilityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SportsFacilityService sportsFacilityService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static SportsFacilityResponse response(long id, String name, Status status) {
        return new SportsFacilityResponse(id, name, "Beschreibung", 50.11, 8.68, "Asphalt", true, 2, 2, 1, true,
                status, List.of("Fußball"));
    }

    @Test
    void searchWithoutTokenReturns200() throws Exception {
        when(sportsFacilityService.search(null, null, null, null, null))
                .thenReturn(List.of(response(1, "Bolzplatz", Status.APPROVED)));

        mockMvc.perform(get("/api/sportplaetze"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void searchPassesFiltersToService() throws Exception {
        when(sportsFacilityService.search("bolz", "fußball", 50.1, 8.6, 5000.0))
                .thenReturn(List.of(response(1, "Bolzplatz", Status.APPROVED)));

        mockMvc.perform(get("/api/sportplaetze")
                        .param("latitude", "50.1").param("longitude", "8.6").param("radius", "5000")
                        .param("name", "bolz").param("sport", "fußball"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Bolzplatz"))
                .andExpect(jsonPath("$[0].latitude").value(50.11))
                .andExpect(jsonPath("$[0].longitude").value(8.68))
                .andExpect(jsonPath("$[0].sports[0]").value("Fußball"));
    }

    @Test
    void invalidRequestFromServiceReturns400() throws Exception {
        when(sportsFacilityService.search(null, null, 50.1, null, null))
                .thenThrow(new BadRequestException("unvollständig"));

        mockMvc.perform(get("/api/sportplaetze").param("latitude", "50.1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("unvollständig"));
    }

    @Test
    void notFoundFromServiceReturns404() throws Exception {
        when(sportsFacilityService.getDetails(5L))
                .thenThrow(new NotFoundException("nicht gefunden"));

        mockMvc.perform(get("/api/sportplaetze/5"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("nicht gefunden"));
    }

    @Test
    void detailsContainRatingStatistics() throws Exception {
        when(sportsFacilityService.getDetails(1L))
                .thenReturn(new SportsFacilityDetailResponse(response(1, "Bolzplatz", Status.APPROVED), 4.5, 2));

        mockMvc.perform(get("/api/sportplaetze/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sportsFacility.name").value("Bolzplatz"))
                .andExpect(jsonPath("$.averageRating").value(4.5))
                .andExpect(jsonPath("$.reviewCount").value(2));
    }

    @Test
    void submitWithoutTokenReturns401() throws Exception {
        String body = """
                {"name":"Neuer Platz","latitude":50.11,"longitude":8.68,"sportIds":[1]}
                """;
        mockMvc.perform(post("/api/sportplaetze")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(sportsFacilityService);
    }

    @Test
    void submitReturns201() throws Exception {
        when(sportsFacilityService.submit(any(), eq("kc-1")))
                .thenReturn(response(7, "Neuer Platz", Status.PENDING));

        String body = """
                {"name":"Neuer Platz","latitude":50.11,"longitude":8.68,"sportIds":[1]}
                """;
        mockMvc.perform(post("/api/sportplaetze").with(jwt().jwt(j -> j.subject("kc-1")))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void submitWithInvalidDataReturns400() throws Exception {
        String body = """
                {"name":"","latitude":95,"longitude":8.68,"sportIds":[]}
                """;
        mockMvc.perform(post("/api/sportplaetze").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.latitude").exists());
        verifyNoInteractions(sportsFacilityService);
    }

}
