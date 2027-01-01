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
            throw new IllegalArgumentException("Libero replaces: choose one of your six starters in zone 1, 5 or 6");
        }
        if (lineup.liberoId() != 0 && lineup.playerByZone().entrySet().stream()
                .anyMatch(e -> e.getValue() == lineup.replacedId() && e.getKey() >= 2 && e.getKey() <= 4)) {
            throw new IllegalArgumentException("The libero cannot play in the front row (zones 2, 3, 4)");
        }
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

    /** Fills an empty or incomplete lineup from the picked players, so the coach only makes changes. */
    public void fillIfIncomplete(User actor, int matchId) {
        if (actor.role() != Role.COACH || !matchService.view(actor, matchId).isOpen()) {
            return;
        }
        Lineup saved = matches.findLineup(matchId);
        List<TeamMember> squad = squad(actor, matchId);
        long starters = squad.stream().filter(m -> m.position() != Position.LIBERO).count();
        if (saved.playerByZone().size() < ZONES && starters >= ZONES) {
            save(actor, matchId, suggest(squad, saved.captainId()));
        }
    }

    /** Players go to the usual zones for their position; free zones get anyone left. */
    Lineup suggest(List<TeamMember> squad, int previousCaptain) {
        Map<Integer, Position> usual = new LinkedHashMap<>();
        usual.put(1, Position.SETTER);
        usual.put(4, Position.OPPOSITE);
        usual.put(2, Position.OUTSIDE_HITTER);
        usual.put(5, Position.OUTSIDE_HITTER);
        usual.put(3, Position.MIDDLE_BLOCKER);
        usual.put(6, Position.MIDDLE_BLOCKER);
        List<TeamMember> pool = new ArrayList<>(squad.stream()
                .filter(m -> m.position() != Position.LIBERO).toList());
        Map<Integer, Integer> zones = new HashMap<>();
        usual.forEach((zone, position) -> pool.stream().filter(m -> m.position() == position).findFirst()
                .ifPresent(m -> {
                    zones.put(zone, m.playerId());
                    pool.remove(m);
                }));
        usual.keySet().forEach(zone -> zones.computeIfAbsent(zone, z -> pool.remove(0).playerId()));
        int captain = squad.stream().anyMatch(m -> m.playerId() == previousCaptain)
                ? previousCaptain : zones.get(1);
        int libero = squad.stream().filter(m -> m.position() == Position.LIBERO)
                .map(TeamMember::playerId).findFirst().orElse(0);
        return new Lineup(zones, captain, libero, libero == 0 ? 0 : zones.get(6));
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
            }
        });
        if (lineup.captainId() != 0 && !lineup.playerByZone().containsValue(lineup.captainId())) {
            warnings.add("The captain is not in the starting six");
        }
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
