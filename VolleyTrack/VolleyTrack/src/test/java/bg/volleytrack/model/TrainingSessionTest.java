package bg.volleytrack.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;

class TrainingSessionTest {

    @Test
    void rejectsIntensityAboveTen() {
        TrainingSession.Builder builder = TrainingSession.builder()
                .teamId(1)
                .coachId(1)
                .startsAt(LocalDateTime.of(2027, 1, 5, 18, 0))
                .durationMinutes(90)
                .intensity(11);

        assertThrows(IllegalArgumentException.class, builder::build);
    }
}
