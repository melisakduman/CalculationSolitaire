package calcsol.logic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import calcsol.model.Card;
import calcsol.model.CardMove;
import calcsol.model.GameState;
import calcsol.model.GameVariant;

/**
 * Extra feature: a solver that knows the hidden order of the stock.
 *
 * Algorithm: beam search. The only real decision in Calculation is which waste
 * pile receives each stock card; cards that fit a foundation are played
 * automatically. For every stock card the solver expands all choices of the
 * positions it keeps, scores the results and keeps only the best "beamWidth"
 * positions. If no solution is found, the search is repeated with a wider beam.
 * Equivalent positions (same cards, waste piles in another order) are removed.
 *
 * The search can be cancelled from another thread and stops after maxNodes
 * positions. A beam search may miss a solution, so "not found" does not prove
 * that the deal is unsolvable.
 *
 * Inside the solver, cards are int codes (suit * 13 + value - 1) and piles are
 * int arrays, which is much faster than copying GameState objects.
 */
public class Solver {

    /** Outcome of a search. */
    public enum Status { SOLVED, NOT_FOUND, LIMIT_REACHED, CANCELLED }

    /** Immutable result object. */
    public static class Result {
        private final Status status;
        private final List<CardMove> moves;
        private final long nodes;

        Result(Status status, List<CardMove> moves, long nodes) {
            this.status = status;
            this.moves = moves;
            this.nodes = nodes;
        }

        public Status getStatus() {
            return status;
        }

        /** The solution (empty unless SOLVED). */
        public List<CardMove> getMoves() {
            return new ArrayList<CardMove>(moves);
        }

        public long getNodes() {
            return nodes;
        }
    }

    /** Beam widths tried one after another. */
    private static final int[] BEAM_WIDTHS = {300, 1500, 6000};

    private static final int STOCK = 0; // pile codes: 0 = stock, 1..4 = waste, 5..8 = foundation

    private final long maxNodes;
    private volatile boolean cancelled;
    private volatile long nodes;
    private volatile int currentWidth;

    private int[] stock;      // top card first
    private boolean suited;

    public Solver(long maxNodes) {
        if (maxNodes < 1) {
            throw new IllegalArgumentException("maxNodes must be positive");
        }
        this.maxNodes = maxNodes;
    }

    /** May be called from another thread (e.g. the Cancel button). */
    public void cancel() {
        cancelled = true;
    }

    /** Number of positions created so far; safe to read from another thread. */
    public long getNodesExplored() {
        return nodes;
    }

    /** Beam width of the pass that is running now. */
    public int getCurrentWidth() {
        return currentWidth;
    }

    public Result solve(GameState start) {
        cancelled = false;
        nodes = 0;
        Node root = load(start);
        if (root.isWon()) {
            return new Result(Status.SOLVED, buildMoves(root), 0);
        }
        boolean limitHit = false;
        for (int width : BEAM_WIDTHS) {
            currentWidth = width;
            Node solution = beamSearch(root, width);
            if (solution != null) {
                return new Result(Status.SOLVED, buildMoves(solution), nodes);
            }
            if (cancelled) {
                return new Result(Status.CANCELLED, new ArrayList<CardMove>(), nodes);
            }
            if (nodes >= maxNodes) {
                limitHit = true;
                break;
            }
        }
        Status status = limitHit ? Status.LIMIT_REACHED : Status.NOT_FOUND;
        return new Result(status, new ArrayList<CardMove>(), nodes);
    }

    // ------------------------------------------------------------ search

