package game.ui.hud;

import game.ui.Screen;
import game.ui.fx.Pal;
import game.ui.fx.Fx;

import game.Sound;
import game.story.Script;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayDeque;
import java.util.List;

/**
 * The box at the bottom of the play area where every line is shown: it types the words out with a soft tick, holds them long
 * enough to read, fades, then starts the next line of the beat. Each kind of line has its own look:
 *   - a game message (no speaker): white on a dark box, as before
 *   - the MC's thought: no name, no quotes (the MC is gender neutral and has no face or voice), pale words under a thin rule
 *   - Mama or Papa: a gold name tab over the box, the words in quotes
 *   - a clue: gold words, held longer
 *   - a box made with middle(): the words alone (no box), outlined in dark, in the middle of the screen (the siren scene)
 *   - a whisper (a box made with whisper()): no box and no name, faint flickering words in the middle of a black screen, typed
 *     slower and without the tick (the voice in the dark after the MC passes out)
 * In a scene (the player cannot move) E or a click finishes the typing, and a second press goes on to the next line.
 *
 * ENCAPSULATION: the line, the queue and the timers are private; Session calls show(), clue(), tick(), skip() and draw().
 * DSA: a FIFO ArrayDeque of the lines still to come in the beat; the words are wrapped once per line and typed by a letter count.
 */
public final class DialogueBox {
    static final double LETTERS_PER_S = 40, HOLD = 1.6, HOLD_PER_LETTER = 0.035, CLUE_HOLD = 6, FADE = 0.5;
    private static final int TICK_EVERY = 3;                        // a tick every 3 letters
    private static final double TICK_VOLUME = 0.35;
    private static final int BASE_Y = Screen.VIEW_H - 24;           // the last line's baseline (the E prompt is under it)
    private static final Color BACK = new Color(0, 0, 0, 190), THOUGHT_BACK = new Color(Pal.DARK.getRed(), Pal.DARK.getGreen(), Pal.DARK.getBlue(), 215);

    private static final Color SHADOW_INK = Pal.c(0xc89484);          // the shadow speaks in a faded rose (the stranger in a cold pale)
    private static final double WHISPER_SLOWER = 2.2;               // a whisper is typed this many times slower

    private final boolean whisper, boxed;                            // boxed: the words sit on a dark box (else: outlined, no box)
    private final int baseY;                                         // the last line's baseline
    private final ArrayDeque<Script.Line> queue = new ArrayDeque<>();
    private Script.Line line;
    private boolean clue;
    private double t, typed;                                         // seconds on screen; letters typed so far
    private int ticked;
    private List<String> wrapped;                                     // the words cut into lines (made on the first draw)

    /** The box at the bottom of the play area. */
    public DialogueBox() { this(false, true, BASE_Y); }
    private DialogueBox(boolean whisper, boolean boxed, int baseY) { this.whisper = whisper; this.boxed = boxed; this.baseY = baseY; }
    /** A whisper in the dark: the same typing and timing, drawn faint in the middle of the screen, with no box and no tick. */
    public static DialogueBox whisper() { return new DialogueBox(true, false, BASE_Y); }
    /** The words alone in the middle of the screen, no box: outlined in dark so they read over anything (the siren scene). */
    public static DialogueBox middle() { return new DialogueBox(false, false, Screen.VIEW_H / 2 + 4); }

    /** Show this line now (whatever was showing and waiting is dropped). null changes nothing. */
    public void show(Script.Line l) { if (l != null) show(List.of(l)); }

    /** Show a beat: the first line now, the others after it in order. */
    public void show(List<Script.Line> beat) {
        if (beat == null || beat.isEmpty()) return;
        queue.clear();
        queue.addAll(beat);
        clue = false;
        next();
    }

    /** A clue (a riddle about where to go next): gold, and it stays longer. */
    public void clue(String text) { show(Script.Line.plain(text)); clue = true; }

    public void tick(double dt) {
        if (line == null) return;
        t += dt;
        typed = Math.min(letters(), typed + dt * speed());
        if (!whisper && (int) typed / TICK_EVERY > ticked && typed < letters()) { ticked = (int) typed / TICK_EVERY; Sound.play("text_tick", TICK_VOLUME); }
        if (t >= total()) next();
    }

    /** E or a click in a scene: finish typing the line, or if it is already typed go on to the next one. */
    public void skip() {
        if (line == null) return;
        if (typed < letters()) { t += (letters() - typed) / speed(); typed = letters(); }
        else next();
    }

    /** Nothing is showing and nothing is waiting. */
    public boolean idle() { return line == null && queue.isEmpty(); }
    /** The whole line on screen now (even while it is still being typed), or null. */
    public String text() { return line == null ? null : line.text(); }
    /** Who says it: "MC", "Mama", "Papa", or null for a game message or a clue. */
    public String speaker() { return line == null ? null : line.speaker(); }
    /** True while the letters are still coming. */
    public boolean typing() { return line != null && typed < letters(); }

    private void next() {
        line = queue.poll();
        t = 0; typed = 0; ticked = 0; wrapped = null;
        if (line != null && !whisper) Sound.play("text_tick", TICK_VOLUME);
    }
    private int letters() { return line.text().length(); }
    private double speed() { return whisper ? LETTERS_PER_S / WHISPER_SLOWER : LETTERS_PER_S; }
    private double total() { return clue ? letters() / speed() + CLUE_HOLD : readTime(letters(), speed()); }

