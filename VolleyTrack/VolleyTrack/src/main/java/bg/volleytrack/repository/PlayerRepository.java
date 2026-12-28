package bg.volleytrack.repository;

import bg.volleytrack.model.Level;
import bg.volleytrack.model.Player;

import java.util.List;
import java.util.Optional;

public interface PlayerRepository {
    Optional<Player> findById(int playerId);

    Optional<Player> findByUserId(int userId);

    /** All players, or only current members of a squad with this level. */
    List<Player> findAll(Level level);
}
