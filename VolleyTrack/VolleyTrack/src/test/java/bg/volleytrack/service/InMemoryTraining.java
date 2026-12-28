package bg.volleytrack.service;

import bg.volleytrack.model.*;
import bg.volleytrack.repository.StatisticsRepository;
import bg.volleytrack.repository.TrainingRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Replaces the training and statistics tables in tests. */
class InMemoryTraining implements TrainingRepository, StatisticsRepository {
    private final List<TrainingSession> sessions = new ArrayList<>();
    private final List<Attendance> attendance = new ArrayList<>();
    private final List<StatisticsEntry> entries = new ArrayList<>();

    public Optional<Integer> findCoachId(int userId) {
        return userId == 2 ? Optional.of(1) : Optional.empty();
    }

    public void create(TrainingSession s) {
        sessions.add(new TrainingSession(sessions.size() + 1, s.teamId(), s.coachId(), s.startsAt(),
                s.durationMinutes(), s.intensity()));
    }

    public Optional<TrainingSession> findById(int sessionId) {
        return sessions.stream().filter(s -> s.id() == sessionId).findFirst();
    }

    public List<TrainingSession> findByTeam(int teamId) {
        return sessions.stream().filter(s -> s.teamId() == teamId).toList();
    }

    public void addExercise(int sessionId, int exerciseId, int plannedDuration) {
    }

    public List<SessionExercise> findExercises(int sessionId) {
        return List.of();
    }

    public void saveAttendance(Attendance value) {
        attendance.removeIf(a -> a.sessionId() == value.sessionId() && a.playerId() == value.playerId());
        attendance.add(value);
    }

    public List<Attendance> findAttendance(int sessionId) {
        return attendance.stream().filter(a -> a.sessionId() == sessionId).toList();
    }

    public List<AttendanceEntry> findAttendanceByPlayer(int playerId) {
        return attendance.stream().filter(a -> a.playerId() == playerId)
                .map(a -> new AttendanceEntry(1, findById(a.sessionId()).orElseThrow().startsAt(), a))
                .toList();
    }

    public void save(PlayerStatistics s) {
        entries.add(new StatisticsEntry(1, findById(s.sessionId()).orElseThrow().startsAt(), s));
    }

    public boolean exists(int sessionId, int playerId) {
        return entries.stream().anyMatch(e -> e.statistics().sessionId() == sessionId
                && e.statistics().playerId() == playerId);
    }

    public List<StatisticsEntry> findByPlayer(int playerId) {
        return entries.stream().filter(e -> e.statistics().playerId() == playerId).toList();
    }
}
