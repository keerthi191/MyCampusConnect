
package CampusConnect.report;

import CampusConnect.student.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "report_votes",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_report_student_vote",
            columnNames = {"report_id", "student_id"}
        )
    }
)
public class ReportVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_id", nullable = false)
    private Report report;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    public ReportVote() {
    }

    public ReportVote(Report report, Student student) {
        this.report = report;
        this.student = student;
    }

    public Long getId() {
        return id;
    }

    public Report getReport() {
        return report;
    }

    public Student getStudent() {
        return student;
    }
}
