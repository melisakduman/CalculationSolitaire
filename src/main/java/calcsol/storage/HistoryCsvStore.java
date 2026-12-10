package calcsol.storage;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import calcsol.logic.GameHistory;
import calcsol.logic.GameRecord;
import calcsol.logic.GameResult;
import calcsol.model.GameVariant;

/**
 * Stores the game history as a UTF-8 CSV file with this header:
 * id,finishedAt,player,seed,variant,result,foundationCards,moves,seconds,assisted
 * Dates use ISO-8601 (e.g. 2026-12-09T16:20:05).
 */
public class HistoryCsvStore {

    public static final List<String> HEADER = Arrays.asList(
            "id", "finishedAt", "player", "seed", "variant", "result",
            "foundationCards", "moves", "seconds", "assisted");

    public void save(GameHistory history, Path file) throws StorageException {
        StringBuilder sb = new StringBuilder();
        sb.append(CsvFormat.formatLine(HEADER)).append('\n');
        for (GameRecord r : history.getRecords()) {
            List<String> fields = new ArrayList<String>();
            fields.add(String.valueOf(r.getId()));
            fields.add(r.getFinishedAt().withNano(0).toString());
            fields.add(r.getPlayerName());
            fields.add(String.valueOf(r.getSeed()));
            fields.add(r.getVariant().name());
            fields.add(r.getResult().name());
            fields.add(String.valueOf(r.getFoundationCards()));
            fields.add(String.valueOf(r.getMoves()));
            fields.add(String.valueOf(r.getSeconds()));
            fields.add(String.valueOf(r.isAssisted()));
            sb.append(CsvFormat.formatLine(fields)).append('\n');
        }
        AtomicFileWriter.write(file, sb.toString());
    }

    /**
     * Loads the history. A missing file means first use and gives an empty history.
     * Any malformed line rejects the whole file (the caller keeps its current data).
     */
    public GameHistory load(Path file) throws StorageException {
        if (!Files.exists(file)) {
            return new GameHistory();
        }
        String text = TextFiles.readUtf8(file);
        String[] lines = text.split("\r?\n");
        if (lines.length == 0 || lines[0].trim().isEmpty()) {
            return new GameHistory(); // empty file
        }
        List<String> header;
        try {
            header = CsvFormat.parseLine(lines[0]);
        } catch (IllegalArgumentException e) {
            throw new StorageException("History file header is malformed: " + e.getMessage());
        }
        if (!header.equals(HEADER)) {
            throw new StorageException("History file has an unsupported header: " + lines[0]);
        }
        List<GameRecord> records = new ArrayList<GameRecord>();
        for (int i = 1; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            try {
                records.add(parseRecord(CsvFormat.parseLine(lines[i])));
            } catch (IllegalArgumentException e) {
                throw new StorageException("History file, line " + (i + 1) + ": " + e.getMessage());
            } catch (DateTimeParseException e) {
                throw new StorageException("History file, line " + (i + 1) + ": invalid date.");
            }
        }
        try {
            return GameHistory.fromRecords(records);
        } catch (IllegalArgumentException e) {
            throw new StorageException("History file: " + e.getMessage());
        }
    }

    private static GameRecord parseRecord(List<String> f) {
        if (f.size() != HEADER.size()) {
            throw new IllegalArgumentException("expected " + HEADER.size() + " fields but found " + f.size());
        }
        return new GameRecord(
                Long.parseLong(f.get(0).trim()),
                LocalDateTime.parse(f.get(1).trim()),
                f.get(2),
                Long.parseLong(f.get(3).trim()),
                GameVariant.parse(f.get(4)),
                GameResult.parse(f.get(5)),
                Integer.parseInt(f.get(6).trim()),
                Integer.parseInt(f.get(7).trim()),
                Long.parseLong(f.get(8).trim()),
                parseBoolean(f.get(9)));
    }

    private static boolean parseBoolean(String s) {
        if ("true".equalsIgnoreCase(s.trim())) {
            return true;
        }
        if ("false".equalsIgnoreCase(s.trim())) {
            return false;
        }
        throw new IllegalArgumentException("assisted must be true or false: " + s);
    }
}
