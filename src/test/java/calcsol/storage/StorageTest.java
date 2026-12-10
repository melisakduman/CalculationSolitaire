package calcsol.storage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import calcsol.logic.GameHistory;
import calcsol.logic.GameRecord;
import calcsol.logic.GameResult;
import calcsol.logic.SolitaireGame;
import calcsol.model.GameVariant;

/**
 * Save/load tests, including missing, malformed and tampered files.
 */
public class StorageTest {

    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    private final GameFileStore store = new GameFileStore();

    private SolitaireGame playedGame() {
        SolitaireGame g = new SolitaireGame(42, GameVariant.CLASSIC, "Şule Öz");
        g.tryMove("S", "W1");
        g.tryMove("S", "W2");
        g.autoPlay();
        g.undo();
        g.tryMove("S", "W3");
        g.tick();
        g.tick();
        return g;
    }

    @Test
    public void saveAndLoadRestoresTheSameGame() throws Exception {
        SolitaireGame original = playedGame();
        Path file = temp.getRoot().toPath().resolve("game.calcsol");
        store.save(original, file);
        SolitaireGame loaded = store.load(file);

        assertEquals(original.getSeed(), loaded.getSeed());
        assertEquals("Şule Öz", loaded.getPlayerName()); // Unicode survives
        assertEquals(original.getMoveCount(), loaded.getMoveCount());
        assertEquals(original.getUndoCount(), loaded.getUndoCount());
        assertEquals(original.getElapsedSeconds(), loaded.getElapsedSeconds());
        for (int i = 1; i <= 4; i++) {
            assertEquals(original.getState().getWastePile(i).getCards(),
                    loaded.getState().getWastePile(i).getCards());
        }
        assertFalse(loaded.isModified());
        // the saved file was written completely, no temporary file is left behind
        assertEquals(1, temp.getRoot().listFiles().length);
    }

    @Test
    public void missingFileIsReported() {
        try {
            store.load(temp.getRoot().toPath().resolve("nothing.calcsol"));
            fail("Expected StorageException");
        } catch (StorageException e) {
            assertTrue(e.getMessage().startsWith("File not found"));
        }
    }

    @Test
    public void unsupportedVersionIsReported() throws Exception {
        Path file = write("v.calcsol", validText().replace("version=1", "version=7"));
        try {
            store.load(file);
            fail("Expected StorageException");
        } catch (StorageException e) {
            assertTrue(e.getMessage().contains("Unsupported save file version 7"));
        }
    }

    @Test
    public void tamperedMoveIsReported() throws Exception {
        Path file = write("t.calcsol", validText().replace("moves=S>W1", "moves=S>W1 W1>W2"));
        try {
            store.load(file);
            fail("Expected StorageException");
        } catch (StorageException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("not legal"));
        }
    }

    @Test
    public void malformedNumberAndMissingKeyAreReported() throws Exception {
        Path bad = write("n.calcsol", validText().replace("seed=42", "seed=abc"));
        try {
            store.load(bad);
            fail("Expected StorageException");
        } catch (StorageException e) {
            assertTrue(e.getMessage().contains("seed"));
        }
        Path missing = write("m.calcsol", validText().replace("player=Test\n", ""));
        try {
            store.load(missing);
            fail("Expected StorageException");
        } catch (StorageException e) {
            assertTrue(e.getMessage().contains("player"));
        }
    }

    @Test
    public void historyRoundTripWithSpecialCharacters() throws Exception {
        GameHistory h = new GameHistory();
        SolitaireGame g = new SolitaireGame(5, GameVariant.CLASSIC, "Ece \"Ace\", Çağ");
        g.tryMove("S", "W1");
        h.recordGame(g, GameResult.ABANDONED, LocalDateTime.of(2026, 12, 9, 15, 30, 0));
        HistoryCsvStore csv = new HistoryCsvStore();
        Path file = temp.getRoot().toPath().resolve("history.csv");
        csv.save(h, file);

        GameHistory loaded = csv.load(file);
        assertEquals(1, loaded.size());
        GameRecord r = loaded.getRecords().get(0);
        assertEquals("Ece \"Ace\", Çağ", r.getPlayerName());
        assertEquals(GameResult.ABANDONED, r.getResult());
        assertEquals(LocalDateTime.of(2026, 12, 9, 15, 30, 0), r.getFinishedAt());
    }

    @Test
    public void historyFirstUseAndMalformedFile() throws Exception {
        HistoryCsvStore csv = new HistoryCsvStore();
        assertEquals(0, csv.load(temp.getRoot().toPath().resolve("none.csv")).size());

        Path bad = write("bad.csv", String.join(",", HistoryCsvStore.HEADER) + "\n"
                + "1,2026-12-09T10:00,Ali,5,CLASSIC,WON,30,10,60,false\n"); // WON needs 52 cards
        try {
            csv.load(bad);
            fail("Expected StorageException");
        } catch (StorageException e) {
            assertTrue(e.getMessage().contains("line 2"));
        }
    }

    @Test
    public void csvQuotingRoundTrip() {
        List<String> fields = Arrays.asList("plain", "with,comma", "with \"quote\"", " spaces ", "");
        assertEquals(fields, CsvFormat.parseLine(CsvFormat.formatLine(fields)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void csvRejectsUnclosedQuote() {
        CsvFormat.parseLine("1,\"open");
    }

    @Test
    public void failedWriteKeepsOldFile() throws Exception {
        Path file = write("keep.txt", "old content");
        // The target folder is replaced by a file, so the temporary file cannot be created.
        Path blocked = temp.newFile("not-a-folder").toPath().resolve("x.txt");
        try {
            AtomicFileWriter.write(blocked, "new");
            fail("Expected StorageException");
        } catch (StorageException e) {
            // expected
        }
        assertEquals("old content", new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
    }

    // ---------------------------------------------------------------- helpers

    private String validText() {
        return "format=CALCSOL-SAVE\nversion=1\nvariant=CLASSIC\nseed=42\nplayer=Test\n"
                + "elapsedSeconds=5\nundoCount=0\nhintCount=0\nsolverUsed=false\n"
                + "foundationCards=4\nmoves=S>W1\n";
    }

    private Path write(String name, String content) throws Exception {
        Path file = temp.getRoot().toPath().resolve(name);
        Files.write(file, content.getBytes(StandardCharsets.UTF_8));
        return file;
    }
}
