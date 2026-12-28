package bg.volleytrack.repository;

import bg.volleytrack.model.PlayerStatistics;
import bg.volleytrack.model.StatisticsEntry;

import java.util.List;

public interface StatisticsRepository {
    void save(PlayerStatistics statistics);

    boolean exists(int sessionId, int playerId);

    /** Ordered from the oldest session to the newest. */
    List<StatisticsEntry> findByPlayer(int playerId);
}
