package de.sportplatzfinder.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import de.sportplatzfinder.backend.config.SecurityConfig;
import de.sportplatzfinder.backend.exception.BadRequestException;
import de.sportplatzfinder.backend.exception.ForbiddenException;
import de.sportplatzfinder.backend.services.PhotoService;
import de.sportplatzfinder.backend.services.PhotoService.PhotoContent;
import de.sportplatzfinder.backend.services.PhotoService.PhotoResponse;

@WebMvcTest(PhotoController.class)
@Import(SecurityConfig.class)
class PhotoControllerTest {

    private static final byte[] PNG_BYTES = new byte[] {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PhotoService photoService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void uploadWithoutTokenReturns401() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "court.png", "image/png", PNG_BYTES);

        mockMvc.perform(multipart("/api/sportplaetze/10/fotos").file(file))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(photoService);
    }

    @Test
    void uploadReturns201WithPhotoDto() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "court.png", "image/png", PNG_BYTES);
        when(photoService.upload(eq(10L), any(), eq("kc-user"), eq(false)))
                .thenReturn(new PhotoResponse(5L, "/api/fotos/5", "image/png", LocalDateTime.now(), true));

        mockMvc.perform(multipart("/api/sportplaetze/10/fotos")
                        .file(file)
                        .with(jwt().jwt(j -> j.subject("kc-user"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.url").value("/api/fotos/5"))
                .andExpect(jsonPath("$.contentType").value("image/png"))
                .andExpect(jsonPath("$.canDelete").value(true))
                .andExpect(jsonPath("$.image").doesNotExist());
    }

    @Test
    void uploadInvalidFormatReturns400() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "evil.svg", "image/svg+xml", "<svg/>".getBytes());
        when(photoService.upload(eq(10L), any(), eq("kc-user"), eq(false)))
                .thenThrow(new BadRequestException("Nur JPG-, PNG- oder WebP-Bilder sind erlaubt"));

        mockMvc.perform(multipart("/api/sportplaetze/10/fotos")
                        .file(file)
                        .with(jwt().jwt(j -> j.subject("kc-user"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void listWithoutTokenReturns200() throws Exception {
        when(photoService.list(10L, null, false)).thenReturn(List.of(
                new PhotoResponse(1L, "/api/fotos/1", "image/jpeg", LocalDateTime.now(), false)
        ));

        mockMvc.perform(get("/api/sportplaetze/10/fotos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].url").value("/api/fotos/1"))
                .andExpect(jsonPath("$[0].canDelete").value(false));
        verify(photoService).list(10L, null, false);
    }

    @Test
    void listPassesAdminFlagWhenAdminRolePresent() throws Exception {
        when(photoService.list(10L, "kc-admin", true)).thenReturn(List.of());

        mockMvc.perform(get("/api/sportplaetze/10/fotos")
                        .with(jwt()
                                .jwt(j -> j.subject("kc-admin"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
        verify(photoService).list(10L, "kc-admin", true);
    }

    @Test
    void getReturnsImageWithStoredContentType() throws Exception {
        when(photoService.getPhoto(1L, null, false)).thenReturn(new PhotoContent(PNG_BYTES, "image/png"));

        mockMvc.perform(get("/api/fotos/1"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(PNG_BYTES));
    }

    @Test
    void deleteWithoutTokenReturns401() throws Exception {
        mockMvc.perform(delete("/api/fotos/1"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(photoService);
    }

    @Test
    void deleteReturns204ForAuthenticatedUser() throws Exception {
        mockMvc.perform(delete("/api/fotos/1").with(jwt().jwt(j -> j.subject("kc-user"))))
                .andExpect(status().isNoContent());
        verify(photoService).delete(1L, "kc-user", false);
    }

    @Test
    void deleteForbiddenReturns403() throws Exception {
        doThrow(new ForbiddenException("Keine Berechtigung zum Löschen dieses Fotos"))
                .when(photoService).delete(1L, "kc-other", false);

        mockMvc.perform(delete("/api/fotos/1").with(jwt().jwt(j -> j.subject("kc-other"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

}
