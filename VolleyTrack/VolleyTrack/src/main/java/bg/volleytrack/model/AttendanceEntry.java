package bg.volleytrack.model;

import java.time.LocalDateTime;

public record AttendanceEntry(int teamId, LocalDateTime startsAt, Attendance attendance) {
}
