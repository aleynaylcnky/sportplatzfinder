package de.sportplatzfinder.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import de.sportplatzfinder.backend.model.Sport;

public interface SportRepository extends JpaRepository<Sport, Long> {

    Optional<Sport> findByName(String name);

}
