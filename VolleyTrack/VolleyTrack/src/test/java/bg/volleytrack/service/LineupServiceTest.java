package bg.volleytrack.service;

import bg.volleytrack.model.Lineup;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertThrows;

class LineupServiceTest {
    private final LineupService service = new LineupService(null, null);
    private final Lineup lineup = new Lineup(Map.of(1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6), 1);
    private final Set<Integer> picked = Set.of(1, 2, 3, 4, 5, 6, 7);

    @Test
    void liberoCannotStart() {
        assertThrows(IllegalArgumentException.class, () -> service.validate(lineup, picked, Set.of(6)));
    }

    @Test
    void startersMustBeInTheMatchSquad() {
        assertThrows(IllegalArgumentException.class,
                () -> service.validate(lineup, Set.of(1, 2, 3, 4, 5), Set.of()));
    }
}
