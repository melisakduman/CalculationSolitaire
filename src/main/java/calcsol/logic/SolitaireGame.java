package calcsol.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import calcsol.model.CardMove;
import calcsol.model.CompositeMove;
import calcsol.model.GameState;
import calcsol.model.GameVariant;
import calcsol.model.IllegalMoveException;
import calcsol.model.Move;

/**
 * One game session: the position, undo/redo stacks, counters and flags.
 *
 * This is the business-logic class the GUI calls. Every public operation
 * validates first and changes nothing when it fails, so it can be tested
 * without the GUI (see SolitaireGameTest).
 */
public class SolitaireGame {

    public static final int MAX_NAME_LENGTH = 30;

    private final long seed;
    private final GameVariant variant;
    private final String playerName;
    private final GameState state;

    private final List<Move> undoStack = new ArrayList<Move>(); // also the move history
    private final List<Move> redoStack = new ArrayList<Move>();

    private long elapsedSeconds;
    private int undoCount;
    private int hintCount;
    private boolean solverUsed;
    private boolean modified;   // changed since last save
    private boolean resultRecorded;

    public SolitaireGame(long seed, GameVariant variant, String playerName) {
        if (variant == null) {
            throw new IllegalArgumentException("Variant must not be null");
        }
        this.seed = seed;
        this.variant = variant;
        this.playerName = validateName(playerName);
        this.state = GameState.deal(seed, variant);
    }

