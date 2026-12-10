package calcsol.logic;

/**
 * Summary numbers for one game variant, computed from the history.
 */
public class VariantStats {

    private int played;
    private int won;
    private int lost;
    private int abandoned;
    private long bestSeconds = -1; // -1 = no unassisted win yet
    private int fewestMoves = -1;
    private int totalFoundationCards;

    /** Adds one record to the totals (package-private: only GameHistory builds stats). */
    void add(GameRecord r) {
        played++;
        totalFoundationCards += r.getFoundationCards();
        if (r.getResult() == GameResult.WON) {
            won++;
            if (!r.isAssisted()) {
                if (bestSeconds < 0 || r.getSeconds() < bestSeconds) {
                    bestSeconds = r.getSeconds();
                }
                if (fewestMoves < 0 || r.getMoves() < fewestMoves) {
                    fewestMoves = r.getMoves();
                }
            }
        } else if (r.getResult() == GameResult.LOST) {
            lost++;
        } else {
            abandoned++;
        }
    }

    public int getPlayed() {
        return played;
    }

    public int getWon() {
        return won;
    }

    public int getLost() {
        return lost;
    }

    public int getAbandoned() {
        return abandoned;
    }

    /** Win rate in percent (0 if nothing played). */
    public double getWinRate() {
        return played == 0 ? 0.0 : 100.0 * won / played;
    }

    public long getBestSeconds() {
        return bestSeconds;
    }

    public int getFewestMoves() {
        return fewestMoves;
    }

    public double getAverageFoundationCards() {
        return played == 0 ? 0.0 : (double) totalFoundationCards / played;
    }
}
