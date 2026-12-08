package de.sportplatzfinder.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import de.sportplatzfinder.backend.model.Foto;
import de.sportplatzfinder.backend.services.FotoService;

@RestController
@RequestMapping("/api")
public class FotoController {

    private final FotoService fotoService;

    public FotoController(FotoService fotoService) {
        this.fotoService = fotoService;
    }

    // Foto zu einem Sportplatz hochladen
    @PostMapping(value = "/sportplaetze/{sportplatzId}/fotos",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Foto hochladen(@PathVariable long sportplatzId,
                          @RequestParam("file") MultipartFile file,
                          @AuthenticationPrincipal Jwt jwt) {

        return fotoService.hochladen(sportplatzId, file, jwt.getSubject());
    }

    // Alle Fotos eines Sportplatzes abrufen
    @GetMapping("/sportplaetze/{sportplatzId}/fotos")
    public List<Foto> auflisten(@PathVariable long sportplatzId) {

        return fotoService.auflisten(sportplatzId);
    }

    // Einzelnes Foto abrufen
    @GetMapping("/fotos/{fotoId}")
    public ResponseEntity<byte[]> abrufen(@PathVariable long fotoId) {

        byte[] bild = fotoService.abrufen(fotoId);

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(bild);
    }

    // Foto löschen
    @DeleteMapping("/fotos/{fotoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void loeschen(@PathVariable long fotoId,
                         @AuthenticationPrincipal Jwt jwt) {

        fotoService.loeschen(fotoId, jwt.getSubject());
    }

}
