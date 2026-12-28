package bg.volleytrack.repository;

import bg.volleytrack.database.ConnectionFactory;
import bg.volleytrack.model.Gender;
import bg.volleytrack.model.Level;
import bg.volleytrack.model.Player;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class JdbcPlayerRepository implements PlayerRepository {
    private static final String SELECT = "SELECT p.id, p.user_id, p.first_name, p.last_name, "
            + "p.date_of_birth, p.gender FROM players p ";

    private final JdbcSupport jdbc;

    public JdbcPlayerRepository(ConnectionFactory connections) {
        this.jdbc = new JdbcSupport(connections);
    }

    @Override
    public Optional<Player> findById(int playerId) {
        return jdbc.query(SELECT + "WHERE p.id = ?", this::player, playerId).stream().findFirst();
    }

    @Override
    public Optional<Player> findByUserId(int userId) {
        return jdbc.query(SELECT + "WHERE p.user_id = ?", this::player, userId).stream().findFirst();
    }

    @Override
    public List<Player> findAll(Level level) {
        if (level == null) {
            return jdbc.query(SELECT + "ORDER BY p.last_name, p.first_name", this::player);
        }
        return jdbc.query(SELECT + """
                WHERE EXISTS (SELECT 1 FROM team_players tp JOIN teams t ON t.id = tp.team_id
                              WHERE tp.player_id = p.id AND tp.left_on IS NULL AND t.level = ?)
                ORDER BY p.last_name, p.first_name""", this::player, level.name());
    }

    private Player player(ResultSet row) throws SQLException {
        return new Player(row.getInt("id"), row.getInt("user_id"), row.getString("first_name"),
                row.getString("last_name"), row.getObject("date_of_birth", LocalDate.class),
                Gender.valueOf(row.getString("gender")));
    }
}
