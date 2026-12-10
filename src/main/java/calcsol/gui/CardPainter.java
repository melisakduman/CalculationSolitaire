package calcsol.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import calcsol.model.Card;

/**
 * Draws cards with Java 2D (Graphics2D, GradientPaint, BasicStroke and
 * RoundRectangle2D, as in the Graphics chapter of the course).
 */
public final class CardPainter {

    public static final Color TABLE_GREEN = new Color(24, 102, 60);
    private static final Color CARD_FACE = new Color(252, 252, 246);
    private static final Color CARD_EDGE = new Color(70, 70, 70);
    private static final Color RED_SUIT = new Color(196, 30, 40);
    private static final Color BLACK_SUIT = new Color(25, 25, 25);

    private CardPainter() {
        // utility class
    }

    public static void enableQuality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    /** Draws a face-up card. */
    public static void drawCard(Graphics2D g, Card card, int x, int y, int w, int h) {
        RoundRectangle2D shape = new RoundRectangle2D.Double(x, y, w, h, w / 6.0, w / 6.0);
        g.setColor(CARD_FACE);
        g.fill(shape);
        g.setColor(CARD_EDGE);
        g.setStroke(new BasicStroke(1f));
        g.draw(shape);

        g.setColor(card.isRed() ? RED_SUIT : BLACK_SUIT);
        // corner index: value and suit
        Font small = new Font(Font.SANS_SERIF, Font.BOLD, Math.max(10, w / 5));
        g.setFont(small);
        FontMetrics fm = g.getFontMetrics();
        String value = card.getValueAsString();
        g.drawString(value, x + w / 12, y + fm.getAscent());
        g.drawString(card.getSuitSymbol(), x + w / 12, y + fm.getAscent() * 2 - 2);
        // value also at the right, so it is readable on overlapping waste piles
        g.drawString(value + card.getSuitSymbol(),
                x + w - w / 12 - fm.stringWidth(value + card.getSuitSymbol()), y + fm.getAscent());

        // big suit symbol in the centre
        Font big = new Font(Font.SERIF, Font.PLAIN, Math.max(14, (int) (w / 1.7)));
        g.setFont(big);
        fm = g.getFontMetrics();
        String suit = card.getSuitSymbol();
        g.drawString(suit, x + (w - fm.stringWidth(suit)) / 2, y + h / 2 + fm.getAscent() / 3);
    }

    /** Draws the back of a card (used for the face-down part of the stock). */
    public static void drawBack(Graphics2D g, int x, int y, int w, int h) {
        RoundRectangle2D shape = new RoundRectangle2D.Double(x, y, w, h, w / 6.0, w / 6.0);
        g.setPaint(new GradientPaint(x, y, new Color(40, 70, 160), x + w, y + h, new Color(20, 35, 95)));
        g.fill(shape);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Double(x + 4, y + 4, w - 8, h - 8, w / 8.0, w / 8.0));
        g.setStroke(new BasicStroke(1f));
        g.setColor(CARD_EDGE);
        g.draw(shape);
    }

    /** Draws an empty slot with a label in the middle. */
    public static void drawEmptySlot(Graphics2D g, int x, int y, int w, int h, String label) {
        RoundRectangle2D shape = new RoundRectangle2D.Double(x, y, w, h, w / 6.0, w / 6.0);
        g.setColor(new Color(255, 255, 255, 40));
        g.fill(shape);
        g.setColor(new Color(255, 255, 255, 120));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[] {6f, 4f}, 0f));
        g.draw(shape);
        g.setStroke(new BasicStroke(1f));
        if (label != null) {
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, Math.max(10, w / 7)));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(label, x + (w - fm.stringWidth(label)) / 2, y + h / 2 + fm.getAscent() / 2);
        }
    }

    /** Draws a coloured outline around a card area (selection, hint, valid target). */
    public static void drawOutline(Graphics2D g, int x, int y, int w, int h, Color color) {
        g.setColor(color);
        g.setStroke(new BasicStroke(3.5f));
        g.draw(new RoundRectangle2D.Double(x - 3, y - 3, w + 6, h + 6, w / 5.0, w / 5.0));
        g.setStroke(new BasicStroke(1f));
    }
}
