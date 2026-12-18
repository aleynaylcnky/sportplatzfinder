package de.sportplatzfinder.backend.repository;



import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import de.sportplatzfinder.backend.model.CorrectionReport;
import de.sportplatzfinder.backend.model.Status;

public interface CorrectionReportRepository extends JpaRepository<CorrectionReport, Long> {

  List<CorrectionReport> findByStatus(Status status);

  List<CorrectionReport> findBySportFacilityId(long sportFacilityId);

  List<CorrectionReport> findByUserIdOrderByCreatedAtDesc(long userId);

}
