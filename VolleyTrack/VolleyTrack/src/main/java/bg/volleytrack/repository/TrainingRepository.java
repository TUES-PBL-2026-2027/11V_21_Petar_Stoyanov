package bg.volleytrack.repository;

import bg.volleytrack.model.*;

import java.util.List;
import java.util.Optional;

public interface TrainingRepository {
    Optional<Integer> findCoachId(int userId);

    void create(TrainingSession session);

    Optional<TrainingSession> findById(int sessionId);

    List<TrainingSession> findByTeam(int teamId);

    void addExercise(int sessionId, int exerciseId, int plannedDuration);

    List<SessionExercise> findExercises(int sessionId);

    void saveAttendance(Attendance attendance);

    List<Attendance> findAttendance(int sessionId);

    List<AttendanceEntry> findAttendanceByPlayer(int playerId);
}
