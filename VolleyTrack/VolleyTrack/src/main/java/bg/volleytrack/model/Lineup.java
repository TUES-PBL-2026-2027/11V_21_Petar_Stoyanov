package bg.volleytrack.model;

import java.util.Map;

/** Starting players by court zone (1 to 6). captainId is 0 when not chosen. */
public record Lineup(Map<Integer, Integer> playerByZone, int captainId) {
}
