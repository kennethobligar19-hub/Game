package game.story;

import game.ui.Fx;
import game.Images;
import game.Sound;
import game.entity.Player;
import game.puzzle.Inventory;
import game.ui.Pal;
import game.world.Direction;
import game.world.Room;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * The Present part of the game, and how it turns into the Past.
 *
 *  1. The MC comes in at the front door. Every door is locked: only the living room can be explored.
 *  2. Three things that remind him of his father's death lie around the room. Each one he looks at makes the screen a little darker.
 *  3. After the third one: he holds his head, walks to the old clock, collapses, and everything goes black.
 *  4. The screen slowly lights up again: same room, same spot, but it is the Past. He stands up and the game goes on.
 *
 * Session calls update() every tick and asks: playing() (the scene has the controls), takeGoToPast() (switch the world now),
 * takeMessage() (a line to show) and darkness() (how black the screen is). All the timings are the constants below.
 */
public final class Prologue {
    /** Where the MC appears (just inside the front door) and where he collapses (in front of the old clock). */
    public static final int START_X = 155, START_Y = 174;
    public static final int FALL_X = 151, FALL_Y = 58;

    /**
     * The three things that remind him of his father's death (the same three come back in the boss fight, in this order).
     * PLACEHOLDER words: change the sprite, place and lines here.
     */
    public static final Keepsake[] THINGS = {
        new Keepsake("memory_photo", "Papa's photo", "m_photo", 60, 50, true,
                "Papa's photo. The black ribbon was never taken off.",
                "A framed photo of Papa with a black ribbon on its corner. It has always stood on the shelf. We never talked about why."),
        new Keepsake("memory_slippers", "Papa's slippers", "m_slippers", 236, 150, true,
                "Papa's slippers, by the door. As if he only stepped out.",
                "Papa's worn slippers, still by the door. He never came back for them."),
        new Keepsake("memory_clipping", "Newspaper clipping", "m_clipping", 98, 148, false,
                "\"Killed in a supposed encounter.\" That's all the paper said.",
                "A yellowed clipping: \"Killed in a supposed encounter.\" Nothing about who knocked, or why."),
    };
    /** What the MC says a moment after the 1st and the 2nd thing. */
    private static final String[] AFTER = {"Why do I remember this so clearly?", "I can almost hear it... a knock. My head..."};
    /** The sound of looking at each of the three things (the same order as THINGS). */
    private static final String[] KEEPSAKE_SOUNDS = {"keepsake_photo", "keepsake_slippers", "keepsake_clipping"};

    // ---- timings (seconds) and darkness (0 = normal, 1 = black) ----
    private static final double DARK_PER_THING = 0.22;  // each thing looked at makes the screen this much darker
    private static final double DARKEN_SPEED = 0.10;    // how fast the darkness creeps in (per second)
    private static final double READ_TIME = 3.4;        // time to read a line before the next thing happens
    private static final double HOLD_HEAD = 1.4;        // standing still, holding his head, before he walks
    private static final double FALL_FRAME = 0.35;      // each frame of the collapse
    private static final double LIE_STILL = 0.8;        // lying there before the blackout
    private static final double BLACKOUT_FADE = 1.2;    // fading to black
    private static final double BLACKOUT_HOLD = 1.8;    // fully black
    private static final double WAKE_FADE = 3.0;        // the Past slowly lights up
    private static final double STAND_FRAME = 0.45;     // each frame of standing up
    private static final double STAND_PAUSE = 0.3;      // a short pause after the last stand-up frame
    private static final double WAKE_LINE_DELAY = 1.4;  // the first line in the Past comes this long after the blackout
    private static final double DARK_STUMBLE = 0.72, DARK_COLLAPSE = 0.8;   // how dark it gets while he holds his head, and when he falls

