package game.story;

import game.ui.fx.Fx;
import game.ui.hud.GoalLine;
import game.ui.fx.Pal;
import game.ui.Screen;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;

/**
 * The controls are shown once, in one overlay right after the opening scene (ControlsCard). What is left here is the one card that
 * cannot be shown then, because nothing chases you in the Present: the Run card (Shift) pops up the first time the chase lets you run,
 * stays a few seconds on the right of the screen, and goes once Shift has been used.
 *
 * ENCAPSULATION: the card's timers are private; Session tells it the facts each frame (Now).
 * ABSTRACTION: a Row says what a line of the card shows (key caps, then words); ControlsCard draws rows with the same helpers.
 * DSA: a small state machine (waiting, showing, done-tick, sliding out) driven by two timers.
 */
public final class Tutorial {
    /** A row of a card: key caps, then words. */
    public static final class Row {
        private final List<String> keys;
        private final String words;
        public Row(List<String> keys, String words) { this.keys = keys; this.words = words; }
        public List<String> keys() { return keys; }
        public String words() { return words; }
    }

    public enum Step {
        RUN(new Row(List.of("Shift"), "run"));

        public final List<Row> rows;
        Step(Row... rows) { this.rows = List.of(rows); }
    }

    /** What Session tells it each frame. */
    public static final class Now {
        private final boolean scene;
        private final boolean chaseRunning;
        private final boolean shift;
        public Now(boolean scene, boolean chaseRunning, boolean shift) { this.scene = scene; this.chaseRunning = chaseRunning; this.shift = shift; }
        public boolean scene() { return scene; }
        public boolean chaseRunning() { return chaseRunning; }
        public boolean shift() { return shift; }
    }

    public static final double RUN_TIME = 8, SLIDE = 0.25, TICK = 0.6;
    private static final int TOP = 40, RIGHT = Screen.VIEW_W - 3, CAP_H = 9;
    private static final Color BAND = new Color(Pal.DARK.getRed(), Pal.DARK.getGreen(), Pal.DARK.getBlue(), 215);

    private Step card;                       // on screen now (or null)
    private double cardT, doneT = -1;        // time the card has shown; time since it was done (-1: not yet)
    private boolean runShown, scene;

    /** The card on screen (null: none), for the tests and the drawing. */
    public Step card() { return card; }

    public void update(double dt, Now n) {
        scene = n.scene();
        if (scene) return;                                                    // hidden and frozen during a scene
        if (card == null) {
            if (!runShown && n.chaseRunning()) { runShown = true; card = Step.RUN; cardT = 0; doneT = -1; }
            return;
        }
        cardT += dt;
        if (doneT < 0 && (n.shift() || cardT >= RUN_TIME)) doneT = 0;
        if (doneT >= 0) doneT += dt;
        if (doneT >= TICK + SLIDE) card = null;
    }

    /** The card, on the right of the play area (screen coordinates); it slides in, ticks when done, and slides out. */
    public void draw(Graphics2D g) {
        if (card == null || scene) return;
        g.setFont(Fx.TINY);
        int w = 0;
        for (Row r : card.rows) w = Math.max(w, rowWidth(g, r));
        int h = card.rows.size() * (CAP_H + 2) + 4, pad = 20;
        double in = Math.min(1, cardT / SLIDE), out = doneT < TICK ? 0 : Math.min(1, (doneT - TICK) / SLIDE);
        int shift = (int) Math.round((1 - in + out) * (w + pad));
        int x = RIGHT - w + shift, y = TOP + 10;
        GoalLine.fillBand(g, new Rectangle(x - pad + 6, y - 2, Screen.VIEW_W - x + pad - 6 + shift, h), BAND, false);
        g.setColor(doneT >= 0 ? Pal.GOLD : Pal.MID); g.fillRect(Screen.VIEW_W - 2 + shift, y - 2, 2, h);   // the edge bar (gold when done)
        for (int i = 0; i < card.rows.size(); i++) drawRow(g, card.rows.get(i), x, y + i * (CAP_H + 2));
        if (doneT >= 0) {                                                     // the tick
            int tx = x - 10, ty = y + 2;
            g.setColor(Fx.GOLD);
            g.fillRect(tx, ty + 3, 1, 2); g.fillRect(tx + 1, ty + 4, 1, 2); g.fillRect(tx + 2, ty + 3, 1, 2);
            g.fillRect(tx + 3, ty + 2, 1, 2); g.fillRect(tx + 4, ty + 1, 1, 2); g.fillRect(tx + 5, ty, 1, 2);
        }
    }

    /** The width of a row: its key caps and its words (the font must already be set). */
    static int rowWidth(Graphics2D g, Row r) {
        int w = 0;
        for (String k : r.keys()) w += capWidth(g, k) + 2;
        return w + (int) Math.ceil(Fx.width(g, r.words()));
    }

    private static int capWidth(Graphics2D g, String k) { return (int) Math.ceil(Fx.width(g, k)) + 5; }

    /** One row at (x, y): pixel key caps (a lit top, a dark bottom edge), then the words. */
    static void drawRow(Graphics2D g, Row r, int x, int y) {
        for (String k : r.keys()) {
            int cw = capWidth(g, k);
            g.setColor(Pal.DARK); g.fillRect(x, y, cw, CAP_H);
            g.setColor(Pal.INK);  g.fillRect(x + 1, y, cw - 2, CAP_H - 2);
            g.setColor(Pal.MID);  g.fillRect(x + 1, y, cw - 2, 1);
            Fx.plain(g, k, x + 3, y + CAP_H - 3, Pal.LIGHT);
            x += cw + 2;
        }
        Fx.text(g, r.words(), x + (r.keys().isEmpty() ? 0 : 1), y + CAP_H - 3, Pal.LIGHT);
    }
}
