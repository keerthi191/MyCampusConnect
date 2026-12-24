
package CampusConnect.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import CampusConnect.report.Report;
import CampusConnect.report.ReportVote;
import CampusConnect.repository.ReportRepository;
import CampusConnect.repository.ReportVoteRepository;
import CampusConnect.student.Student;
import CampusConnect.student.StudentRepository;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportRepository reportRepository;
    private final ReportVoteRepository voteRepository;
    private final StudentRepository studentRepository;

    public ReportController(
            ReportRepository reportRepository,
            ReportVoteRepository voteRepository,
            StudentRepository studentRepository) {

        this.reportRepository = reportRepository;
        this.voteRepository = voteRepository;
        this.studentRepository = studentRepository;
    }

    private Student getLoggedInStudent(HttpSession session) {
        Long studentId = (Long) session.getAttribute("studentId");

        if (studentId == null) {
            return null;
        }

        return studentRepository.findById(studentId).orElse(null);
    }

    private boolean isAdmin(Student student) {
        return student != null && "ADMIN".equals(student.getRole());
    }

    private Map<String, Object> reportResponse(
            Report report, Long currentStudentId) {

        long votes = voteRepository.countByReportId(report.getId());

        boolean voted = voteRepository.existsByReportIdAndStudentId(
                report.getId(), currentStudentId);

        Map<String, Object> response = new HashMap<>();

        response.put("id", report.getId());
        response.put("title", report.getTitle());
        response.put("description", report.getDescription());
        response.put("category", report.getCategory());
        response.put("status", report.getStatus());
        response.put("anonymous", report.isAnonymous());
        response.put("createdAt", report.getCreatedAt());
        response.put("voteCount", votes);
        response.put("votedByCurrentStudent", voted);
        response.put(
                "resolutionRejectionReason",
                report.getResolutionRejectionReason());

        if (report.isAnonymous()) {
            response.put("reportedBy", "Anonymous");
        } else {
            response.put(
                    "reportedBy",
                    report.getStudent().getFirstName()
                            + " " + report.getStudent().getLastName());
        }

        return response;
    }

    // Submit a new issue
    @PostMapping
    public ResponseEntity<?> createReport(
            @RequestBody Map<String, Object> request,
            HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (student == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please login first."));
        }

        String title = (String) request.get("title");
        String description = (String) request.get("description");
        String category = (String) request.get("category");

        boolean anonymous = Boolean.TRUE.equals(request.get("anonymous"));

        if (title == null || title.isBlank()
                || description == null || description.isBlank()
                || category == null || category.isBlank()) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Title, description and category are required."));
        }

        if (title.length() > 150 || description.length() > 2000) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Title or description is too long."));
        }

        Report report = new Report();

        report.setTitle(title.trim());
        report.setDescription(description.trim());
        report.setCategory(category.trim());
        report.setAnonymous(anonymous);
        report.setStatus("SUBMITTED");
        report.setStudent(student);

        Report savedReport = reportRepository.save(report);

        return ResponseEntity.status(201)
                .body(reportResponse(savedReport, student.getId()));
    }

    // View all issues
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<?> getAllReports(HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (student == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please login first."));
        }

        List<Map<String, Object>> reports =
                reportRepository.findAll()
                        .stream()
                        .map(report -> reportResponse(
                                report, student.getId()))
                        .toList();

        return ResponseEntity.ok(reports);
    }

    // View one issue
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getReportById(
            @PathVariable Long id,
            HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (student == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please login first."));
        }

        return reportRepository.findById(id)
                .map(report -> ResponseEntity.ok(
                        reportResponse(report, student.getId())))
                .orElse(ResponseEntity.notFound().build());
    }

    // Vote for an issue
    @PostMapping("/{id}/vote")
    @Transactional
    public ResponseEntity<?> voteForReport(
            @PathVariable Long id,
            HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (student == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please login first."));
        }

        Report report = reportRepository.findById(id).orElse(null);

        if (report == null) {
            return ResponseEntity.notFound().build();
        }

        if (voteRepository.existsByReportIdAndStudentId(
                id, student.getId())) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "You have already voted for this issue."));
        }

        voteRepository.save(new ReportVote(report, student));

        return ResponseEntity.ok(Map.of(
                "message", "Vote added successfully.",
                "voteCount", voteRepository.countByReportId(id)
        ));
    }

    // Remove your vote
    @DeleteMapping("/{id}/vote")
    @Transactional
    public ResponseEntity<?> removeVote(
            @PathVariable Long id,
            HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (student == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please login first."));
        }

        var vote = voteRepository.findByReportIdAndStudentId(
                id, student.getId());

        if (vote.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "You have not voted for this issue."));
        }

        voteRepository.delete(vote.get());

        return ResponseEntity.ok(Map.of(
                "message", "Vote removed successfully.",
                "voteCount", voteRepository.countByReportId(id)
        ));
    }

    // Admin forwards/reviews an issue and sets it IN_PROGRESS
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> request,
            HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (student == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please login first."));
        }

        if (!isAdmin(student)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message",
                            "Access denied. Only admins can update issue status."));
        }

        Report report = reportRepository.findById(id).orElse(null);

        if (report == null) {
            return ResponseEntity.notFound().build();
        }

        String status = request.get("status");

        if (!List.of("SUBMITTED", "IN_PROGRESS").contains(status)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Use SUBMITTED or IN_PROGRESS here. "
                            + "Use the resolution approval endpoint to mark an issue RESOLVED."));
        }

        report.setStatus(status);
        report.setResolutionRejectionReason(null);
        reportRepository.save(report);

        return ResponseEntity.ok(Map.of(
                "message", "Issue status updated successfully.",
                "id", report.getId(),
                "status", report.getStatus()
        ));
    }

    // Original reporting student requests issue resolution.
    // Email notification is temporarily disabled.
    @PostMapping("/{id}/resolution-request")
    @Transactional
    public ResponseEntity<?> requestResolution(
            @PathVariable Long id,
            HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (student == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please login first."));
        }

        Report report = reportRepository.findById(id).orElse(null);

        if (report == null) {
            return ResponseEntity.notFound().build();
        }

        if (report.getStudent() == null
                || !report.getStudent().getId().equals(student.getId())) {

            return ResponseEntity.status(403)
                    .body(Map.of("message",
                            "Only the student who reported this issue can request its resolution."));
        }

        if (!"IN_PROGRESS".equals(report.getStatus())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "You can request resolution only when the issue is IN_PROGRESS."));
        }

        System.out.println(
                "Email notification skipped for report ID: "
                        + report.getId());

        report.setStatus("RESOLUTION_REQUESTED");
        report.setResolutionRejectionReason(null);
        reportRepository.save(report);

        return ResponseEntity.ok(Map.of(
                "message",
                "Resolution request submitted successfully. Email notification is temporarily disabled.",
                "id", report.getId(),
                "status", report.getStatus()
        ));
    }

    // Admin approves the student's resolution request
    @PutMapping("/{id}/resolution/approve")
    public ResponseEntity<?> approveResolution(
            @PathVariable Long id,
            HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (student == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please login first."));
        }

        if (!isAdmin(student)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message",
                            "Access denied. Only admins can approve resolution requests."));
        }

        Report report = reportRepository.findById(id).orElse(null);

        if (report == null) {
            return ResponseEntity.notFound().build();
        }

        if (!"RESOLUTION_REQUESTED".equals(report.getStatus())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "This issue does not have a pending resolution request."));
        }

        report.setStatus("RESOLVED");
        report.setResolutionRejectionReason(null);
        reportRepository.save(report);

        return ResponseEntity.ok(Map.of(
                "message", "Resolution approved. Issue marked as RESOLVED.",
                "id", report.getId(),
                "status", report.getStatus()
        ));
    }

    // Admin rejects the student's resolution request
    @PutMapping("/{id}/resolution/reject")
    public ResponseEntity<?> rejectResolution(
            @PathVariable Long id,
            @RequestBody Map<String, String> request,
            HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (student == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Please login first."));
        }

        if (!isAdmin(student)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message",
                            "Access denied. Only admins can reject resolution requests."));
        }

        Report report = reportRepository.findById(id).orElse(null);

        if (report == null) {
            return ResponseEntity.notFound().build();
        }

        if (!"RESOLUTION_REQUESTED".equals(report.getStatus())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "This issue does not have a pending resolution request."));
        }

        String reason = request.get("reason");

        if (reason == null || reason.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Please provide a reason for rejecting the resolution request."));
        }

        if (reason.length() > 1000) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Rejection reason cannot exceed 1000 characters."));
        }

        report.setStatus("IN_PROGRESS");
        report.setResolutionRejectionReason(reason.trim());
        reportRepository.save(report);

        return ResponseEntity.ok(Map.of(
                "message", "Resolution request rejected. Issue returned to IN_PROGRESS.",
                "id", report.getId(),
                "status", report.getStatus(),
                "reason", report.getResolutionRejectionReason()
        ));
    }
}
