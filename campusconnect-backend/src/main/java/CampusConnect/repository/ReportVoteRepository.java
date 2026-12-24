
package CampusConnect.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import CampusConnect.report.ReportVote;

public interface ReportVoteRepository
        extends JpaRepository<ReportVote, Long> {

    boolean existsByReportIdAndStudentId(
            Long reportId,
            Long studentId
    );

    Optional<ReportVote> findByReportIdAndStudentId(
            Long reportId,
            Long studentId
    );

    long countByReportId(Long reportId);
}
