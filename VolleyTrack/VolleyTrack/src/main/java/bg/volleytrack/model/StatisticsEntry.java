package bg.volleytrack.model;

import java.time.LocalDateTime;

/** Statistics of one player for one session, with the session's team and date. */
public record StatisticsEntry(int teamId, LocalDateTime startsAt, PlayerStatistics statistics) {
}
