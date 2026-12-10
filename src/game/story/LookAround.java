package game.story;

import game.Images;
import game.Sound;
import game.entity.Player;
import game.ui.Input;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import game.world.Direction;
import game.world.Room;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * Before the headache the player walks round the living room, in the present, and looks at three things. Each one is a thread of
 * the story: Tatay's photo (the night he did not come back), the old radio (the lullaby, the first memory) and a child's hair tie
 * (the mirror, the second). Each makes the room a little darker; once the third has been read, the headache comes
 * (StoryScenes.headache). Their words are LOOK_* in res/script/script.txt.
 *
 * INHERITANCE: a LookAround is a Scene.  POLYMORPHISM: it is a scene the player walks in (playable).
 * COMPOSITION: a LookAround HAS three Things.
 * ENCAPSULATION: which things have been seen, and how dark it is, are private.
 * DSA: the things are a fixed array searched for the one in reach; the radio is a grid of letters looked up in a colour table.
 */
public final class LookAround extends Scene {
    private static final double DARK_PER_THING = 0.15, DARKEN_SPEED = 0.25;
    private static final int REACH = 8;                              // how near the MC has to be, in px

    /** One thing to look at. */
    private static final class Thing {
        final String label, line, sound;
        final BufferedImage art;
        final int x, y, base;                                        // where it is drawn, and the line that sorts it with the MC
        final Rectangle spot;                                        // the furniture or floor it is on: being near this is being near it
        final Point standBy;                                         // a place on the floor next to it
        boolean seen;
        Thing(String label, String line, String sound, BufferedImage art, int x, int y, int base, Rectangle spot, Point standBy) {
            this.label = label; this.line = line; this.sound = sound; this.art = art;
            this.x = x; this.y = y; this.base = base; this.spot = spot; this.standBy = standBy;
        }
    }

    private final Thing[] things = {
        new Thing("the photo", "LOOK_PHOTO", "paper_read", Images.loadOrBlank("res/images/story/m_photo.png", 12, 13),
                154, 104, 133, new Rectangle(136, 108, 48, 24), new Point(155, 134)),          // on the coffee table
        new Thing("the radio", "LOOK_RADIO", "radio_static", radio(),
                275, 144, 173, new Rectangle(268, 156, 32, 16), new Point(256, 158)),          // on the old trunk
        new Thing("the hair tie", "LOOK_TIE", "remnant_fade", Images.loadOrBlank("res/images/items/w_hairtie.png", 8, 8),
                60, 128, 136, new Rectangle(60, 128, 8, 8), new Point(48, 128)),               // on the floor
    };

    private Thing near;
    private int seen, endX, endY;
    private double dark, clock;
    private boolean done;

    @Override
    public void update(double dt, Stage st, Input in) {
        if (done) return;
        clock += dt;
        dark = Math.min(seen * DARK_PER_THING, dark + DARKEN_SPEED * dt);
        Player p = st.player();
        Room room = st.world().getCurrent();
        int x = p.getX(), y = p.getY();
        boolean reading = !st.box().idle();                          // the MC stands still while a line is on screen
        int dx = reading ? 0 : (in.right() ? 1 : 0) - (in.left() ? 1 : 0), dy = reading ? 0 : (in.down() ? 1 : 0) - (in.up() ? 1 : 0);
        p.step(dx, dy, room);
        if ((p.getX() != x || p.getY() != y) && p.footDown()) Sound.play("step_wood");
        near = inReach(p.getBounds());
        if (reading) {
            if (in.tapAct() || in.clicked()) st.box().skip();
        } else if (in.tapAct() && near != null && !near.seen) look(near, st);
        if (seen == things.length && st.box().idle()) {              // the last one has been read: the headache starts here
            done = true;
            endX = p.getX(); endY = p.getY();
            p.moveTo(StoryScenes.WAKE_X, StoryScenes.WAKE_Y);        // where the MC will get up (hidden until then)
            p.face(Direction.SOUTH);
        }
    }

    private void look(Thing t, Stage st) {
        t.seen = true;
        seen++;
        Sound.play(t.sound);
        st.say(t.line);
    }

    /** The unseen thing the MC is next to, or null. */
    private Thing inReach(Rectangle mc) {
        Rectangle wide = new Rectangle(mc.x - REACH, mc.y - REACH, mc.width + 2 * REACH, mc.height + 2 * REACH);
        for (Thing t : things) if (!t.seen && wide.intersects(t.spot)) return t;
        return null;
    }

    /** How dark the room has got, 0..1. */
    double dimness() { return dark; }
    /** How many have been looked at. */
    public int seen() { return seen; }
    public int count() { return things.length; }
    /** A place on the floor next to thing number i (the tests walk there). */
    public Point standBy(int i) { return new Point(things[i].standBy); }

    @Override public Part part() { return Part.INTRO; }
    @Override public boolean playable() { return true; }
    @Override public boolean done() { return done; }
    @Override public Scene next() { return StoryScenes.headache(this, endX, endY); }
    @Override public int darkness() { return Fx.darkAlpha(dark); }
    @Override public String[] goal() { return new String[]{"Look around " + seen + "/" + things.length, "W A S D to walk, E to look"}; }
    @Override public String prompt(Stage st) { return near != null && !near.seen && st.box().idle() ? "[E] Look at " + near.label : null; }

    @Override
    public void drawThings(Graphics2D g, Stage st, int feetY, boolean front) {
        for (Thing t : things) if ((t.base > feetY) == front) g.drawImage(t.art, t.x, t.y, null);
    }

    /** A glint on what has not been looked at yet, and a marker over the one in reach. */
    @Override
    public void drawOver(Graphics2D g, Stage st) {
        for (Thing t : things) if (!t.seen) Fx.glint(g, t.x, t.y, t.art.getWidth(), clock);
        if (near == null || near.seen) return;
        marker(g, near.x + near.art.getWidth() / 2, near.y, clock);
    }

    /** A gold arrow bobbing over the thing at (cx, y) that E will act on. */
    static void marker(Graphics2D g, int cx, int y, double clock) {
        int top = y - 7 + (int) Math.round(Math.sin(clock * 6) * 1.5);
        g.setColor(Pal.DARK); g.fillPolygon(new int[]{cx - 4, cx + 4, cx}, new int[]{top - 1, top - 1, top + 6}, 3);
        g.setColor(Pal.GOLD); g.fillPolygon(new int[]{cx - 3, cx + 3, cx}, new int[]{top, top, top + 4}, 3);
    }

    /** The old radio: a wooden box with a speaker, a lit dial, two knobs and its aerial up. */
    private static BufferedImage radio() {
        String[] rows = {
            "...........o....",
            "..........o.....",
            "oooooooooooooooo",
            "owwwwwwwwwwwwwwo",
            "owoooooowyyyyywo",
            "owogogogwyyoyywo",
            "owoogogowwwwwwwo",
            "owogogogwkwwwkwo",
            "owoooooowwwwwwwo",
            "oddddddddddddddo",
            "oooooooooooooooo",
        };
        String letters = "owdgyk";
        Color[] colours = {Pal.c(0x140e0c), Pal.c(0x7d553a), Pal.c(0x5a3a26), Pal.c(0xac958b), Pal.c(0xc9a15a), Pal.c(0xd5b9aa)};
        BufferedImage out = new BufferedImage(rows[0].length(), rows.length, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                int c = letters.indexOf(rows[y].charAt(x));
                if (c >= 0) out.setRGB(x, y, colours[c].getRGB());
            }
        }
        return out;
    }
}
