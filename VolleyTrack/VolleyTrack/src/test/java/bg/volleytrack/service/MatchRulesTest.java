package bg.volleytrack.service;

import bg.volleytrack.model.AgeGroup;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MatchRulesTest {
    private final MatchRules rules = new MatchRules();

    @Test
    void youngTeamsPlayBestOfThree() {
        assertEquals(3, rules.parse("25-20, 20-25, 15-13", AgeGroup.U14).size());
    }

    @Test
    void olderTeamsNeedThreeSets() {
        assertThrows(IllegalArgumentException.class, () -> rules.parse("25-20, 25-18", AgeGroup.U16));
    }

    @Test
    void setNeedsATwoPointLead() {
        assertThrows(IllegalArgumentException.class, () -> rules.parse("25-24, 25-18", AgeGroup.U12));
    }
}
