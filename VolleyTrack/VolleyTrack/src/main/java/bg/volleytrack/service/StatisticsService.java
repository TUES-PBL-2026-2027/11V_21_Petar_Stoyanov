package bg.volleytrack.service;

import bg.volleytrack.model.*;
import bg.volleytrack.repository.*;
import bg.volleytrack.statistics.PerformanceStrategy;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StatisticsService {
    private final StatisticsRepository statistics;
    private final TrainingRepository trainings;
    private final PlayerRepository players;
    private final TrainingService trainingService;
    private final TeamService teamService;
    private final PlayerService playerService;
    private final PerformanceStrategy successRate;
    private final PerformanceStrategy efficiency;

    public StatisticsService(StatisticsRepository statistics, TrainingRepository trainings,
                             PlayerRepository players, TrainingService trainingService,
                             TeamService teamService, PlayerService playerService,
                             PerformanceStrategy successRate, PerformanceStrategy efficiency) {
        this.statistics = statistics;
        this.trainings = trainings;
        this.players = players;
        this.trainingService = trainingService;
        this.teamService = teamService;
        this.playerService = playerService;
        this.successRate = successRate;
        this.efficiency = efficiency;
    }

    /** The coach id in the argument is ignored: it always comes from the logged-in user. */
    public void record(User actor, PlayerStatistics s) {
        TrainingSession session = trainingService.view(actor, s.sessionId());
        if (actor.role() != Role.COACH) {
            throw new SecurityException("Only the squad's coach can record statistics");
        }
        teamService.view(actor, session.teamId());
        boolean attended = trainings.findAttendance(s.sessionId()).stream()
                .anyMatch(a -> a.playerId() == s.playerId()
                        && (a.status() == AttendanceStatus.PRESENT || a.status() == AttendanceStatus.LATE));
        if (!attended) {
            throw new IllegalArgumentException("Statistics need attendance marked PRESENT or LATE");
        }
        requireConsistent(s);
        statistics.save(new PlayerStatistics(s.sessionId(), s.playerId(), trainingService.coachId(actor),
                s.serves(), s.serveAces(), s.serveErrors(), s.attacks(), s.attackKills(),
                s.attackErrors(), s.blocks(), s.digs()));
    }

    private void requireConsistent(PlayerStatistics s) {
        for (int value : new int[]{s.serves(), s.serveAces(), s.serveErrors(), s.attacks(),
                s.attackKills(), s.attackErrors(), s.blocks(), s.digs()}) {
            if (value < 0) {
                throw new IllegalArgumentException("Statistics cannot be negative");
            }
        }
        if ((long) s.serveAces() + s.serveErrors() > s.serves()
                || (long) s.attackKills() + s.attackErrors() > s.attacks()) {
            throw new IllegalArgumentException("Successes and errors cannot be more than the attempts");
        }
    }

    /** Oldest first, which shows progress over time. */
    public List<StatisticsEntry> history(User actor, int playerId) {
        if (actor.role() == Role.PLAYER) {
            if (players.findByUserId(actor.id()).orElseThrow().id() != playerId) {
                throw new SecurityException("Players can only see their own data");
            }
            return statistics.findByPlayer(playerId);
        }
        if (actor.role() != Role.COACH) {
            throw new SecurityException("Only coaches and players see statistics");
        }
        List<Integer> visible = teamService.visibleTeams(actor, null, null, null).stream()
                .map(Team::id).toList();
        return statistics.findByPlayer(playerId).stream()
                .filter(entry -> visible.contains(entry.teamId()))
                .toList();
    }

    public PerformanceSummary summarize(List<StatisticsEntry> entries) {
        int serves = 0, aces = 0, serveErrors = 0, attacks = 0, kills = 0, attackErrors = 0;
        int blocks = 0, digs = 0;
        for (StatisticsEntry entry : entries) {
            PlayerStatistics s = entry.statistics();
            serves += s.serves();
            aces += s.serveAces();
            serveErrors += s.serveErrors();
            attacks += s.attacks();
            kills += s.attackKills();
            attackErrors += s.attackErrors();
            blocks += s.blocks();
            digs += s.digs();
        }
        return new PerformanceSummary(entries.size(),
                successRate.calculate(aces, serveErrors, serves),
                efficiency.calculate(aces, serveErrors, serves),
                successRate.calculate(kills, attackErrors, attacks),
                efficiency.calculate(kills, attackErrors, attacks),
                blocks, digs);
    }

    /** Summary of each current member, counting only this squad's sessions. */
    public Map<TeamMember, PerformanceSummary> teamSummary(User actor, int teamId) {
        if (actor.role() != Role.COACH) {
            throw new SecurityException("Only the squad's coach sees team statistics");
        }
        Map<TeamMember, PerformanceSummary> result = new LinkedHashMap<>();
        for (TeamMember member : playerService.roster(actor, teamId)) {
            result.put(member, summarize(statistics.findByPlayer(member.playerId()).stream()
                    .filter(entry -> entry.teamId() == teamId)
                    .toList()));
        }
        return result;
    }
}
