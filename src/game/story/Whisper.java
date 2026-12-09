package game.story;

import game.Sound;
import game.ui.Fx;
import game.ui.Pal;
import game.ui.Screen;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * In the boss fight his mother or his father whispers to him: a short hint about the phase he is in ("Stay in the dark,
 * anak..."). It is drawn faintly across the top of the room, under the banner and the corners, and fades in and out.
 * When: FIRST s after a phase starts, again after a hit (if the last whisper was at least COOL s ago), and after QUIET s with none.
 * The lines of a phase take turns. The sound is the parents' breathy sigh (remnant_fade, the same as when a remnant fades).
 * ENCAPSULATION: the line, the turn and the timers are private; BossFight calls phase(), nudge(), tick(), draw(), and the test
 * reads line(). COMPOSITION: BossFight HAS a Whisper.
 * DSA: a String[][] table (phase -> lines, each "Who|words"), a turn index per phase taken modulo its lines, and three timers
 * (until the next whisper, since the last, how long the line still shows).
 */
final class Whisper {
    /** STORY: placeholder lines, "who|words", one row per phase (the photo, the slippers, the clipping). */
    private static final String[][] LINES = {
        {"Mama|Anak... stay in the dark. It cannot see you there.",
         "Papa|When the frame turns gold, it is about to flash. Step out of it.",
         "Mama|Go from shadow to shadow. Take your time."},
        {"Papa|Walk where I walked. My footprints will hold you.",
         "Mama|When it knocks, the floor around it breaks first.",
         "Papa|A blinking floor is about to fall. Don't stand on it."},
        {"Mama|One piece at a time, anak. The one with the gold edge is next.",
         "Papa|Arrows at the edge: the wind comes from there. Brace yourself.",
         "Mama|The wall of paper has a gap. Find it before it reaches you."},
    };
    static final double FIRST = 1.5, COOL = 8, QUIET = 20, SHOW = 5, FADE = 0.6;
    private static final Color BACK = new Color(Pal.DARK.getRed(), Pal.DARK.getGreen(), Pal.DARK.getBlue(), 150);
    private static final int Y = 86;                             // the baseline: under the hearts, the goal line and the NEW OBJECTIVE banner, over the boss

    private int phase = -1, turn;
    private double untilNext = -1, sinceLast = COOL, left;
    private String who, words;

    /** A phase has begun (or begun again): its first line comes FIRST s later. */
    void phase(int p) {
        if (p != phase) turn = 0;
        phase = p; untilNext = FIRST; left = 0;
    }
    /** He was hit: a whisper soon, unless one was heard a moment ago. */
    void nudge() { if (sinceLast >= COOL && (untilNext < 0 || untilNext > 0.5)) untilNext = 0.5; }
    /** Back to nothing (the fight is over or restarts from the top). */
    void stop() { untilNext = -1; left = 0; }

    void tick(double dt) {
        sinceLast += dt;
        if (left > 0) left -= dt;
        if (phase < 0 || phase >= LINES.length) return;
        if (untilNext < 0 && left <= 0 && sinceLast >= QUIET) untilNext = 0;   // too long without a word
        if (untilNext < 0) return;
        untilNext -= dt;
        if (untilNext > 0) return;
        String[] row = LINES[phase], l = row[turn++ % row.length].split("\\|", 2);
        who = l[0]; words = l[1]; left = SHOW; sinceLast = 0; untilNext = -1;
        Sound.play("remnant_fade");
    }

    /** The whisper showing now ("Mama: ..."), or null. */
    String line() { return left > 0 ? who + ": " + words : null; }

    /** Faint, centred at the top: the name in gold, the words in light, fading in and out. */
    void draw(Graphics2D g) {
        if (left <= 0) return;
        double a = Fx.clamp(Math.min(SHOW - left, left) / FADE, 0, 1) * 0.85;
        Graphics2D og = (Graphics2D) g.create();
        og.setComposite(AlphaComposite.SrcOver.derive((float) a));
        og.setFont(Fx.TINY);
        String name = who + ":  ", text = "\"" + words + "\"";
        double wn = Fx.width(og, name), wt = Fx.width(og, text), x = (Screen.VIEW_W - wn - wt) / 2;
        og.setColor(BACK); og.fillRect((int) x - 4, Y - 7, (int) Math.ceil(wn + wt) + 8, 10);    // a light backing, so it reads over the busy floor
        Fx.text(og, name, x, Y, Pal.GOLD);
        Fx.text(og, text, x + wn, Y, Pal.LIGHT);
        og.dispose();
    }
}
