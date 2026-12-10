package game.ui.views;

import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.Graphics2D;


/** A one-line message on a puzzle page: it shows for a few seconds, then goes. */
final class Note {
    private String text;
    private double left;

    /** Show this line for `seconds` (null hides the current one). */
    void say(String m, double seconds) { text = m; left = seconds; }

    void tick(double dt) { if (left > 0) left -= dt; }

    /** The line while it is still showing, else null. */
    String text() { return left > 0 ? text : null; }

    /** The usual place for it: centred near the bottom of the page. */
    void draw(Graphics2D g, int pageW) {
        if (text() != null) Fx.textWrapC(g, text, pageW / 2.0, 177, pageW - 16, true, Pal.LIGHT);
    }
}
