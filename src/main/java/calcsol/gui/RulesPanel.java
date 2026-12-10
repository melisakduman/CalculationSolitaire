package calcsol.gui;

import java.awt.BorderLayout;

import javax.swing.JEditorPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * "Rules" tab: the selected rule set and the controls, as simple HTML.
 */
public class RulesPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    static final String RULES_HTML =
        "<html><body style='font-family:sans-serif; padding:8px'>"
        + "<h2>Calculation Solitaire</h2>"
        + "<p>Also known as <i>Broken Intervals</i>. One player, one 52-card deck.</p>"
        + "<h3>Setup</h3>"
        + "<p>An Ace, a 2, a 3 and a 4 start the four foundations F1-F4. "
        + "The other 48 cards are shuffled into the stock. The top card of the stock is shown face up.</p>"
        + "<h3>Building the foundations</h3>"
        + "<table border='1' cellpadding='3'>"
        + "<tr><th>Foundation</th><th>Step</th><th>Order</th></tr>"
        + "<tr><td>F1</td><td>+1</td><td>A 2 3 4 5 6 7 8 9 10 J Q K</td></tr>"
        + "<tr><td>F2</td><td>+2</td><td>2 4 6 8 10 Q A 3 5 7 9 J K</td></tr>"
        + "<tr><td>F3</td><td>+3</td><td>3 6 9 Q 2 5 8 J A 4 7 10 K</td></tr>"
        + "<tr><td>F4</td><td>+4</td><td>4 8 Q 3 7 J 2 6 10 A 5 9 K</td></tr>"
        + "</table>"
        + "<p>Values count modulo 13 (J = 11, Q = 12, K = 13, after K comes A). "
        + "Every foundation ends with a King after 13 cards. In the <b>Classic</b> rule set suits do not matter.</p>"
        + "<h3>Moves</h3><ul>"
        + "<li>The stock card goes to a foundation or onto any of the four waste piles.</li>"
        + "<li>The top card of a waste pile may only go to a foundation.</li>"
        + "<li>Cards cannot move between waste piles, and foundation cards never move.</li>"
        + "<li>The stock is dealt only once (no redeal).</li></ul>"
        + "<h3>End of the game</h3>"
        + "<p>You <b>win</b> when all 52 cards are on the foundations. The game is <b>lost</b> when the stock "
        + "is empty and no waste card fits a foundation. Your score is the number of foundation cards (4-52).</p>"
        + "<h3>Suited (harder) rule set</h3>"
        + "<p>Same steps, but a card must also have the same suit as the foundation's base card, so each "
        + "foundation becomes one complete suit. This variant is extremely hard and rarely winnable; "
        + "play it as a score challenge.</p>"
        + "<h3>Controls</h3><ul>"
        + "<li>Drag a card onto a pile, or click a card and then click the target pile.</li>"
        + "<li>Double-click a card to play it to a foundation.</li>"
        + "<li><b>Auto-play</b> plays every card that fits a foundation (one undo step).</li>"
        + "<li><b>Undo/Redo</b> are unlimited. <b>Hint</b> suggests a move using only visible cards.</li>"
        + "<li><b>Solver</b> looks at the hidden stock to find a full solution and can replay it. "
        + "Games where the solver was used are marked in the history.</li>"
        + "<li>Strategy tip: put cards that are needed <i>later</i> (for example Kings) at the bottom of a waste pile.</li>"
        + "</ul></body></html>";

    public RulesPanel() {
        super(new BorderLayout());
        JEditorPane pane = new JEditorPane("text/html", RULES_HTML);
        pane.setEditable(false);
        pane.setCaretPosition(0);
        add(new JScrollPane(pane), BorderLayout.CENTER);
    }
}
