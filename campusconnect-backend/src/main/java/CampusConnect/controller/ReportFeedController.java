
package CampusConnect.controller;

import CampusConnect.report.Report;
import CampusConnect.report.ReportFeedRepository;
import CampusConnect.repository.ReportVoteRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@CrossOrigin(
    origins = {
        "http://127.0.0.1:5500",
        "https://mycampusconnect-eba0.netlify.app"
    },
    allowCredentials = "true"
)
public class ReportFeedController {

    private final ReportFeedRepository reportRepository;
    private final ReportVoteRepository voteRepository;

    public ReportFeedController(
            ReportFeedRepository reportRepository,
            ReportVoteRepository voteRepository) {

        this.reportRepository = reportRepository;
        this.voteRepository = voteRepository;
    }

    private Long getLoggedInStudentId(HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (session == null) {
            return null;
        }

        Object value = session.getAttribute("studentId");

        if (value instanceof Number) {
            return ((Number) value).longValue();
        }

        return null;
    }

    @GetMapping("/my")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getMyReports(
            HttpServletRequest request) {

        Long studentId = getLoggedInStudentId(request);

        if (studentId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please log in first."));
        }

        List<Report> reports =
                reportRepository.findByStudent_IdOrderByCreatedAtDesc(
                        studentId
                );

        return ResponseEntity.ok(
                reports.stream()
                        .map(report -> toReportResponse(report, studentId))
                        .toList()
        );
    }

    @GetMapping("/community")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getCommunityReports(
            @RequestParam(defaultValue = "ALL") String filter,
            HttpServletRequest request) {

        Long studentId = getLoggedInStudentId(request);

        if (studentId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please log in first."));
        }

        String selectedFilter = filter.toUpperCase(Locale.ROOT);

        if (!List.of("ALL", "ANONYMOUS", "IDENTIFIED")
                .contains(selectedFilter)) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid community filter."));
        }

        List<Report> reports =
                reportRepository.findAllByOrderByCreatedAtDesc();

        List<Map<String, Object>> result = reports.stream()

                .filter(report -> {
                    if ("ANONYMOUS".equals(selectedFilter)) {
                        return report.isAnonymous();
                    }

                    if ("IDENTIFIED".equals(selectedFilter)) {
                        return !report.isAnonymous();
                    }

                    return true;
                })

                .map(report -> toReportResponse(report, studentId))
                .toList();

        return ResponseEntity.ok(result);
    }

    private Map<String, Object> toReportResponse(
            Report report,
            Long studentId) {

        Map<String, Object> data = new LinkedHashMap<>();

        data.put("id", report.getId());
        data.put("title", report.getTitle());
        data.put("description", report.getDescription());
        data.put("category", report.getCategory());
        data.put("status", report.getStatus());
        data.put("anonymous", report.isAnonymous());
        data.put("createdAt", report.getCreatedAt());

        // Voting information
        data.put(
                "voteCount",
                voteRepository.countByReportId(report.getId())
        );

        data.put(
                "hasVoted",
                voteRepository.existsByReportIdAndStudentId(
                        report.getId(),
                        studentId
                )
        );

        // Protect anonymous reporter identity
        if (report.isAnonymous()) {

            data.put("reporterName", "Anonymous");

        } else {

            String firstName = report.getStudent().getFirstName();
            String lastName = report.getStudent().getLastName();

            data.put(
                    "reporterName",
                    (firstName == null ? "" : firstName) + " " +
                    (lastName == null ? "" : lastName)
            );
        }

        return data;
    }
}
