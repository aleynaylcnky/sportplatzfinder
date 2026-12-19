package de.sportplatzfinder.backend.services;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import de.sportplatzfinder.backend.model.AppUser;
import de.sportplatzfinder.backend.repository.AppUserRepository;

/**
 * Resolves the logged-in user by Keycloak ID (JWT "sub").
 * If no entry exists in the benutzer table yet, it is created on first access.
 */
@Component
public class CurrentUserResolver {

    private final AppUserRepository appUserRepository;

    public CurrentUserResolver(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @Transactional
    public AppUser resolve(String keycloakId) {
        return appUserRepository.findByKeycloakId(keycloakId)
                .orElseGet(() -> appUserRepository.save(new AppUser(keycloakId)));
    }

}
