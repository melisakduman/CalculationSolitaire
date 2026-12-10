package calcsol.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Converts moves to and from the text used in save files.
 * Format: moves separated by spaces; a CardMove is "S>F2"; a CompositeMove is "{W1>F3|W2>F1}".
 */
public final class MoveCodec {

    private MoveCodec() {
        // utility class
    }

    public static String encodeAll(List<Move> moves) {
        StringBuilder sb = new StringBuilder();
        for (Move m : moves) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(m.encode());
        }
        return sb.toString();
    }

    /** @throws IllegalArgumentException with a clear message if the text is malformed */
    public static List<Move> decodeAll(String text) {
        List<Move> moves = new ArrayList<Move>();
        if (text == null || text.trim().isEmpty()) {
            return moves;
        }
        String[] tokens = text.trim().split("\\s+");
        for (int i = 0; i < tokens.length; i++) {
            try {
                moves.add(decode(tokens[i]));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Move " + (i + 1) + ": " + e.getMessage());
            }
        }
        return moves;
    }

    public static Move decode(String token) {
        if (token.startsWith("{")) {
            if (!token.endsWith("}") || token.length() < 3) {
                throw new IllegalArgumentException("Invalid grouped move: " + token);
            }
            String inner = token.substring(1, token.length() - 1);
            List<Move> parts = new ArrayList<Move>();
            for (String p : inner.split("\\|")) {
                parts.add(CardMove.decode(p));
            }
            return new CompositeMove("Auto-play", parts);
        }
        return CardMove.decode(token);
    }
}
