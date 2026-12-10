package calcsol.model;

/**
 * An immutable playing card from a standard 52-card deck.
 *
 * The design follows the Card class from the course (Week 3):
 * suits and values are stored as int codes with named constants,
 * the fields are private and final, and the constructor validates its input.
 */
public final class Card {

    public static final int SPADES = 0;
    public static final int HEARTS = 1;
    public static final int DIAMONDS = 2;
    public static final int CLUBS = 3;

    public static final int ACE = 1;
    public static final int JACK = 11;
    public static final int QUEEN = 12;
    public static final int KING = 13;

    /** Number of different values (Ace..King). Used for modular arithmetic. */
    public static final int VALUES_PER_SUIT = 13;

    private static final String SUIT_LETTERS = "SHDC";
    private static final String[] SUIT_SYMBOLS = {"♠", "♥", "♦", "♣"};
    private static final String[] SUIT_NAMES = {"Spades", "Hearts", "Diamonds", "Clubs"};

    private final int value;
    private final int suit;

    /**
     * Creates a card.
     * @param value 1 (Ace) to 13 (King)
     * @param suit one of SPADES, HEARTS, DIAMONDS, CLUBS
     * @throws IllegalArgumentException if a parameter is out of range
     */
    public Card(int value, int suit) {
        if (value < ACE || value > KING) {
            throw new IllegalArgumentException("Illegal card value: " + value);
        }
        if (suit < SPADES || suit > CLUBS) {
            throw new IllegalArgumentException("Illegal card suit: " + suit);
        }
        this.value = value;
        this.suit = suit;
    }

    public int getValue() {
        return value;
    }

    public int getSuit() {
        return suit;
    }

    public boolean isRed() {
        return suit == HEARTS || suit == DIAMONDS;
    }

    /** Returns "A", "2", ..., "10", "J", "Q" or "K". */
    public String getValueAsString() {
        switch (value) {
            case ACE:   return "A";
            case JACK:  return "J";
            case QUEEN: return "Q";
            case KING:  return "K";
            default:    return String.valueOf(value);
        }
    }

    public String getSuitSymbol() {
        return SUIT_SYMBOLS[suit];
    }

    public String getSuitName() {
        return SUIT_NAMES[suit];
    }

    /** Short code used in files, for example "AS", "10H", "QC". */
    public String toCode() {
        return getValueAsString() + SUIT_LETTERS.charAt(suit);
    }

    /**
     * Parses a code produced by {@link #toCode()}.
     * @throws IllegalArgumentException if the text is not a valid card code
     */
    public static Card fromCode(String code) {
        if (code == null || code.length() < 2 || code.length() > 3) {
            throw new IllegalArgumentException("Invalid card code: " + code);
        }
        String valuePart = code.substring(0, code.length() - 1).toUpperCase();
        char suitChar = Character.toUpperCase(code.charAt(code.length() - 1));
        int suit = SUIT_LETTERS.indexOf(suitChar);
        if (suit < 0) {
            throw new IllegalArgumentException("Invalid suit in card code: " + code);
        }
        int value;
        if (valuePart.equals("A")) {
            value = ACE;
        } else if (valuePart.equals("J")) {
            value = JACK;
        } else if (valuePart.equals("Q")) {
            value = QUEEN;
        } else if (valuePart.equals("K")) {
            value = KING;
        } else {
            try {
                value = Integer.parseInt(valuePart);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid value in card code: " + code);
            }
        }
        return new Card(value, suit); // constructor validates the range
    }

    /** Human readable form such as "7♥". */
    @Override
    public String toString() {
        return getValueAsString() + getSuitSymbol();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Card)) {
            return false;
        }
        Card card = (Card) other;
        return value == card.value && suit == card.suit;
    }

    @Override
    public int hashCode() {
        return suit * 100 + value;
    }
}
