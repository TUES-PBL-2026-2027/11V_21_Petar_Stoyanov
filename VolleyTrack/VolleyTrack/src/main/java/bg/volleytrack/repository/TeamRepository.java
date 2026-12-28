package bg.volleytrack.repository;

import bg.volleytrack.model.*;

import java.util.List;
import java.util.Optional;

public interface TeamRepository {
    List<Team> findAll();

    Optional<Team> findById(int teamId);

    List<Team> findByCoachUser(int userId);

    List<Team> findByPlayerUser(int userId);

    void create(String name, Gender gender, AgeGroup ageGroup, Level level);

    List<Coach> findCoaches();

    void assignCoach(int teamId, int coachId);

    List<TeamMember> findMembers(int teamId);

    void addMember(int teamId, int playerId, Position position, int jerseyNumber);

    void deactivate(int teamId);

    void activate(int teamId);

    void unassignCoach(int teamId, int coachId);

    void updateMember(int teamId, int playerId, Position position, int jerseyNumber);

    void removeMember(int teamId, int playerId);
}
