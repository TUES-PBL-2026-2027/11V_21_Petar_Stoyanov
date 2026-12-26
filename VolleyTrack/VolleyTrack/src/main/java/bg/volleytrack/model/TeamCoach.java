package bg.volleytrack.model;

import java.time.LocalDate;

public record TeamCoach(int teamId, int coachId, LocalDate assignedFrom, LocalDate assignedUntil) {
}
