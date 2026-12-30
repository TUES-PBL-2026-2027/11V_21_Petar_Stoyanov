package bg.volleytrack.repository;

import bg.volleytrack.database.ConnectionFactory;
import bg.volleytrack.model.Match;
import bg.volleytrack.model.MatchEntry;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class JdbcMatchRepository implements MatchRepository {
    private static final String SELECT = "SELECT id, team_id, opponent, starts_at, home, status FROM matches ";
    private static final String[] STATS = {"serves", "serve_aces", "serve_errors", "attacks",
            "attack_kills", "attack_errors", "blocks", "digs"};

    private final JdbcSupport jdbc;

    public JdbcMatchRepository(ConnectionFactory connections) {
        this.jdbc = new JdbcSupport(connections);
    }

    public List<Match> findByTeam(int teamId) {
        return jdbc.query(SELECT + "WHERE team_id = ? ORDER BY starts_at", this::match, teamId);
    }

    public Optional<Match> findById(int matchId) {
        return jdbc.query(SELECT + "WHERE id = ?", this::match, matchId).stream().findFirst();
    }

    public void create(int teamId, String opponent, LocalDateTime startsAt, boolean home) {
        jdbc.update("INSERT INTO matches (team_id, opponent, starts_at, home) VALUES (?, ?, ?, ?)",
                "The match already exists", teamId, opponent, startsAt, home);
    }

    public void postpone(int matchId, LocalDateTime startsAt) {
        jdbc.update("UPDATE matches SET starts_at = ?, status = 'POSTPONED' WHERE id = ?",
                "Cannot postpone", startsAt, matchId);
    }

    /** One statement, so the status and the sets are saved together. */
    public void saveResult(int matchId, String status, List<int[]> sets) {
        List<Object> values = new ArrayList<>(List.of(status, matchId));
        for (int i = 0; i < sets.size(); i++) {
            Collections.addAll(values, matchId, i + 1, sets.get(i)[0], sets.get(i)[1]);
        }
        jdbc.update("WITH done AS (UPDATE matches SET status = ? WHERE id = ?) "
                        + "INSERT INTO match_sets (match_id, set_number, our_points, their_points) VALUES "
                        + String.join(", ", Collections.nCopies(sets.size(), "(?, ?, ?, ?)")),
                "The result is already saved", values.toArray());
    }

    public List<int[]> findSets(int matchId) {
        return jdbc.query("SELECT our_points, their_points FROM match_sets WHERE match_id = ? "
                        + "ORDER BY set_number", row -> new int[]{row.getInt(1), row.getInt(2)}, matchId);
    }

    public List<MatchEntry> findEntries(int matchId) {
        return jdbc.query("SELECT * FROM match_players WHERE match_id = ?", row -> {
            int[] stats = new int[STATS.length];
            for (int i = 0; i < STATS.length; i++) {
                stats[i] = row.getInt(STATS[i]);
            }
            row.getInt("serves");
            return new MatchEntry(row.getInt("player_id"), row.getString("availability"),
                    row.getBoolean("selected"), row.wasNull() ? null : stats);
        }, matchId);
    }

    public void saveEntry(int matchId, MatchEntry entry) {
        List<Object> values = new ArrayList<>(List.of(matchId, entry.playerId(),
                entry.availability(), entry.selected()));
        for (int i = 0; i < STATS.length; i++) {
            values.add(entry.stats() == null ? null : entry.stats()[i]);
        }
        StringBuilder updates = new StringBuilder("availability = EXCLUDED.availability, selected = EXCLUDED.selected");
        for (String column : STATS) {
            updates.append(", ").append(column).append(" = EXCLUDED.").append(column);
        }
        jdbc.update("INSERT INTO match_players (match_id, player_id, availability, selected, "
                        + String.join(", ", STATS) + ") VALUES (" + "?, ".repeat(STATS.length + 3) + "?) "
                        + "ON CONFLICT (match_id, player_id) DO UPDATE SET " + updates,
                "Please try again", values.toArray());
    }

    private Match match(ResultSet row) throws SQLException {
        return new Match(row.getInt("id"), row.getInt("team_id"), row.getString("opponent"),
                row.getObject("starts_at", LocalDateTime.class), row.getBoolean("home"), row.getString("status"));
    }
}
