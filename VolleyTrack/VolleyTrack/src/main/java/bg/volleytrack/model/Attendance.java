package bg.volleytrack.model;

public record Attendance(int sessionId, int playerId, AttendanceStatus status) {
}
