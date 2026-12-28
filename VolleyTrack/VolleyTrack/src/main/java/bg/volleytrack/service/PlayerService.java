package bg.volleytrack.service;

import bg.volleytrack.model.*;
import bg.volleytrack.repository.PlayerRepository;
import bg.volleytrack.repository.TeamRepository;

import java.time.LocalDate;
import java.util.List;

public class PlayerService {
    public static final int MIN_JERSEY_NUMBER = 1;
    public static final int MAX_JERSEY_NUMBER = 99;

    private final PlayerRepository players;
    private final TeamRepository teams;
    private final TeamService teamService;

    public PlayerService(PlayerRepository players, TeamRepository teams, TeamService teamService) {
        this.players = players;
        this.teams = teams;
        this.teamService = teamService;
    }

    /** Coaches and admins can search players. A null filter means "any". */
    public List<Player> search(User actor, Gender gender, AgeGroup ageGroup, Level level) {
        if (actor.role() == Role.PLAYER) {
            throw new SecurityException("Players can only see their own data");
        }
        return players.findAll(level).stream()
                .filter(player -> gender == null || player.gender() == gender)
                .filter(player -> ageGroup == null
                        || ageGroup.accepts(player.dateOfBirth(), LocalDate.now()))
                .toList();
    }

    /** A player gets only their own row of the squad list. */
    public List<TeamMember> roster(User actor, int teamId) {
        teamService.view(actor, teamId);
        List<TeamMember> members = teams.findMembers(teamId);
        if (actor.role() != Role.PLAYER) {
            return members;
        }
        int ownId = players.findByUserId(actor.id()).orElseThrow().id();
        return members.stream().filter(member -> member.playerId() == ownId).toList();
    }

    /** Players who may join this squad and are not in it yet. */
    public List<Player> candidates(User actor, int teamId) {
        Team team = requireCoachOf(actor, teamId);
        List<TeamMember> members = teams.findMembers(teamId);
        return players.findAll(null).stream()
                .filter(player -> isEligible(team, player))
                .filter(player -> members.stream().noneMatch(member -> member.playerId() == player.id()))
                .toList();
    }

    public void addToTeam(User actor, int teamId, int playerId, Position position, int jerseyNumber) {
        Team team = requireCoachOf(actor, teamId);
        if (!team.active()) {
            throw new IllegalArgumentException("This squad is not active");
        }
        Player player = players.findById(playerId)
                .orElseThrow(() -> new IllegalArgumentException("Choose a player"));
        if (!isEligible(team, player)) {
            throw new IllegalArgumentException("This player's gender or age does not fit the squad");
        }
        if (teams.findMembers(teamId).stream().anyMatch(member -> member.playerId() == playerId)) {
            throw new IllegalArgumentException("The player is already in this squad");
        }
        requireFreeJersey(teamId, playerId, jerseyNumber);
        teams.addMember(teamId, playerId, position, jerseyNumber);
    }

    public void updateMember(User actor, int teamId, int playerId, Position position, int jerseyNumber) {
        requireCoachOf(actor, teamId);
        requireFreeJersey(teamId, playerId, jerseyNumber);
        teams.updateMember(teamId, playerId, position, jerseyNumber);
    }

    /** The player profile id of the logged-in player. */
    public int ownId(User actor) {
        return players.findByUserId(actor.id())
                .orElseThrow(() -> new SecurityException("Only players have a player profile")).id();
    }

    public void removeFromTeam(User actor, int teamId, int playerId) {
        requireCoachOf(actor, teamId);
        teams.removeMember(teamId, playerId);
    }

    /** The number must be valid and not worn by another current member. */
    private void requireFreeJersey(int teamId, int playerId, int jerseyNumber) {
        if (jerseyNumber < MIN_JERSEY_NUMBER || jerseyNumber > MAX_JERSEY_NUMBER) {
            throw new IllegalArgumentException("The jersey number must be between "
                    + MIN_JERSEY_NUMBER + " and " + MAX_JERSEY_NUMBER);
        }
        boolean taken = teams.findMembers(teamId).stream()
                .anyMatch(member -> member.playerId() != playerId && member.jerseyNumber() == jerseyNumber);
        if (taken) {
            throw new IllegalArgumentException("This jersey number is taken");
        }
    }

    private boolean isEligible(Team team, Player player) {
        boolean genderFits = team.gender() == Gender.MIXED || team.gender() == player.gender();
        boolean ageFits = team.ageGroup() == null
                || team.ageGroup().accepts(player.dateOfBirth(), LocalDate.now());
        return genderFits && ageFits;
    }

    private Team requireCoachOf(User actor, int teamId) {
        if (actor.role() != Role.COACH) {
            throw new SecurityException("Only the squad's coach can do this");
        }
        return teamService.view(actor, teamId);
    }
}
