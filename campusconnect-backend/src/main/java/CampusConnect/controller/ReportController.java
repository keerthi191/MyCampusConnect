package CampusConnect.controller;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import CampusConnect.report.Report;
import CampusConnect.report.ReportFeedRepository;
import CampusConnect.report.ReportVote;
import CampusConnect.repository.ReportVoteRepository;
import CampusConnect.student.Student;
import CampusConnect.student.StudentRepository;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportFeedRepository reportRepository;
    private final ReportVoteRepository voteRepository;
    private final StudentRepository studentRepository;

    public ReportController(
            ReportFeedRepository reportRepository,
            ReportVoteRepository voteRepository,
            StudentRepository studentRepository) {

        this.reportRepository = reportRepository;
        this.voteRepository = voteRepository;
        this.studentRepository = studentRepository;
    }

    // GET LOGGED-IN STUDENT
    private Student getLoggedInStudent(HttpSession session) {

        if (session == null || session.getAttribute("studentId") == null) {
            return null;
        }

        Object value = session.getAttribute("studentId");

        if (!(value instanceof Number)) {
            return null;
        }

        Long studentId = ((Number) value).longValue();

        return studentRepository.findById(studentId).orElse(null);
    }

    // CHECK ADMIN
    private boolean isAdmin(Student student) {
        return student != null && "ADMIN".equalsIgnoreCase(student.getRole());
    }

    // SUBMIT REPORT
    @PostMapping
    public ResponseEntity<?> createReport(
            @RequestBody Report report,
            HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (student == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please login first."));
        }

        if (report.getTitle() == null || report.getTitle().isBlank()
                || report.getDescription() == null || report.getDescription().isBlank()
                || report.getCategory() == null || report.getCategory().isBlank()) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Enter all required report details."));
        }

        report.setStudent(student);
        report.setStatus("SUBMITTED");
        report.setCreatedAt(LocalDateTime.now());

        Report savedReport = reportRepository.save(report);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reportResponse(savedReport, student.getId()));
    }

    // GET ALL COMMUNITY REPORTS
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<?> getAllReports(HttpSession session) {

        Student student = getLoggedInStudent(session);
        Long currentStudentId = student == null ? null : student.getId();

        List<Map<String, Object>> reports =
                reportRepository.findAllByOrderByCreatedAtDesc()
                        .stream()
                        .map(report -> reportResponse(report, currentStudentId))
                        .toList();

        return ResponseEntity.ok(reports);
    }

    // GET MY REPORTS
    @GetMapping("/my")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getMyReports(HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (student == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please login first."));
        }

        List<Map<String, Object>> reports =
                reportRepository.findByStudent_IdOrderByCreatedAtDesc(student.getId())
                        .stream()
                        .map(report -> reportResponse(report, student.getId()))
                        .toList();

        return ResponseEntity.ok(reports);
    }

    // GET ONE REPORT
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getReport(@PathVariable Long id, HttpSession session) {

        Student student = getLoggedInStudent(session);

        Optional<Report> optionalReport = reportRepository.findById(id);

        if (optionalReport.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Report not found."));
        }

        Long currentStudentId = student == null ? null : student.getId();

        return ResponseEntity.ok(
                reportResponse(optionalReport.get(), currentStudentId));
    }

    // VOTE FOR REPORT
    @PostMapping("/{id}/vote")
    public ResponseEntity<?> voteReport(
            @PathVariable Long id,
            HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (student == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please login first."));
        }

        Optional<Report> optionalReport = reportRepository.findById(id);

        if (optionalReport.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Report not found."));
        }

        boolean alreadyVoted = voteRepository.findAll().stream()
                .anyMatch(vote ->
                        vote.getReport().getId().equals(id)
                        && vote.getStudent().getId().equals(student.getId()));

        if (alreadyVoted) {
            return ResponseEntity.ok(Map.of("message", "You already voted."));
        }

        ReportVote vote = new ReportVote(optionalReport.get(), student);
        voteRepository.save(vote);

        return ResponseEntity.ok(Map.of("message", "Vote submitted successfully."));
    }

    // REMOVE VOTE
    @DeleteMapping("/{id}/vote")
    public ResponseEntity<?> removeVote(
            @PathVariable Long id,
            HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (student == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please login first."));
        }

        List<ReportVote> votes = voteRepository.findAll();

        for (ReportVote vote : votes) {
            if (vote.getReport().getId().equals(id)
                    && vote.getStudent().getId().equals(student.getId())) {
                voteRepository.delete(vote);
                return ResponseEntity.ok(
                        Map.of("message", "Vote removed successfully."));
            }
        }

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", "Vote not found."));
    }

    // ADMIN UPDATE REPORT STATUS
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> request,
            HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (!isAdmin(student)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Admin access only."));
        }

        String status = request.get("status");

        if (status == null || status.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Status is required."));
        }

        Optional<Report> optionalReport = reportRepository.findById(id);

        if (optionalReport.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Report not found."));
        }

        Report report = optionalReport.get();
        report.setStatus(status.trim().toUpperCase());
        reportRepository.save(report);

        return ResponseEntity.ok(Map.of("message", "Report status updated."));
    }

    // STUDENT REQUESTS RESOLUTION
    @PostMapping("/{id}/resolution-request")
    public ResponseEntity<?> requestResolution(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> request,
            HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (student == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please login first."));
        }

        Optional<Report> optionalReport = reportRepository.findById(id);

        if (optionalReport.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Report not found."));
        }

        Report report = optionalReport.get();

        if (report.getStudent() == null
                || !report.getStudent().getId().equals(student.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "You can request resolution only for your own report."));
        }

        String reason = request == null ? "" : request.getOrDefault("reason", "");
        report.setResolutionRejectionReason(reason);
        report.setStatus("RESOLUTION_REQUESTED");
        reportRepository.save(report);

        return ResponseEntity.ok(Map.of("message", "Resolution request submitted."));
    }

    // ADMIN APPROVES RESOLUTION
    @PutMapping("/{id}/resolution/approve")
    public ResponseEntity<?> approveResolution(
            @PathVariable Long id,
            HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (!isAdmin(student)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Admin access only."));
        }

        Optional<Report> optionalReport = reportRepository.findById(id);

        if (optionalReport.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Report not found."));
        }

        Report report = optionalReport.get();
        report.setStatus("RESOLVED");
        reportRepository.save(report);

        return ResponseEntity.ok(Map.of("message", "Resolution approved."));
    }

    // ADMIN REJECTS RESOLUTION
    @PutMapping("/{id}/resolution/reject")
    public ResponseEntity<?> rejectResolution(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> request,
            HttpSession session) {

        Student student = getLoggedInStudent(session);

        if (!isAdmin(student)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Admin access only."));
        }

        Optional<Report> optionalReport = reportRepository.findById(id);

        if (optionalReport.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Report not found."));
        }

        Report report = optionalReport.get();

        String reason = request == null
                ? "Resolution request rejected."
                : request.getOrDefault("reason", "Resolution request rejected.");

        report.setResolutionRejectionReason(reason);
        report.setStatus("IN_PROGRESS");
        reportRepository.save(report);

        return ResponseEntity.ok(Map.of("message", "Resolution rejected."));
    }

    // COMMON REPORT RESPONSE
    private Map<String, Object> reportResponse(
            Report report,
            Long currentStudentId) {

        Map<String, Object> response = new HashMap<>();

        response.put("id", report.getId());
        response.put("title", report.getTitle());
        response.put("description", report.getDescription());
        response.put("category", report.getCategory());
        response.put("status", report.getStatus());
        response.put("anonymous", report.isAnonymous());
        response.put("createdAt", report.getCreatedAt());
        response.put("resolutionRejectionReason",
                report.getResolutionRejectionReason());

        Student owner = report.getStudent();

        if (report.isAnonymous()) {
            response.put("studentName", "Anonymous");
        } else if (owner != null) {
            response.put("studentName",
                    owner.getFirstName() + " " + owner.getLastName());
        } else {
            response.put("studentName", "Student");
        }

        long voteCount = voteRepository.findAll().stream()
                .filter(vote -> vote.getReport().getId().equals(report.getId()))
                .count();

        response.put("voteCount", voteCount);

        boolean hasVoted = currentStudentId != null
                && voteRepository.findAll().stream()
                .anyMatch(vote ->
                        vote.getReport().getId().equals(report.getId())
                        && vote.getStudent().getId().equals(currentStudentId));

        response.put("hasVoted", hasVoted);

        return response;
    }
}