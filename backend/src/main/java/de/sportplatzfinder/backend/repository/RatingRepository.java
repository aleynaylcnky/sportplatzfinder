package de.sportplatzfinder.backend.repository;


import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import de.sportplatzfinder.backend.model.Rating;

public interface RatingRepository extends JpaRepository<Rating, Long> {

  List<Rating> findBySportFacilityId(long sportFacilityId);

  List<Rating> findByUserId(long userId);

  @Query("SELECT AVG(r.stars) FROM Rating r WHERE r.sportFacility.id = :sportFacilityId")
  Double findAverageStars(@Param("sportFacilityId") long sportFacilityId);

}
