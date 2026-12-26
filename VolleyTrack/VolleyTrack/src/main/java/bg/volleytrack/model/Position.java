package bg.volleytrack.model;

/** Court positions with the recommended count per squad (two mini teams). */
public enum Position {
    SETTER(2), OPPOSITE(2), OUTSIDE_HITTER(4), MIDDLE_BLOCKER(4), LIBERO(2);

    private final int targetPerSquad;

    Position(int targetPerSquad) {
        this.targetPerSquad = targetPerSquad;
    }

    public int targetPerSquad() {
        return targetPerSquad;
    }
}