    // ---- the steps of the scene ----
    private static final int EXPLORE = 0, HEADACHE = 1, WALK = 2, COLLAPSE = 3, BLACKOUT = 4, WAKE = 5, STAND = 6, DONE = 7;
    private int step = EXPLORE;
    private double t;                                    // seconds since the step began
    private final boolean[] remembered = new boolean[THINGS.length];
    private int count;                                   // how many things have been looked at
    private double lastLook = -1;                        // when the last thing was looked at (seconds since the start)
    private double clock;
    private double dark;
    private List<int[]> path;                            // the way to the clock
    private int ticks;
    private boolean goToPast;
    private String message, delayedLine;
    private double delayedIn;

    // res/story/mc_fall.png: row 0 = collapsing (5 frames), row 1 = standing up (6 frames), 32x32 each
    private static final BufferedImage FALL_SHEET = Images.load("res/story/mc_fall.png");
    private static final int FALL_FRAMES = 5, STAND_FRAMES = 6;

    // ------------------------------------------------------------------ questions from the Session
    /** Still in the Present house (until the blackout is over). */
    public boolean inPresent() { return step <= BLACKOUT; }
    /** The scene is playing: the player cannot move or use anything. */
    public boolean playing() { return step >= HEADACHE && step < DONE; }
    public boolean finished() { return step == DONE; }
    /** Fading to black or fully black: the music stops for it. */
    public boolean blackingOut() { return step == BLACKOUT; }
    public int remembered() { return count; }
    /** How black the screen is, as an alpha value (0 = not at all, 255 = black). */
    public int darkness() { return Fx.darkAlpha(dark); }

    /** For testing (the jump keys): the prologue is over, he stands in the Past. */
    public void skip(Player p) {
        step = DONE; dark = 0; goToPast = false;
        p.setPose(null); p.setHeadache(false);
    }

    /** True once, at the moment the world has to switch to the Past (the screen is black then). */
    public boolean takeGoToPast() { boolean g = goToPast; goToPast = false; return g; }
    /** A line for the screen, or null. */
    public String takeMessage() { String m = message; message = null; return m; }

    /** Is this one of the Present's spots (the three things, the locked doors, the front door)? */
    public boolean handles(String id) {
        if (id.equals("locked_door") || id.equals("entrance")) return true;
        return find(id) >= 0;
    }

    /** A thing that has been looked at is not offered again. Everything else is. */
    public boolean available(String id) {
        int i = find(id);
        return i < 0 || !remembered[i];
    }

    // ------------------------------------------------------------------ pressing E
    public String use(String id, Inventory inv) {
        if (id.equals("locked_door") || id.equals("entrance")) Sound.play("door_locked");
        if (id.equals("locked_door")) return "Locked. Every door in the house is locked.";
        if (id.equals("entrance")) return "The front door shut behind me. It won't open.";
        int i = find(id);
        if (i < 0 || remembered[i] || step != EXPLORE) return null;
        remembered[i] = true;
        count++;
        lastLook = clock;
        inv.addNote(THINGS[i].note);
        Sound.play(KEEPSAKE_SOUNDS[i]);
        if (count < THINGS.length) { delayedLine = AFTER[count - 1]; delayedIn = READ_TIME; }
        return THINGS[i].line;
    }

    // ------------------------------------------------------------------ one tick
    public void update(double dt, Player p, Room room) {
        clock += dt;
        t += dt;
        if (delayedIn > 0) { delayedIn -= dt; if (delayedIn <= 0) message = delayedLine; }
        switch (step) {
            case EXPLORE:   explore(dt, p); break;
            case HEADACHE:  headache(dt, p, room); break;
            case WALK:      walk(dt, p, room); break;
            case COLLAPSE:  collapse(dt, p); break;
            case BLACKOUT:  blackout(dt, p); break;
            case WAKE:      wake(); break;
            case STAND:     standUp(p); break;
            default:        break;
        }
    }

    /** Looking at the three things; after the last one has been read, his head starts to hurt. */
    private void explore(double dt, Player p) {
        darkenTowards(count * DARK_PER_THING, dt);
        if (count < THINGS.length || clock - lastLook < READ_TIME) return;
        p.setHeadache(true);
        p.face(Direction.SOUTH);
        message = "Ngh... my head...";
        Sound.play("headache");
        begin(HEADACHE);
    }

