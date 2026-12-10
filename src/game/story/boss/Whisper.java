package game.story.boss;

import game.Sound;
import game.story.Script;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A whisper that helps the MC through the final encounter: what to do in this stage, and a warning when something is about to
 * hurt. The words are in res/script/script.txt (the TIP_ lines); which one fits the moment is for the stage to say
 * (BossPhase.tip). It fades in and out near the top of the screen (lower down when something up there has to be seen),
 * and it does not nag: the same words come back only after a while.
 * ENCAPSULATION: what is being said, and when each thing was last said, are private.
 * DSA: a HashMap from a line's ID to the time it was last whispered.
 */
final class Whisper {
    private static final double SHOW = 5, FADE = 0.4;            // seconds a tip stays; seconds it takes to come and go
    private static final double READ = 1.8;                      // advice is not replaced by other advice sooner than this
    private static final double AGAIN = 12, WARN_AGAIN = 6;      // seconds before the same advice / the same warning comes back
    private static final double LINGER = 1.4;                    // a warning stays at least this long, and goes once the danger has
    private static final String WARNING = "TIP_NOW_";            // lines named like this are warnings: they cut in at once
    private static final int HIGH = 46, LOW = 138, WIDTH = 220, LINE = 11;     // the first line's place, usually and out of the way
    private static final Font SOFT = Fx.SMALL.deriveFont(Font.BOLD | Font.ITALIC);
    private static final Color BEHIND = new Color(Pal.DARK.getRed(), Pal.DARK.getGreen(), Pal.DARK.getBlue(), 190);

    private final Map<String, Double> said = new HashMap<>();
    private String id;
    private double clock, age;

    /** Silent, and everything may be said anew (a stage starts, or starts over). */
    void reset() { said.clear(); id = null; }

    /** One tick; `fits` is the line that suits this moment. */
    void tick(double dt, String fits) {
        clock += dt;
        age += dt;
        if (id != null && (age >= SHOW || id.startsWith(WARNING) && !fits.equals(id) && age >= LINGER)) id = null;
        if (fits.equals(id)) return;
        boolean warning = fits.startsWith(WARNING);
        if (!warning && id != null && age < READ) return;
        Double last = said.get(fits);
        if (last != null && clock - last < (warning ? WARN_AGAIN : AGAIN)) return;
        if (warning && id != null && !id.startsWith(WARNING) && age < READ) said.remove(id);   // cut off unread: say it again after
        id = fits;
        age = 0;
        said.put(fits, clock);
        Sound.play("shadow_whisper", 0.25);
    }

    /** The ID of the line being whispered, or null. */
    String id() { return id; }

    /** In SCREEN coordinates: slanted words on a dark strip, centred; near the top, or lower down if `low`. */
    void draw(Graphics2D g, boolean low) {
        if (id == null) return;
        double alpha = Math.max(0, Math.min(1, Math.min(age, SHOW - age) / FADE));
        Graphics2D c = (Graphics2D) g.create();
        c.setComposite(AlphaComposite.SrcOver.derive((float) alpha));
        c.setFont(SOFT);
        List<String> lines = Fx.wrap(c, Script.line(id).text(), WIDTH);
        for (int i = 0; i < lines.size(); i++) {
            int w = (int) Math.ceil(Fx.width(c, lines.get(i))) + 10, y = (low ? LOW : HIGH) + i * LINE;
            c.setColor(BEHIND);
            c.fillRect((Screen.VIEW_W - w) / 2, y - 8, w, LINE);
            Fx.textC(c, lines.get(i), Screen.VIEW_W / 2.0, y, id.startsWith(WARNING) ? Pal.GOLD : Pal.LIGHT);
        }
        c.dispose();
    }
}
