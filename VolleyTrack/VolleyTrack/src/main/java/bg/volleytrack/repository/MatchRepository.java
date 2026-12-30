package bg.volleytrack.repository;

import bg.volleytrack.model.Lineup;
import bg.volleytrack.model.Match;
import bg.volleytrack.model.MatchEntry;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MatchRepository {
    List<Match> findByTeam(int teamId);

    Optional<Match> findById(int matchId);

    void create(int teamId, String opponent, LocalDateTime startsAt, boolean home);

    void postpone(int matchId, LocalDateTime startsAt);

    void saveResult(int matchId, String status, List<int[]> sets);

    List<int[]> findSets(int matchId);

    List<MatchEntry> findEntries(int matchId);

    Lineup findLineup(int matchId);

    void saveLineup(int matchId, Lineup lineup);

    void saveEntry(int matchId, MatchEntry entry);
}
