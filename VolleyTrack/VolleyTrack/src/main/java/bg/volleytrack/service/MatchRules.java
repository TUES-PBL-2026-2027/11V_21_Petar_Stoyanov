package bg.volleytrack.service;

import bg.volleytrack.model.AgeGroup;

import java.util.ArrayList;
import java.util.List;

/** Set scoring: U12 and U14 play best of 3, everyone else best of 5. */
public class MatchRules {
    private static final int SET_POINTS = 25;
    private static final int DECIDING_SET_POINTS = 15;

    public int setsToWin(AgeGroup ageGroup) {
        return ageGroup == AgeGroup.U12 || ageGroup == AgeGroup.U14 ? 2 : 3;
    }

    /** Reads scores such as "25-20, 23-25, 15-12" with our points first. */
    public List<int[]> parse(String text, AgeGroup ageGroup) {
        int needed = setsToWin(ageGroup);
        List<int[]> sets = new ArrayList<>();
        int won = 0;
        int lost = 0;
        for (String part : text.split(",")) {
            if (won == needed || lost == needed) {
                throw new IllegalArgumentException("There are sets after the match was already decided");
            }
            if (!part.strip().matches("\\d{1,3}-\\d{1,3}")) {
                throw new IllegalArgumentException("Write the sets like 25-20, 23-25, 25-18");
            }
            String[] points = part.strip().split("-");
            int[] set = {Integer.parseInt(points[0]), Integer.parseInt(points[1])};
            int target = sets.size() + 1 == 2 * needed - 1 ? DECIDING_SET_POINTS : SET_POINTS;
            int high = Math.max(set[0], set[1]);
            int lead = Math.abs(set[0] - set[1]);
            if (high < target || lead < 2 || (high > target && lead != 2)) {
                throw new IllegalArgumentException("Impossible set score: " + part.strip());
            }
            if (set[0] > set[1]) {
                won++;
            } else {
                lost++;
            }
            sets.add(set);
        }
        if (won != needed && lost != needed) {
            throw new IllegalArgumentException("A team needs " + needed + " sets to win");
        }
        return sets;
    }
}
