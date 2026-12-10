package calcsol.storage;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import calcsol.logic.SolitaireGame;
import calcsol.model.GameVariant;
import calcsol.model.Move;
import calcsol.model.MoveCodec;

/**
 * Saves and loads an unfinished game as a small UTF-8 text file.
 *
 * <pre>
 * # comment lines start with #
 * format=CALCSOL-SAVE
 * version=1
 * variant=CLASSIC
 * seed=12345
 * player=Sueda
 * elapsedSeconds=95
 * undoCount=2
 * hintCount=1
 * solverUsed=false
 * foundationCards=17
 * moves=S>W1 S>F2 {W1>F3|W2>F1}
 * </pre>
 *
 * Only the seed and the moves are stored; loading deals the seed again and
 * replays every move with full rule checking, so a tampered or corrupted file
 * is detected. In values, a backslash starts an escape: \\ \n \r \t.
 */
public class GameFileStore {

    public static final String FORMAT = "CALCSOL-SAVE";
    public static final int VERSION = 1;
    public static final String EXTENSION = "calcsol";

    private static final String[] REQUIRED_KEYS = {
        "format", "version", "variant", "seed", "player", "elapsedSeconds",
        "undoCount", "hintCount", "solverUsed", "foundationCards", "moves"
    };

    public void save(SolitaireGame game, Path file) throws StorageException {
        StringBuilder sb = new StringBuilder();
        sb.append("# Calculation Solitaire saved game (UTF-8)\n");
        sb.append("format=").append(FORMAT).append('\n');
        sb.append("version=").append(VERSION).append('\n');
        sb.append("variant=").append(game.getVariant().name()).append('\n');
        sb.append("seed=").append(game.getSeed()).append('\n');
        sb.append("player=").append(escape(game.getPlayerName())).append('\n');
        sb.append("elapsedSeconds=").append(game.getElapsedSeconds()).append('\n');
        sb.append("undoCount=").append(game.getUndoCount()).append('\n');
        sb.append("hintCount=").append(game.getHintCount()).append('\n');
        sb.append("solverUsed=").append(game.isSolverUsed()).append('\n');
        sb.append("foundationCards=").append(game.getFoundationCardCount()).append('\n');
        sb.append("moves=").append(MoveCodec.encodeAll(game.getMoveHistory())).append('\n');
        AtomicFileWriter.write(file, sb.toString());
    }

    /**
     * Loads and fully validates a saved game. The returned object is new; the
     * caller replaces its current game only if this method succeeds.
     */
    public SolitaireGame load(Path file) throws StorageException {
        String text = TextFiles.readUtf8(file);
        Map<String, String> values = parse(text);
        for (String key : REQUIRED_KEYS) {
            if (!values.containsKey(key)) {
                throw new StorageException("The file is incomplete: \"" + key + "\" is missing.");
            }
        }
        if (!FORMAT.equals(values.get("format"))) {
            throw new StorageException("This is not a Calculation Solitaire save file.");
        }
        int version = parseInt(values, "version");
        if (version != VERSION) {
            throw new StorageException("Unsupported save file version " + version
                    + " (this program reads version " + VERSION + ").");
        }
        try {
            GameVariant variant = GameVariant.parse(values.get("variant"));
            long seed = parseLong(values, "seed");
            String player = unescape(values.get("player"));
            long elapsed = parseLong(values, "elapsedSeconds");
            int undoCount = parseInt(values, "undoCount");
            int hintCount = parseInt(values, "hintCount");
            boolean solverUsed = parseBoolean(values, "solverUsed");
            int foundationCards = parseInt(values, "foundationCards");
            List<Move> moves = MoveCodec.decodeAll(values.get("moves"));

            SolitaireGame game = SolitaireGame.replay(seed, variant, player, moves, elapsed,
                    undoCount, hintCount, solverUsed);
            if (game.getFoundationCardCount() != foundationCards) {
                throw new StorageException("The file is inconsistent: it says " + foundationCards
                        + " foundation cards, but the moves give " + game.getFoundationCardCount() + ".");
            }
            return game;
        } catch (IllegalArgumentException e) {
            throw new StorageException("The save file is damaged: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------ helpers

    private static Map<String, String> parse(String text) throws StorageException {
        Map<String, String> values = new HashMap<String, String>();
        String[] lines = text.split("\r?\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
                throw new StorageException("Line " + (i + 1) + " is not in key=value form.");
            }
            String key = line.substring(0, eq).trim();
            String value = line.substring(eq + 1).trim();
            if (values.containsKey(key)) {
                throw new StorageException("Line " + (i + 1) + ": \"" + key + "\" appears twice.");
            }
            values.put(key, value);
        }
        if (values.isEmpty()) {
            throw new StorageException("The file is empty.");
        }
        return values;
    }

    private static int parseInt(Map<String, String> values, String key) throws StorageException {
        try {
            return Integer.parseInt(values.get(key));
        } catch (NumberFormatException e) {
            throw new StorageException("\"" + key + "\" must be a whole number, found: " + values.get(key));
        }
    }

    private static long parseLong(Map<String, String> values, String key) throws StorageException {
        try {
            return Long.parseLong(values.get(key));
        } catch (NumberFormatException e) {
            throw new StorageException("\"" + key + "\" must be a whole number, found: " + values.get(key));
        }
    }

    private static boolean parseBoolean(Map<String, String> values, String key) throws StorageException {
        String v = values.get(key);
        if ("true".equalsIgnoreCase(v)) {
            return true;
        }
        if ("false".equalsIgnoreCase(v)) {
            return false;
        }
        throw new StorageException("\"" + key + "\" must be true or false, found: " + v);
    }

    /** Escapes backslash, newline, carriage return and tab. */
    static String escape(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }

    static String unescape(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '\\') {
                sb.append(c);
                continue;
            }
            if (i + 1 >= s.length()) {
                throw new IllegalArgumentException("Text ends with a single backslash.");
            }
            char n = s.charAt(++i);
            switch (n) {
                case '\\': sb.append('\\'); break;
                case 'n': sb.append('\n'); break;
                case 'r': sb.append('\r'); break;
                case 't': sb.append('\t'); break;
                default: throw new IllegalArgumentException("Unknown escape \\" + n);
            }
        }
        return sb.toString();
    }
}
