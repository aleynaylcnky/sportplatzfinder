package de.sportplatzfinder.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import de.sportplatzfinder.backend.model.Status;
import de.sportplatzfinder.backend.services.SportFacilityService;
import de.sportplatzfinder.backend.services.SportFacilityService.SportFacilityDetailResponse;
import de.sportplatzfinder.backend.services.SportFacilityService.SportFacilityResponse;

@WebMvcTest(SportFacilityController.class)
class SportFacilityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SportFacilityService sportFacilityService;

    private static SportFacilityResponse response(long id, String name, Status status) {
        return new SportFacilityResponse(id, name, "Beschreibung", 50.11, 8.68, "Asphalt", true, 2, 2, 1, true,
                status, List.of("Fußball"));
    }

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/sport-facilities")).andExpect(status().isUnauthorized());
        verifyNoInteractions(sportFacilityService);
    }

    @Test
    void searchPassesFiltersToService() throws Exception {
        when(sportFacilityService.search("bolz", "fußball", 50.1, 8.6, 5000.0))
                .thenReturn(List.of(response(1, "Bolzplatz", Status.APPROVED)));

        mockMvc.perform(get("/api/sport-facilities").with(jwt())
                        .param("latitude", "50.1").param("longitude", "8.6").param("radius", "5000")
                        .param("name", "bolz").param("sportType", "fußball"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Bolzplatz"))
                .andExpect(jsonPath("$[0].latitude").value(50.11))
                .andExpect(jsonPath("$[0].longitude").value(8.68))
                .andExpect(jsonPath("$[0].sportTypes[0]").value("Fußball"));
    }

    @Test
    void invalidRequestFromServiceReturns400() throws Exception {
        when(sportFacilityService.search(null, null, 50.1, null, null))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "unvollständig"));

        mockMvc.perform(get("/api/sport-facilities").with(jwt()).param("latitude", "50.1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void notFoundFromServiceReturns404() throws Exception {
        when(sportFacilityService.getDetails(5L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "nicht gefunden"));

        mockMvc.perform(get("/api/sport-facilities/5").with(jwt()))
                .andExpect(status().isNotFound());
    }

    @Test
    void detailsContainRatingStatistics() throws Exception {
        when(sportFacilityService.getDetails(1L))
                .thenReturn(new SportFacilityDetailResponse(response(1, "Bolzplatz", Status.APPROVED), 4.5, 2));

        mockMvc.perform(get("/api/sport-facilities/1").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sportFacility.name").value("Bolzplatz"))
                .andExpect(jsonPath("$.averageRating").value(4.5))
                .andExpect(jsonPath("$.ratingCount").value(2));
    }

    @Test
    void submitReturns201() throws Exception {
        when(sportFacilityService.submit(any(), eq("kc-1")))
                .thenReturn(response(7, "Neuer Platz", Status.PENDING));

        String body = """
                {"name":"Neuer Platz","latitude":50.11,"longitude":8.68,"sportTypeIds":[1]}
                """;
        mockMvc.perform(post("/api/sport-facilities").with(jwt().jwt(j -> j.subject("kc-1"))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void submitWithInvalidDataReturns400() throws Exception {
        String body = """
                {"name":"","latitude":95,"longitude":8.68,"sportTypeIds":[]}
                """;
        mockMvc.perform(post("/api/sport-facilities").with(jwt()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(sportFacilityService);
    }

}
