package game.ui.hud;

import game.media.Sound;
import game.story.Script;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayDeque;
import java.util.List;


/**
 * The box at the bottom of the play area where every line is shown: it types the words out with a soft tick, holds them long
 * enough to read, fades, then starts the next line of the beat. Each kind of line has its own look:
 *   - a game message (no speaker): white on a dark box, as before
 *   - the MC's thought: no name, no quotes (the MC is gender neutral and has no face or voice), pale words under a thin rule
 *   - someone speaking aloud (Tatay, Nanay, the child, Trauma, the MC): a gold name tab over the box, the words in quotes
 *   - a box made with middle(): the words alone (no box), outlined in dark, in the middle of the screen (a scene with no box)
 *   - a whisper (a box made with whisper()): no box and no name, faint flickering words in the middle of a black screen, typed
 *     slower and without the tick (the voice in the dark after the MC passes out)
 * While the player is held (a scene, or the answer to something just used) E or a click finishes the typing, and a second
 * press goes on to the next line.
 *
 * ENCAPSULATION: the line, the queue and the timers are private; Session calls show(), tick(), skip() and draw().
 * DSA: a FIFO ArrayDeque of the lines still to come in the beat; the words are wrapped once per line and typed by a letter count.
 */
public final class DialogueBox {
    static final double LETTERS_PER_S = 32, HOLD = 2.0, HOLD_PER_LETTER = 0.042, FADE = 0.65;
    private static final int TICK_EVERY = 3;                        // a tick every 3 letters
    private static final double TICK_VOLUME = 0.35;
    private static final int BASE_Y = Screen.VIEW_H - 24;           // the last line's baseline (the E prompt is under it)
    private static final Color BACK = new Color(0, 0, 0, 190), THOUGHT_BACK = new Color(Pal.DARK.getRed(), Pal.DARK.getGreen(), Pal.DARK.getBlue(), 215);

    private static final Color TRAUMA_INK = Pal.c(0x9c867c);          // Trauma speaks in a dull ash (the child in a cold pale)
    private static final Color FIGURE_INK = Pal.c(0x6d8283);          // the figures at the door: a cold grey-blue
    private static final double WHISPER_SLOWER = 2.2;               // a whisper is typed this many times slower
    private static final String NOISE = "#%&@*/\\|?!=+<>~";            // what a letter of Trauma's can turn into for a moment

    private final boolean whisper, boxed;                            // boxed: the words sit on a dark box (else: outlined, no box)
    private final int baseY;                                         // the last line's baseline
    private final ArrayDeque<Script.Line> queue = new ArrayDeque<>();
    private Script.Line line;
    private double t, typed;                                         // seconds on screen; letters typed so far
    private int ticked;
    private List<String> wrapped;                                     // the words cut into lines (made on the first draw)

    /** The box at the bottom of the play area. */
    public DialogueBox() { this(false, true, BASE_Y); }
    private DialogueBox(boolean whisper, boolean boxed, int baseY) { this.whisper = whisper; this.boxed = boxed; this.baseY = baseY; }

    /** Show this line now (whatever was showing and waiting is dropped). null changes nothing. */
    public void show(Script.Line l) { if (l != null) show(List.of(l)); }

    /** Takes down whatever is showing and waiting. */
    public void clear() { queue.clear(); line = null; }

    /** Show a beat: the first line now, the others after it in order. */
    public void show(List<Script.Line> beat) {
        if (beat == null || beat.isEmpty()) return;
        queue.clear();
        queue.addAll(beat);
        next();
    }

