package de.sportplatzfinder.backend.repository;


import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import de.sportplatzfinder.backend.model.Photo;

public interface PhotoRepository extends JpaRepository<Photo, Long> {

  List<Photo> findBySportFacilityId(long sportFacilityId);

}
