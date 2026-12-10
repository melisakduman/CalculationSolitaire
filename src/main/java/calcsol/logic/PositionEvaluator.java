package calcsol.logic;

import java.util.List;

import calcsol.model.Card;
import calcsol.model.FoundationPile;
import calcsol.model.GameState;
import calcsol.model.GameVariant;
import calcsol.model.WastePile;

/**
 * Scores positions for the hint strategies.
 *
 * Idea: every card on a foundation is worth a lot. In a waste pile, a card
 * that is needed soon should not lie under a card that is needed later
 * (it would be "buried"). Each such pair costs points.
 */
public final class PositionEvaluator {

    public static final int NOT_NEEDED = 99;

    private static final int FOUNDATION_CARD_VALUE = 1000;
    private static final int BURIED_PAIR_PENALTY = 12;
    private static final int CARD_IN_WASTE_PENALTY = 1;

    private PositionEvaluator() {
        // utility class
    }

    /**
     * How many cards must still be played on some foundation before this card can
     * be played (1 = it can be played now). Returns NOT_NEEDED if no foundation needs it.
     */
    public static int needDistance(Card card, GameState state) {
        int best = NOT_NEEDED;
        for (FoundationPile f : state.getFoundations()) {
            if (f.isComplete() || f.isEmpty()) {
                continue;
            }
            Card top = f.peekTop();
            boolean suited = state.getVariant() == GameVariant.SUITED;
            if (suited && card.getSuit() != top.getSuit()) {
                continue;
            }
            int step = f.getNumber();
            int value = top.getValue();
            int remaining = FoundationPile.FULL_SIZE - f.size();
            for (int k = 1; k <= remaining; k++) {
                value = ((value - 1 + step) % Card.VALUES_PER_SUIT) + 1;
                if (value == card.getValue()) {
                    if (k < best) {
                        best = k;
                    }
                    break;
                }
            }
        }
        return best;
    }

    /** Number of pairs in the pile where a card needed sooner lies under a card needed later. */
    public static int buriedPairs(WastePile pile, GameState state) {
        List<Card> cards = pile.getCards();
        int count = 0;
        for (int lower = 0; lower < cards.size(); lower++) {
            int lowerDist = needDistance(cards.get(lower), state);
            for (int upper = lower + 1; upper < cards.size(); upper++) {
                if (lowerDist < needDistance(cards.get(upper), state)) {
                    count++;
                }
            }
        }
        return count;
    }

    /** Higher is better. */
    public static int score(GameState state) {
        int score = state.getFoundationCardCount() * FOUNDATION_CARD_VALUE;
        for (WastePile w : state.getWastePiles()) {
            score -= buriedPairs(w, state) * BURIED_PAIR_PENALTY;
            score -= w.size() * CARD_IN_WASTE_PENALTY;
        }
        return score;
    }
}
