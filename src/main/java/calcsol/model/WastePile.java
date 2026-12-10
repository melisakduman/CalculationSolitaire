package calcsol.model;

import java.util.ArrayList;
import java.util.List;

/**
 * One of the four waste piles. Any card from the stock may be placed here,
 * but cards may not be moved between waste piles. Only the top card can be
 * played, and only to a foundation (checked by the foundation).
 */
public class WastePile extends Pile {

    private final int number; // 1..4

    public WastePile(int number) {
        super("W" + number);
        if (number < 1 || number > 4) {
            throw new IllegalArgumentException("Waste pile number must be 1-4: " + number);
        }
        this.number = number;
    }

    public int getNumber() {
        return number;
    }

    @Override
    public boolean canAccept(Card card, Pile source) {
        return card != null && source != null && source.canFeedWastePiles();
    }

    @Override
    public String explainRejection(Card card, Pile source) {
        return "Waste piles only accept the card from the stock (no moves between waste piles).";
    }

    @Override
    public boolean allowsRemoval() {
        return !isEmpty();
    }

    @Override
    public List<Card> getVisibleCards() {
        return new ArrayList<Card>(getCards()); // waste piles are fanned: all cards visible
    }

    @Override
    public String getDisplayName() {
        return "Waste pile " + number;
    }
}
