package calcsol.logic;

import calcsol.model.GameState;

/**
 * Suggests a move for the current position.
 *
 * Application-defined interface (Strategy pattern) with two implementations:
 * {@link QuickHintStrategy} (looks one move ahead) and
 * {@link LookaheadHintStrategy} (bounded depth-first search).
 * The GUI keeps a HintStrategy reference and the user chooses which object it refers to.
 * Hints only use information the player can see (the stock order stays hidden).
 */
public interface HintStrategy {

    Hint suggest(GameState state);

    String getName();
}
