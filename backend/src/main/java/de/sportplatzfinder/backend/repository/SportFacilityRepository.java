package de.sportplatzfinder.backend.repository;



import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import de.sportplatzfinder.backend.model.SportFacility;
import de.sportplatzfinder.backend.model.Status;

public interface SportFacilityRepository extends JpaRepository<SportFacility, Long> {

  List<SportFacility> findByStatus(Status status);

  Optional<SportFacility> findByIdAndStatus(long id, Status status);

  List<SportFacility> findByNameContainingIgnoreCaseAndStatus(String name, Status status);

  List<SportFacility> findByUserId(long userId);

  List<SportFacility> findBySportTypesNameAndStatus(String name, Status status);

  /**
   * Suche nach freigegebenen Sportplätzen, alle Filter werden in der Datenbank kombiniert.
   * Jeder Filter ist optional (null = nicht filtern):
   * - namePattern: LIKE-Muster für den Namen, z. B. "%bolz%" (Groß-/Kleinschreibung egal)
   * - sportType: exakte Sportart-Bezeichnung (Groß-/Kleinschreibung egal)
   * - lat/lon/radiusMeters: Umkreissuche mit PostGIS, radiusMeters in Metern (geography)
   * CASTs sind nötig, damit PostgreSQL den Typ von null-Parametern bestimmen kann.
   */
  @Query(value = """
      SELECT s.* FROM sportplatz s
      WHERE s.status = 'APPROVED'
        AND (CAST(:namePattern AS text) IS NULL
             OR s.name ILIKE CAST(:namePattern AS text))
        AND (CAST(:sportType AS text) IS NULL
             OR EXISTS (SELECT 1 FROM sportplatz_sportart ss
                        JOIN sportart st ON st.sportart_id = ss.sportart_id
                        WHERE ss.sportplatz_id = s.sportplatz_id
                          AND LOWER(st.bezeichnung) = LOWER(CAST(:sportType AS text))))
        AND (CAST(:radiusMeters AS double precision) IS NULL
             OR ST_DWithin(s.standort,
                           CAST(ST_SetSRID(ST_MakePoint(CAST(:lon AS double precision),
                                                        CAST(:lat AS double precision)), 4326) AS geography),
                           CAST(:radiusMeters AS double precision)))
      """, nativeQuery = true)
  List<SportFacility> searchApproved(@Param("namePattern") String namePattern,
                                     @Param("sportType") String sportType,
                                     @Param("lat") Double lat,
                                     @Param("lon") Double lon,
                                     @Param("radiusMeters") Double radiusMeters);

}
