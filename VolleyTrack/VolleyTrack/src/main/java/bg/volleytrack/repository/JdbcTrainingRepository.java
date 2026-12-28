package bg.volleytrack.repository;

import bg.volleytrack.database.ConnectionFactory;
import bg.volleytrack.model.*;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class JdbcTrainingRepository implements TrainingRepository {
    private static final String SESSIONS = "SELECT id, team_id, coach_id, starts_at, duration_minutes, "
            + "intensity FROM training_sessions ";

    private final JdbcSupport jdbc;

    public JdbcTrainingRepository(ConnectionFactory connections) {
        this.jdbc = new JdbcSupport(connections);
    }

    @Override
    public Optional<Integer> findCoachId(int userId) {
        return jdbc.query("SELECT id FROM coaches WHERE user_id = ?", row -> row.getInt("id"), userId)
                .stream().findFirst();
    }

    @Override
    public void create(TrainingSession session) {
        jdbc.update("INSERT INTO training_sessions (team_id, coach_id, starts_at, duration_minutes, intensity) "
                        + "VALUES (?, ?, ?, ?, ?)", "This session already exists",
                session.teamId(), session.coachId(), session.startsAt(),
                session.durationMinutes(), session.intensity());
    }

    @Override
    public Optional<TrainingSession> findById(int sessionId) {
        return jdbc.query(SESSIONS + "WHERE id = ?", this::session, sessionId).stream().findFirst();
    }

    @Override
    public List<TrainingSession> findByTeam(int teamId) {
        return jdbc.query(SESSIONS + "WHERE team_id = ? ORDER BY starts_at", this::session, teamId);
    }

    @Override
    public void addExercise(int sessionId, int exerciseId, int plannedDuration) {
        jdbc.update("""
                INSERT INTO session_exercises (session_id, sequence_number, exercise_id, planned_duration)
                SELECT ?, COALESCE(MAX(sequence_number), 0) + 1, ?, ?
                FROM session_exercises WHERE session_id = ?""",
                "Try adding the exercise again", sessionId, exerciseId, plannedDuration, sessionId);
    }

    @Override
    public List<SessionExercise> findExercises(int sessionId) {
        return jdbc.query("SELECT session_id, sequence_number, exercise_id, planned_duration "
                        + "FROM session_exercises WHERE session_id = ? ORDER BY sequence_number",
                row -> new SessionExercise(row.getInt(1), row.getInt(2), row.getInt(3), row.getInt(4)),
                sessionId);
    }

    @Override
    public void saveAttendance(Attendance attendance) {
        jdbc.update("""
                INSERT INTO attendance (session_id, player_id, status) VALUES (?, ?, ?)
                ON CONFLICT (session_id, player_id) DO UPDATE SET status = EXCLUDED.status""",
                "Attendance is already recorded",
                attendance.sessionId(), attendance.playerId(), attendance.status().name());
    }

    @Override
    public List<Attendance> findAttendance(int sessionId) {
        return jdbc.query("SELECT session_id, player_id, status FROM attendance WHERE session_id = ?",
                this::attendance, sessionId);
    }

    @Override
    public List<AttendanceEntry> findAttendanceByPlayer(int playerId) {
        return jdbc.query("""
                SELECT a.session_id, a.player_id, a.status, s.team_id, s.starts_at
                FROM attendance a JOIN training_sessions s ON s.id = a.session_id
                WHERE a.player_id = ? ORDER BY s.starts_at""",
                row -> new AttendanceEntry(row.getInt("team_id"),
                        row.getObject("starts_at", LocalDateTime.class), attendance(row)), playerId);
    }

    private Attendance attendance(ResultSet row) throws SQLException {
        return new Attendance(row.getInt("session_id"), row.getInt("player_id"),
                AttendanceStatus.valueOf(row.getString("status")));
    }

    private TrainingSession session(ResultSet row) throws SQLException {
        return TrainingSession.builder()
                .id(row.getInt("id"))
                .teamId(row.getInt("team_id"))
                .coachId(row.getInt("coach_id"))
                .startsAt(row.getObject("starts_at", LocalDateTime.class))
                .durationMinutes(row.getInt("duration_minutes"))
                .intensity(row.getInt("intensity"))
                .build();
    }
}
