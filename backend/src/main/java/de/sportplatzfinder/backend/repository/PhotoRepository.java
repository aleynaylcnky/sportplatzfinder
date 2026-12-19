package de.sportplatzfinder.backend.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import de.sportplatzfinder.backend.model.Photo;

public interface PhotoRepository extends JpaRepository<Photo, Long> {

    /** Lightweight projection to avoid loading raw image bytes when listing photos. */
    interface PhotoMetadata {
        long getId();

        String getContentType();

        String getUploaderKeycloakId();

        LocalDateTime getCreatedAt();
    }

    /** Lists metadata for all photos of a sports facility in upload order. */
    @Query("""
        SELECT p.id AS id,
               p.contentType AS contentType,
               u.keycloakId AS uploaderKeycloakId,
               p.createdAt AS createdAt
        FROM Photo p
        JOIN p.uploadedBy u
        WHERE p.sportsFacility.id = :sportsFacilityId
        ORDER BY p.createdAt ASC, p.id ASC
        """)
    List<PhotoMetadata> findMetadataBySportsFacilityId(@Param("sportsFacilityId") long sportsFacilityId);

    /** Deletes all photos belonging to a sports facility directly in the database without loading byte arrays. */
    @Modifying
    @Query("DELETE FROM Photo p WHERE p.sportsFacility.id = :sportsFacilityId")
    void deleteBySportsFacilityId(@Param("sportsFacilityId") long sportsFacilityId);

}
