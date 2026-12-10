package calcsol.model;

import java.util.ArrayList;
import java.util.List;

/**
 * The face-down stock. Only its top card is shown and it can be moved to a
 * foundation or a waste pile. Nothing can be placed on the stock by the player.
 */
public class StockPile extends Pile {

    public static final String ID = "S";

    public StockPile() {
        super(ID);
    }

    @Override
    public boolean canAccept(Card card, Pile source) {
        return false; // the stock is never a target
    }

    @Override
    public boolean allowsRemoval() {
        return !isEmpty();
    }

    @Override
    public List<Card> getVisibleCards() {
        List<Card> visible = new ArrayList<Card>();
        if (!isEmpty()) {
            visible.add(peekTop()); // only the turned-up card
        }
        return visible;
    }

    @Override
    public String getDisplayName() {
        return "Stock";
    }

    @Override
    public boolean canFeedWastePiles() {
        return true;
    }
}
