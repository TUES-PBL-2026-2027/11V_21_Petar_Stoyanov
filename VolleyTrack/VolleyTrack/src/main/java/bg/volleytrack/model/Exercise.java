package bg.volleytrack.model;

public record Exercise(int id, String name, ExerciseCategory category,
                       int difficulty, String description) {
}
