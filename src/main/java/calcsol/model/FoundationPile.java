package calcsol.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A foundation that starts with a base card (A, 2, 3 or 4) and is built by a
 * FoundationRule until it holds 13 cards (ending with a King).
 */
public class FoundationPile extends Pile {

    public static final int FULL_SIZE = 13;

    private final int number;          // 1..4, also the step
    private final FoundationRule rule; // composition: the pile HAS-A rule

    public FoundationPile(int number, FoundationRule rule) {
        super("F" + number);
        if (number < 1 || number > 4) {
            throw new IllegalArgumentException("Foundation number must be 1-4: " + number);
        }
        if (rule == null) {
            throw new IllegalArgumentException("Foundation rule must not be null");
        }
        this.number = number;
        this.rule = rule;
    }

    public int getNumber() {
        return number;
    }

    public FoundationRule getRule() {
        return rule;
    }

    public boolean isComplete() {
        return size() >= FULL_SIZE;
    }

    /** Value needed next (1..13), or -1 if the pile is complete or empty. */
    public int getNextNeededValue() {
        if (isComplete() || isEmpty()) {
            return -1;
        }
        return rule.nextValue(peekTop());
    }

    /** Text such as "needs 7" or "complete". */
    public String describeNeed() {
        if (isComplete()) {
            return "complete";
        }
        if (isEmpty()) {
            return "no base card";
        }
        return rule.describeNeed(peekTop());
    }

    @Override
    public boolean canAccept(Card card, Pile source) {
        if (card == null || isEmpty() || isComplete()) {
            return false;
        }
        return rule.accepts(peekTop(), card);
    }

    @Override
    public String explainRejection(Card card, Pile source) {
        if (isComplete()) {
            return getDisplayName() + " is already complete.";
        }
        return card + " cannot go on " + getDisplayName() + " (" + describeNeed() + ").";
    }

    @Override
    public boolean allowsRemoval() {
        return false; // cards never leave a foundation (except through undo)
    }

    @Override
    public List<Card> getVisibleCards() {
        List<Card> visible = new ArrayList<Card>();
        if (!isEmpty()) {
            visible.add(peekTop());
        }
        return visible;
    }

    @Override
    public String getDisplayName() {
        return "Foundation " + number;
    }
}
