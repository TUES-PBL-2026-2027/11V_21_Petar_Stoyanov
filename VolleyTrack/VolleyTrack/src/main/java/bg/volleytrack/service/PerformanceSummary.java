package bg.volleytrack.service;

import java.util.OptionalDouble;

/** Totals and percentages over one or more sessions. */
public record PerformanceSummary(int sessions, OptionalDouble serveSuccess, OptionalDouble serveEfficiency,
                                 OptionalDouble attackSuccess, OptionalDouble attackEfficiency,
                                 int blocks, int digs) {
}
