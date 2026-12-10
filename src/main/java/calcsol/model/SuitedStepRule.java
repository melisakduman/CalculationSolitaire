package calcsol.model;

/**
 * Harder variant: the value must follow the modular step rule AND the card
 * must have the same suit as the foundation's top card. Each foundation
 * therefore becomes one complete suit.
 *
 * Uses composition: the value check is delegated to a ModularStepRule.
 */
public class SuitedStepRule implements FoundationRule {

    private final ModularStepRule valueRule;

    public SuitedStepRule(int step) {
        this.valueRule = new ModularStepRule(step);
    }

    @Override
    public int nextValue(Card top) {
        return valueRule.nextValue(top);
    }

    @Override
    public boolean accepts(Card top, Card candidate) {
        return valueRule.accepts(top, candidate) && candidate.getSuit() == top.getSuit();
    }

    @Override
    public String describeNeed(Card top) {
        return "needs " + ModularStepRule.valueName(nextValue(top)) + top.getSuitSymbol();
    }

    @Override
    public String getName() {
        return "+" + valueRule.getStep() + " (same suit)";
    }
}
