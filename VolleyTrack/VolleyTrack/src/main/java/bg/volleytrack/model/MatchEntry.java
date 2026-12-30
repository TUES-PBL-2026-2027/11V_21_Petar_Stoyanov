package bg.volleytrack.model;

/** A player's availability, selection and statistics for one match. stats is null if not played. */
public record MatchEntry(int playerId, String availability, boolean selected, int[] stats) {
}
