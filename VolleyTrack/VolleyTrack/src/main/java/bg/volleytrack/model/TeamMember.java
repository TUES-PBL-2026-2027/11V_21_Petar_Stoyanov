package bg.volleytrack.model;

import java.time.LocalDate;

/** A current member of a squad. position may be null, for example for beginners. */
public record TeamMember(int playerId, String firstName, String lastName, LocalDate dateOfBirth,
                         Position position, int jerseyNumber) {
}
