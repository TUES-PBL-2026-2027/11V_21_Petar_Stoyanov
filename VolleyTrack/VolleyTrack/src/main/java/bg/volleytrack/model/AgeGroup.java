package bg.volleytrack.model;

import java.time.LocalDate;

public enum AgeGroup {
    U12(12), U14(14), U16(16), U18(18), U20(20), U21(21), SENIOR(Integer.MAX_VALUE);

    private final int ageLimit;

    AgeGroup(int ageLimit) {
        this.ageLimit = ageLimit;
    }

    /**
     * Age is counted by calendar year. Younger players may play up,
     * older players may not play down.
     */
    public boolean accepts(LocalDate dateOfBirth, LocalDate onDate) {
        return onDate.getYear() - dateOfBirth.getYear() < ageLimit;
    }
}
