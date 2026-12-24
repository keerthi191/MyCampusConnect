
package CampusConnect.controller;

import CampusConnect.student.Student;
import CampusConnect.student.StudentRepository;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/student")
public class StudentProfileController {

    private final StudentRepository studentRepository;

    public StudentProfileController(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    // Get logged-in student's profile
    @GetMapping("/profile")
    public ResponseEntity<?> getProfile(HttpSession session) {

        Long studentId = (Long) session.getAttribute("studentId");

        if (studentId == null) {
            return ResponseEntity.status(401).body(
                    Map.of("message", "Please login first.")
            );
        }

        Optional<Student> studentOptional =
                studentRepository.findById(studentId);

        if (studentOptional.isEmpty()) {
            return ResponseEntity.status(404).body(
                    Map.of("message", "Student not found.")
            );
        }

        Student student = studentOptional.get();

        return ResponseEntity.ok(Map.of(
                "id", student.getId(),
                "firstName", student.getFirstName(),
                "lastName", student.getLastName(),
                "email", student.getEmail(),
                "department", student.getDepartment() == null ? "" : student.getDepartment(),
                "year", student.getYear() == null ? "" : student.getYear(),
                "interests", student.getInterests() == null ? "" : student.getInterests()
        ));
    }

    // Update logged-in student's profile
    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(
            @RequestBody Map<String, String> request,
            HttpSession session) {

        Long studentId = (Long) session.getAttribute("studentId");

        if (studentId == null) {
            return ResponseEntity.status(401).body(
                    Map.of("message", "Please login first.")
            );
        }

        Optional<Student> studentOptional =
                studentRepository.findById(studentId);

        if (studentOptional.isEmpty()) {
            return ResponseEntity.status(404).body(
                    Map.of("message", "Student not found.")
            );
        }

        Student student = studentOptional.get();

        String firstName = request.get("firstName");
        String lastName = request.get("lastName");

        if (firstName == null || firstName.trim().isEmpty()
                || lastName == null || lastName.trim().isEmpty()) {

            return ResponseEntity.badRequest().body(
                    Map.of("message", "First name and last name are required.")
            );
        }

        student.setFirstName(firstName.trim());
        student.setLastName(lastName.trim());

        if (request.containsKey("department")) {
            student.setDepartment(request.get("department"));
        }

        if (request.containsKey("year")) {
            student.setYear(request.get("year"));
        }

        if (request.containsKey("interests")) {
            student.setInterests(request.get("interests"));
        }

        studentRepository.save(student);

        return ResponseEntity.ok(Map.of(
                "message", "Profile updated successfully.",
                "firstName", student.getFirstName(),
                "lastName", student.getLastName(),
                "department", student.getDepartment() == null ? "" : student.getDepartment(),
                "year", student.getYear() == null ? "" : student.getYear(),
                "interests", student.getInterests() == null ? "" : student.getInterests()
        ));
    }
}
