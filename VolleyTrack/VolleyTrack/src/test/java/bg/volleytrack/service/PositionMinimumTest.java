package bg.volleytrack.service;

import bg.volleytrack.model.Position;
import bg.volleytrack.model.TeamMember;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PositionMinimumTest {
    private final TeamService teams = new TeamService(new InMemorySquads());

    @Test
    void sevenPlayersInTheRightPositionsMeetTheMinimum() {
        List<TeamMember> members = new ArrayList<>();
        for (Position position : List.of(Position.SETTER, Position.OPPOSITE, Position.OUTSIDE_HITTER,
                Position.OUTSIDE_HITTER, Position.MIDDLE_BLOCKER, Position.MIDDLE_BLOCKER, Position.LIBERO)) {
            int number = members.size() + 1;
            members.add(new TeamMember(number, "Test", "Player", LocalDate.of(2000, 1, 1), position, number));
        }

        assertTrue(teams.positionGaps(members).isEmpty());
    }
}
