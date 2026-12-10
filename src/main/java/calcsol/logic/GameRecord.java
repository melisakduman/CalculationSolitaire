package calcsol.logic;

import java.time.LocalDateTime;

import calcsol.model.GameState;
import calcsol.model.GameVariant;

/**
 * One row of the game history. Immutable; the constructor validates every field.
 * The id is a stable identifier so a row can be found again after sorting/filtering.
 */
public class GameRecord {

    private final long id;
    private final LocalDateTime finishedAt;
    private final String playerName;
    private final long seed;
    private final GameVariant variant;
    private final GameResult result;
    private final int foundationCards;
    private final int moves;
    private final long seconds;
    private final boolean assisted;

    public GameRecord(long id, LocalDateTime finishedAt, String playerName, long seed,
                      GameVariant variant, GameResult result, int foundationCards,
                      int moves, long seconds, boolean assisted) {
        if (id <= 0) {
            throw new IllegalArgumentException("Record id must be positive: " + id);
        }
        if (finishedAt == null || variant == null || result == null) {
            throw new IllegalArgumentException("Date, variant and result are required.");
        }
        if (foundationCards < 4 || foundationCards > GameState.TOTAL_CARDS) {
            throw new IllegalArgumentException("Foundation cards must be 4-52: " + foundationCards);
        }
        if (result == GameResult.WON && foundationCards != GameState.TOTAL_CARDS) {
            throw new IllegalArgumentException("A won game must have 52 foundation cards.");
        }
        if (moves < 0 || seconds < 0) {
            throw new IllegalArgumentException("Moves and seconds must not be negative.");
        }
        this.id = id;
        this.finishedAt = finishedAt;
        this.playerName = SolitaireGame.validateName(playerName);
        this.seed = seed;
        this.variant = variant;
        this.result = result;
        this.foundationCards = foundationCards;
        this.moves = moves;
        this.seconds = seconds;
        this.assisted = assisted;
    }

    public long getId() {
        return id;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public String getPlayerName() {
        return playerName;
    }

    public long getSeed() {
        return seed;
    }

    public GameVariant getVariant() {
        return variant;
    }

    public GameResult getResult() {
        return result;
    }

    public int getFoundationCards() {
        return foundationCards;
    }

    public int getMoves() {
        return moves;
    }

    public long getSeconds() {
        return seconds;
    }

    /** True if the solver was used in this game. */
    public boolean isAssisted() {
        return assisted;
    }
}
