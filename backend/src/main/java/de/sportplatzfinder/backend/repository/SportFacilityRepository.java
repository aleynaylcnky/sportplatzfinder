package de.sportplatzfinder.backend.repository;



import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import de.sportplatzfinder.backend.model.SportFacility;
import de.sportplatzfinder.backend.model.Status;

public interface SportFacilityRepository extends JpaRepository<SportFacility, Long> {

  List<SportFacility> findByStatus(Status status);

  List<SportFacility> findByNameContainingIgnoreCaseAndStatus(String name, Status status);

  List<SportFacility> findByUserId(long userId);

  List<SportFacility> findBySportTypesNameAndStatus(String name, Status status);

  // Umkreissuche mit PostGIS, radiusMeters in Metern (geography)
  @Query(value = """
      SELECT * FROM sportplatz
      WHERE status = 'APPROVED'
        AND ST_DWithin(standort, CAST(ST_SetSRID(ST_MakePoint(:lon, :lat), 4326) AS geography), :radiusMeters)
      """, nativeQuery = true)
  List<SportFacility> findActiveInRadius(@Param("lat") double lat,
                                         @Param("lon") double lon,
                                         @Param("radiusMeters") double radiusMeters);

}
