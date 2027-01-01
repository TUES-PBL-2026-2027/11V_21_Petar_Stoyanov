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
        if (lineup.liberoId() != 0 && (!liberos.contains(lineup.liberoId())
                || !lineup.playerByZone().containsValue(lineup.replacedId()))) {
            throw new IllegalArgumentException("Choose a libero and the starter the libero replaces");
        }
        if (lineup.liberoId() != 0 && lineup.playerByZone().entrySet().stream()
                .anyMatch(e -> e.getValue() == lineup.replacedId() && e.getKey() >= 2 && e.getKey() <= 4)) {
            throw new IllegalArgumentException("The libero cannot play in the front row (zones 2, 3, 4)");
        }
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

    /** Advice only: the coach is responsible for the lineup sheet, so nothing is blocked. */
    public List<String> warnings(Lineup lineup, List<TeamMember> squad) {
        Map<Integer, Position> positions = new HashMap<>();
        squad.forEach(m -> positions.put(m.playerId(), m.position()));
        List<String> warnings = new ArrayList<>();
        for (int zone = 1; zone <= ZONES / 2; zone++) {
            Position first = positions.get(lineup.playerByZone().get(zone));
            Position second = positions.get(lineup.playerByZone().get(zone + ZONES / 2));
            if (first != null && second != null && second != diagonalOf(first)) {
                warnings.add("Zones " + zone + " and " + (zone + ZONES / 2) + " are not a correct diagonal: "
                        + first + " and " + second);
            }
        }
        lineup.playerByZone().forEach((zone, playerId) -> {
            if (playerId == lineup.replacedId()) {
                if (positions.get(playerId) != Position.MIDDLE_BLOCKER) {
                    warnings.add("The libero usually replaces a middle blocker");
                }
                if (zone >= 2 && zone <= 4) {
                    warnings.add("The libero can only come on in the back row (zones 1, 5, 6)");
                }
            }
        });
        return warnings;
    }

    private Position diagonalOf(Position position) {
        return switch (position) {
            case SETTER -> Position.OPPOSITE;
            case OPPOSITE -> Position.SETTER;
            default -> position;
        };
    }

    private void requireCoach(User actor) {
        if (actor.role() != Role.COACH) {
            throw new SecurityException("Only the squad's coach can do this");
        }
    }
}
