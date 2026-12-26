package bg.volleytrack.statistics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PerformanceStrategyTest {

    @Test
    void successRateCountsOnlySuccesses() {
        assertEquals(50.0, new SuccessRateStrategy().calculate(5, 2, 10).orElseThrow());
    }

    @Test
    void efficiencySubtractsErrors() {
        assertEquals(30.0, new EfficiencyStrategy().calculate(5, 2, 10).orElseThrow());
    }

    @Test
    void noAttemptsGivesNoPercentage() {
        assertTrue(new EfficiencyStrategy().calculate(0, 0, 0).isEmpty());
    }
}
