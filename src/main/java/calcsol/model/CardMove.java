package calcsol.model;

/**
 * Moves the top card of one pile to another pile.
 *
 * Piles are stored by id (not by reference) so the same move object can be
 * applied to a copy of the state (used by the hint search and the solver).
 */
public class CardMove implements Move {

    private final String fromId;
    private final String toId;
    private Card movedCard; // remembered after execute(), needed for undo and messages

    public CardMove(String fromId, String toId) {
        if (fromId == null || toId == null) {
            throw new IllegalArgumentException("Pile ids must not be null");
        }
        this.fromId = fromId.trim().toUpperCase();
        this.toId = toId.trim().toUpperCase();
    }

    public String getFromId() {
        return fromId;
    }

    public String getToId() {
        return toId;
    }

    /** The card moved by the last execute(), or null if not executed yet. */
    public Card getMovedCard() {
        return movedCard;
    }

    @Override
    public boolean isLegal(GameState state) {
        return findProblem(state) == null;
    }

    /**
     * Returns a user-friendly reason why the move is illegal, or null if it is legal.
     * All checks go through the abstract Pile type (polymorphism).
     */
    public String findProblem(GameState state) {
        Pile from;
        Pile to;
        try {
            from = state.getPile(fromId);
            to = state.getPile(toId);
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
        if (from == to) {
            return "Choose a different target pile.";
        }
        if (!from.allowsRemoval()) {
            if (from.isEmpty()) {
                return from.getDisplayName() + " is empty.";
            }
            return "Cards cannot be taken from " + from.getDisplayName() + ".";
        }
        Card card = from.peekTop();
        if (!to.canAccept(card, from)) {
            return to.explainRejection(card, from); // overridden per pile type
        }
        return null;
    }

    @Override
    public void execute(GameState state) {
        String problem = findProblem(state);
        if (problem != null) {
            throw new IllegalMoveException(problem);
        }
        // Validation succeeded, so the change cannot fail half-way.
        Pile from = state.getPile(fromId);
        Pile to = state.getPile(toId);
        movedCard = from.popUnchecked();
        to.pushUnchecked(movedCard);
    }

    @Override
    public void undo(GameState state) {
        Pile from = state.getPile(fromId);
        Pile to = state.getPile(toId);
        if (movedCard == null || !movedCard.equals(to.peekTop())) {
            throw new IllegalStateException("Cannot undo " + encode() + ": the board does not match.");
        }
        from.pushUnchecked(to.popUnchecked());
    }

    @Override
    public String describe() {
        String cardText = movedCard == null ? "Card" : movedCard.toString();
        return cardText + " from " + pileName(fromId) + " to " + pileName(toId);
    }

    @Override
    public String encode() {
        return fromId + ">" + toId;
    }

    /** Parses "S>F3" style text. */
    public static CardMove decode(String text) {
        if (text == null) {
            throw new IllegalArgumentException("Missing move");
        }
        String[] parts = text.trim().split(">");
        if (parts.length != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
            throw new IllegalArgumentException("Invalid move text: " + text);
        }
        return new CardMove(parts[0], parts[1]);
    }

    private static String pileName(String id) {
        if (id.equals(StockPile.ID)) {
            return "Stock";
        }
        if (id.startsWith("W")) {
            return "Waste " + id.substring(1);
        }
        if (id.startsWith("F")) {
            return "Foundation " + id.substring(1);
        }
        return id;
    }

    @Override
    public String toString() {
        return encode();
    }
}
