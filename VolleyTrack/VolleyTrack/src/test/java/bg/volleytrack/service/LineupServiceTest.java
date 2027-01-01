package bg.volleytrack.service;

import bg.volleytrack.model.Lineup;
import bg.volleytrack.model.Position;
import bg.volleytrack.model.TeamMember;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    @Test
    void setterOppositeAnotherPositionGivesAWarning() {
        List<TeamMember> squad = List.of(member(1, Position.SETTER), member(4, Position.MIDDLE_BLOCKER));

        assertEquals(1, service.warnings(lineup, squad).size());
    }

    private TeamMember member(int id, Position position) {
        return new TeamMember(id, "Test", "Player", LocalDate.of(2000, 1, 1), position, id);
    }

    @Test
    void suggestedLineupPutsTheSetterOppositeTheOpposite() {
        List<TeamMember> squad = List.of(member(1, Position.MIDDLE_BLOCKER), member(2, Position.OPPOSITE),
                member(3, Position.SETTER), member(4, Position.OUTSIDE_HITTER),
                member(5, Position.OUTSIDE_HITTER), member(6, Position.MIDDLE_BLOCKER));

        Lineup suggested = service.suggest(squad, 0);

        assertEquals(3, suggested.playerByZone().get(1));
        assertEquals(2, suggested.playerByZone().get(4));
    }
}
