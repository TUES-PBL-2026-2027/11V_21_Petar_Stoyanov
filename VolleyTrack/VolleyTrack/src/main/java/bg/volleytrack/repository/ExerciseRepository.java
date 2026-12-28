package bg.volleytrack.repository;

import bg.volleytrack.model.Exercise;
import bg.volleytrack.model.ExerciseCategory;

import java.util.List;

public interface ExerciseRepository {
    List<Exercise> findAll();

    void create(String name, ExerciseCategory category, int difficulty, String description);

    void update(Exercise exercise);

    void delete(int exerciseId);
}
