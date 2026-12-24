package CampusConnect.service;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import CampusConnect.student.Student;

@Service
public class PendingRegistrationService {

    private final ConcurrentHashMap<String, PendingData> pending =
            new ConcurrentHashMap<>();

    public void save(String email, Student student) {
        pending.put(email, new PendingData(
                student,
                LocalDateTime.now().plusMinutes(5)
        ));
    }

    public Student get(String email) {
        PendingData data = pending.get(email);

        if (data == null) {
            return null;
        }

        if (LocalDateTime.now().isAfter(data.expiryTime)) {
            pending.remove(email);
            return null;
        }

        return data.student;
    }

    public void remove(String email) {
        pending.remove(email);
    }

    private static class PendingData {
        private final Student student;
        private final LocalDateTime expiryTime;

        private PendingData(Student student, LocalDateTime expiryTime) {
            this.student = student;
            this.expiryTime = expiryTime;
        }
    }
}


//PendingRegistrationService.java — temporarily stores registration details.