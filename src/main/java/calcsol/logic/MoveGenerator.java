package calcsol.logic;

import java.util.ArrayList;
import java.util.List;

import calcsol.model.CardMove;
import calcsol.model.FoundationPile;
import calcsol.model.GameState;
import calcsol.model.Pile;
import calcsol.model.StockPile;
import calcsol.model.WastePile;

/**
 * Lists the legal moves in a position.
 * Moves that only differ by which empty waste pile is used are reported once.
 */
public final class MoveGenerator {

    private MoveGenerator() {
        // utility class
    }

    /** All moves that put a card on a foundation (from the stock or a waste pile). */
    public static List<CardMove> foundationMoves(GameState state) {
        List<CardMove> moves = new ArrayList<CardMove>();
        List<Pile> sources = new ArrayList<Pile>();
        sources.addAll(state.getWastePiles());
        sources.add(state.getStock());
        for (Pile source : sources) {
            if (!source.allowsRemoval()) {
                continue;
            }
            for (FoundationPile f : state.getFoundations()) {
                if (f.canAccept(source.peekTop(), source)) {
                    moves.add(new CardMove(source.getId(), f.getId()));
                }
            }
        }
        return moves;
    }

    /** Moves of the stock card to a waste pile (only the first empty pile is listed). */
    public static List<CardMove> stockToWasteMoves(GameState state) {
        List<CardMove> moves = new ArrayList<CardMove>();
        StockPile stock = state.getStock();
        if (!stock.allowsRemoval()) {
            return moves;
        }
        boolean emptyListed = false;
        for (WastePile w : state.getWastePiles()) {
            if (w.isEmpty()) {
                if (emptyListed) {
                    continue; // another empty pile would give an equivalent position
                }
                emptyListed = true;
            }
            moves.add(new CardMove(stock.getId(), w.getId()));
        }
        return moves;
    }

    /** Every legal move: foundation moves first, then stock-to-waste moves. */
    public static List<CardMove> allMoves(GameState state) {
        List<CardMove> moves = foundationMoves(state);
        moves.addAll(stockToWasteMoves(state));
        return moves;
    }

    public static boolean hasAnyMove(GameState state) {
        return !allMoves(state).isEmpty();
    }
}
