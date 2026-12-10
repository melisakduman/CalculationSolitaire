package calcsol.logic;

/** How a finished game ended. */
public enum GameResult {
    WON, LOST, ABANDONED;

    public static GameResult parse(String text) {
        for (GameResult r : values()) {
            if (r.name().equalsIgnoreCase(text == null ? "" : text.trim())) {
                return r;
            }
        }
        throw new IllegalArgumentException("Unknown result: " + text);
    }
}
