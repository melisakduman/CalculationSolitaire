package calcsol.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Several moves executed and undone as one step (used by "Auto-play").
 * Composition: a CompositeMove HAS-A list of Move objects.
 */
public class CompositeMove implements Move {

    private final List<Move> parts;
    private final String label;

    public CompositeMove(String label, List<Move> parts) {
        if (parts == null || parts.isEmpty()) {
            throw new IllegalArgumentException("A composite move needs at least one part");
        }
        this.label = label == null ? "Auto-play" : label;
        this.parts = new ArrayList<Move>(parts); // defensive copy
    }

    public List<Move> getParts() {
        return Collections.unmodifiableList(parts);
    }

    @Override
    public boolean isLegal(GameState state) {
        // Each part depends on the previous ones, so test on a copy.
        GameState trial = state.copy();
        try {
            for (Move m : parts) {
                m.execute(trial);
            }
            return true;
        } catch (IllegalMoveException e) {
            return false;
        }
    }

    @Override
    public void execute(GameState state) {
        int done = 0;
        try {
            for (Move m : parts) {
                m.execute(state);
                done++;
            }
        } catch (IllegalMoveException e) {
            // Roll back the parts that were already executed: all or nothing.
            for (int i = done - 1; i >= 0; i--) {
                parts.get(i).undo(state);
            }
            throw e;
        }
    }

    @Override
    public void undo(GameState state) {
        for (int i = parts.size() - 1; i >= 0; i--) {
            parts.get(i).undo(state);
        }
    }

    @Override
    public String describe() {
        return label + " (" + parts.size() + (parts.size() == 1 ? " card)" : " cards)");
    }

    /** Encoded as {S>F1|W2>F3}. */
    @Override
    public String encode() {
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                sb.append('|');
            }
            sb.append(parts.get(i).encode());
        }
        sb.append('}');
        return sb.toString();
    }

    @Override
    public String toString() {
        return encode();
    }
}
