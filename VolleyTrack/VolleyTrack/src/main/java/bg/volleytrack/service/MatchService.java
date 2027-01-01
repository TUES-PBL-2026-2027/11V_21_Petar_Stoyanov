package bg.volleytrack.service;

import bg.volleytrack.model.*;
import bg.volleytrack.repository.*;

import java.time.LocalDateTime;
import java.util.*;

public class MatchService {
    private static final int MAX_SQUAD = 14;
    private static final int ON_COURT = 6;

    private final MatchRepository matches;
    private final TeamRepository teamData;
    private final PlayerRepository players;
    private final TeamService teams;
    private final MatchRules rules = new MatchRules();

    public MatchService(MatchRepository matches, TeamRepository teamData, PlayerRepository players, TeamService teams) {
        this.matches = matches;
        this.teamData = teamData;
        this.players = players;
        this.teams = teams;
    }

    public List<Match> schedule(User actor) {
        return teams.visibleTeams(actor, null, null, null).stream()
                .flatMap(team -> matches.findByTeam(team.id()).stream())
                .sorted(Comparator.comparing(Match::startsAt)).toList();
    }

    public Match view(User actor, int matchId) {
        Match match = matches.findById(matchId)
                .orElseThrow(() -> new IllegalArgumentException("No such match"));
        teams.view(actor, match.teamId());
        return match;
    }

    public List<int[]> sets(User actor, int matchId) {
        view(actor, matchId);
        return matches.findSets(matchId);
    }

    public void create(User actor, int teamId, String opponent, LocalDateTime startsAt, boolean home) {
        requireCoach(actor);
        if (!teams.view(actor, teamId).active()) {
            throw new IllegalArgumentException("This squad is not active");
        }
        if (opponent == null || opponent.isBlank() || opponent.length() > 100) {
            throw new IllegalArgumentException("Enter the opponent");
        }
        matches.create(teamId, opponent.strip(), startsAt, home);
    }

    public void postpone(User actor, int matchId, LocalDateTime startsAt) {
        Match match = openMatch(actor, matchId);
        if (!startsAt.isAfter(match.startsAt()) || !startsAt.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "The new time must be in the future and later than the current one");
        }
        matches.postpone(matchId, startsAt);
    }

    public void result(User actor, int matchId, String scores) {
        Match match = openMatch(actor, matchId);
        long picked = matches.findEntries(matchId).stream().filter(MatchEntry::selected).count();
        if (picked < ON_COURT) {
            throw new IllegalArgumentException("Pick at least " + ON_COURT
                    + " players, or postpone or forfeit the match");
        }
        matches.saveResult(matchId, "PLAYED", rules.parse(scores, ageGroup(actor, match)));
    }

    public void forfeit(User actor, int matchId, boolean byUs) {
        Match match = openMatch(actor, matchId);
        int[] set = byUs ? new int[]{0, 25} : new int[]{25, 0};
        matches.saveResult(matchId, byUs ? "FORFEIT_LOSS" : "FORFEIT_WIN",
                Collections.nCopies(rules.setsToWin(ageGroup(actor, match)), set));
    }

    /** A coach sees the whole squad, a player only their own entry. */
    public Map<TeamMember, MatchEntry> entries(User actor, int matchId) {
        Match match = view(actor, matchId);
        Map<Integer, MatchEntry> saved = new HashMap<>();
        matches.findEntries(matchId).forEach(entry -> saved.put(entry.playerId(), entry));
        Map<TeamMember, MatchEntry> result = new LinkedHashMap<>();
        for (TeamMember member : teamData.findMembers(match.teamId())) {
            boolean allowed = actor.role() != Role.PLAYER || players.findByUserId(actor.id())
                    .map(own -> own.id() == member.playerId()).orElse(false);
            if (allowed) {
                result.put(member, saved.get(member.playerId()));
            }
        }
        return result;
    }

    public List<String> warnings(User actor, int matchId) {
        requireCoach(actor);
        List<TeamMember> available = entries(actor, matchId).entrySet().stream()
                .filter(e -> e.getValue() != null && e.getValue().availability().equals("AVAILABLE"))
                .map(Map.Entry::getKey).toList();
        List<String> warnings = new ArrayList<>();
        if (available.size() < ON_COURT) {
            warnings.add("Only " + available.size() + " available players: postpone or forfeit the match");
        } else if (available.size() == ON_COURT) {
            warnings.add("Exactly 6 available: no substitutes or libero");
        }
        teams.positionGaps(available).forEach(gap -> warnings.add("Missing " + gap));
        return warnings;
    }

    public void select(User actor, int matchId, int playerId, String availability, boolean selected) {
        openMatch(actor, matchId);
        if (!List.of("AVAILABLE", "SICK", "INJURED", "ABSENT").contains(availability)) {
            throw new IllegalArgumentException("Choose the availability");
        }
        if (selected && !availability.equals("AVAILABLE")) {
            throw new IllegalArgumentException("Only available players can be picked");
        }
        requireMember(actor, matchId, playerId);
        long others = matches.findEntries(matchId).stream()
                .filter(e -> e.selected() && e.playerId() != playerId).count();
        if (selected && others >= MAX_SQUAD) {
            throw new IllegalArgumentException("A match squad has at most " + MAX_SQUAD + " players");
        }
        matches.saveEntry(matchId, new MatchEntry(playerId, availability, selected, null));
    }

    /** Numbers in order: serves, aces, serve errors, attacks, kills, attack errors, blocks, digs. */
    public void recordStats(User actor, int matchId, int playerId, int[] s) {
        requireCoach(actor);
        if (!view(actor, matchId).status().equals("PLAYED")) {
            throw new IllegalArgumentException("Save the result first");
        }
        MatchEntry entry = matches.findEntries(matchId).stream()
                .filter(e -> e.playerId() == playerId && e.selected()).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("The player was not in the match squad"));
        if (Arrays.stream(s).anyMatch(n -> n < 0) || s[1] + s[2] > s[0] || s[4] + s[5] > s[3]) {
            throw new IllegalArgumentException("These statistics are not possible");
        }
        boolean libero = teamData.findMembers(view(actor, matchId).teamId()).stream()
                .anyMatch(m -> m.playerId() == playerId && m.position() == Position.LIBERO);
        // A libero cannot serve, attack or block (the first seven numbers)
        if (libero && Arrays.stream(s, 0, 7).anyMatch(n -> n != 0)) {
            throw new IllegalArgumentException("A libero has no serve, attack or block statistics");
        }
        matches.saveEntry(matchId, new MatchEntry(playerId, entry.availability(), true, s));
    }

    private void requireMember(User actor, int matchId, int playerId) {
        if (entries(actor, matchId).keySet().stream().noneMatch(m -> m.playerId() == playerId)) {
            throw new IllegalArgumentException("The player is not in this team");
        }
    }

    private AgeGroup ageGroup(User actor, Match match) {
        return teams.view(actor, match.teamId()).ageGroup();
    }

    private Match openMatch(User actor, int matchId) {
        requireCoach(actor);
        Match match = view(actor, matchId);
        if (!match.isOpen()) {
            throw new IllegalArgumentException("This match is already finished");
        }
        return match;
    }

    private void requireCoach(User actor) {
        if (actor.role() != Role.COACH) {
            throw new SecurityException("Only the squad's coach can do this");
        }
    }
}
