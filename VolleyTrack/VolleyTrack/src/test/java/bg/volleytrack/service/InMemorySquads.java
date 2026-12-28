package bg.volleytrack.service;

import bg.volleytrack.model.*;
import bg.volleytrack.repository.PlayerRepository;
import bg.volleytrack.repository.TeamRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Replaces the database in tests. The coach with user id 2 coaches team 1. */
class InMemorySquads implements TeamRepository {
    final List<Team> teams = new ArrayList<>(List.of(
            new Team(1, "Women seniors", Gender.WOMEN, AgeGroup.SENIOR, Level.COMPETITIVE, true),
            new Team(2, "Men U16", Gender.MEN, AgeGroup.U16, Level.COMPETITIVE, true)));
    final List<Player> players = List.of(
            new Player(1, 10, "Ana", "Koleva", LocalDate.of(2000, 1, 1), Gender.WOMEN),
            new Player(2, 11, "Ivan", "Petrov", LocalDate.of(2000, 1, 1), Gender.MEN));
    private final List<TeamMember> members = new ArrayList<>();

    public List<Team> findAll() {
        return teams;
    }

    public Optional<Team> findById(int teamId) {
        return teams.stream().filter(team -> team.id() == teamId).findFirst();
    }

    public List<Team> findByCoachUser(int userId) {
        return userId == 2 ? List.of(teams.get(0)) : List.of();
    }

    public List<Team> findByPlayerUser(int userId) {
        return List.of();
    }

    public void create(String name, Gender gender, AgeGroup ageGroup, Level level) {
        teams.add(new Team(teams.size() + 1, name, gender, ageGroup, level, true));
    }

    public List<Coach> findCoaches() {
        return List.of(new Coach(1, 2, "Maria", "Ivanova"));
    }

    public void assignCoach(int teamId, int coachId) {
    }

    public List<TeamMember> findMembers(int teamId) {
        return teamId == 1 ? members : List.of();
    }

    public void addMember(int teamId, int playerId, Position position, int jerseyNumber) {
        Player player = findById2(playerId);
        members.add(new TeamMember(playerId, player.firstName(), player.lastName(),
                player.dateOfBirth(), position, jerseyNumber));
    }

    public void activate(int teamId) {
        setActive(teamId, true);
    }

    private void setActive(int teamId, boolean active) {
        teams.replaceAll(t -> t.id() != teamId ? t
                : new Team(t.id(), t.name(), t.gender(), t.ageGroup(), t.level(), active));
    }

    public void deactivate(int teamId) {
    }

    public void unassignCoach(int teamId, int coachId) {
    }

    public void updateMember(int teamId, int playerId, Position position, int jerseyNumber) {
        removeMember(teamId, playerId);
        addMember(teamId, playerId, position, jerseyNumber);
    }

    public void removeMember(int teamId, int playerId) {
        members.removeIf(member -> member.playerId() == playerId);
    }

    private Player findById2(int playerId) {
        return players.stream().filter(player -> player.id() == playerId).findFirst().orElseThrow();
    }

    /** The player side of this fake database. */
    PlayerRepository playerRepository() {
        return new PlayerRepository() {
            public Optional<Player> findById(int playerId) {
                return players.stream().filter(player -> player.id() == playerId).findFirst();
            }

            public Optional<Player> findByUserId(int userId) {
                return players.stream().filter(player -> player.userId() == userId).findFirst();
            }

            public List<Player> findAll(Level level) {
                return players;
            }
        };
    }
}
