package calcsol.logic;

import java.util.ArrayList;
import java.util.List;

import calcsol.model.CardMove;
import calcsol.model.GameState;
import calcsol.model.StockPile;

/**
 * Bounded search hint: explores sequences of moves (depth-first) up to a maximum
 * depth and a maximum number of positions, and suggests the first move of the
 * best sequence found.
 *
 * Fairness: after a card is taken from the stock, the next stock card would be
 * revealed. The player cannot see it, so the search stops using the stock
 * after one stock move and only plays waste cards to foundations.
 */
public class LookaheadHintStrategy implements HintStrategy {

    private final int maxDepth;
    private final int maxNodes;

    private int nodes;
    private int bestScore;
    private List<CardMove> bestLine;

    public LookaheadHintStrategy(int maxDepth, int maxNodes) {
        if (maxDepth < 1 || maxNodes < 1) {
            throw new IllegalArgumentException("Depth and node limits must be positive");
        }
        this.maxDepth = maxDepth;
        this.maxNodes = maxNodes;
    }

    public LookaheadHintStrategy() {
        this(8, 20000);
    }

    @Override
    public Hint suggest(GameState state) {
        if (!MoveGenerator.hasAnyMove(state)) {
            return new Hint(null, "No legal moves are left.");
        }
        nodes = 0;
        bestScore = Integer.MIN_VALUE;
        bestLine = new ArrayList<CardMove>();
        search(state.copy(), new ArrayList<CardMove>(), false);

        CardMove first = bestLine.get(0);
        String text = QuickHintStrategy.explain(first, state);
        if (bestLine.size() > 1) {
            text += " Plan found: " + bestLine.size() + " moves (" + describeLine() + ").";
        }
        text += " [" + nodes + " positions checked]";
        return new Hint(new CardMove(first.getFromId(), first.getToId()), text);
    }

    private void search(GameState state, List<CardMove> line, boolean stockUsed) {
        nodes++;
        List<CardMove> moves = stockUsed ? onlyWasteToFoundation(state) : MoveGenerator.allMoves(state);
        boolean leaf = moves.isEmpty() || line.size() >= maxDepth || nodes >= maxNodes;
        if (leaf) {
            if (!line.isEmpty()) {
                int score = PositionEvaluator.score(state);
                if (score > bestScore) {
                    bestScore = score;
                    bestLine = new ArrayList<CardMove>(line);
                }
            }
            return;
        }
        for (CardMove m : moves) {
            if (nodes >= maxNodes) {
                break;
            }
            CardMove copy = new CardMove(m.getFromId(), m.getToId());
            copy.execute(state);
            line.add(copy);
            boolean usesStock = stockUsed || copy.getFromId().equals(StockPile.ID);
            search(state, line, usesStock);
            line.remove(line.size() - 1);
            copy.undo(state);
        }
        // A position where the player could also stop is evaluated too.
        if (!line.isEmpty()) {
            int score = PositionEvaluator.score(state);
            if (score > bestScore) {
                bestScore = score;
                bestLine = new ArrayList<CardMove>(line);
            }
        }
    }

    private static List<CardMove> onlyWasteToFoundation(GameState state) {
        List<CardMove> result = new ArrayList<CardMove>();
        for (CardMove m : MoveGenerator.foundationMoves(state)) {
            if (!m.getFromId().equals(StockPile.ID)) {
                result.add(m);
            }
        }
        return result;
    }

    private String describeLine() {
        StringBuilder sb = new StringBuilder();
        for (CardMove m : bestLine) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(m.getMovedCard()).append("→").append(m.getToId());
        }
        return sb.toString();
    }

    @Override
    public String getName() {
        return "Look-ahead (depth " + maxDepth + ")";
    }
}
