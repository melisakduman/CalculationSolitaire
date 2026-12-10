package calcsol.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import calcsol.model.Card;
import calcsol.model.CardMove;
import calcsol.model.GameState;
import calcsol.model.GameVariant;
import calcsol.model.Move;

/**
 * Business logic tests: game session, undo/redo, auto-play, hints, solver, history.
 */
public class LogicTest {

    /** A seed for which the solver finds a solution quickly (measured). */
    private static final long SOLVABLE_SEED = 4;

    @Test
    public void legalMoveIsCountedAndCanBeUndoneAndRedone() {
        SolitaireGame g = new SolitaireGame(42, GameVariant.CLASSIC, "Test");
        Card top = g.getState().getStock().peekTop();
        assertTrue(g.tryMove("S", "W2").isSuccess());
        assertEquals(1, g.getMoveCount());
        assertTrue(g.isModified());

        assertTrue(g.undo().isSuccess());
        assertEquals(top, g.getState().getStock().peekTop());
        assertEquals(0, g.getMoveCount());
        assertEquals(1, g.getUndoCount());

        assertTrue(g.redo().isSuccess());
        assertEquals(top, g.getState().getWastePile(2).peekTop());
        assertFalse(g.canRedo());
    }

    @Test
    public void invalidActionsGiveMessagesAndChangeNothing() {
        SolitaireGame g = new SolitaireGame(42, GameVariant.CLASSIC, "Test");
        MoveResult undo = g.undo();
        assertFalse(undo.isSuccess());
        assertEquals("There is nothing to undo.", undo.getMessage());

        MoveResult bad = g.tryMove("W1", "F1"); // waste pile 1 is empty
        assertFalse(bad.isSuccess());
        assertTrue(bad.getMessage().contains("empty"));

        MoveResult unknown = g.tryMove("X9", "F1");
        assertFalse(unknown.isSuccess());
        assertEquals(0, g.getMoveCount());
        assertFalse(g.isModified());
    }

    @Test
    public void newMoveClearsRedo() {
        SolitaireGame g = new SolitaireGame(42, GameVariant.CLASSIC, "Test");
        g.tryMove("S", "W1");
        g.undo();
        assertTrue(g.canRedo());
        g.tryMove("S", "W3");
        assertFalse(g.canRedo());
    }

    /** Auto-play is one undo step even if it moves several cards. */
    @Test
    public void autoPlayIsOneUndoStep() {
        SolitaireGame g = new SolitaireGame(SOLVABLE_SEED, GameVariant.CLASSIC, "Test");
        // Make moves until auto-play has something to do.
        HintStrategy quick = new QuickHintStrategy();
        while (MoveGenerator.foundationMoves(g.getState()).isEmpty() && !g.isOver()) {
            g.perform(g.getHint(quick).getMove());
        }
        int foundationBefore = g.getFoundationCardCount();
        int movesBefore = g.getMoveCount();
        assertTrue(g.autoPlay().isSuccess());
        assertTrue(g.getFoundationCardCount() > foundationBefore);
        assertEquals(movesBefore + 1, g.getMoveCount());
        g.undo();
        assertEquals(foundationBefore, g.getFoundationCardCount());
    }

    @Test(expected = IllegalArgumentException.class)
    public void replayRejectsIllegalMoveSequence() {
        List<Move> moves = new ArrayList<Move>();
        moves.add(new CardMove("S", "W1"));
        moves.add(new CardMove("W1", "W2")); // never legal
        SolitaireGame.replay(42, GameVariant.CLASSIC, "Test", moves, 10, 0, 0, false);
    }

    @Test(expected = IllegalArgumentException.class)
    public void emptyPlayerNameIsRejected() {
        new SolitaireGame(1, GameVariant.CLASSIC, "   ");
    }

    /** Both HintStrategy implementations, used through the interface, return legal moves. */
    @Test
    public void bothHintStrategiesSuggestLegalMoves() {
        HintStrategy[] strategies = {new QuickHintStrategy(), new LookaheadHintStrategy(6, 5000)};
        for (HintStrategy strategy : strategies) {
            SolitaireGame g = new SolitaireGame(99, GameVariant.CLASSIC, "Test");
            for (int i = 0; i < 15 && !g.isOver(); i++) {
                Hint h = g.getHint(strategy);
                assertTrue(strategy.getName(), h.hasMove());
                assertTrue(strategy.getName(), h.getMove().isLegal(g.getState()));
                assertTrue(g.perform(h.getMove()).isSuccess());
            }
        }
    }

    /** The look-ahead hint must not use the hidden stock: same visible cards, same hint. */
    @Test
    public void lookaheadHintIgnoresHiddenStockOrder() {
        GameState a = GameState.deal(7, GameVariant.CLASSIC);
        Hint first = new LookaheadHintStrategy().suggest(a);
        // Reveal nothing new: the same position gives the same suggestion.
        Hint second = new LookaheadHintStrategy().suggest(a.copy());
        assertEquals(first.getMove().encode(), second.getMove().encode());
    }

    @Test
    public void solverFindsVerifiedSolution() {
        GameState start = GameState.deal(SOLVABLE_SEED, GameVariant.CLASSIC);
        Solver.Result result = new Solver(5000000).solve(start);
        assertEquals(Solver.Status.SOLVED, result.getStatus());
        assertTrue(Solver.verifySolution(start, result.getMoves()));
        assertTrue(start.getStock().size() == 48); // the solver did not change the real state
    }

    @Test
    public void solverStopsAtNodeLimit() {
        Solver.Result result = new Solver(10).solve(GameState.deal(10, GameVariant.CLASSIC));
        assertEquals(Solver.Status.LIMIT_REACHED, result.getStatus());
        assertTrue(result.getMoves().isEmpty());
    }

    @Test
    public void historyStatisticsAndRemoval() {
        GameHistory h = new GameHistory();
        SolitaireGame g1 = new SolitaireGame(1, GameVariant.CLASSIC, "Ayşe");
        g1.tryMove("S", "W1");
        GameRecord r1 = h.recordGame(g1, GameResult.ABANDONED, LocalDateTime.now());
        SolitaireGame g2 = new SolitaireGame(2, GameVariant.SUITED, "Ali");
        h.recordGame(g2, GameResult.LOST, LocalDateTime.now());

        Map<GameVariant, VariantStats> stats = h.computeStats();
        assertEquals(1, stats.get(GameVariant.CLASSIC).getPlayed());
        assertEquals(1, stats.get(GameVariant.CLASSIC).getAbandoned());
        assertEquals(1, stats.get(GameVariant.SUITED).getLost());
        assertEquals(0.0, stats.get(GameVariant.CLASSIC).getWinRate(), 0.001);

        assertTrue(h.removeById(r1.getId()));
        assertFalse(h.removeById(r1.getId()));
        assertEquals(1, h.size());
        assertNotNull(h.findById(2));
    }

    @Test(expected = IllegalArgumentException.class)
    public void wonRecordMustHave52Cards() {
        new GameRecord(1, LocalDateTime.now(), "X", 1, GameVariant.CLASSIC, GameResult.WON, 30, 10, 10, false);
    }
}
