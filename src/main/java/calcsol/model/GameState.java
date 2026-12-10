package calcsol.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The complete table: one stock, four waste piles and four foundations.
 *
 * GameState is composed of its piles (composition: the piles are created by
 * and belong to this object). It only stores the position; the rules for
 * moving cards are in the piles, the rules and the Move classes.
 */
public class GameState {

    public static final int PILE_COUNT = 4;
    public static final int TOTAL_CARDS = 52;

    private final GameVariant variant;
    private final StockPile stock = new StockPile();
    private final List<WastePile> wastePiles = new ArrayList<WastePile>();
    private final List<FoundationPile> foundations = new ArrayList<FoundationPile>();

    /** Creates an empty table. Use {@link #deal(long, GameVariant)} to start a game. */
    public GameState(GameVariant variant) {
        if (variant == null) {
            throw new IllegalArgumentException("Variant must not be null");
        }
        this.variant = variant;
        for (int i = 1; i <= PILE_COUNT; i++) {
            wastePiles.add(new WastePile(i));
            foundations.add(new FoundationPile(i, variant.createRule(i)));
        }
    }

    /**
     * Deals a new game from a seed. The first Ace, 2, 3 and 4 found in the shuffled
     * deck become the foundation bases (for the suited variant they must all have
     * different suits). The other 48 cards form the stock in shuffled order.
     */
    public static GameState deal(long seed, GameVariant variant) {
        Deck deck = new Deck();
        deck.shuffle(seed);
        List<Card> remaining = deck.getCards();

        GameState state = new GameState(variant);
        boolean[] suitUsed = new boolean[4];
        for (int base = 1; base <= PILE_COUNT; base++) {
            Card chosen = null;
            for (Card c : remaining) {
                boolean suitOk = variant != GameVariant.SUITED || !suitUsed[c.getSuit()];
                if (c.getValue() == base && suitOk) {
                    chosen = c;
                    break;
                }
            }
            // A full deck always contains a suitable card, so chosen cannot be null.
            remaining.remove(chosen);
            suitUsed[chosen.getSuit()] = true;
            state.foundations.get(base - 1).pushUnchecked(chosen);
        }
        // remaining.get(0) must be the first card turned up, so push it last.
        for (int i = remaining.size() - 1; i >= 0; i--) {
            state.stock.pushUnchecked(remaining.get(i));
        }
        return state;
    }

    /** Deep copy (cards are immutable, so the lists can share Card objects). */
    public GameState copy() {
        GameState copy = new GameState(variant);
        copyCards(stock, copy.stock);
        for (int i = 0; i < PILE_COUNT; i++) {
            copyCards(wastePiles.get(i), copy.wastePiles.get(i));
            copyCards(foundations.get(i), copy.foundations.get(i));
        }
        return copy;
    }

    private static void copyCards(Pile from, Pile to) {
        for (Card c : from.getCards()) {
            to.pushUnchecked(c);
        }
    }

    public GameVariant getVariant() {
        return variant;
    }

    public StockPile getStock() {
        return stock;
    }

    /** @param number 1..4 */
    public WastePile getWastePile(int number) {
        return wastePiles.get(number - 1);
    }

    /** @param number 1..4 */
    public FoundationPile getFoundation(int number) {
        return foundations.get(number - 1);
    }

    public List<WastePile> getWastePiles() {
        return Collections.unmodifiableList(wastePiles);
    }

    public List<FoundationPile> getFoundations() {
        return Collections.unmodifiableList(foundations);
    }

    /** All nine piles, typed as the abstract superclass (used polymorphically). */
    public List<Pile> getAllPiles() {
        List<Pile> all = new ArrayList<Pile>();
        all.add(stock);
        all.addAll(wastePiles);
        all.addAll(foundations);
        return all;
    }

    /**
     * Finds a pile by id ("S", "W1".."W4", "F1".."F4").
     * @throws IllegalArgumentException for an unknown id
     */
    public Pile getPile(String id) {
        if (id != null) {
            for (Pile p : getAllPiles()) {
                if (p.getId().equalsIgnoreCase(id.trim())) {
                    return p;
                }
            }
        }
        throw new IllegalArgumentException("Unknown pile: " + id);
    }

    public int getFoundationCardCount() {
        int total = 0;
        for (FoundationPile f : foundations) {
            total += f.size();
        }
        return total;
    }

    public boolean isWon() {
        for (FoundationPile f : foundations) {
            if (!f.isComplete()) {
                return false;
            }
        }
        return true;
    }

    /** Sanity check used after loading: every one of the 52 cards appears exactly once. */
    public boolean hasCompleteDeck() {
        List<Card> seen = new ArrayList<Card>();
        for (Pile p : getAllPiles()) {
            for (Card c : p.getCards()) {
                if (seen.contains(c)) {
                    return false;
                }
                seen.add(c);
            }
        }
        return seen.size() == TOTAL_CARDS;
    }
}