    /** Checks and cleans a player name. */
    public static String validateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Player name must not be empty.");
        }
        String trimmed = name.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Player name must be at most " + MAX_NAME_LENGTH + " characters.");
        }
        for (int i = 0; i < trimmed.length(); i++) {
            if (Character.isISOControl(trimmed.charAt(i))) {
                throw new IllegalArgumentException("Player name contains an invalid character.");
            }
        }
        return trimmed;
    }

    /**
     * Rebuilds a game by replaying its moves from the seed (used when loading a file).
     * The game is built completely before it is returned, so a failure never
     * affects the game that is currently open.
     * @throws IllegalArgumentException if a move is illegal or a counter is invalid
     */
    public static SolitaireGame replay(long seed, GameVariant variant, String playerName,
                                       List<Move> moves, long elapsedSeconds, int undoCount,
                                       int hintCount, boolean solverUsed) {
        if (elapsedSeconds < 0 || undoCount < 0 || hintCount < 0) {
            throw new IllegalArgumentException("Counters must not be negative.");
        }
        SolitaireGame game = new SolitaireGame(seed, variant, playerName);
        for (int i = 0; i < moves.size(); i++) {
            Move m = moves.get(i);
            try {
                m.execute(game.state);
            } catch (IllegalMoveException e) {
                throw new IllegalArgumentException("Move " + (i + 1) + " (" + m.encode()
                        + ") is not legal: " + e.getMessage());
            }
            game.undoStack.add(m);
        }
        if (!game.state.hasCompleteDeck()) {
            throw new IllegalArgumentException("Card check failed after replay.");
        }
        game.elapsedSeconds = elapsedSeconds;
        game.undoCount = undoCount;
        game.hintCount = hintCount;
        game.solverUsed = solverUsed;
        game.modified = false;
        return game;
    }

    // ------------------------------------------------------------ actions

    /** Tries to move the top card of one pile to another. */
    public MoveResult tryMove(String fromId, String toId) {
        if (isOver()) {
            return MoveResult.fail("The game is over. Start a new game or undo.");
        }
        CardMove move;
        try {
            move = new CardMove(fromId, toId);
        } catch (IllegalArgumentException e) {
            return MoveResult.fail(e.getMessage());
        }
        return perform(move);
    }

    /** Executes any move object (used for hints and the solver replay). */
    public MoveResult perform(Move move) {
        if (isOver()) {
            return MoveResult.fail("The game is over. Start a new game or undo.");
        }
        try {
            move.execute(state);
        } catch (IllegalMoveException e) {
            return MoveResult.fail(e.getMessage()); // nothing was changed
        } catch (IllegalArgumentException e) {
            return MoveResult.fail(e.getMessage());
        }
        undoStack.add(move);
        redoStack.clear();
        modified = true;
        return MoveResult.ok(move.describe() + finishText());
    }

    /**
     * Plays every card that can go to a foundation, repeatedly, as ONE undoable step.
     */
    public MoveResult autoPlay() {
        if (isOver()) {
            return MoveResult.fail("The game is over.");
        }
        GameState trial = state.copy();
        List<Move> parts = new ArrayList<Move>();
        List<CardMove> moves = MoveGenerator.foundationMoves(trial);
        while (!moves.isEmpty()) {
            CardMove m = moves.get(0);
            m.execute(trial);
            parts.add(new CardMove(m.getFromId(), m.getToId()));
            moves = MoveGenerator.foundationMoves(trial);
        }
        if (parts.isEmpty()) {
            return MoveResult.fail("No card can be played to a foundation right now.");
        }
        return perform(new CompositeMove("Auto-play", parts));
    }

    public MoveResult undo() {
        if (undoStack.isEmpty()) {
            return MoveResult.fail("There is nothing to undo.");
        }
        Move last = undoStack.remove(undoStack.size() - 1);
        last.undo(state);
        redoStack.add(last);
        undoCount++;
        modified = true;
        return MoveResult.ok("Undone: " + last.describe());
    }

    public MoveResult redo() {
        if (redoStack.isEmpty()) {
            return MoveResult.fail("There is nothing to redo.");
        }
        Move next = redoStack.get(redoStack.size() - 1);
        try {
            next.execute(state);
        } catch (IllegalMoveException e) {
            redoStack.clear();
            return MoveResult.fail("Redo is no longer possible: " + e.getMessage());
        }
        redoStack.remove(redoStack.size() - 1);
        undoStack.add(next);
        modified = true;
        return MoveResult.ok("Redone: " + next.describe() + finishText());
    }

    public Hint getHint(HintStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("Hint strategy must not be null");
        }
        if (isWon()) {
            return new Hint(null, "The game is already won.");
        }
        hintCount++;
        return strategy.suggest(state);
    }

    /** Called by the GUI timer once per second while the game is running. */
    public void tick() {
        if (!isOver()) {
            elapsedSeconds++;
        }
    }

    public void markSolverUsed() {
        solverUsed = true;
        modified = true;
    }

    public void markSaved() {
        modified = false;
    }

    public void markResultRecorded() {
        resultRecorded = true;
    }

    // ------------------------------------------------------------ queries

    private String finishText() {
        if (state.isWon()) {
            return " - All 52 cards are on the foundations. You win!";
        }
        if (isStuck()) {
            return " - No more moves are possible.";
        }
        return "";
    }

    public boolean isWon() {
        return state.isWon();
    }

    /** True when no legal move exists and the game is not won. */
    public boolean isStuck() {
        return !state.isWon() && !MoveGenerator.hasAnyMove(state);
    }

    public boolean isOver() {
        return isWon() || isStuck();
    }

    /** True if at least one move has been made. */
    public boolean hasProgress() {
        return !undoStack.isEmpty() || undoCount > 0;
    }

    /** Read-only access to the position (the GUI only reads it). */
    public GameState getState() {
        return state;
    }

    public List<Move> getMoveHistory() {
        return Collections.unmodifiableList(undoStack);
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public int getMoveCount() {
        return undoStack.size();
    }

    public long getSeed() {
        return seed;
    }

    public GameVariant getVariant() {
        return variant;
    }

    public String getPlayerName() {
        return playerName;
    }

    public long getElapsedSeconds() {
        return elapsedSeconds;
    }

    public int getUndoCount() {
        return undoCount;
    }

    public int getHintCount() {
        return hintCount;
    }

    public boolean isSolverUsed() {
        return solverUsed;
    }

    public boolean isModified() {
        return modified;
    }

    public boolean isResultRecorded() {
        return resultRecorded;
    }

    public int getFoundationCardCount() {
        return state.getFoundationCardCount();
    }
}
