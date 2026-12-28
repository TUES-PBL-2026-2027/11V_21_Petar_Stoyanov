package bg.volleytrack.service;

import bg.volleytrack.model.*;
import bg.volleytrack.repository.ExerciseRepository;

import java.util.List;

/** The exercise library is shared by all coaches. */
public class ExerciseService {
    private final ExerciseRepository exercises;

    public ExerciseService(ExerciseRepository exercises) {
        this.exercises = exercises;
    }

    public List<Exercise> all(User actor) {
        requireCoach(actor);
        return exercises.findAll();
    }

    public void create(User actor, String name, ExerciseCategory category, int difficulty, String description) {
        requireCoach(actor);
        validate(name, category, difficulty);
        exercises.create(name.strip(), category, difficulty, description);
    }

    public void update(User actor, Exercise exercise) {
        requireCoach(actor);
        validate(exercise.name(), exercise.category(), exercise.difficulty());
        exercises.update(exercise);
    }

    /** An exercise used in a session is kept by the database foreign key. */
    public void delete(User actor, int exerciseId) {
        requireCoach(actor);
        exercises.delete(exerciseId);
    }

    private void validate(String name, ExerciseCategory category, int difficulty) {
        if (name == null || name.isBlank() || name.strip().length() > 100) {
            throw new IllegalArgumentException("The exercise name must be 1 to 100 characters");
        }
        if (category == null || difficulty < 1 || difficulty > 5) {
            throw new IllegalArgumentException("Choose a category and a difficulty from 1 to 5");
        }
    }

    private void requireCoach(User actor) {
        if (actor.role() != Role.COACH) {
            throw new SecurityException("Only a coach can use the exercise library");
        }
    }
}
