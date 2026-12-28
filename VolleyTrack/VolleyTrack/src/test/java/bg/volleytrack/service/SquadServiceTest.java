package bg.volleytrack.service;

import bg.volleytrack.model.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SquadServiceTest {
    private final InMemorySquads data = new InMemorySquads();
    private final TeamService teams = new TeamService(data);
    private final PlayerService players = new PlayerService(data.playerRepository(), data, teams);

    private final User admin = new User(1, "admin@x.bg", "hash", Role.ADMIN);
    private final User coach = new User(2, "coach@x.bg", "hash", Role.COACH);

    @Test
    void coachAddsAnEligiblePlayer() {
        players.addToTeam(coach, 1, 1, Position.SETTER, 7);

        assertEquals(1, players.roster(coach, 1).size());
    }

    @Test
    void genderMustMatchTheSquad() {
        assertThrows(IllegalArgumentException.class,
                () -> players.addToTeam(coach, 1, 2, Position.SETTER, 7));
    }

    @Test
    void coachCannotManageAnotherSquad() {
        assertThrows(SecurityException.class,
                () -> players.addToTeam(coach, 2, 2, Position.SETTER, 7));
    }

    @Test
    void competitiveSquadCannotBeMixed() {
        assertThrows(IllegalArgumentException.class,
                () -> teams.create(admin, "Mixed", Gender.MIXED, null, Level.COMPETITIVE));
    }
}
