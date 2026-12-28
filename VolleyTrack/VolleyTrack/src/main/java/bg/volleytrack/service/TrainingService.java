package bg.volleytrack.service;

import bg.volleytrack.model.*;
import bg.volleytrack.repository.*;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

public class TrainingService {
    private final TrainingRepository trainings;
    private final StatisticsRepository statistics;
    private final TeamRepository teams;
    private final PlayerRepository players;
    private final TeamService teamService;

    public TrainingService(TrainingRepository trainings, StatisticsRepository statistics,
                           TeamRepository teams, PlayerRepository players, TeamService teamService) {
        this.trainings = trainings;
        this.statistics = statistics;
        this.teams = teams;
        this.players = players;
        this.teamService = teamService;
    }

    public void create(User actor, int teamId, LocalDateTime startsAt, int durationMinutes, int intensity) {
        Team team = requireCoachOf(actor, teamId);
        if (!team.active()) {
            throw new IllegalArgumentException("This squad is not active");
        }
        trainings.create(TrainingSession.builder()
                .teamId(teamId)
                .coachId(coachId(actor))
                .startsAt(startsAt)
                .durationMinutes(durationMinutes)
                .intensity(intensity)
                .build());
    }

    /** Returns the session only if the user may see its squad. */
    public TrainingSession view(User actor, int sessionId) {
        TrainingSession session = trainings.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("No such training session"));
        teamService.view(actor, session.teamId());
        return session;
    }

    public List<TrainingSession> sessions(User actor, int teamId) {
        teamService.view(actor, teamId);
        return trainings.findByTeam(teamId);
    }

    /** Future sessions of all squads of this user. */
    public List<TrainingSession> upcoming(User actor) {
        LocalDateTime now = LocalDateTime.now();
        return teamService.visibleTeams(actor, null, null, null).stream()
                .flatMap(team -> trainings.findByTeam(team.id()).stream())
                .filter(session -> session.startsAt().isAfter(now))
                .sorted(Comparator.comparing(TrainingSession::startsAt))
                .toList();
    }

    public void addExercise(User actor, int sessionId, int exerciseId, int plannedDuration) {
        TrainingSession session = view(actor, sessionId);
        requireCoachOf(actor, session.teamId());
        if (plannedDuration <= 0 || plannedDuration > session.durationMinutes()) {
            throw new IllegalArgumentException("The exercise must fit in the session");
        }
        trainings.addExercise(sessionId, exerciseId, plannedDuration);
    }

    public List<SessionExercise> exercises(User actor, int sessionId) {
        view(actor, sessionId);
        return trainings.findExercises(sessionId);
    }

    /** Saved attendance of a session, by player id. Only for the squad's coach. */
    public java.util.Map<Integer, AttendanceStatus> attendance(User actor, int sessionId) {
        TrainingSession session = view(actor, sessionId);
        requireCoachOf(actor, session.teamId());
        return trainings.findAttendance(sessionId).stream().collect(java.util.stream.Collectors
                .toMap(Attendance::playerId, Attendance::status));
    }

    public void recordAttendance(User actor, int sessionId, int playerId, AttendanceStatus status) {
        TrainingSession session = view(actor, sessionId);
        requireCoachOf(actor, session.teamId());
        if (status == null) {
            throw new IllegalArgumentException("Choose a status");
        }
        if (session.startsAt().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("The session has not started yet");
        }
        if (teams.findMembers(session.teamId()).stream().noneMatch(member -> member.playerId() == playerId)) {
            throw new IllegalArgumentException("The player is not in this squad");
        }
        boolean attended = status == AttendanceStatus.PRESENT || status == AttendanceStatus.LATE;
        if (!attended && statistics.exists(sessionId, playerId)) {
            throw new IllegalArgumentException("This player already has statistics for the session");
        }
        trainings.saveAttendance(new Attendance(sessionId, playerId, status));
    }

    /** Players see their own history. Coaches see only the sessions of their squads. */
    public List<AttendanceEntry> attendanceHistory(User actor, int playerId) {
        List<Integer> visible = teamService.visibleTeams(actor, null, null, null).stream()
                .map(Team::id).toList();
        if (actor.role() == Role.PLAYER) {
            if (players.findByUserId(actor.id()).orElseThrow().id() != playerId) {
                throw new SecurityException("Players can only see their own data");
            }
            return trainings.findAttendanceByPlayer(playerId);
        }
        if (actor.role() != Role.COACH) {
            throw new SecurityException("Only coaches and players see attendance");
        }
        return trainings.findAttendanceByPlayer(playerId).stream()
                .filter(entry -> visible.contains(entry.teamId()))
                .toList();
    }

    int coachId(User actor) {
        return trainings.findCoachId(actor.id())
                .orElseThrow(() -> new SecurityException("Only a coach can do this"));
    }

    private Team requireCoachOf(User actor, int teamId) {
        if (actor.role() != Role.COACH) {
            throw new SecurityException("Only the squad's coach can do this");
        }
        return teamService.view(actor, teamId);
    }
}