    private Node beamSearch(Node root, int width) {
        List<Node> level = new ArrayList<Node>();
        level.add(root);
        while (!level.isEmpty()) {
            List<Node> next = new ArrayList<Node>();
            LongHashSet seen = new LongHashSet(12);
            for (Node node : level) {
                if (cancelled || nodes >= maxNodes) {
                    return null;
                }
                if (node.sp >= stock.length) {
                    continue; // stock empty and not won: dead end
                }
                boolean emptyTried = false;
                for (int w = 0; w < 4; w++) {
                    if (node.size[w] == 0) {
                        if (emptyTried) {
                            continue; // same as the empty pile already tried
                        }
                        emptyTried = true;
                    }
                    Node child = node.child();
                    child.move(STOCK, 1 + w);
                    autoPlay(child);
                    nodes++;
                    if (child.isWon()) {
                        return child;
                    }
                    if (seen.add(child.hash())) {
                        child.score = evaluate(child);
                        next.add(child);
                    }
                }
            }
            Collections.sort(next, new Comparator<Node>() {
                @Override
                public int compare(Node a, Node b) {
                    return Integer.compare(b.score, a.score); // best first
                }
            });
            if (next.size() > width) {
                next = new ArrayList<Node>(next.subList(0, width));
            }
            level = next;
        }
        return null;
    }

