package CampusConnect.report;

import CampusConnect.student.Student;
import jakarta.persistence.*;

@Entity
@Table(
    name = "report_votes",
    uniqueConstraints = {
        @UniqueConstraint(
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