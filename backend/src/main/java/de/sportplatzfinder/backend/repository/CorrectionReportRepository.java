package de.sportplatzfinder.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import de.sportplatzfinder.backend.model.CorrectionReport;
import de.sportplatzfinder.backend.model.Status;

public interface CorrectionReportRepository extends JpaRepository<CorrectionReport, Long> {

    /** Lists reports with a specific status (newest first), fetching the sports facility to avoid N+1 queries. */
    @EntityGraph(attributePaths = "sportsFacility")
    List<CorrectionReport> findByStatusOrderByCreatedAtDesc(Status status);

    /** Lists all reports (newest first), fetching the sports facility for its display name. */
    @EntityGraph(attributePaths = "sportsFacility")
    List<CorrectionReport> findAllByOrderByCreatedAtDesc();

    /** Returns all reports belonging to a specific sports facility. */
    List<CorrectionReport> findBySportsFacilityId(long sportsFacilityId);

    /** Lists a user's own reports (newest first), fetching the sports facility for its display name. */
    @EntityGraph(attributePaths = "sportsFacility")
    List<CorrectionReport> findByUserIdOrderByCreatedAtDesc(long userId);

    /** Deletes all correction reports belonging to a sports facility directly in the database. */
    @Modifying
    @Query("DELETE FROM CorrectionReport c WHERE c.sportsFacility.id = :sportsFacilityId")
    void deleteBySportsFacilityId(@Param("sportsFacilityId") long sportsFacilityId);

}
