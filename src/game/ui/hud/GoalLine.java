package game.ui.hud;

import game.ui.Screen;
import game.ui.fx.Pal;
import game.ui.fx.Fx;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * The goal line: what to do now, as a narrow quest tracker on one SIDE of the view (it never stretches across the top):
 *  - the TITLE on a dark band that starts at the screen edge and fades out (an ordered dither) toward the middle, with a gold
 *    bar at the edge (the Past: "Memory fragments 1/4"; the chase and the boss: what is being gathered, e.g. "Gather the light
 *    shards 1/3"); it wraps to two lines at most;
 *  - under it, smaller, a hollow gold diamond and the OBJECTIVE in gold on a lighter band: the room's current step ("Kitchen:
 *    Fill it."), its clue once the room is done, or a hint when the MC has been stuck a while (light, it pulses). It wraps to a
 *    narrow column, four lines at most.
 * The side: LEFT in the Past (the right edge has the bag's tags, "Notes updated" and "In use"), RIGHT in the chase and the boss
 * fight (their hearts are top left); on the right the bands fade out to the left.
 * A new or changed goal shows brightly (the edge bar flashes light) for BRIGHT s, then settles to a slightly fainter look that
 * stays easy to read. Where the MC can walk up under it, it fades almost away while it would cover the MC.
 * ENCAPSULATION: the lines and their age are private; Session calls tick() and draw(...) and never keeps the state.
 * DSA: one timer since the lines last changed (bright, then a linear fade); greedy word wrap into a narrow column, cut to a
 * few lines; the bands' fade is an ordered dither (the 4x4 Bayer matrix, Fx.BAYER); a sine for the hint's pulse; an eased
 * value for stepping aside.
 */
public final class GoalLine {
    private static final double BRIGHT = 3.5, SETTLE = 0.8;       // seconds bright after a change; seconds to settle
    private static final float FAINT = 0.9f;                      // how strong the settled lines are (0 - 1): still easy to read
    private static final int COLUMN = 112;                        // the side column: text width (title and objective)
    private static final int EDGE = 6, TOP = 1, LINE = 9, TITLE_MAX = 2;          // inset from the screen edge; first line; title line step; most title lines
    private static final int SUB_LINE = 7, SUB_X = 9, SUB_MAX = 4, GAP = 3;       // objective: line step, text inset after the diamond, most lines, space above it
    private static final int TAIL = 14;                           // the dithered fade at the inner end of each band
    private static final Color BAND = new Color(Pal.DARK.getRed(), Pal.DARK.getGreen(), Pal.DARK.getBlue(), 205),
            SUB_BAND = new Color(Pal.DARK.getRed(), Pal.DARK.getGreen(), Pal.DARK.getBlue(), 160);
    private static final double STEP_ASIDE = 0.8, ASIDE_SPEED = 5;   // how much it fades while over the MC (0 - 1); how fast it gets there (per s)
    private String main, sub;
    private double age, clock, aside;
    private boolean over;                                         // last frame it covered the MC

    public void tick(double dt) {
        age += dt; clock += dt;
        aside = over ? Math.min(1, aside + dt * ASIDE_SPEED) : Math.max(0, aside - dt * ASIDE_SPEED);
    }

    /** How strongly it is drawn now, 0 - 1, before a hint's pulse (for the test: it steps aside over the MC). */
    public double shown() { return (1 - Fx.clamp((age - BRIGHT) / SETTLE, 0, 1) * (1 - FAINT)) * (1 - aside * STEP_ASIDE); }

    /** The text in lines of at most `width` px, cut to `max` lines (the last one ends in "..." if anything is left over). */
    private static List<String> lines(Graphics2D g, String s, int width, int max) {
        if (s == null) return List.of();
        List<String> l = Fx.wrap(g, s, width);
        if (l.size() <= max) return l;
        String last = l.get(max - 1) + "...";
        while (Fx.width(g, last) > width && last.length() > 4) last = last.substring(0, last.length() - 4) + "...";
        List<String> out = new ArrayList<>(l.subList(0, max - 1));
        out.add(last);
        return out;
    }
    private static List<String> titleLines(Graphics2D g, String main) { g.setFont(Fx.SMALL); return lines(g, main, COLUMN, TITLE_MAX); }
    private static List<String> subLines(Graphics2D g, String sub) { g.setFont(Fx.TINY); return lines(g, sub, COLUMN - SUB_X, SUB_MAX); }

    private static int widest(Graphics2D g, List<String> l) {
        double w = 0;
        for (String s : l) w = Math.max(w, Fx.width(g, s));
        return (int) Math.ceil(w);
    }
    private static int titleH(int n) { return n == 0 ? 0 : TOP + n * LINE + 3; }

    /** The two bands: the title's (null without a title) and the objective's (null without one). */
    private static Rectangle[] bands(Graphics2D g, List<String> title, List<String> obj, boolean left) {
        g.setFont(Fx.SMALL);
        Rectangle t = title.isEmpty() ? null : band(widest(g, title), 0, titleH(title.size()), left);
        g.setFont(Fx.TINY);
        int y = titleH(title.size());
        Rectangle o = obj.isEmpty() ? null : band(widest(g, obj) + SUB_X, y, GAP + obj.size() * SUB_LINE + 3, left);
        return new Rectangle[]{t, o};
    }

    /** The screen area it takes (both bands, the fades included), given the text and the side. */
    public static Rectangle area(Graphics2D g, String main, String sub, boolean left) {
        Rectangle[] b = bands(g, titleLines(g, main), subLines(g, sub), left);
        return b[0] == null ? b[1] : b[1] == null ? b[0] : b[0].union(b[1]);
    }

    /** A band from the screen edge: the inset, the text width, then the fade. */
    private static Rectangle band(int textW, int y, int h, boolean left) {
        int w = EDGE + textW + 4 + TAIL;
        return new Rectangle(left ? 0 : Screen.VIEW_W - w, y, w, h);
    }

    /** Fills a band: solid up to the fade, then thinning out through the Bayer matrix toward the inner end. */
    public static void fillBand(Graphics2D g, Rectangle r, Color c, boolean left) {
        g.setColor(c);
        g.fillRect(left ? r.x : r.x + TAIL, r.y, r.width - TAIL, r.height);
        for (int i = 0; i < TAIL; i++) {
            int x = left ? r.x + r.width - TAIL + i : r.x + TAIL - 1 - i, level = 16 - (i + 1) * 16 / (TAIL + 1);
            for (int y = r.y; y < r.y + r.height; y++) if (level > Fx.BAYER[y & 3][x & 3]) g.fillRect(x, y, 1, 1);
        }
    }

    /**
     * Draws the goal in SCREEN coordinates, on the left (left = true) or the right side; a null main and sub hide it. Only a goal
     * that differs from the last one shown is bright again: the same goal back after a scene or a blackout (a chase retry) is not
     * news. `him` is where the MC's sprite is on the screen (or null): while it would cover him it fades almost away.
     */
    public void draw(Graphics2D g, String main, String sub, boolean hint, Rectangle him, boolean left) {
        if (main == null && sub == null) { over = false; return; }
        if (!same(main, this.main) || !same(sub, this.sub)) { this.main = main; this.sub = sub; age = 0; }
        Graphics2D og = (Graphics2D) g.create();
        List<String> title = titleLines(og, main), obj = subLines(og, sub);
        Rectangle[] b = bands(og, title, obj, left);
        Rectangle all = b[0] == null ? b[1] : b[1] == null ? b[0] : b[0].union(b[1]);
        over = him != null && all.intersects(him);
        float strength = (float) shown();
        og.setComposite(AlphaComposite.SrcOver.derive(strength));
        boolean fresh = age < BRIGHT + SETTLE;
        if (b[0] != null) {
            fillBand(og, b[0], BAND, left);
            og.setColor(fresh ? Pal.LIGHT : Pal.GOLD); og.fillRect(left ? 0 : Screen.VIEW_W - 2, 0, 2, b[0].height);   // the edge bar
            og.setColor(Pal.MID); og.fillRect(b[0].x + (left ? 0 : TAIL), b[0].height - 1, b[0].width - TAIL, 1);    // a thin rule under the title
            og.setFont(Fx.SMALL);
            for (int i = 0; i < title.size(); i++) {
                String s = title.get(i);
                Fx.text(og, s, left ? EDGE : Screen.VIEW_W - EDGE - Fx.width(og, s), TOP + 8 + i * LINE, fresh ? Fx.PALE : Pal.LIGHT);
            }
        }
        if (b[1] != null) {
            fillBand(og, b[1], SUB_BAND, left);
            float s = (float) ((hint ? 0.85 + 0.15 * Math.sin(clock * 4) : strength) * (1 - aside * STEP_ASIDE));
            og.setComposite(AlphaComposite.SrcOver.derive(s));
            og.setFont(Fx.TINY);
            int x = (left ? EDGE : b[1].x + TAIL + 4) + SUB_X, base = b[1].y + GAP + 6;
            Color c = hint ? Pal.LIGHT : Pal.GOLD;
            marker(og, x - 6, base - 2, c);
            for (int i = 0; i < obj.size(); i++) Fx.text(og, obj.get(i), x, base + i * SUB_LINE, c);
        }
        og.dispose();
    }

    /** The objective's mark: a hollow diamond with a dot in it. */
    private static void marker(Graphics2D g, int cx, int cy, Color c) {
        ObjectiveBanner.diamond(g, cx, cy, 3, c);
        ObjectiveBanner.diamond(g, cx, cy, 2, Pal.DARK);
        g.setColor(c); g.fillRect(cx, cy, 1, 1);
    }

    private static boolean same(String a, String b) { return a == null ? b == null : a.equals(b); }
}
