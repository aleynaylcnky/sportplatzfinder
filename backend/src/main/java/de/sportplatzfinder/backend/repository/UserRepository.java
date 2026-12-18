package de.sportplatzfinder.backend.repository;



import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import de.sportplatzfinder.backend.model.User;

public interface UserRepository extends JpaRepository<User, Long> {

  Optional<User> findByKeycloakId(String keycloakId);

}