    public void tick(double dt) {
        if (line == null) return;
        t += dt;
        typed = Math.min(letters(), typed + dt * speed());
        if (!whisper && !trauma() && (int) typed / TICK_EVERY > ticked && typed < letters()) { ticked = (int) typed / TICK_EVERY; Sound.play("text_tick", TICK_VOLUME); }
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
    /** True while the letters are still coming. */
    public boolean typing() { return line != null && typed < letters(); }

    private void next() {
        line = queue.poll();
        t = 0; typed = 0; ticked = 0; wrapped = null;
        if (trauma() && !whisper) Sound.play("trauma_voice", 0.8);       // not a tick: a scratchy, layered screech of a voice
        else if (line != null && !whisper) Sound.play("text_tick", TICK_VOLUME);
    }
    private boolean trauma() { return line != null && Script.TRAUMA.equals(line.speaker()); }
    private int letters() { return line.text().length(); }
    private double speed() { return whisper ? LETTERS_PER_S / WHISPER_SLOWER : LETTERS_PER_S; }
    private double total() { return readTime(letters(), speed()); }

    /** How long the box keeps this line on screen (typed, then held to be read): a scene that shows lines on its own clock
     *  waits this long before the next one, so no line is cut off before it can be read. */
    private static double readTime(int letters, double speed) { return letters / speed + HOLD + HOLD_PER_LETTER * letters; }

    /** Drawn in screen coordinates over the play area. `scene`: E continues, so a small marker blinks at the end. */
    public void draw(Graphics2D g, boolean scene) {
        if (line == null) return;
        if (whisper) { drawWhisper(g, scene); return; }
        g.setFont(Fx.SMALL);
        boolean named = line.isNamed(), mc = line.isMc();                      // (someone speaking aloud: named, quoted)
        String words = named ? "\"" + line.text() + "\"" : line.text();
        if (wrapped == null) wrapped = Fx.wrap(g, words, Screen.VIEW_W - 24);   // the text stays 12 px away from both edges
        double w = 0;
        for (String l : wrapped) w = Math.max(w, Fx.width(g, l));
        int boxH = wrapped.size() * Fx.LINE + 4, x = (int) (Screen.VIEW_W / 2.0 - w / 2 - 5), y = baseY + 3 - boxH, bw = (int) w + 10;
        double a = Fx.clamp((total() - t) / FADE, 0, 1);
        Graphics2D og = (Graphics2D) g.create();
        og.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) a));
        if (boxed) {
            og.setColor(mc || named ? THOUGHT_BACK : BACK);
            og.fillRect(x, y, bw, boxH);
            if (mc) { og.setColor(Pal.MID); og.fillRect(x, y, bw, 1); }     // a thought: a thin rule on top, no name
            if (named) nameTab(og, trauma() ? glitched(line.speaker()) : line.speaker(), x, y);
        }
        Color ink = mc ? Fx.PALE : trauma() ? TRAUMA_INK : line.isFigure() ? FIGURE_INK
                : Script.CHILD.equals(line.speaker()) ? Pal.PAGE_INK : named ? Pal.LIGHT : Color.WHITE;
        int left = (int) (named ? words.length() - line.text().length() + typed : typed);   // the opening quote is shown at once
        double top = baseY - (wrapped.size() - 1) * Fx.LINE;
        for (int i = 0; i < wrapped.size(); i++) {
            String full = wrapped.get(i), part = full.substring(0, Math.max(0, Math.min(full.length(), left)));
            left -= full.length() + 1;                                         // the space the wrap took out
            double lx = Screen.VIEW_W / 2.0 - Fx.width(og, full) / 2;          // placed as the whole line, so words never slide
            if (part.isEmpty()) continue;
            if (trauma()) drawGlitched(og, full, part.length(), lx, top + i * Fx.LINE, ink, i);
            else if (boxed) Fx.text(og, part, lx, top + i * Fx.LINE, ink); else Fx.outlined(og, part, lx, top + i * Fx.LINE, ink);
        }
        if (scene && !typing() && ((int) (t * 3)) % 2 == 0) {                 // E continues
            int mx = x + bw + 2, my = baseY - 3;                           // just outside the box, after the words
            og.setColor(Pal.GOLD); og.fillPolygon(new int[]{mx, mx, mx + 3}, new int[]{my - 2, my + 2, my}, 3);
        }
        og.dispose();
    }

    /**
     * Trauma's words do not hold still: letters shiver a pixel up or down, flick to noise for a moment, blink out, and every so
     * often the line tears (the rest of it slides over, with a red and a blue ghost of it). Readable, but only just.
     * DSA: each letter's fate is a hash of its index and a 14-per-second clock, so it is repeatable and costs nothing to keep.
     */
    private void drawGlitched(Graphics2D g, String full, int shown, double lx, double y, Color ink, int row) {
        int tick = (int) (t * 14);
        int tearAt = roll(row, tick / 3, 7) < 3 ? roll(row + 9, tick / 3, full.length() + 1) : full.length();   // where the line tears, if it does
        for (int i = 0; i < shown; i++) {
            char c = full.charAt(i);
            if (c == ' ') continue;
            int h = roll(i + row * 97, tick, 100);
            if (h < 4) continue;                                                // blinks out
            if (h < 16) c = NOISE.charAt(roll(i, tick + 5, NOISE.length()));   // noise for a moment
            double x = lx + Fx.width(g, full.substring(0, i)) + (i >= tearAt ? 2 : 0);
            int dy = h > 88 ? -1 : h > 80 ? 1 : 0;
            String s = String.valueOf(c);
            if (i >= tearAt || h % 9 == 0) {                                   // the torn part leaves a red and a blue ghost
                Fx.plain(g, s, x - 1, y + dy, Pal.EYE_DIM);
                Fx.plain(g, s, x + 1, y + dy, Pal.BLUE);
            }
            Fx.text(g, s, x, y + dy, ink);
        }
    }

    /** `s` with now and then one letter turned to noise (the name tab). */
    private String glitched(String s) {
        int tick = (int) (t * 10);
        char[] out = s.toCharArray();
        for (int i = 0; i < out.length; i++) if (roll(i, tick, 100) < 14) out[i] = NOISE.charAt(roll(i, tick, NOISE.length()));
        return new String(out);
    }

    /** A cheap repeatable "random" number 0 .. n-1 from two numbers. */
    private static int roll(int a, int b, int n) { return Math.floorMod(a * 7919 + b * 104729 + (a ^ b) * 31337, Math.max(1, n)); }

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
