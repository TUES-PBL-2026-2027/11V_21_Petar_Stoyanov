package bg.volleytrack.statistics;

import java.util.OptionalDouble;

public class EfficiencyStrategy implements PerformanceStrategy {

    @Override
    public OptionalDouble calculate(int successes, int errors, int attempts) {
        if (attempts == 0) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(100.0 * (successes - errors) / attempts);
    }
}
