package de.sportplatzfinder.backend.repository;



import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import de.sportplatzfinder.backend.model.SportType;

public interface SportTypeRepository extends JpaRepository<SportType, Long> {

  Optional<SportType> findByName(String name);

}
