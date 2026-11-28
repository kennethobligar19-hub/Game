package tuktok.puzzle;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.core.Text;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Papa's knock. A rhythm plays (you hear it and see it as dots on a line); then knock it back with E.
 * Only the gaps between knocks matter, not how soon you start. Each miss plays the rhythm again, and after a few
 * misses the timing becomes more forgiving.
 */
public class RhythmPuzzle extends Puzzle {
    /** Papa's knocks, as times in seconds from the first knock. One is picked per game. */
    public static final double[][] PATTERNS = {
        {0, 0.3, 0.9},
        {0, 0.6, 0.9, 1.2},
        {0, 0.25, 0.5, 1.1},
        {0, 0.5, 0.75, 1.5},
    };
    private static final double LEAD = 0.8, AFTER = 0.9, GIVE_UP = 2.2;

    private final double[] pattern;
    private final List<Double> taps = new ArrayList<>();
    private boolean listening = true;
    private double t, lastTap;
    private int played, misses;

    public RhythmPuzzle(double[] pattern) {
        super(Text.get("puz.rhythm.title"), Text.get("puz.rhythm.help"));
        this.pattern = pattern;
    }

    /** How far off a knock may be (seconds). More forgiving after a few misses. */
    public double tolerance() { return misses >= 3 ? 0.3 : 0.2; }
    /** Do these knock times (seconds, any start) have the same rhythm as the pattern? */
    public boolean matches(List<Double> knocks) {
        if (knocks.size() != pattern.length) return false;
        for (int i = 1; i < pattern.length; i++) {
            double want = pattern[i] - pattern[0], got = knocks.get(i) - knocks.get(0);
            if (Math.abs(want - got) > tolerance()) return false;
        }
        return true;
    }
    public boolean listening() { return listening; }

    private void replay() { listening = true; t = 0; played = 0; taps.clear(); }

    @Override protected void step(double dt, Input in) {
        t += dt;
        if (listening) {
            // play each knock when its time comes, then hand over to the player
            while (played < pattern.length && t >= LEAD + pattern[played]) { if (audio != null) audio.tap(); played++; }
            if (t >= LEAD + pattern[pattern.length - 1] + AFTER) { listening = false; t = 0; taps.clear(); }
            return;
        }
        if (in.tapAct()) {
            taps.add(t); lastTap = t;
            if (audio != null) audio.tap();
            if (taps.size() == pattern.length) {
                if (matches(taps)) win();
                else { misses++; fail(Text.get("puz.rhythm.wrong")); replay(); }
            }
        } else if (!taps.isEmpty() && t - lastTap > GIVE_UP) {          // stopped half way: listen again
            misses++; fail(Text.get("puz.rhythm.wrong")); replay();
        }
    }

    @Override protected void body(Graphics2D g) {
        double span = pattern[pattern.length - 1];
        int x0 = 70, x1 = 250;
        // Papa's rhythm: dots on a line, lit as they sound
        Fx.text(g, Text.get("puz.rhythm.papa"), 30, 58, Fx.GOLD);
        g.setColor(new Color(0x6a5a7a)); g.drawLine(x0, 70, x1, 70);
        for (int i = 0; i < pattern.length; i++) {
            int x = (int) (x0 + (x1 - x0) * pattern[i] / span);
            boolean lit = listening && i < played && t - (LEAD + pattern[i]) < 0.25;
            g.setColor(lit ? Fx.GOLD : new Color(0xc8b8a0));
            int r = lit ? 7 : 5;
            g.fillOval(x - r, 70 - r, 2 * r, 2 * r);
        }
        // your knocks, lined up from your first one
        Fx.text(g, Text.get("puz.rhythm.you"), 30, 100, new Color(0x80c8ff));
        g.setColor(new Color(0x6a5a7a)); g.drawLine(x0, 112, x1, 112);
        if (!taps.isEmpty()) {
            double first = taps.get(0);
            for (double k : taps) {
                int x = (int) (x0 + (x1 - x0) * (k - first) / span);
                g.setColor(new Color(0x80c8ff));
                if (x <= x1 + 20) g.fillOval(x - 5, 107, 10, 10);
            }
        }
        if (misses >= 3) {                                                // after a few misses: show how close each knock must be
            g.setColor(new Color(128, 255, 160, 60));
            for (double p : pattern) { int x = (int) (x0 + (x1 - x0) * p / span), w = (int) ((x1 - x0) * tolerance() / span); g.fillRect(x - w, 104, 2 * w, 16); }
        }
        String status = listening ? Text.get("puz.rhythm.listen") : Text.get("puz.rhythm.your_turn");
        if (!won()) Fx.textC(g, status, 160, 136, listening ? Fx.PALE : new Color(0x80ff9a));
    }
}
