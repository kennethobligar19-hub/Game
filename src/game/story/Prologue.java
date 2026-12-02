package game.story;

import game.Direction;
import game.Player;
import game.Room;
import game.puzzle.Inventory;
import game.ui.Pal;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * The Present part of the game, and how it turns into the Past.
 *
 *  1. The MC comes in at the front door. Every door is locked: only the living room can be explored.
 *  2. Three things from his childhood lie around the room. Each one he looks at makes the screen a little darker.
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

    /** The three childhood things. PLACEHOLDERS: change the sprite, place and words here. */
    public static final Keepsake[] THINGS = {
        new Keepsake("memory_bear", "Teddy bear", "m_bear", 60, 50, true,
                "My old bear... I never slept without him.",
                "A teddy bear with one button eye. I never slept without him."),
        new Keepsake("memory_drawing", "Crayon drawing", "m_drawing", 98, 148, false,
                "I drew this. Me... holding someone's hand.",
                "A crayon drawing: a tall figure holding a small one's hand. I drew it."),
        new Keepsake("memory_car", "Toy car", "m_car", 236, 150, true,
                "My wind-up car. I raced it across this floor.",
                "A wind-up toy car. I raced it across the living room floor."),
    };
    /** What the MC says a moment after the 1st and the 2nd thing. */
    private static final String[] AFTER = {"Why do I remember this so clearly?", "My head... it's pounding."};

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
    private String message, later;
    private double laterT;

    // res/story/mc_fall.png: row 0 = collapsing (5 frames), row 1 = standing up (6 frames), 32x32 each
    private static final BufferedImage FALL_SHEET = load("res/story/mc_fall.png");
    private static final int FALL_FRAMES = 5, STAND_FRAMES = 6;

    // ------------------------------------------------------------------ questions from the Session
    /** Still in the Present house (until the blackout is over). */
    public boolean inPresent() { return step <= BLACKOUT; }
    /** The scene is playing: the player cannot move or use anything. */
    public boolean playing() { return step >= HEADACHE && step < DONE; }
    public boolean finished() { return step == DONE; }
    public int remembered() { return count; }
    /** How black the screen is, as an alpha value (0 = not at all, 255 = black). */
    public int darkness() { return (int) Math.round(Math.max(0, Math.min(1, dark)) * 255); }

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
        if (id.equals("locked_door")) return "Locked. Every door in the house is locked.";
        if (id.equals("entrance")) return "The front door shut behind me. It won't open.";
        int i = find(id);
        if (i < 0 || remembered[i] || step != EXPLORE) return null;
        remembered[i] = true;
        count++;
        lastLook = clock;
        inv.addNote(THINGS[i].note);
        if (count < THINGS.length) { later = AFTER[count - 1]; laterT = READ_TIME; }
        return THINGS[i].line;
    }

    // ------------------------------------------------------------------ one tick
    public void update(double dt, Player p, Room room) {
        clock += dt;
        t += dt;
        if (laterT > 0) { laterT -= dt; if (laterT <= 0) message = later; }

        switch (step) {
            case EXPLORE:
                darkenTowards(count * DARK_PER_THING, dt);
                if (count == THINGS.length && clock - lastLook >= READ_TIME) {
                    p.setHeadache(true);
                    p.face(Direction.SOUTH);
                    message = "Ngh... my head...";
                    begin(HEADACHE);
                }
                break;
            case HEADACHE:                                      // standing still, holding his head
                darkenTowards(0.72, dt);
                if (t >= HOLD_HEAD) {
                    path = room.findPath(p.getX(), p.getY(), FALL_X, FALL_Y);
                    begin(WALK);
                }
                break;
            case WALK:                                          // slow, one step every other tick, to the clock
                darkenTowards(0.72, dt);
                ticks++;
                if (ticks % 2 != 0) break;
                if (path.isEmpty()) { p.face(Direction.SOUTH); begin(COLLAPSE); break; }
                int[] next = path.remove(0);
                p.step(Integer.signum(next[0] - p.getX()), Integer.signum(next[1] - p.getY()), room);
                p.moveTo(next[0], next[1]);
                break;
            case COLLAPSE:
                darkenTowards(0.8, dt);
                p.setPose(frame(0, Math.min(FALL_FRAMES - 1, (int) (t / FALL_FRAME))));
                if (t >= FALL_FRAMES * FALL_FRAME + LIE_STILL) begin(BLACKOUT);
                break;
            case BLACKOUT:
                dark = Math.min(1, dark + dt / BLACKOUT_FADE);
                if (t >= BLACKOUT_FADE + BLACKOUT_HOLD) {
                    dark = 1;
                    goToPast = true;                            // the Session switches to the Past house now, while it is black
                    p.setHeadache(false);
                    p.setPose(frame(1, 0));                     // still lying there, eyes shut
                    later = "...Where am I? It's home... but the way it used to be.";
                    laterT = 1.4;
                    begin(WAKE);
                }
                break;
            case WAKE:
                dark = 1 - t / WAKE_FADE;
                if (dark <= 0) { dark = 0; begin(STAND); }
                break;
            case STAND:
                p.setPose(frame(1, Math.min(STAND_FRAMES - 1, (int) (t / STAND_FRAME))));
                if (t >= STAND_FRAMES * STAND_FRAME + 0.3) {
                    p.setPose(null);
                    p.face(Direction.SOUTH);
                    begin(DONE);
                }
                break;
            default:
                break;
        }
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
                int phase = (int) (clock * 2.2 + k.x * 0.13) % 6;
                if (phase < 2) {
                    int gx = k.x + k.width() - 3, gy = k.y + 1;
                    g.setColor(Pal.LIGHT); g.fillRect(gx, gy - 1, 1, 3); g.fillRect(gx - 1, gy, 3, 1);
                }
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

    private static BufferedImage load(String file) {
        try { return ImageIO.read(new File(file)); } catch (Exception e) { return null; }
    }
}
