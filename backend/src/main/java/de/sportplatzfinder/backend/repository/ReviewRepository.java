package de.sportplatzfinder.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import de.sportplatzfinder.backend.model.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    /**
     * Loads all reviews for a sports facility and eagerly fetches each author
     * to avoid N+1 queries when checking ownership flags.
     */
    @EntityGraph(attributePaths = "user")
    List<Review> findBySportsFacilityId(long sportsFacilityId);

    /** Returns all reviews written by the given user ID. */
    List<Review> findByUserId(long userId);

    /** Counts reviews for a sports facility directly in the database. */
    long countBySportsFacilityId(long sportsFacilityId);

    /** Calculates the average star rating for a sports facility (null if no reviews exist). */
    @Query("SELECT AVG(r.stars) FROM Review r WHERE r.sportsFacility.id = :sportsFacilityId")
    Double findAverageStars(@Param("sportsFacilityId") long sportsFacilityId);

    /** Deletes all reviews belonging to a sports facility directly in the database. */
    @Modifying
    @Query("DELETE FROM Review r WHERE r.sportsFacility.id = :sportsFacilityId")
    void deleteBySportsFacilityId(@Param("sportsFacilityId") long sportsFacilityId);

}
