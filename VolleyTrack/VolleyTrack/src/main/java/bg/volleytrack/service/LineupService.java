package bg.volleytrack.service;

import bg.volleytrack.model.*;
import bg.volleytrack.repository.MatchRepository;

import java.util.*;
import java.util.stream.Collectors;

public class LineupService {
    private static final int ZONES = 6;

    private final MatchRepository matches;
    private final MatchService matchService;

    public LineupService(MatchRepository matches, MatchService matchService) {
        this.matches = matches;
        this.matchService = matchService;
    }

    /** The players picked for the match. */
    public List<TeamMember> squad(User actor, int matchId) {
        requireCoach(actor);
        return matchService.entries(actor, matchId).entrySet().stream()
                .filter(e -> e.getValue() != null && e.getValue().selected())
                .map(Map.Entry::getKey).toList();
    }

    public Lineup lineup(User actor, int matchId) {
        requireCoach(actor);
        matchService.view(actor, matchId);
        return matches.findLineup(matchId);
    }

    public void save(User actor, int matchId, Lineup lineup) {
        requireCoach(actor);
        if (!matchService.view(actor, matchId).isOpen()) {
            throw new IllegalArgumentException("This match is already finished");
        }
        List<TeamMember> squad = squad(actor, matchId);
        Set<Integer> picked = squad.stream().map(TeamMember::playerId).collect(Collectors.toSet());
        Set<Integer> liberos = squad.stream().filter(m -> m.position() == Position.LIBERO)
                .map(TeamMember::playerId).collect(Collectors.toSet());
        validate(lineup, picked, liberos);
        matches.saveLineup(matchId, lineup);
    }

    void validate(Lineup lineup, Set<Integer> picked, Set<Integer> liberos) {
        Set<Integer> starters = new HashSet<>(lineup.playerByZone().values());
        if (lineup.playerByZone().size() != ZONES || starters.size() != ZONES) {
            throw new IllegalArgumentException("Choose six different players");
        }
        if (!picked.containsAll(starters) || !picked.contains(lineup.captainId())) {
            throw new IllegalArgumentException("Starters and captain must be in the match squad");
        }
        if (starters.stream().anyMatch(liberos::contains)) {
            throw new IllegalArgumentException("The libero is not part of the starting six");
        }
    }

    private void requireCoach(User actor) {
        if (actor.role() != Role.COACH) {
            throw new SecurityException("Only the squad's coach can do this");
        }
    }
}
