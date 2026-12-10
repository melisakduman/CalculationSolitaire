package calcsol.model;

/**
 * Thrown when a move breaks the game rules. The message is written for the user.
 */
public class IllegalMoveException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public IllegalMoveException(String message) {
        super(message);
    }
}
