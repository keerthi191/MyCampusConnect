package CampusConnect.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import CampusConnect.report.Report;

public interface ReportRepository extends JpaRepository<Report, Long> {
}