package de.sportplatzfinder.backend.services;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import de.sportplatzfinder.backend.model.Benutzer;
import de.sportplatzfinder.backend.repository.BenutzerRepository;

/**
 * Ermittelt den eingeloggten Benutzer anhand der Keycloak-ID (JWT "sub").
 * Existiert noch kein Eintrag in der Tabelle benutzer, wird er beim ersten Zugriff angelegt.
 */
@Component
public class AktuellerBenutzerErmittler {

    private final BenutzerRepository benutzerRepository;

    public AktuellerBenutzerErmittler(BenutzerRepository benutzerRepository) {
        this.benutzerRepository = benutzerRepository;
    }

    @Transactional
    public Benutzer ermitteln(String keycloakId) {
        return benutzerRepository.findByKeycloakId(keycloakId)
                .orElseGet(() -> benutzerRepository.save(new Benutzer(keycloakId)));
    }

}