    /** Plays waste tops and the stock card to foundations until nothing more fits. */
    private void autoPlay(Node n) {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int w = 0; w < 4; w++) {
                if (n.size[w] > 0) {
                    int f = foundationFor(n, n.waste[w][n.size[w] - 1]);
                    if (f >= 0) {
                        n.move(1 + w, 5 + f);
                        changed = true;
                    }
                }
            }
            if (n.sp < stock.length) {
                int f = foundationFor(n, stock[n.sp]);
                if (f >= 0) {
                    n.move(STOCK, 5 + f);
                    changed = true;
                }
            }
        }
    }

    private int foundationFor(Node n, int card) {
        for (int f = 0; f < 4; f++) {
            if (accepts(n, f, card)) {
                return f;
            }
        }
        return -1;
    }

    private boolean accepts(Node n, int f, int card) {
        if (n.fCount[f] >= 13) {
            return false;
        }
        int topValue = n.fTop[f] % 13 + 1;
        int next = ((topValue - 1 + (f + 1)) % 13) + 1;
        if (card % 13 + 1 != next) {
            return false;
        }
        return !suited || card / 13 == n.fTop[f] / 13;
    }

    /** Same idea as PositionEvaluator.needDistance, on int codes. */
    private int needDistance(Node n, int card) {
        int best = 99;
        int value = card % 13 + 1;
        for (int f = 0; f < 4; f++) {
            if (n.fCount[f] >= 13 || (suited && card / 13 != n.fTop[f] / 13)) {
                continue;
            }
            int v = n.fTop[f] % 13 + 1;
            for (int k = 1; k <= 13 - n.fCount[f]; k++) {
                v = ((v - 1 + f + 1) % 13) + 1;
                if (v == value) {
                    if (k < best) {
                        best = k;
                    }
                    break;
                }
            }
        }
        return best;
    }

    /**
     * Score: foundation cards count most. A card that lies under a card needed
     * later is "blocked"; blocked cards that are needed soon cost the most.
     */
    private int evaluate(Node n) {
        int score = (n.fCount[0] + n.fCount[1] + n.fCount[2] + n.fCount[3]) * 1000;
        for (int w = 0; w < 4; w++) {
            int maxAbove = 0;
            for (int i = n.size[w] - 1; i >= 0; i--) {
                int d = needDistance(n, n.waste[w][i]);
                if (maxAbove > d) {
                    score -= 40 + (14 - d) * 5;
                }
                if (d > maxAbove) {
                    maxAbove = d;
                }
            }
            score -= n.size[w];
            if (n.size[w] == 0) {
                score += 20;
            }
        }
        return score;
    }

    // ------------------------------------------------------------ setup / output

    private Node load(GameState state) {
        suited = state.getVariant() == GameVariant.SUITED;
        List<Card> stockCards = state.getStock().getCards(); // bottom first
        stock = new int[stockCards.size()];
        for (int i = 0; i < stock.length; i++) {
            stock[i] = code(stockCards.get(stockCards.size() - 1 - i));
        }
        Node root = new Node(this);
        for (int w = 0; w < 4; w++) {
            for (Card c : state.getWastePile(w + 1).getCards()) {
                root.waste[w][root.size[w]++] = code(c);
            }
        }
        for (int f = 0; f < 4; f++) {
            root.fCount[f] = state.getFoundation(f + 1).size();
            root.fTop[f] = code(state.getFoundation(f + 1).peekTop());
        }
        autoPlay(root);
        return root;
    }

    private List<CardMove> buildMoves(Node last) {
        List<Node> chain = new ArrayList<Node>();
        for (Node n = last; n != null; n = n.parent) {
            chain.add(n);
        }
        Collections.reverse(chain);
        List<CardMove> moves = new ArrayList<CardMove>();
        for (Node n : chain) {
            for (int i = 0; i < n.moveCount; i++) {
                moves.add(new CardMove(pileId(n.moves[i] / 10), pileId(n.moves[i] % 10)));
            }
        }
        return moves;
    }

    private static int code(Card c) {
        return c.getSuit() * 13 + (c.getValue() - 1);
    }

    private static String pileId(int code) {
        if (code == STOCK) {
            return "S";
        }
        if (code <= 4) {
            return "W" + code;
        }
        return "F" + (code - 4);
    }

    /** Applies a solution to a copy of the state and checks that it wins. */
    public static boolean verifySolution(GameState start, List<CardMove> moves) {
        GameState copy = start.copy();
        try {
            for (CardMove m : moves) {
                new CardMove(m.getFromId(), m.getToId()).execute(copy);
            }
        } catch (RuntimeException e) {
            return false;
        }
        return copy.isWon();
    }

    // ------------------------------------------------------------ node

    /** One position in the search, with a link to the position it came from. */
    private static final class Node {
        private final Solver solver;
        private int sp;
        private final int[][] waste = new int[4][52];
        private final int[] size = new int[4];
        private final int[] fTop = new int[4];
        private final int[] fCount = new int[4];
        private Node parent;
        private int[] moves = new int[8]; // moves made since the parent position
        private int moveCount;
        private int score;

        Node(Solver solver) {
            this.solver = solver;
        }

        Node child() {
            Node c = new Node(solver);
            c.sp = sp;
            for (int w = 0; w < 4; w++) {
                System.arraycopy(waste[w], 0, c.waste[w], 0, size[w]);
                c.size[w] = size[w];
            }
            System.arraycopy(fTop, 0, c.fTop, 0, 4);
            System.arraycopy(fCount, 0, c.fCount, 0, 4);
            c.parent = this;
            return c;
        }

        void move(int from, int to) {
            int card;
            if (from == STOCK) {
                card = solver.stock[sp++];
            } else {
                card = waste[from - 1][--size[from - 1]];
            }
            if (to >= 5) {
                fTop[to - 5] = card;
                fCount[to - 5]++;
            } else {
                waste[to - 1][size[to - 1]++] = card;
            }
            if (moveCount == moves.length) {
                moves = Arrays.copyOf(moves, moves.length * 2);
            }
            moves[moveCount++] = from * 10 + to;
        }

        boolean isWon() {
            return fCount[0] == 13 && fCount[1] == 13 && fCount[2] == 13 && fCount[3] == 13;
        }

        long hash() {
            long[] pileHash = new long[4];
            for (int w = 0; w < 4; w++) {
                long h = 1469598103934665603L;
                for (int i = 0; i < size[w]; i++) {
                    h = (h ^ (waste[w][i] + 1)) * 1099511628211L;
                }
                pileHash[w] = h;
            }
            Arrays.sort(pileHash);
            long h = sp * 31L + 7;
            for (int f = 0; f < 4; f++) {
                h = h * 131 + fCount[f];
            }
            for (int w = 0; w < 4; w++) {
                h = h * 0x9E3779B97F4A7C15L + pileHash[w];
            }
            return h;
        }
    }
}
