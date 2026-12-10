package calcsol.storage;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import calcsol.logic.SolitaireGame;
import calcsol.model.GameVariant;

/**
 * User settings (player name, last variant, hint type), stored as a UTF-8
 * properties file. Invalid values in the file fall back to defaults.
 */
public class AppSettings {

    public static final String DEFAULT_NAME = "Player";

    private String playerName = DEFAULT_NAME;
    private GameVariant variant = GameVariant.CLASSIC;
    private boolean lookaheadHints = true;

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String name) {
        this.playerName = SolitaireGame.validateName(name); // throws if invalid
    }

    public GameVariant getVariant() {
        return variant;
    }

    public void setVariant(GameVariant variant) {
        if (variant == null) {
            throw new IllegalArgumentException("Variant must not be null");
        }
        this.variant = variant;
    }

    public boolean isLookaheadHints() {
        return lookaheadHints;
    }

    public void setLookaheadHints(boolean lookaheadHints) {
        this.lookaheadHints = lookaheadHints;
    }

    /** Loads settings; a missing file gives the defaults. */
    public static AppSettings load(Path file) throws StorageException {
        AppSettings s = new AppSettings();
        if (!Files.exists(file)) {
            return s;
        }
        Properties p = new Properties();
        try {
            p.load(new StringReader(TextFiles.readUtf8(file)));
        } catch (IOException | IllegalArgumentException e) {
            throw new StorageException("Settings file is malformed: " + e.getMessage(), e);
        }
        try {
            s.setPlayerName(p.getProperty("playerName", DEFAULT_NAME));
        } catch (IllegalArgumentException e) {
            s.playerName = DEFAULT_NAME;
        }
        try {
            s.setVariant(GameVariant.parse(p.getProperty("variant", "CLASSIC")));
        } catch (IllegalArgumentException e) {
            s.variant = GameVariant.CLASSIC;
        }
        s.lookaheadHints = !"false".equalsIgnoreCase(p.getProperty("lookaheadHints", "true"));
        return s;
    }

    public void save(Path file) throws StorageException {
        Properties p = new Properties();
        p.setProperty("playerName", playerName);
        p.setProperty("variant", variant.name());
        p.setProperty("lookaheadHints", String.valueOf(lookaheadHints));
        StringWriter out = new StringWriter();
        try {
            p.store(out, "Calculation Solitaire settings (UTF-8)");
        } catch (IOException e) {
            throw new StorageException("Could not create settings text: " + e.getMessage(), e);
        }
        AtomicFileWriter.write(file, out.toString());
    }
}
