package game.ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * The goal line: what to do now, in a top corner of the view, over the wall band or the black border (out of the way of the
 * floor), on a light dark backing so it reads over busy wall art. Two lines:
 *  - the main goal (the Past: "Find the memory fragments 1/4"; the chase and the boss: what is being gathered, e.g. "Gather the
 *    light shards 1/3");
 *  - under it, smaller, the room's current step ("Kitchen: Fill it."), or a hint when he has been stuck a while (gold, it pulses).
 * The corner: top LEFT in the Past (the right edge has the bag's tags, "Notes updated" and "In use"), top RIGHT in the chase and
 * the boss fight (their hearts are top left).
 * A new or changed goal shows brightly with a small gold mark for BRIGHT s, then it settles to a fainter line that stays readable.
 * In the few rooms where he can walk up under it (the living room, the boss room), it fades almost away while it would cover him.
 * ENCAPSULATION: the lines and their age are private; Session calls tick() and draw(...) and never keeps the state.
 * DSA: one timer since the lines last changed (bright, then a linear fade to faint); a sine for the hint's pulse; an eased
 * value for stepping aside.
 */
public final class GoalLine {
    private static final double BRIGHT = 3.5, SETTLE = 0.8;       // seconds bright after a change; seconds to fade to faint
    private static final float FAINT = 0.7f;                      // how strong the settled lines are (0 - 1)
    private static final int EDGE = 6, BASE = 11, SUB_BASE = 20;  // px from the left / right edge of the view; the two baselines
    private static final int MARK = 9;                            // room for the gold mark before the main line
    private static final Color BACK = new Color(0x0b, 0x07, 0x10, 120);   // the backing (the same dark as the objective banner, lighter)
    private static final double STEP_ASIDE = 0.8, ASIDE_SPEED = 5;   // how much it fades while over him (0 - 1); how fast it gets there (per s)
    private String main, sub;
    private double age, clock, aside;
    private boolean over;                                         // last frame it covered him

    public void tick(double dt) {
        age += dt; clock += dt;
        aside = over ? Math.min(1, aside + dt * ASIDE_SPEED) : Math.max(0, aside - dt * ASIDE_SPEED);
    }

    /** How strongly it is drawn now, 0 - 1, before a hint's pulse (for the test: it steps aside over him). */
    public double shown() { return (1 - Fx.clamp((age - BRIGHT) / SETTLE, 0, 1) * (1 - FAINT)) * (1 - aside * STEP_ASIDE); }

    /** The screen area the two lines take (with the backing), given their text (SMALL main line, TINY sub line) and the corner. */
    public static Rectangle area(Graphics2D g, String main, String sub, boolean left) {
        Rectangle r = null;
        if (main != null) { g.setFont(Fx.SMALL); r = place((int) Math.ceil(Fx.width(g, main)) + MARK, 0, BASE + 3, left); }
        if (sub != null) {
            g.setFont(Fx.TINY);
            Rectangle s = place((int) Math.ceil(Fx.width(g, sub)) + 1, BASE + 3, SUB_BASE + 3 - BASE - 3, left);
            r = r == null ? s : r.union(s);
        }
        if (r != null) r.grow(2, 0);
        return r;
    }

    private static Rectangle place(int w, int y, int h, boolean left) { return new Rectangle(left ? EDGE : Screen.VIEW_W - EDGE - w, y, w, h); }

    /**
     * Draws the goal in SCREEN coordinates, in the top left (left = true) or top right corner; a null main and sub hide it (and the
     * next goal shows brightly again). `him` is where the MC's sprite is on the screen (or null): while the lines would cover him
     * they fade almost away.
     */
    public void draw(Graphics2D g, String main, String sub, boolean hint, Rectangle him, boolean left) {
        if (main == null && sub == null) { this.main = null; this.sub = null; over = false; return; }
        if (!same(main, this.main) || !same(sub, this.sub)) { this.main = main; this.sub = sub; age = 0; }
        Graphics2D og = (Graphics2D) g.create();
        Rectangle all = area(og, main, sub, left);
        over = him != null && all.intersects(him);
        float strength = (float) shown();
        og.setComposite(AlphaComposite.SrcOver.derive(strength));
        og.setColor(BACK); og.fillRect(all.x, all.y, all.width, all.height + 1);
        if (main != null) {
            og.setFont(Fx.SMALL);
            double w = Fx.width(og, main), x = left ? EDGE + MARK : Screen.VIEW_W - EDGE - w;
            Fx.text(og, main, x, BASE, age < BRIGHT + SETTLE ? Fx.PALE : Pal.LIGHT);
            ObjectiveBanner.diamond(og, (int) x - 6, BASE - 3, 2, Pal.GOLD);
        }
        if (sub != null) {
            og.setFont(Fx.TINY);
            float s = (float) ((hint ? 0.85 + 0.15 * Math.sin(clock * 4) : strength) * (1 - aside * STEP_ASIDE));
            og.setComposite(AlphaComposite.SrcOver.derive(s));
            double w = Fx.width(og, sub), x = left ? EDGE + MARK : Screen.VIEW_W - EDGE - w;
            Fx.text(og, sub, x, SUB_BASE, hint ? Fx.GOLD : Pal.LIGHT);
        }
        og.dispose();
    }

    private static boolean same(String a, String b) { return a == null ? b == null : a.equals(b); }
}