    /** How long the box keeps this line on screen (typed, then held to be read): a scene that shows lines on its own clock
     *  waits this long before the next one, so no line is cut off before it can be read. */
    public static double secondsFor(Script.Line l) { return l == null ? 0 : readTime(l.text().length(), LETTERS_PER_S); }
    private static double readTime(int letters, double speed) { return letters / speed + HOLD + HOLD_PER_LETTER * letters; }

    /** Drawn in screen coordinates over the play area. `scene`: E continues, so a small marker blinks at the end. */
    public void draw(Graphics2D g, boolean scene) {
        if (line == null) return;
        if (whisper) { drawWhisper(g, scene); return; }
        g.setFont(Fx.SMALL);
        boolean parent = line.isNamed(), mc = line.isMc();                     // (a parent, the shadow or the stranger: named, quoted)
        String words = parent ? "\"" + line.text() + "\"" : line.text();
        if (wrapped == null) wrapped = Fx.wrap(g, words, Screen.VIEW_W - 24);   // the text stays 12 px away from both edges
        double w = 0;
        for (String l : wrapped) w = Math.max(w, Fx.width(g, l));
        int boxH = wrapped.size() * Fx.LINE + 4, x = (int) (Screen.VIEW_W / 2.0 - w / 2 - 5), y = baseY + 3 - boxH, bw = (int) w + 10;
        double a = Fx.clamp((total() - t) / FADE, 0, 1);
        Graphics2D og = (Graphics2D) g.create();
        og.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) a));
        if (boxed) {
            og.setColor(mc || parent ? THOUGHT_BACK : BACK);
            og.fillRect(x, y, bw, boxH);
            if (mc) { og.setColor(Pal.MID); og.fillRect(x, y, bw, 1); }     // a thought: a thin rule on top, no name
            if (parent) nameTab(og, line.shownName(), x, y);
        }
        Color ink = clue ? Pal.GOLD : mc ? Fx.PALE : Script.SHADOW.equals(line.speaker()) ? SHADOW_INK
                : Script.STRANGER.equals(line.speaker()) ? Pal.PAGE_INK : parent ? Pal.LIGHT : Color.WHITE;
        int left = (int) (parent ? words.length() - line.text().length() + typed : typed);   // the opening quote is shown at once
        double top = baseY - (wrapped.size() - 1) * Fx.LINE;
        for (int i = 0; i < wrapped.size(); i++) {
            String full = wrapped.get(i), part = full.substring(0, Math.max(0, Math.min(full.length(), left)));
            left -= full.length() + 1;                                         // the space the wrap took out
            double lx = Screen.VIEW_W / 2.0 - Fx.width(og, full) / 2;          // placed as the whole line, so words never slide
            if (part.isEmpty()) continue;
            if (boxed) Fx.text(og, part, lx, top + i * Fx.LINE, ink); else Fx.outlined(og, part, lx, top + i * Fx.LINE, ink);
        }
        if (scene && !typing() && ((int) (t * 3)) % 2 == 0) {                 // E continues
            int mx = x + bw + 2, my = baseY - 3;                           // just outside the box, after the words
            og.setColor(Pal.GOLD); og.fillPolygon(new int[]{mx, mx, mx + 3}, new int[]{my - 2, my + 2, my}, 3);
        }
        og.dispose();
    }

    /** The whisper: centred in the play area, faint and flickering, no box, no name. */
    private void drawWhisper(Graphics2D g, boolean scene) {
        g.setFont(Fx.SMALL);
        if (wrapped == null) wrapped = Fx.wrap(g, line.text(), Screen.VIEW_W - 60);
        double flicker = 0.62 + 0.18 * Math.sin(t * 7.3) * Math.sin(t * 2.1);
        double a = Fx.clamp((total() - t) / FADE, 0, 1) * Fx.clamp(t / 0.4, 0, 1) * flicker;
        Graphics2D og = (Graphics2D) g.create();
        og.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) a));
        double top = Screen.VIEW_H / 2.0 - (wrapped.size() - 1) * Fx.LINE / 2.0;
        int left = (int) typed;
        for (int i = 0; i < wrapped.size(); i++) {
            String full = wrapped.get(i), part = full.substring(0, Math.max(0, Math.min(full.length(), left)));
            left -= full.length() + 1;
            if (!part.isEmpty()) Fx.plain(og, part, Screen.VIEW_W / 2.0 - Fx.width(og, full) / 2, top + i * Fx.LINE, Pal.LIGHT);
        }
        og.dispose();
        if (scene && !typing() && ((int) (t * 3)) % 2 == 0) {                 // E continues (not faded: it is not part of the voice)
            int mx = (int) (Screen.VIEW_W / 2.0 + Fx.width(g, wrapped.get(wrapped.size() - 1)) / 2) + 4, my = (int) (top + (wrapped.size() - 1) * Fx.LINE) - 3;
            g.setColor(Pal.MID); g.fillPolygon(new int[]{mx, mx, mx + 3}, new int[]{my - 2, my + 2, my}, 3);
        }
    }

    /** A small tab with the speaker's name in gold, sitting on the box's top-left corner. */
    private static void nameTab(Graphics2D g, String name, int x, int y) {
        Graphics2D tg = (Graphics2D) g.create();
        tg.setFont(Fx.TINY);
        int w = (int) Math.ceil(Fx.width(tg, name)) + 6;
        tg.setColor(Pal.DARK); tg.fillRect(x, y - 8, w, 8);
        tg.setColor(Pal.GOLD); tg.fillRect(x, y - 8, 1, 8);
        Fx.plain(tg, name, x + 3, y - 2, Pal.GOLD);
        tg.dispose();
    }
}
