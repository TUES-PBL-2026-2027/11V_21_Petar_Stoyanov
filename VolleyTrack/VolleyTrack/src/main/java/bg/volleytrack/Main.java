package bg.volleytrack;

import bg.volleytrack.repository.JdbcMatchRepository;
import bg.volleytrack.service.MatchService;
import bg.volleytrack.web.MatchPages;
import bg.volleytrack.database.ConnectionFactory;
import bg.volleytrack.repository.JdbcExerciseRepository;
import bg.volleytrack.repository.JdbcPlayerRepository;
import bg.volleytrack.repository.JdbcStatisticsRepository;
import bg.volleytrack.repository.JdbcTrainingRepository;
import bg.volleytrack.repository.JdbcTeamRepository;
import bg.volleytrack.repository.JdbcUserRepository;
import bg.volleytrack.service.AuthenticationService;
import bg.volleytrack.service.PlayerService;
import bg.volleytrack.service.ExerciseService;
import bg.volleytrack.service.StatisticsService;
import bg.volleytrack.service.TeamService;
import bg.volleytrack.service.TrainingService;
import bg.volleytrack.statistics.EfficiencyStrategy;
import bg.volleytrack.statistics.SuccessRateStrategy;
import bg.volleytrack.web.WebServer;

import java.io.IOException;
import java.nio.charset.Charset;
import java.util.Scanner;

public class Main {
    private static final int PORT = 8080;

    public static void main(String[] args) throws IOException {
        var connections = new ConnectionFactory();
        var users = new JdbcUserRepository(connections);
        var authentication = new AuthenticationService(users);

        if (!authentication.hasAdmin()) {
            createAdmin(authentication);
        }

        var teamRepository = new JdbcTeamRepository(connections);
        var teams = new TeamService(teamRepository);
        var playerRepository = new JdbcPlayerRepository(connections);
        var players = new PlayerService(playerRepository, teamRepository, teams);
        var trainingRepository = new JdbcTrainingRepository(connections);
        var statisticsRepository = new JdbcStatisticsRepository(connections);
        var trainings = new TrainingService(trainingRepository, statisticsRepository, teamRepository,
                playerRepository, teams);
        var statistics = new StatisticsService(statisticsRepository, trainingRepository, playerRepository,
                trainings, teams, players, new SuccessRateStrategy(), new EfficiencyStrategy());
        var exercises = new ExerciseService(new JdbcExerciseRepository(connections));
        var matchRepository = new JdbcMatchRepository(connections);
        var matches = new MatchService(matchRepository, teamRepository,
                new bg.volleytrack.repository.JdbcPlayerRepository(connections), teams);
        new WebServer(new MatchPages(matches, teams,
                new bg.volleytrack.web.LineupPages(new bg.volleytrack.service.LineupService(matchRepository, matches))), authentication, teams, players, trainings, exercises, statistics).start(PORT);
        System.out.println("VolleyTrack is running at http://localhost:" + PORT);
    }

    private static void createAdmin(AuthenticationService authentication) {
        Scanner input = new Scanner(System.in, Charset.defaultCharset());
        System.out.println("No admin yet. Create one now.");
        while (true) {
            System.out.print("Admin email: ");
            String email = input.nextLine();
            System.out.print("Admin password (at least 8 characters, visible while typing): ");
            String password = input.nextLine();
            try {
                authentication.createFirstAdmin(email, password);
                System.out.println("Admin created.");
                return;
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            }
        }
    }
}
