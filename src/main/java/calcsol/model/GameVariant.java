package calcsol.model;

/**
 * The supported rule sets. Each variant creates the foundation rule it needs.
 */
public enum GameVariant {

    CLASSIC("Classic"),
    SUITED("Suited (harder)");

    private final String displayName;

    GameVariant(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Factory method: returns the rule object for a foundation with the given step. */
    public FoundationRule createRule(int step) {
        if (this == SUITED) {
            return new SuitedStepRule(step);
        }
        return new ModularStepRule(step);
    }

    /** Parses the name stored in files; throws IllegalArgumentException if unknown. */
    public static GameVariant parse(String text) {
        if (text == null) {
            throw new IllegalArgumentException("Missing game variant");
        }
        for (GameVariant v : values()) {
            if (v.name().equalsIgnoreCase(text.trim())) {
                return v;
            }
        }
        throw new IllegalArgumentException("Unsupported game variant: " + text);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
