package calcsol.gui;

/**
 * Receives the player's actions on the board. BoardPanel only reports what
 * the player wants; the frame asks the game logic whether it is allowed.
 */
public interface BoardListener {

    /** The player dragged or clicked a card from one pile to another. */
    void moveRequested(String fromId, String toId);

    /** The player double-clicked a pile: play its top card to a foundation if possible. */
    void quickMoveRequested(String pileId);

    /** A message for the status bar (e.g. "Select a card first"). */
    void boardMessage(String message);
}
