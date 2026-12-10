package calcsol.model;

/**
 * Classic Calculation rule: each card must be exactly "step" values higher
 * than the top card, counting modulo 13 (after K comes A again).
 * Suits are ignored.
 *
 * Example with step 2: 2, 4, 6, 8, 10, Q, A, 3, 5, 7, 9, J, K.
 */
public class ModularStepRule implements FoundationRule {

    private final int step;

    public ModularStepRule(int step) {
        if (step < 1 || step > 4) {
            throw new IllegalArgumentException("Step must be between 1 and 4: " + step);
        }
        this.step = step;
    }

    public int getStep() {
        return step;
    }

    @Override
    public int nextValue(Card top) {
        // Values are 1..13, so shift to 0..12, add the step, wrap, shift back.
        return ((top.getValue() - 1 + step) % Card.VALUES_PER_SUIT) + 1;
    }

    @Override
    public boolean accepts(Card top, Card candidate) {
        return top != null && candidate != null && candidate.getValue() == nextValue(top);
    }

    @Override
    public String describeNeed(Card top) {
        return "needs " + valueName(nextValue(top));
    }

    @Override
    public String getName() {
        return "+" + step + " (any suit)";
    }

    /** Converts a value code to its display text. */
    static String valueName(int value) {
        return new Card(value, Card.SPADES).getValueAsString();
    }
}
