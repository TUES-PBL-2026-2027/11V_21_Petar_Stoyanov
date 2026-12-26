package bg.volleytrack.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgeGroupTest {
    private final LocalDate today = LocalDate.of(2026, 12, 24);

    @Test
    void youngerPlayerCanPlayUp() {
        assertTrue(AgeGroup.U20.accepts(LocalDate.of(2009, 5, 1), today));
    }

    @Test
    void olderPlayerCannotPlayDown() {
        assertFalse(AgeGroup.U16.accepts(LocalDate.of(2009, 5, 1), today));
    }
}
