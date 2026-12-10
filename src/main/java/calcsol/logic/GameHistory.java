package calcsol.logic;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import calcsol.model.GameVariant;

/**
 * The list of finished games. The list is private; callers get a read-only view
 * and change it only through validated methods.
 */
public class GameHistory {

    private final List<GameRecord> records = new ArrayList<GameRecord>();
    private long nextId = 1;

    /** Builds a history from loaded records; rejects duplicate ids. */
    public static GameHistory fromRecords(List<GameRecord> loaded) {
        GameHistory history = new GameHistory();
        for (GameRecord r : loaded) {
            history.addExisting(r);
        }
        return history;
    }

    private void addExisting(GameRecord r) {
        if (findById(r.getId()) != null) {
            throw new IllegalArgumentException("Duplicate record id: " + r.getId());
        }
        records.add(r);
        if (r.getId() >= nextId) {
            nextId = r.getId() + 1;
        }
    }

    /** Creates a record for a finished game and adds it. */
    public GameRecord recordGame(SolitaireGame game, GameResult result, LocalDateTime when) {
        if (game == null || result == null || when == null) {
            throw new IllegalArgumentException("Game, result and time are required.");
        }
        GameRecord r = new GameRecord(nextId, when, game.getPlayerName(), game.getSeed(),
                game.getVariant(), result, game.getFoundationCardCount(), game.getMoveCount(),
                game.getElapsedSeconds(), game.isSolverUsed());
        nextId++;
        records.add(r);
        return r;
    }

    public GameRecord findById(long id) {
        for (GameRecord r : records) {
            if (r.getId() == id) {
                return r;
            }
        }
        return null;
    }

    /** Removes the record with this id; returns false if it does not exist. */
    public boolean removeById(long id) {
        Iterator<GameRecord> it = records.iterator();
        while (it.hasNext()) {
            if (it.next().getId() == id) {
                it.remove();
                return true;
            }
        }
        return false;
    }

    public List<GameRecord> getRecords() {
        return Collections.unmodifiableList(records);
    }

    public int size() {
        return records.size();
    }

    /** Statistics per variant (a Map, as covered in the course). */
    public Map<GameVariant, VariantStats> computeStats() {
        Map<GameVariant, VariantStats> stats = new LinkedHashMap<GameVariant, VariantStats>();
        for (GameVariant v : GameVariant.values()) {
            stats.put(v, new VariantStats());
        }
        for (GameRecord r : records) {
            stats.get(r.getVariant()).add(r);
        }
        return stats;
    }
}
