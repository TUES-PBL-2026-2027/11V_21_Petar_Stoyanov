package bg.volleytrack.statistics;

import java.util.OptionalDouble;

public interface PerformanceStrategy {

    /** Returns a percentage, or empty when there were no attempts. */
    OptionalDouble calculate(int successes, int errors, int attempts);
}
