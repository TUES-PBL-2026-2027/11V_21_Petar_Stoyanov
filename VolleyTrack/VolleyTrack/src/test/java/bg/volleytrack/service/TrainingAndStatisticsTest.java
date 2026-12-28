package bg.volleytrack.service;

import bg.volleytrack.model.*;
import bg.volleytrack.statistics.EfficiencyStrategy;
import bg.volleytrack.statistics.SuccessRateStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TrainingAndStatisticsTest {
    private final InMemorySquads squads = new InMemorySquads();
    private final InMemoryTraining data = new InMemoryTraining();
    private final TeamService teams = new TeamService(squads);
    private final PlayerService players = new PlayerService(squads.playerRepository(), squads, teams);
    private final TrainingService trainings =
            new TrainingService(data, data, squads, squads.playerRepository(), teams);
    private final StatisticsService statistics = new StatisticsService(data, data, squads.playerRepository(),
            trainings, teams, players, new SuccessRateStrategy(), new EfficiencyStrategy());

    private final User coach = new User(2, "coach@x.bg", "hash", Role.COACH);
    private final User player = new User(10, "ana@x.bg", "hash", Role.PLAYER);
    private final PlayerStatistics sample = new PlayerStatistics(1, 1, 0, 10, 3, 1, 8, 4, 2, 1, 5);

    @BeforeEach
    void squadWithOnePastSession() {
        players.addToTeam(coach, 1, 1, Position.SETTER, 7);
        trainings.create(coach, 1, LocalDateTime.now().minusDays(1), 90, 5);
    }

    @Test
    void statisticsNeedAttendance() {
        assertThrows(IllegalArgumentException.class, () -> statistics.record(coach, sample));

        trainings.recordAttendance(coach, 1, 1, AttendanceStatus.ABSENT);
        assertThrows(IllegalArgumentException.class, () -> statistics.record(coach, sample));
    }

    @Test
    void coachRecordsAndSummaryUsesBothStrategies() {
        trainings.recordAttendance(coach, 1, 1, AttendanceStatus.LATE);
        statistics.record(coach, sample);

        PerformanceSummary summary = statistics.summarize(statistics.history(coach, 1));

        assertEquals(30.0, summary.serveSuccess().orElseThrow());
        assertEquals(20.0, summary.serveEfficiency().orElseThrow());
        assertEquals(25.0, summary.attackEfficiency().orElseThrow());
    }

    @Test
    void playerCannotChangeAttendance() {
        assertThrows(SecurityException.class,
                () -> trainings.recordAttendance(player, 1, 1, AttendanceStatus.PRESENT));
    }

    @Test
    void playerSeesOnlyOwnStatistics() {
        assertThrows(SecurityException.class, () -> statistics.history(player, 2));
    }

    @Test
    void negativeStatisticsAreRejected() {
        trainings.recordAttendance(coach, 1, 1, AttendanceStatus.PRESENT);
        PlayerStatistics negative = new PlayerStatistics(1, 1, 0, 10, 0, 0, 8, 0, 0, -1, 0);

        assertThrows(IllegalArgumentException.class, () -> statistics.record(coach, negative));
    }

    @Test
    void acesAndErrorsCannotExceedServes() {
        trainings.recordAttendance(coach, 1, 1, AttendanceStatus.PRESENT);
        PlayerStatistics impossible = new PlayerStatistics(1, 1, 0, 3, 2, 2, 0, 0, 0, 0, 0);

        assertThrows(IllegalArgumentException.class, () -> statistics.record(coach, impossible));
    }

    @Test
    void playerCannotRecordStatistics() {
        assertThrows(SecurityException.class, () -> statistics.record(player, sample));
    }

    @Test
    void jerseyNumberMustBeInRange() {
        assertThrows(IllegalArgumentException.class,
                () -> players.updateMember(coach, 1, 1, Position.SETTER, 100));
    }

    @Test
    void playerCannotJoinTheSameSquadTwice() {
        assertThrows(IllegalArgumentException.class,
                () -> players.addToTeam(coach, 1, 1, Position.SETTER, 8));
    }
}
