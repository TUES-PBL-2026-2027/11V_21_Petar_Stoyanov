package bg.volleytrack.model;

import java.time.LocalDate;

public record Player(int id, int userId, String firstName, String lastName,
                     LocalDate dateOfBirth, Gender gender) {
}
