package bg.volleytrack.service;

import bg.volleytrack.model.*;
import bg.volleytrack.repository.TeamRepository;

import java.util.ArrayList;
import java.util.List;

public class TeamService {
    private static final int FULL_SQUAD = 14;
    private static final int LARGE_SQUAD_ABOVE = 12;
    private static final int LIBEROS_IN_LARGE_SQUAD = 2;

    private final TeamRepository teams;

    public TeamService(TeamRepository teams) {
        this.teams = teams;
    }

    /** Admins see every squad, coaches and players only their own. A null filter means "any". */
    public List<Team> visibleTeams(User actor, Gender gender, AgeGroup ageGroup, Level level) {
        List<Team> visible = switch (actor.role()) {
            case ADMIN -> teams.findAll();
            case COACH -> teams.findByCoachUser(actor.id());
            case PLAYER -> teams.findByPlayerUser(actor.id());
        };
        return visible.stream()
                .filter(team -> gender == null || team.gender() == gender)
                .filter(team -> ageGroup == null || team.ageGroup() == ageGroup)
                .filter(team -> level == null || team.level() == level)
                .toList();
    }

    /** Returns the squad only if this user is allowed to see it. */
    public Team view(User actor, int teamId) {
        return visibleTeams(actor, null, null, null).stream()
                .filter(team -> team.id() == teamId)
                .findFirst()
                .orElseThrow(() -> new SecurityException("You do not have access to this squad"));
    }

    public void create(User actor, String name, Gender gender, AgeGroup ageGroup, Level level) {
        requireAdmin(actor);
        if (name == null || name.isBlank() || name.strip().length() > 100) {
            throw new IllegalArgumentException("The team name must be 1 to 100 characters");
        }
        if (gender == null || level == null) {
            throw new IllegalArgumentException("Choose a gender and a level");
        }
        if (level == Level.COMPETITIVE && (gender == Gender.MIXED || ageGroup == null)) {
            throw new IllegalArgumentException("A competitive squad needs an age group and cannot be mixed");
        }
        teams.create(name.strip(), gender, ageGroup, level);
    }

    public List<Coach> coaches(User actor) {
        requireAdmin(actor);
        return teams.findCoaches();
    }

    public void assignCoach(User actor, int teamId, int coachId) {
        requireAdmin(actor);
        if (teams.findById(teamId).isEmpty()
                || teams.findCoaches().stream().noneMatch(coach -> coach.id() == coachId)) {
            throw new IllegalArgumentException("Choose an existing team and coach");
        }
        teams.assignCoach(teamId, coachId);
    }

    public void deactivate(User actor, int teamId) {
        requireAdmin(actor);
        teams.deactivate(teamId);
    }

    public void activate(User actor, int teamId) {
        requireAdmin(actor);
        teams.activate(teamId);
    }

    public void unassignCoach(User actor, int teamId, int coachId) {
        requireAdmin(actor);
        teams.unassignCoach(teamId, coachId);
    }

    /** Warns about positions below the minimum. It never blocks anything. */
    public List<String> positionGaps(List<TeamMember> members) {
        List<String> gaps = new ArrayList<>();
        for (Position position : Position.values()) {
            long count = members.stream().filter(member -> member.position() == position).count();
            if (count < position.minimumPerSquad()) {
                gaps.add(position + ": " + count + " of " + position.minimumPerSquad());
            }
        }
        return gaps;
    }

    /** Recommendations for a match squad. A team may have more players. */
    public List<String> squadAdvice(List<TeamMember> members) {
        List<String> advice = new ArrayList<>();
        if (members.size() < FULL_SQUAD) {
            advice.add("Recommended full squad: " + members.size() + " of " + FULL_SQUAD + " players");
        }
        long liberos = members.stream().filter(member -> member.position() == Position.LIBERO).count();
        if (members.size() > LARGE_SQUAD_ABOVE && liberos < LIBEROS_IN_LARGE_SQUAD) {
            advice.add("With more than " + LARGE_SQUAD_ABOVE + " players a match squad needs "
                    + LIBEROS_IN_LARGE_SQUAD + " liberos");
        }
        return advice;
    }

    private void requireAdmin(User actor) {
        if (actor.role() != Role.ADMIN) {
            throw new SecurityException("Only an admin can do this");
        }
    }
}
