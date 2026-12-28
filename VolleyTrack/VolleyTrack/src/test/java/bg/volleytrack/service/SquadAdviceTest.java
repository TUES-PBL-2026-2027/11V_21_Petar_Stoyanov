package bg.volleytrack.service;

import bg.volleytrack.model.Position;
import bg.volleytrack.model.TeamMember;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SquadAdviceTest {
    private final TeamService teams = new TeamService(new InMemorySquads());

    @Test
    void thirteenPlayersWithoutTwoLiberosGetBothWarnings() {
        List<TeamMember> members = new ArrayList<>();
        for (int number = 1; number <= 13; number++) {
            members.add(new TeamMember(number, "Test", "Player", LocalDate.of(2000, 1, 1),
                    Position.SETTER, number));
        }

        assertEquals(2, teams.squadAdvice(members).size());
    }
}
