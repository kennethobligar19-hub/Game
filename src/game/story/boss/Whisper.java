package game.story.boss;

import game.story.Script;

import game.Sound;
import game.ui.hud.DialogueBox;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import game.ui.Screen;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * In the boss fight the MC's mother or the MC's father whispers to the MC: a short hint about the phase the MC is in ("Stay in the dark,
 * anak..."). It is drawn faintly across the top of the room, under the banner and the corners, and fades in and out.
 * When: FIRST s after a phase starts, again after a hit (if the last whisper was at least COOL s ago), and after QUIET s with none.
 * The lines of a phase take turns. The sound is the parents' breathy sigh (remnant_fade, the same as when a remnant fades).
 * ENCAPSULATION: the line, the turn and the timers are private; BossFight calls phase(), nudge(), tick(), draw(), and the test
 * reads line(). COMPOSITION: BossFight HAS a Whisper.
 * DSA: a list of lists (phase -> its script lines), a turn index per phase taken modulo its lines, and three timers
 * (until the next whisper, since the last, how long the line still shows).
 */
final class Whisper {
    /** The lines of each phase (the photo, the slippers, the clipping): WHISPER_<phase>_<turn> in res/script/script.txt. */
    private static final List<List<Script.Line>> LINES = new ArrayList<>();
    static {
        for (int p = 1; p <= 3; p++) {
            List<Script.Line> row = new ArrayList<>();
            for (String id : Script.ids("WHISPER_" + p + "_")) row.add(Script.line(id));
            LINES.add(row);
        }
    }
    static final double FIRST = 1.5, COOL = 8, QUIET = 20, SHOW = 5, FADE = 0.6;
    private static final Color BACK = new Color(Pal.DARK.getRed(), Pal.DARK.getGreen(), Pal.DARK.getBlue(), 150);
    private static final int Y = 86;                             // the baseline: under the hearts, the goal line and the NEW OBJECTIVE banner, over the boss

    private int phase = -1, turn;
    private double untilNext = -1, sinceLast = COOL, left, shown;   // shown: how long this whisper stays (SHOW, longer for a long one)
    private String who, words;

    /** A phase has begun (or begun again): its first line comes FIRST s later. */
    void phase(int p) {
        if (p != phase) turn = 0;
        phase = p; untilNext = FIRST; left = 0;
    }
    /** The MC was hit: a whisper soon, unless one was heard a moment ago. */
    void nudge() { if (sinceLast >= COOL && (untilNext < 0 || untilNext > 0.5)) untilNext = 0.5; }
    /** Back to nothing (the fight is over or restarts from the top). */
    void stop() { untilNext = -1; left = 0; }

    void tick(double dt) {
        sinceLast += dt;
        if (left > 0) left -= dt;
        if (phase < 0 || phase >= LINES.size() || LINES.get(phase).isEmpty()) return;
        if (untilNext < 0 && left <= 0 && sinceLast >= QUIET) untilNext = 0;   // too long without a word
        if (untilNext < 0) return;
        untilNext -= dt;
        if (untilNext > 0) return;
        List<Script.Line> row = LINES.get(phase);
        Script.Line l = row.get(turn++ % row.size());
        who = l.speaker(); words = l.text(); sinceLast = 0; untilNext = -1;
        shown = left = Math.max(SHOW, DialogueBox.secondsFor(l) + FADE);   // a long whisper is up long enough to read while dodging
        Sound.play("remnant_fade");
    }

    /** The whisper showing now ("Mama: ..."), or null. */
    String line() { return left > 0 ? who + ": " + words : null; }

    /** Faint, centred at the top: the name in gold, the words in light, fading in and out. */
    void draw(Graphics2D g) {
        if (left <= 0) return;
        double a = Fx.clamp(Math.min(shown - left, left) / FADE, 0, 1) * 0.85;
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
