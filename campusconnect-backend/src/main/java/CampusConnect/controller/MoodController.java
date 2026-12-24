
package CampusConnect.controller;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import CampusConnect.mood.MoodEntry;
import CampusConnect.repository.MoodEntryRepository;
import CampusConnect.student.Student;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.Transactional;

@RestController
@RequestMapping("/api/moods")
@CrossOrigin(
    origins = {
        "http://127.0.0.1:5500",
        "https://mycampusconnect-eba0.netlify.app"
    },
    allowCredentials = "true"
)
public class MoodController {

    private final MoodEntryRepository moodRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public MoodController(MoodEntryRepository moodRepository) {
        this.moodRepository = moodRepository;
    }

    // GET: Retrieve all mood entries of the logged-in student
    @GetMapping
    public ResponseEntity<?> getMoods(HttpServletRequest request) {

        Long studentId = getLoggedInStudentId(request);

        if (studentId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please log in first."));
        }

        List<Map<String, Object>> moods =
                moodRepository.findByStudent_IdOrderByMoodDateDesc(studentId)
                .stream()
                .map(entry -> {
                    Map<String, Object> mood = new HashMap<>();
                    mood.put("date", entry.getMoodDate().toString());
                    mood.put("mood", entry.getMood());
                    return mood;
                })
                .toList();

        return ResponseEntity.ok(moods);
    }

    // POST: Save or update a mood entry
    @PostMapping
    @Transactional
    public ResponseEntity<?> saveMood(
            @RequestBody Map<String, String> requestBody,
            HttpServletRequest request) {

        Long studentId = getLoggedInStudentId(request);

        if (studentId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please log in first."));
        }

        String dateValue = requestBody.get("date");
        String moodValue = requestBody.get("mood");

        if (dateValue == null || moodValue == null
                || dateValue.isBlank() || moodValue.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Date and mood are required."));
        }

        LocalDate moodDate;

        try {
            moodDate = LocalDate.parse(dateValue);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid date format. Use YYYY-MM-DD."));
        }

        String moodName = moodValue.trim();

        if (moodName.length() > 30) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Mood name is too long."));
        }

        Student student = entityManager.find(Student.class, studentId);

        if (student == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Student not found."));
        }

        MoodEntry entry = moodRepository
                .findByStudent_IdAndMoodDate(studentId, moodDate)
                .orElseGet(() -> {
                    MoodEntry newEntry = new MoodEntry();
                    newEntry.setStudent(student);
                    newEntry.setMoodDate(moodDate);
                    return newEntry;
                });

        entry.setMood(moodName);
        moodRepository.save(entry);

        return ResponseEntity.ok(
                Map.of(
                    "message", "Mood saved successfully.",
                    "date", moodDate.toString(),
                    "mood", moodName
                )
        );
    }

    // Get the logged-in student's ID from the session
    private Long getLoggedInStudentId(HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (session == null) {
            return null;
        }

        Object studentId = session.getAttribute("studentId");

        if (studentId == null) {
            return null;
        }

        if (studentId instanceof Number) {
            return ((Number) studentId).longValue();
        }

        try {
            return Long.parseLong(studentId.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
