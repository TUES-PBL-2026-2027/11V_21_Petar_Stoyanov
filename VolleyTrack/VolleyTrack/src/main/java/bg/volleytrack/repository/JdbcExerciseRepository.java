package bg.volleytrack.repository;

import bg.volleytrack.database.ConnectionFactory;
import bg.volleytrack.model.Exercise;
import bg.volleytrack.model.ExerciseCategory;

import java.util.List;

public class JdbcExerciseRepository implements ExerciseRepository {
    private static final String DUPLICATE = "An exercise with this name already exists";

    private final JdbcSupport jdbc;

    public JdbcExerciseRepository(ConnectionFactory connections) {
        this.jdbc = new JdbcSupport(connections);
    }

    @Override
    public List<Exercise> findAll() {
        return jdbc.query("SELECT id, name, category, difficulty, description FROM exercises ORDER BY name",
                row -> new Exercise(row.getInt("id"), row.getString("name"),
                        ExerciseCategory.valueOf(row.getString("category")),
                        row.getInt("difficulty"), row.getString("description")));
    }

    @Override
    public void create(String name, ExerciseCategory category, int difficulty, String description) {
        jdbc.update("INSERT INTO exercises (name, category, difficulty, description) VALUES (?, ?, ?, ?)",
                DUPLICATE, name, category.name(), difficulty, description);
    }

    @Override
    public void update(Exercise exercise) {
        jdbc.update("UPDATE exercises SET name = ?, category = ?, difficulty = ?, description = ? WHERE id = ?",
                DUPLICATE, exercise.name(), exercise.category().name(), exercise.difficulty(),
                exercise.description(), exercise.id());
    }

    @Override
    public void delete(int exerciseId) {
        jdbc.update("DELETE FROM exercises WHERE id = ?", "Cannot delete the exercise", exerciseId);
    }
}