    /** Standing still, holding his head. */
    private void headache(double dt, Player p, Room room) {
        darkenTowards(DARK_STUMBLE, dt);
        if (t < HOLD_HEAD) return;
        path = room.findPath(p.getX(), p.getY(), FALL_X, FALL_Y);
        begin(WALK);
    }

    /** Slow, one step every other tick, to the clock. */
    private void walk(double dt, Player p, Room room) {
        darkenTowards(DARK_STUMBLE, dt);
        ticks++;
        if (ticks % 2 != 0) return;
        if (path.isEmpty()) { p.face(Direction.SOUTH); begin(COLLAPSE); return; }
        int[] next = path.remove(0);
        p.step(Integer.signum(next[0] - p.getX()), Integer.signum(next[1] - p.getY()), room);
        p.moveTo(next[0], next[1]);
        if (p.footDown()) Sound.play("step_stumble");
    }

    private void collapse(double dt, Player p) {
        darkenTowards(DARK_COLLAPSE, dt);
        p.setPose(frame(0, Math.min(FALL_FRAMES - 1, (int) (t / FALL_FRAME))));
        if (Fx.crossed(t, dt, (FALL_FRAMES - 1) * FALL_FRAME)) Sound.play("collapse_thud");     // the last frame: he hits the floor
        if (t >= FALL_FRAMES * FALL_FRAME + LIE_STILL) { Sound.play("blackout_swell"); begin(BLACKOUT); }
    }

    private void blackout(double dt, Player p) {
        dark = Math.min(1, dark + dt / BLACKOUT_FADE);
        if (t < BLACKOUT_FADE + BLACKOUT_HOLD) return;
        dark = 1;
        goToPast = true;                                // the Session switches to the Past house now, while it is black
        p.setHeadache(false);
        p.setPose(frame(1, 0));                         // still lying there, eyes shut
        delayedLine = "...Where am I? It's home... but the way it used to be.";
        delayedIn = WAKE_LINE_DELAY;
        begin(WAKE);
    }

    /** The Past slowly lights up. */
    private void wake() {
        dark = 1 - t / WAKE_FADE;
        if (dark <= 0) { dark = 0; Sound.play("stand_up"); begin(STAND); }
    }

    private void standUp(Player p) {
        p.setPose(frame(1, Math.min(STAND_FRAMES - 1, (int) (t / STAND_FRAME))));
        if (t < STAND_FRAMES * STAND_FRAME + STAND_PAUSE) return;
        p.setPose(null);
        p.face(Direction.SOUTH);
        begin(DONE);
    }

    // ------------------------------------------------------------------ drawing the three things
    /**
     * Draws the things that are BEHIND the player (front = false, before the player is drawn) or IN FRONT of the player
     * (front = true, after). A thing is in front when its base line is below the player's feet. Only in the Present.
     */
    public void drawThings(Graphics2D g, int feetY, boolean front) {
        if (!inPresent()) return;
        for (int i = 0; i < THINGS.length; i++) {
            Keepsake k = THINGS[i];
            boolean inFront = k.baseY() > feetY;
            if (inFront != front) continue;
            g.drawImage(k.img, k.x, k.y, null);
            if (!remembered[i] && step == EXPLORE) {           // a faint glint until it has been looked at (1 px, palette light)
                Fx.glint(g, k.x, k.y, k.width(), clock);
            }
        }
    }

    // ------------------------------------------------------------------ helpers
    private void begin(int next) { step = next; t = 0; ticks = 0; }

    private void darkenTowards(double target, double dt) {
        if (dark < target) dark = Math.min(target, dark + DARKEN_SPEED * dt);
    }

    private static int find(String id) {
        for (int i = 0; i < THINGS.length; i++) if (THINGS[i].id.equals(id)) return i;
        return -1;
    }

    /** One 32x32 frame of mc_fall.png (row 0 = collapse, row 1 = stand up), or null if the sheet is missing. */
    private static BufferedImage frame(int row, int col) {
        if (FALL_SHEET == null) return null;
        return FALL_SHEET.getSubimage(col * 32, row * 32, 32, 32);
    }
}
