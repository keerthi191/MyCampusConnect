
package CampusConnect.report;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReportFeedRepository extends JpaRepository<Report, Long> {

    List<Report> findByStudent_IdOrderByCreatedAtDesc(Long studentId);

    List<Report> findAllByOrderByCreatedAtDesc();
}
