package bg.volleytrack.model;

import java.util.Map;

/**
 * Starting players by court zone (1 to 6). The libero comes on for the starter replacedId.
 * An id of 0 means not chosen.
 */
public record Lineup(Map<Integer, Integer> playerByZone, int captainId, int liberoId, int replacedId) {
    public Lineup(Map<Integer, Integer> playerByZone, int captainId) {
        this(playerByZone, captainId, 0, 0);
    }
}
