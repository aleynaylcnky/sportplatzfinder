package de.sportplatzfinder.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import de.sportplatzfinder.backend.model.SportsFacility;
import de.sportplatzfinder.backend.model.Status;

public interface SportsFacilityRepository extends JpaRepository<SportsFacility, Long> {

    /** Fetches all sports facilities together with their assigned sports to avoid N+1 queries. */
    @Override
    @EntityGraph(attributePaths = "sports")
    List<SportsFacility> findAll();

    /** Fetches a single sports facility together with its assigned sports. */
    @Override
    @EntityGraph(attributePaths = "sports")
    Optional<SportsFacility> findById(Long id);

    /** Fetches facilities by moderation status together with their assigned sports. */
    @EntityGraph(attributePaths = "sports")
    List<SportsFacility> findByStatus(Status status);

    /** Fetches facilities matching a name substring and status together with their assigned sports. */
    @EntityGraph(attributePaths = "sports")
    List<SportsFacility> findByNameContainingIgnoreCaseAndStatus(String name, Status status);

    /** Fetches all sports facilities submitted by the given user ID together with their assigned sports. */
    @EntityGraph(attributePaths = "sports")
    List<SportsFacility> findByUserId(long userId);

    /**
     * Finds all approved sports facilities within the given radius (in meters)
     * around the WGS84 coordinates using PostGIS ST_DWithin.
     * Note: @EntityGraph is not supported on native SQL queries.
     */
    @Query(value = """
        SELECT * FROM sportplatz
        WHERE status = 'APPROVED'
          AND ST_DWithin(standort, CAST(ST_SetSRID(ST_MakePoint(:lon, :lat), 4326) AS geography), :radiusMeters)
        """, nativeQuery = true)
    List<SportsFacility> findApprovedInRadius(@Param("lat") double lat,
                                              @Param("lon") double lon,
                                              @Param("radiusMeters") double radiusMeters);

}
