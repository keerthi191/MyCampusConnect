
package CampusConnect.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import CampusConnect.student.Student;
import CampusConnect.student.StudentRepository;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(
            StudentRepository studentRepository,
            PasswordEncoder passwordEncoder) {

        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // REGISTER - NO OTP REQUIRED
    @PostMapping("/register")
    public ResponseEntity<?> registerStudent(
            @RequestBody Student student) {

        if (student.getFirstName() == null ||
                student.getFirstName().isBlank() ||
                student.getLastName() == null ||
                student.getLastName().isBlank() ||
                student.getEmail() == null ||
                student.getEmail().isBlank() ||
                student.getPassword() == null ||
                student.getPassword().length() < 8) {

            return ResponseEntity.badRequest().body(
                    Map.of("message",
                            "Enter valid details and a password of at least 8 characters.")
            );
        }

        String email = student.getEmail().trim().toLowerCase();

        if (studentRepository.existsByEmail(email)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    Map.of("message",
                            "This email is already registered.")
            );
        }

        student.setEmail(email);

        // Public registration can only create STUDENT accounts.
        student.setRole("STUDENT");

        // Encrypt password before saving.
        student.setPassword(
                passwordEncoder.encode(student.getPassword())
        );

        Student savedStudent = studentRepository.save(student);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                Map.of(
                        "message", "Registration successful! Please login.",
                        "studentId", savedStudent.getId(),
                        "firstName", savedStudent.getFirstName(),
                        "email", savedStudent.getEmail(),
                        "role", savedStudent.getRole()
                )
        );
    }

    // LOGIN
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody Map<String, String> credentials,
            HttpSession session) {

        String email = credentials.get("email");
        String password = credentials.get("password");

        if (email == null || password == null ||
                email.isBlank() || password.isBlank()) {

            return ResponseEntity.badRequest().body(
                    Map.of("message",
                            "Email and password are required.")
            );
        }

        email = email.trim().toLowerCase();

        Student student = studentRepository
                .findByEmail(email)
                .orElse(null);

        if (student == null ||
                !passwordEncoder.matches(
                        password, student.getPassword())) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of("message",
                            "Invalid email or password.")
            );
        }

        session.setAttribute("studentId", student.getId());

        return ResponseEntity.ok(
                Map.of(
                        "message", "Login successful!",
                        "studentId", student.getId(),
                        "firstName", student.getFirstName(),
                        "email", student.getEmail(),
                        "role", student.getRole()
                )
        );
    }

    // CHECK CURRENT LOGIN
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentStudent(
            HttpSession session) {

        Long studentId =
                (Long) session.getAttribute("studentId");

        if (studentId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of("message", "Please log in first.")
            );
        }

        Student student = studentRepository
                .findById(studentId)
                .orElse(null);

        if (student == null) {
            session.invalidate();

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of("message",
                            "Student account not found.")
            );
        }

        Map<String, Object> response = new HashMap<>();

        response.put("studentId", student.getId());
        response.put("firstName", student.getFirstName());
        response.put("lastName", student.getLastName());
        response.put("email", student.getEmail());
        response.put("department", student.getDepartment());
        response.put("year", student.getYear());
        response.put("role", student.getRole());

        return ResponseEntity.ok(response);
    }

    // LOGOUT
    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            HttpSession session) {

        session.invalidate();

        return ResponseEntity.ok(
                Map.of("message",
                        "Logged out successfully!")
        );
    }
}
