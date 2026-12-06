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
public class CurrentUserResolver {

    private final BenutzerRepository userRepository;

    public CurrentUserResolver(BenutzerRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public Benutzer resolve(String keycloakId) {
        return userRepository.findByKeycloakId(keycloakId)
                .orElseGet(() -> userRepository.save(new Benutzer(keycloakId)));
    }

}
