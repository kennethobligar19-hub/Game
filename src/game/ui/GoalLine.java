package game.ui;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;

/**
 * The goal line: one short line in the top right corner of the view (over the wall band, out of the way of the floor) that says
 * what is being gathered and how far along it is, e.g. "Gather the light shards 1/3". It is used in the chase and the boss fight.
 * A new or changed goal shows brightly with a small gold mark for BRIGHT s, then it settles to a faint line that stays readable.
 * ENCAPSULATION: the text and its age are private; Session calls tick() and draw(g, goal) and never keeps the state itself.
 */
public final class GoalLine {
    private static final double BRIGHT = 3.5, SETTLE = 0.8;       // seconds bright after a change; seconds to fade to faint
    private static final float FAINT = 0.55f;                     // how strong the settled line is (0 - 1)
    private static final int RIGHT = 6, BASE = 11;                // px from the right edge of the view; the text's baseline
    private String text;
    private double age;

    public void tick(double dt) { age += dt; }

    /** Draws `goal` in SCREEN coordinates; null hides it (and the next goal shows brightly again). */
    public void draw(Graphics2D g, String goal) {
        if (goal == null) { text = null; return; }
        if (!goal.equals(text)) { text = goal; age = 0; }
        double fade = Fx.clamp((age - BRIGHT) / SETTLE, 0, 1);
        float strength = (float) (1 - fade * (1 - FAINT));
        Graphics2D og = (Graphics2D) g.create();
        og.setFont(Fx.SMALL);
        og.setComposite(AlphaComposite.SrcOver.derive(strength));
        double x = Screen.VIEW_W - RIGHT - Fx.width(og, goal);
        Fx.text(og, goal, x, BASE, fade < 1 ? Fx.PALE : Pal.LIGHT);
        ObjectiveBanner.diamond(og, (int) x - 6, BASE - 3, 2, Pal.GOLD);
        og.dispose();
    }
}
