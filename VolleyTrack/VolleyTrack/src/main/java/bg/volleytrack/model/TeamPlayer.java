package bg.volleytrack.model;

import java.time.LocalDate;

public record TeamPlayer(int teamId, int playerId, Position position, int jerseyNumber,
                         LocalDate joinedOn, LocalDate leftOn) {
}
