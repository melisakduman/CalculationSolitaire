package calcsol.logic;

import calcsol.model.CardMove;

/**
 * A suggested move and the reason for it. The move is null when no move exists.
 */
public class Hint {

    private final CardMove move;
    private final String explanation;

    public Hint(CardMove move, String explanation) {
        this.move = move;
        this.explanation = explanation == null ? "" : explanation;
    }

    public CardMove getMove() {
        return move;
    }

    public boolean hasMove() {
        return move != null;
    }

    public String getExplanation() {
        return explanation;
    }
}
