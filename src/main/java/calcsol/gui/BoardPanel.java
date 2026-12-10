package calcsol.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JPanel;

import calcsol.model.Card;
import calcsol.model.CardMove;
import calcsol.model.FoundationPile;
import calcsol.model.GameState;
import calcsol.model.Pile;
import calcsol.model.WastePile;

/**
 * Custom JPanel that draws the table and turns mouse actions into move requests.
 *
 * Card sizes are computed from the panel size, so the board scales when the
 * window is resized. The panel only READS the GameState; changes go through
 * the BoardListener to the game logic.
 *
 * Mouse: click a card then click a target, or drag a card onto a target.
 * Double-click plays a card to a foundation if possible.
 */
public class BoardPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int MARGIN = 16;
    private static final Color SELECTED = new Color(255, 215, 0);
    private static final Color HINT = new Color(0, 220, 255);
    private static final Color TARGET = new Color(140, 255, 140);

    private GameState state;
    private BoardListener listener;
    private boolean interactive = true;

    private String selectedId;           // pile chosen by the first click
    private CardMove hint;               // highlighted hint (may be null)

    // drag and drop
    private String dragFromId;
    private Point pressPoint;
    private Point dragPoint;
    private boolean dragging;

    // layout, recomputed for the current size (a Map from pile id to its area)
    private final Map<String, Rectangle> pileAreas = new HashMap<String, Rectangle>();
    private int cardW;
    private int cardH;
    private int wasteTop;

    public BoardPanel() {
        setBackground(CardPainter.TABLE_GREEN);
        setPreferredSize(new Dimension(780, 700));
        setMinimumSize(new Dimension(560, 520));
        BoardMouseHandler handler = new BoardMouseHandler();
        addMouseListener(handler);
        addMouseMotionListener(handler);
    }

    public void setBoardListener(BoardListener listener) {
        this.listener = listener;
    }

    /** Shows a (new) position. Selection and hint are cleared. */
    public void setGameState(GameState state) {
        this.state = state;
        clearMarks();
    }

    public void setInteractive(boolean interactive) {
        this.interactive = interactive;
        if (!interactive) {
            clearMarks();
        }
    }

    public void setHint(CardMove hint) {
        this.hint = hint;
        repaint();
    }

    public void clearMarks() {
        selectedId = null;
        hint = null;
        dragging = false;
        dragFromId = null;
        repaint();
    }

    // ------------------------------------------------------------ layout

    private void computeLayout() {
        int w = getWidth();
        int h = getHeight();
        int byWidth = (int) ((w - 2 * MARGIN - 4 * 16) / 5.5);
        int byHeight = (int) ((h - 2 * MARGIN - 80) / 4.2 / 1.4);
        cardW = Math.max(48, Math.min(byWidth, Math.min(byHeight, 130)));
        cardH = (int) (cardW * 1.4);
        int gap = Math.max(12, cardW / 5);
        int stockGap = cardW / 2;
        int totalWidth = 5 * cardW + 4 * gap + stockGap;
        int left = Math.max(MARGIN, (w - totalWidth) / 2);

        pileAreas.clear();
        int top = MARGIN;
        pileAreas.put("S", new Rectangle(left, top, cardW, cardH));
        wasteTop = top + cardH + 66;
        for (int i = 1; i <= 4; i++) {
            int x = left + cardW + stockGap + gap + (i - 1) * (cardW + gap);
            pileAreas.put("F" + i, new Rectangle(x, top, cardW, cardH));
            int bottom = Math.max(wasteTop + cardH, h - MARGIN);
            pileAreas.put("W" + i, new Rectangle(x, wasteTop, cardW, bottom - wasteTop));
        }
    }

    /** Vertical distance between overlapping cards in a waste pile. */
    private int wasteOffset(int cards) {
        int normal = (int) (cardH * 0.27);
        if (cards <= 1) {
            return normal;
        }
        int available = getHeight() - MARGIN - wasteTop - cardH;
        return Math.max(12, Math.min(normal, available / (cards - 1)));
    }

    /** Returns the id of the pile at the point, or null. */
    private String pileAt(Point p) {
        computeLayout();
        for (Map.Entry<String, Rectangle> e : pileAreas.entrySet()) {
            if (e.getValue().contains(p)) {
                return e.getKey();
            }
        }
        return null;
    }

    /** Screen rectangle of the top card of a pile (used for highlights). */
    private Rectangle topCardArea(String id) {
        Rectangle area = pileAreas.get(id);
        if (area == null) {
            return null;
        }
        if (id.startsWith("W") && state != null) {
            int n = state.getPile(id).size();
            int y = area.y + Math.max(0, n - 1) * wasteOffset(n);
            return new Rectangle(area.x, y, cardW, cardH);
        }
        return new Rectangle(area.x, area.y, cardW, cardH);
    }

    // ------------------------------------------------------------ painting

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        CardPainter.enableQuality(g2);
        computeLayout();
        if (state == null) {
            g2.dispose();
            return;
        }
        String hiddenTop = dragging ? dragFromId : null;

        // Every pile is drawn through the abstract Pile type: getVisibleCards()
        // is overridden (waste piles show all cards, stock/foundations only the top).
        for (Pile pile : state.getAllPiles()) {
            drawPile(g2, pile, pile.getId().equals(hiddenTop));
        }
        drawLabels(g2);
        drawHighlights(g2);

        if (dragging && dragPoint != null && state != null) {
            Card card = state.getPile(dragFromId).peekTop();
            if (card != null) {
                Rectangle start = topCardArea(dragFromId);
                int x = start.x + (dragPoint.x - pressPoint.x);
                int y = start.y + (dragPoint.y - pressPoint.y);
                CardPainter.drawCard(g2, card, x, y, cardW, cardH);
            }
        }
        g2.dispose();
    }

    private void drawPile(Graphics2D g, Pile pile, boolean hideTop) {
        Rectangle area = pileAreas.get(pile.getId());
        List<Card> visible = pile.getVisibleCards();
        if (hideTop && !visible.isEmpty()) {
            visible.remove(visible.size() - 1);
        }
        if (pile instanceof WastePile) {
            if (visible.isEmpty()) {
                CardPainter.drawEmptySlot(g, area.x, area.y, cardW, cardH, "empty");
            }
            int offset = wasteOffset(pile.size());
            for (int i = 0; i < visible.size(); i++) {
                CardPainter.drawCard(g, visible.get(i), area.x, area.y + i * offset, cardW, cardH);
            }
            return;
        }
        // stock and foundations: show a card back under the top card if more cards exist
        if (pile.size() > 1 && pile.getId().equals("S")) {
            CardPainter.drawBack(g, area.x + 5, area.y + 5, cardW, cardH);
        }
        if (visible.isEmpty()) {
            String label = pile.getId().equals("S") ? (pile.isEmpty() ? "empty" : "") : "";
            if (pile.size() > 1) {
                CardPainter.drawBack(g, area.x, area.y, cardW, cardH);
            } else {
                CardPainter.drawEmptySlot(g, area.x, area.y, cardW, cardH, label);
            }
            return;
        }
        CardPainter.drawCard(g, visible.get(visible.size() - 1), area.x, area.y, cardW, cardH);
    }

    private void drawLabels(Graphics2D g) {
        g.setColor(Color.WHITE);
        Font bold = new Font(Font.SANS_SERIF, Font.BOLD, 13);
        Font plain = new Font(Font.SANS_SERIF, Font.PLAIN, 12);

        Rectangle s = pileAreas.get("S");
        g.setFont(bold);
        g.drawString("Stock", s.x, s.y + cardH + 22);
        g.setFont(plain);
        g.drawString(state.getStock().size() + " cards left", s.x, s.y + cardH + 38);

        for (FoundationPile f : state.getFoundations()) {
            Rectangle a = pileAreas.get(f.getId());
            g.setFont(bold);
            g.drawString("F" + f.getNumber() + "  " + f.getRule().getName(), a.x, a.y + cardH + 18);
            g.setFont(plain);
            g.drawString(f.describeNeed() + "  (" + f.size() + "/13)", a.x, a.y + cardH + 34);
        }
        g.setFont(plain);
        for (WastePile w : state.getWastePiles()) {
            Rectangle a = pileAreas.get(w.getId());
            g.drawString("Waste " + w.getNumber(), a.x, a.y - 6);
        }
    }

    private void drawHighlights(Graphics2D g) {
        String source = dragging ? dragFromId : selectedId;
        if (source != null) {
            Pile from = state.getPile(source);
            Rectangle r = topCardArea(source);
            CardPainter.drawOutline(g, r.x, r.y, r.width, r.height, SELECTED);
            if (!from.isEmpty()) {
                for (Pile target : state.getAllPiles()) {
                    if (target.canAccept(from.peekTop(), from)) {
                        Rectangle t = topCardArea(target.getId());
                        CardPainter.drawOutline(g, t.x, t.y, t.width, t.height, TARGET);
                    }
                }
            }
        }
        if (hint != null) {
            Rectangle a = topCardArea(hint.getFromId());
            Rectangle b = topCardArea(hint.getToId());
            if (a != null && b != null) {
                CardPainter.drawOutline(g, a.x, a.y, a.width, a.height, HINT);
                CardPainter.drawOutline(g, b.x, b.y, b.width, b.height, HINT);
                g.setColor(HINT);
                g.setStroke(new java.awt.BasicStroke(3f));
                g.drawLine(a.x + cardW / 2, a.y + cardH / 2, b.x + cardW / 2, b.y + cardH / 2);
            }
        }
    }

    // ------------------------------------------------------------ mouse handling

    /**
     * Private inner class for mouse events (MouseAdapter, as in the course's
     * adapter-class examples). It can use the fields of BoardPanel directly.
     */
    private class BoardMouseHandler extends MouseAdapter {

        @Override
        public void mousePressed(MouseEvent e) {
            if (!interactive || state == null) {
                return;
            }
            String id = pileAt(e.getPoint());
            if (id != null && state.getPile(id).allowsRemoval()) {
                dragFromId = id;
                pressPoint = e.getPoint();
            } else {
                dragFromId = null;
            }
        }

        @Override
        public void mouseDragged(MouseEvent e) {
            if (!interactive || dragFromId == null) {
                return;
            }
            if (!dragging && pressPoint.distance(e.getPoint()) > 5) {
                dragging = true;
                selectedId = null;
            }
            if (dragging) {
                dragPoint = e.getPoint();
                repaint();
            }
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            if (!interactive || state == null) {
                return;
            }
            if (dragging) {
                String from = dragFromId;
                String target = pileAt(e.getPoint());
                dragging = false;
                dragFromId = null;
                repaint();
                if (target != null && !target.equals(from) && listener != null) {
                    listener.moveRequested(from, target);
                }
                return;
            }
            handleClick(pileAt(e.getPoint()), e.getClickCount());
        }

        private void handleClick(String id, int clickCount) {
            if (listener == null) {
                return;
            }
            if (id == null) {
                selectedId = null;
                repaint();
                return;
            }
            Pile pile = state.getPile(id);
            if (clickCount >= 2 && pile.allowsRemoval()) {
                selectedId = null;
                repaint();
                listener.quickMoveRequested(id);
                return;
            }
            if (selectedId == null) {
                if (pile.allowsRemoval()) {
                    selectedId = id;
                    listener.boardMessage("Selected " + pile.peekTop() + ". Now click where it should go.");
                } else if (pile.isEmpty()) {
                    listener.boardMessage(pile.getDisplayName() + " is empty.");
                } else {
                    listener.boardMessage("Cards on a foundation cannot be moved.");
                }
                repaint();
                return;
            }
            if (selectedId.equals(id)) {
                selectedId = null; // click again to cancel
                listener.boardMessage("Selection cancelled.");
                repaint();
                return;
            }
            String from = selectedId;
            selectedId = null;
            repaint();
            listener.moveRequested(from, id);
        }
    }
}
