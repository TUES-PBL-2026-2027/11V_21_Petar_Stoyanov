package bg.volleytrack.repository;

import bg.volleytrack.database.ConnectionFactory;
import bg.volleytrack.model.PlayerStatistics;
import bg.volleytrack.model.StatisticsEntry;

import java.time.LocalDateTime;
import java.util.List;

public class JdbcStatisticsRepository implements StatisticsRepository {
    private final JdbcSupport jdbc;

    public JdbcStatisticsRepository(ConnectionFactory connections) {
        this.jdbc = new JdbcSupport(connections);
    }

    @Override
    public void save(PlayerStatistics s) {
        jdbc.update("""
                INSERT INTO player_statistics (session_id, player_id, recorded_by_coach_id, serves,
                    serve_aces, serve_errors, attacks, attack_kills, attack_errors, blocks, digs)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (session_id, player_id) DO UPDATE SET
                    recorded_by_coach_id = EXCLUDED.recorded_by_coach_id, serves = EXCLUDED.serves,
                    serve_aces = EXCLUDED.serve_aces, serve_errors = EXCLUDED.serve_errors,
                    attacks = EXCLUDED.attacks, attack_kills = EXCLUDED.attack_kills,
                    attack_errors = EXCLUDED.attack_errors, blocks = EXCLUDED.blocks, digs = EXCLUDED.digs""",
                "Statistics are already recorded",
                s.sessionId(), s.playerId(), s.recordedByCoachId(), s.serves(), s.serveAces(),
                s.serveErrors(), s.attacks(), s.attackKills(), s.attackErrors(), s.blocks(), s.digs());
    }

    @Override
    public boolean exists(int sessionId, int playerId) {
        return !jdbc.query("SELECT 1 FROM player_statistics WHERE session_id = ? AND player_id = ?",
                row -> true, sessionId, playerId).isEmpty();
    }

    @Override
    public List<StatisticsEntry> findByPlayer(int playerId) {
        return jdbc.query("""
                SELECT p.*, s.team_id, s.starts_at
                FROM player_statistics p JOIN training_sessions s ON s.id = p.session_id
                WHERE p.player_id = ? ORDER BY s.starts_at""",
                row -> new StatisticsEntry(row.getInt("team_id"),
                        row.getObject("starts_at", LocalDateTime.class),
                        new PlayerStatistics(row.getInt("session_id"), row.getInt("player_id"),
                                row.getInt("recorded_by_coach_id"), row.getInt("serves"),
                                row.getInt("serve_aces"), row.getInt("serve_errors"), row.getInt("attacks"),
                                row.getInt("attack_kills"), row.getInt("attack_errors"),
                                row.getInt("blocks"), row.getInt("digs"))),
                playerId);
    }
}
