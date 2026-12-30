package bg.volleytrack.model;

import java.time.LocalDateTime;

public record Match(int id, int teamId, String opponent, LocalDateTime startsAt, boolean home, String status) {
    public boolean isOpen() {
        return status.equals("SCHEDULED") || status.equals("POSTPONED");
    }
}
