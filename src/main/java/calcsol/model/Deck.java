package calcsol.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A standard 52-card deck that can be shuffled reproducibly.
 *
 * The same seed always gives the same order (java.util.Random uses a
 * fully specified algorithm), so a game can be replayed from its seed.
 */
public class Deck {

    private final List<Card> cards = new ArrayList<Card>();

    /** Creates an unshuffled deck: Spades A..K, Hearts A..K, Diamonds, Clubs. */
    public Deck() {
        for (int suit = Card.SPADES; suit <= Card.CLUBS; suit++) {
            for (int value = Card.ACE; value <= Card.KING; value++) {
                cards.add(new Card(value, suit));
            }
        }
    }

    /** Fisher-Yates shuffle driven by the given seed (same algorithm as Deck.shuffle in the course). */
    public void shuffle(long seed) {
        Random random = new Random(seed);
        for (int i = cards.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Card temp = cards.get(i);
            cards.set(i, cards.get(j));
            cards.set(j, temp);
        }
    }

    public int size() {
        return cards.size();
    }

    /** Returns a copy, so callers cannot change the deck itself. */
    public List<Card> getCards() {
        return new ArrayList<Card>(cards);
    }
}
