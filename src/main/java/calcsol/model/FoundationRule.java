package calcsol.model;

/**
 * Decides which card may be placed on top of a foundation.
 *
 * Application-defined interface with two implementations:
 * {@link ModularStepRule} (classic Calculation) and {@link SuitedStepRule}
 * (harder variant). FoundationPile only talks to this interface, so a new
 * rule can be added without changing FoundationPile (see README, design exercise).
 */
public interface FoundationRule {

    /** Value (1..13) that must follow the given top card. */
    int nextValue(Card top);

    /** True if the candidate card may be placed on the given top card. */
    boolean accepts(Card top, Card candidate);

    /** Short text for the user, for example "needs 7" or "needs 7♥". */
    String describeNeed(Card top);

    /** Name of the rule shown in the interface and the report. */
    String getName();
}
