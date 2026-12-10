package calcsol.model;

/**
 * An undoable action on a GameState (Command pattern).
 *
 * Application-defined interface with two implementations:
 * {@link CardMove} (one card) and {@link CompositeMove} (several moves that are
 * done and undone together, used by "Auto-play"). The undo stack in
 * SolitaireGame stores Move references, so execute/undo are called polymorphically.
 */
public interface Move {

    /** True if the move can be executed on the given state now. */
    boolean isLegal(GameState state);

    /**
     * Performs the move. Either the whole move succeeds or the state is unchanged.
     * @throws IllegalMoveException if the move is not legal
     */
    void execute(GameState state);

    /** Reverses a move that was executed on this state. */
    void undo(GameState state);

    /** Text for the user, e.g. "7♥ from Stock to Foundation 3". */
    String describe();

    /** Compact text used in save files, e.g. "S>F3". */
    String encode();
}
