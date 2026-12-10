package calcsol.logic;

import java.util.List;

import calcsol.model.Card;
import calcsol.model.CardMove;
import calcsol.model.GameState;
import calcsol.model.Pile;

/**
 * Greedy hint: tries every legal move once and keeps the one with the best score.
 */
public class QuickHintStrategy implements HintStrategy {

    @Override
    public Hint suggest(GameState state) {
        List<CardMove> moves = MoveGenerator.allMoves(state);
        if (moves.isEmpty()) {
            return new Hint(null, "No legal moves are left.");
        }
        CardMove best = null;
        int bestScore = Integer.MIN_VALUE;
        for (CardMove m : moves) {
            GameState trial = state.copy();
            m.execute(trial);
            int score = PositionEvaluator.score(trial);
            if (score > bestScore) {
                bestScore = score;
                best = m;
            }
        }
        return new Hint(best, explain(best, state));
    }

    @Override
    public String getName() {
        return "Quick (1 move ahead)";
    }

    /** Builds a short explanation for the chosen move. */
    static String explain(CardMove move, GameState state) {
        Pile from = state.getPile(move.getFromId());
        Pile to = state.getPile(move.getToId());
        Card card = from.peekTop();
        String text = "Move " + card + " from " + from.getDisplayName() + " to " + to.getDisplayName() + ".";
        if (move.getToId().startsWith("F")) {
            return text + " It is the card this foundation needs.";
        }
        Card below = to.peekTop();
        if (below == null) {
            return text + " An empty pile is used, so nothing gets blocked.";
        }
        int cardDist = PositionEvaluator.needDistance(card, state);
        int belowDist = PositionEvaluator.needDistance(below, state);
        if (cardDist <= belowDist) {
            return text + " The card below (" + below + ") is needed later, so nothing is blocked.";
        }
        return text + " Every choice blocks something; this one causes the least damage.";
    }
}
