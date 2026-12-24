package CampusConnect.controller;

import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import CampusConnect.student.Student;
import CampusConnect.student.StudentRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final StudentRepository studentRepository;

    public AdminController(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @GetMapping("/check")
    public ResponseEntity<?> checkAdmin(HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("studentId") == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please login first."));
        }

        Object sessionId = session.getAttribute("studentId");
        Long studentId = ((Number) sessionId).longValue();

        Optional<Student> optionalStudent = studentRepository.findById(studentId);

        if (optionalStudent.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Student account not found."));
        }

        Student student = optionalStudent.get();

        if (!"ADMIN".equalsIgnoreCase(student.getRole())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Admin access only."));
        }

        return ResponseEntity.ok(Map.of(
                "message", "Admin access granted.",
                "studentId", student.getId(),
                "firstName", student.getFirstName(),
                "email", student.getEmail(),
                "role", student.getRole()
        ));
    }
}