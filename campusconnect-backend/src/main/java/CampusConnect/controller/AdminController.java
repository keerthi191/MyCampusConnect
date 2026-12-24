
package CampusConnect.controller;

import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import CampusConnect.student.Student;
import CampusConnect.student.StudentRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(
    origins = {
        "http://127.0.0.1:5500",
        "https://mycampusconnect-eba0.netlify.app"
    },
    allowCredentials = "true"
)
public class AdminController {

    private final StudentRepository studentRepository;

    public AdminController(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    // Check whether the currently logged-in user is an admin
    @GetMapping("/check")
    public ResponseEntity<?> checkAdmin(HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        // Check whether the user is logged in
        if (session == null ||
            session.getAttribute("studentId") == null) {

            return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(Map.of(
                    "authorized", false,
                    "message", "Please log in first."
                ));
        }

        // Get the logged-in student's ID
        Long studentId = Long.valueOf(
            session.getAttribute("studentId").toString()
        );

        Optional<Student> studentOptional =
            studentRepository.findById(studentId);

        if (studentOptional.isEmpty()) {
            return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(Map.of(
                    "authorized", false,
                    "message", "Student account not found."
                ));
        }

        Student student = studentOptional.get();

        // Allow only ADMIN accounts
        if (!"ADMIN".equalsIgnoreCase(student.getRole())) {

            return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(Map.of(
                    "authorized", false,
                    "message", "Access denied. Admin permission required."
                ));
        }

        return ResponseEntity.ok(
            Map.of(
                "authorized", true,
                "role", student.getRole(),
                "message", "Admin access granted."
            )
        );
    }
}
