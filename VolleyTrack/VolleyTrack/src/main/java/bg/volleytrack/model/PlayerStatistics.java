package bg.volleytrack.model;

public record PlayerStatistics(int sessionId, int playerId, int recordedByCoachId,
                               int serves, int serveAces, int serveErrors,
                               int attacks, int attackKills, int attackErrors,
                               int blocks, int digs) {
}
