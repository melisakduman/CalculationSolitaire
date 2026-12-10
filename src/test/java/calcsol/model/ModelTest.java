package calcsol.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

/**
 * Core model tests: cards, rules, piles (overridden behaviour), dealing and moves.
 */
public class ModelTest {

    // ---------------------------------------------------------------- Card

    @Test
    public void cardCodeRoundTrip() {
        for (int suit = Card.SPADES; suit <= Card.CLUBS; suit++) {
            for (int value = Card.ACE; value <= Card.KING; value++) {
                Card c = new Card(value, suit);
                assertEquals(c, Card.fromCode(c.toCode()));
            }
        }
        assertEquals(new Card(10, Card.HEARTS), Card.fromCode("10H"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void cardRejectsInvalidValue() {
        new Card(14, Card.SPADES);
    }

    @Test(expected = IllegalArgumentException.class)
    public void cardCodeRejectsGarbage() {
        Card.fromCode("1X");
    }

    // ---------------------------------------------------------------- rules

    /** Boundary: the +3 sequence wraps after K and ends with K after 13 cards. */
    @Test
    public void modularRuleProducesClassicSequenceEndingWithKing() {
        FoundationRule rule = new ModularStepRule(3);
        int[] expected = {3, 6, 9, 12, 2, 5, 8, 11, 1, 4, 7, 10, 13};
        Card top = new Card(3, Card.CLUBS);
        for (int i = 1; i < expected.length; i++) {
            int next = rule.nextValue(top);
            assertEquals("position " + i, expected[i], next);
            top = new Card(next, Card.SPADES); // suit does not matter in the classic rule
        }
    }

    /** Both FoundationRule implementations, called through the interface type. */
    @Test
    public void ruleImplementationsDifferOnlyInSuitCheck() {
        Card top = new Card(5, Card.HEARTS);
        Card sameSuit = new Card(7, Card.HEARTS);
        Card otherSuit = new Card(7, Card.SPADES);
        FoundationRule classic = new ModularStepRule(2);
        FoundationRule suited = new SuitedStepRule(2);
        assertTrue(classic.accepts(top, sameSuit));
        assertTrue(classic.accepts(top, otherSuit));
        assertTrue(suited.accepts(top, sameSuit));
        assertFalse(suited.accepts(top, otherSuit));
        assertFalse(classic.accepts(top, new Card(6, Card.HEARTS)));
    }

    // ---------------------------------------------------------------- piles

    /** Overridden canAccept/allowsRemoval called through the abstract Pile type. */
    @Test
    public void pileSubclassesOverrideBehaviour() {
        GameState s = GameState.deal(42, GameVariant.CLASSIC);
        Pile stock = s.getStock();
        Pile waste1 = s.getWastePile(1);
        Pile waste2 = s.getWastePile(2);
        Pile foundation = s.getFoundation(1);
        Card any = stock.peekTop();

        assertFalse(stock.canAccept(any, waste1));       // stock never accepts
        assertTrue(waste1.canAccept(any, stock));        // waste accepts from stock
        waste2.pushUnchecked(new Card(9, Card.CLUBS));
        assertFalse(waste1.canAccept(any, waste2));      // but not from another waste pile
        assertTrue(stock.allowsRemoval());
        assertFalse(foundation.allowsRemoval());         // foundation cards never move
        assertEquals(1, stock.getVisibleCards().size()); // only the top card is visible
        assertEquals(1, waste2.getVisibleCards().size());
    }

    @Test(expected = UnsupportedOperationException.class)
    public void pileCardListIsReadOnly() {
        GameState.deal(1, GameVariant.CLASSIC).getStock().getCards().clear();
    }

    // ---------------------------------------------------------------- dealing

    @Test
    public void dealHasBasesAndFullStock() {
        GameState s = GameState.deal(123, GameVariant.CLASSIC);
        for (int i = 1; i <= 4; i++) {
            assertEquals(1, s.getFoundation(i).size());
            assertEquals(i, s.getFoundation(i).peekTop().getValue());
        }
        assertEquals(48, s.getStock().size());
        assertTrue(s.hasCompleteDeck());
        assertEquals(4, s.getFoundationCardCount());
    }

    @Test
    public void sameSeedGivesSameDeal() {
        GameState a = GameState.deal(777, GameVariant.CLASSIC);
        GameState b = GameState.deal(777, GameVariant.CLASSIC);
        GameState c = GameState.deal(778, GameVariant.CLASSIC);
        assertEquals(a.getStock().getCards(), b.getStock().getCards());
        assertNotEquals(a.getStock().getCards(), c.getStock().getCards());
    }

    @Test
    public void suitedDealUsesFourDifferentSuits() {
        GameState s = GameState.deal(5, GameVariant.SUITED);
        boolean[] seen = new boolean[4];
        for (FoundationPile f : s.getFoundations()) {
            int suit = f.peekTop().getSuit();
            assertFalse("suit used twice", seen[suit]);
            seen[suit] = true;
        }
    }

    // ---------------------------------------------------------------- moves

    @Test
    public void illegalMoveChangesNothing() {
        GameState s = GameState.deal(42, GameVariant.CLASSIC);
        List<Card> stockBefore = new ArrayList<Card>(s.getStock().getCards());
        CardMove fromFoundation = new CardMove("F1", "W1");
        assertFalse(fromFoundation.isLegal(s));
        try {
            fromFoundation.execute(s);
            fail("Expected IllegalMoveException");
        } catch (IllegalMoveException e) {
            assertTrue(e.getMessage().contains("Foundation 1"));
        }
        assertEquals(stockBefore, s.getStock().getCards());
        assertTrue(s.getWastePile(1).isEmpty());
    }

    @Test
    public void cardMoveUndoRestoresPosition() {
        GameState s = GameState.deal(42, GameVariant.CLASSIC);
        Card top = s.getStock().peekTop();
        Move m = new CardMove("S", "W3");      // used through the interface type
        m.execute(s);
        assertEquals(top, s.getWastePile(3).peekTop());
        assertEquals(47, s.getStock().size());
        m.undo(s);
        assertEquals(top, s.getStock().peekTop());
        assertNull(s.getWastePile(3).peekTop());
    }

    /** CompositeMove is all-or-nothing: a failing part rolls back earlier parts. */
    @Test
    public void compositeMoveRollsBackOnFailure() {
        GameState s = GameState.deal(42, GameVariant.CLASSIC);
        List<Move> parts = new ArrayList<Move>();
        parts.add(new CardMove("S", "W1"));
        parts.add(new CardMove("W1", "W2")); // illegal: waste to waste
        Move composite = new CompositeMove("test", parts);
        assertFalse(composite.isLegal(s));
        try {
            composite.execute(s);
            fail("Expected IllegalMoveException");
        } catch (IllegalMoveException e) {
            // expected
        }
        assertEquals(48, s.getStock().size());
        assertTrue(s.getWastePile(1).isEmpty());
    }

    @Test
    public void moveCodecRoundTrip() {
        List<Move> moves = new ArrayList<Move>();
        moves.add(new CardMove("S", "W1"));
        List<Move> parts = new ArrayList<Move>();
        parts.add(new CardMove("W1", "F2"));
        parts.add(new CardMove("S", "F3"));
        moves.add(new CompositeMove("Auto-play", parts));
        String text = MoveCodec.encodeAll(moves);
        assertEquals("S>W1 {W1>F2|S>F3}", text);
        assertEquals(text, MoveCodec.encodeAll(MoveCodec.decodeAll(text)));
    }
}
