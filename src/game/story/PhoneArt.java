package game.story;

import game.ui.fx.Fx;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The MC's phone, held up at the right side of the screen while the article is typed at the end: the words come one letter at a time
 * and the keys light up. The room with the MC in it stays in view beside it.
 * ABSTRACTION: Pictures asks for the phone as it is after so many seconds.
 * DSA: an ArrayList of the lines typed so far, of which the last few are shown.
 */
final class PhoneArt {
    private PhoneArt() { }

    private static final int X = 206, Y = 5, W = 110, H = 182;              // the phone on the 320x192 play area
    private static final int MIDDLE = X + W / 2;
    private static final int ROWS = 10;                                      // lines of the article the screen shows at once
    private static final int LETTERS_PER_S = 24;
    private static final int[] KEYS = {10, 9, 7};                            // keys in each row of the keyboard
    // the palette's own colours, not the Past's faded ones: this is the Present
    private static final Color CASE = new Color(0x140e0c), SCREEN = new Color(0xd5b9aa), BOARD = new Color(0x917a70),
            GREY = new Color(0x7b665f), LIT = new Color(0xc9a15a);
    /** What the article says (our own words for the document's description of it). */
    private static final String ARTICLE = "My father was given one word, and it became his whole story. He was more than what they said he did. "
            + "He tied my hair. He told me to stay where it was safe. He wrote down what he saw, because he could not pretend he had not seen it. "
            + "This is for everyone who needed to hear it, and never did.";

    /** Seconds it takes to type the whole article. */
    static double typingTime() { return ARTICLE.length() / (double) LETTERS_PER_S; }

    static void draw(Graphics2D g, double t) {
        g.setColor(CASE); g.fillRoundRect(X, Y, W, H, 14, 14);
        g.setColor(SCREEN); g.fillRect(X + 4, Y + 10, W - 8, H - 16);
        g.setColor(GREY); g.fillRect(MIDDLE - 12, Y + 4, 24, 3);             // the speaker

        g.setFont(Fx.SMALL);
        List<String> typed = new ArrayList<>();
        int left = (int) (t * LETTERS_PER_S);                                // letters so far
        for (String line : Fx.wrap(g, ARTICLE, W - 18)) {
            if (left <= 0) break;
            typed.add(line.substring(0, Math.min(line.length(), left)));
            left -= line.length() + 1;                                       // and the space the wrap took away
        }
        boolean typing = left <= 0;
        double y = Y + 21;
        for (int i = Math.max(0, typed.size() - ROWS); i < typed.size(); i++) {      // older lines scroll off the top
            Fx.plain(g, typed.get(i), X + 9, y, CASE);
            if (i == typed.size() - 1 && ((int) (t * 3)) % 2 == 0) { g.setColor(CASE); g.fillRect((int) (X + 10 + Fx.width(g, typed.get(i))), (int) y - 6, 2, 7); }
            y += Fx.LINE + 1;
        }

        int top = Y + H - 62;
        g.setColor(BOARD); g.fillRect(X + 4, top, W - 8, 56);                // the keyboard
        int pressed = typing ? (int) (t * 12) * 11 % 26 : -1, key = 0;
        for (int row = 0; row < KEYS.length; row++) {
            for (int i = 0; i < KEYS[row]; i++, key++) {
                g.setColor(key == pressed ? LIT : CASE);
                g.fillRect(MIDDLE - KEYS[row] * 10 / 2 + i * 10 + 1, top + 5 + row * 13, 8, 11);
            }
        }
        g.setColor(CASE); g.fillRect(MIDDLE - 22, top + 45, 44, 8);          // the space bar
    }
}
