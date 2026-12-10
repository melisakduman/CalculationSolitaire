package calcsol.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Abstract base class for every pile on the table.
 *
 * Shared state: an id ("S", "W1".."W4", "F1".."F4") and the list of cards
 * (the last element is the top card).
 * Behaviour that differs between piles is declared abstract and overridden
 * by StockPile, WastePile and FoundationPile. Moves and the GUI use piles
 * only through this type, so the overridden methods are called polymorphically.
 */
public abstract class Pile {

    private final String id;
    private final List<Card> cards = new ArrayList<Card>();

    protected Pile(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Pile id must not be empty");
        }
        this.id = id;
    }

    // ----- behaviour that differs between subclasses -------------------

    /** Can the given card, taken from the source pile, be placed on this pile? */
    public abstract boolean canAccept(Card card, Pile source);

    /** Can the player take the top card of this pile? */
    public abstract boolean allowsRemoval();

    /** Cards the player is allowed to see (used when drawing the board). */
    public abstract List<Card> getVisibleCards();

    /** Name for messages, e.g. "Waste pile 2". */
    public abstract String getDisplayName();

    /**
     * Message explaining why canAccept(card, source) returned false.
     * Overridden by subclasses that have a more specific explanation.
     */
    public String explainRejection(Card card, Pile source) {
        return "Cards cannot be placed on " + getDisplayName() + ".";
    }

    /** Only the stock can feed the waste piles. Overridden in StockPile. */
    public boolean canFeedWastePiles() {
        return false;
    }

    // ----- shared behaviour -------------------------------------------

    public String getId() {
        return id;
    }

    public int size() {
        return cards.size();
    }

    public boolean isEmpty() {
        return cards.isEmpty();
    }

    /** Returns the top card, or null if the pile is empty. */
    public Card peekTop() {
        if (cards.isEmpty()) {
            return null;
        }
        return cards.get(cards.size() - 1);
    }

    /** Read-only view of all cards, bottom first. */
    public List<Card> getCards() {
        return Collections.unmodifiableList(cards);
    }

    /**
     * Places a card without checking the game rules.
     * Package-private: only dealing and Move objects (same package) may use it,
     * after they have done their own validation.
     */
    void pushUnchecked(Card card) {
        if (card == null) {
            throw new IllegalArgumentException("Card must not be null");
        }
        cards.add(card);
    }

    /** Removes the top card without checking the game rules (package-private). */
    Card popUnchecked() {
        if (cards.isEmpty()) {
            throw new IllegalStateException(getDisplayName() + " is empty");
        }
        return cards.remove(cards.size() - 1);
    }

    @Override
    public String toString() {
        return getDisplayName() + " " + cards;
    }
}
