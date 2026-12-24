
package CampusConnect.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import CampusConnect.mood.MoodEntry;

public interface MoodEntryRepository
        extends JpaRepository<MoodEntry, Long> {

    List<MoodEntry> findByStudent_IdOrderByMoodDateDesc(Long studentId);

    Optional<MoodEntry> findByStudent_IdAndMoodDate(
            Long studentId,
            LocalDate moodDate
    );
}
