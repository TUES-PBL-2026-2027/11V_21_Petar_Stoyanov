package bg.volleytrack.model;

/** Court positions with the minimum count a squad needs: 7 players in total. */
public enum Position {
    SETTER(1), OPPOSITE(1), OUTSIDE_HITTER(2), MIDDLE_BLOCKER(2), LIBERO(1);

    private final int minimumPerSquad;

    Position(int minimumPerSquad) {
        this.minimumPerSquad = minimumPerSquad;
    }

    public int minimumPerSquad() {
        return minimumPerSquad;
    }
}
