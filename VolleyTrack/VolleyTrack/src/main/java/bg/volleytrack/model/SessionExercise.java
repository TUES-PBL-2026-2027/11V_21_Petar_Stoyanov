package bg.volleytrack.model;

public record SessionExercise(int sessionId, int sequenceNumber,
                              int exerciseId, int plannedDuration) {
}
