package game.story;

import game.Bathroom;
import game.Direction;
import game.Door;
import game.FathersOffice;
import game.Kitchen;
import game.LivingRoom;
import game.MCBedroom;
import game.MemoryRoom;
import game.Player;
import game.Room;
import game.Shadow;
import game.World;
import game.ui.Pal;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * The shadow chase, after the 3rd memory fragment.
 *
 *  INTRO  the lights flicker, the MC's shadow rises out of the floor next to him and lunges. Blackout. He is in the Living Room.
 *  RUN    three rounds. In each, one door of the Living Room glows: that is the way on.
 *         Rounds 1 and 2: the glowing door brings him back into the Living Room, out of another door (the house has shuffled).
 *         Round 3: the glowing door leads to his bedroom, where a door that was never there is waiting. Through it: the hidden room.
 *         Any other door leads into its room as usual, but coming back out he arrives at a random Living Room door.
 *         The shadow follows through every door FOLLOW_DELAY seconds later. Furniture falls in the Living Room each round.
 *  CAUGHT the whole chase starts over (Living Room, round 1, furniture cleared). The intro is not shown again.
 *
 * Session calls update() every tick, travel() when the player walks into a door, and draws with draw().
 * STORY hooks: every line given to `message` is a placeholder (marked STORY).
 */
public final class Chase {
    /** Where the chase (re)starts in the Living Room, and where the shadow waits then. */
    public static final int START_X = 151, START_Y = 80;
    public static final int SHADOW_X = 30, SHADOW_Y = 64;
    /** Round 1, 2, 3: the room behind the Living Room door that glows. */
    public static final String[] GLOW = {Bathroom.ID, FathersOffice.ID, MCBedroom.ID};
    /** After rounds 1 and 2 he comes back into the Living Room out of the door to this room. */
    public static final String[] COME_OUT = {Kitchen.ID, Bathroom.ID};
    /** The door that was never there, on the bedroom's west wall. */
    public static final int ESCAPE_X = 0, ESCAPE_Y = 96;
    /** Furniture falling in the Living Room, per round: x, y, kind (0 = crate 16x16, 1 = chair 16x32). */
    public static final int[][][] DROPS = {
        {{252, 62, 1}, {268, 126, 0}},
        {{118, 62, 0}, {214, 56, 1}},
        {{60, 58, 0}, {184, 52, 1}},
    };

    // ---- timings (seconds) ----
    private static final double FOLLOW_DELAY = 1.6;     // the shadow comes through a door this long after the player
    private static final double HEAD_START = 1.0;       // after "Run!" the shadow stands still this long
    private static final double DROP_FIRST = 0.6, DROP_GAP = 0.8, DROP_WARN = 1.0, DROP_FALL = 0.25;
    private static final double RUN_DARK = 0.12;        // the house stays a little darker while the shadow is out

    private static final BufferedImage CRATE = load("res/endgame/crate.png"), CHAIR = load("res/endgame/chair.png");
    private static final BufferedImage DOOR = load("res/endgame/door_west.png");

    private static final int OFF = 0, DIM = 1, RISE = 2, LUNGE = 3, BLACK = 4, FADE_IN = 5, RUN = 6, CAUGHT = 7, DONE = 8;
    private int step = OFF;
    private double t, clock, dark;
    private int round;                                  // 1..3, and 4 once the door that was never there has appeared
    private final Shadow shadow = new Shadow();
    private String shadowRoom;                          // the room the shadow is in, or null while it is coming through a door
    private double followT;
    private double waitT;                                // the shadow's head start left (seconds)
    private int followX, followY;
    private double dropT;
    private boolean[] landed = new boolean[0];
    private Door escape;
    private boolean enteredHidden;
    private String message;
    private final Random rnd = new Random(3);

    // ------------------------------------------------------------------ questions from the Session
    /** The chase is on (from the intro until he is in the hidden room). */
    public boolean active() { return step != OFF && step != DONE; }
    /** The player can run (not during the intro or a blackout). */
    public boolean running() { return step == RUN; }
    public boolean finished() { return step == DONE; }
    public int round() { return round; }
    public Shadow shadow() { return shadow; }
    public String shadowRoom() { return followT > 0 ? null : shadowRoom; }
    public int darkness() { return (int) Math.round(Math.max(0, Math.min(1, dark)) * 255); }
    public String takeMessage() { String m = message; message = null; return m; }
    /** True once, when he has gone through the door that was never there. */
    public boolean takeEnteredHidden() { boolean e = enteredHidden; enteredHidden = false; return e; }
    /** The Living Room door that glows now (the room behind it). */
    public String glowTarget() { return GLOW[Math.min(round, 3) - 1]; }

    /** The 3rd fragment has landed: the intro begins in the room he is in. */
    public void start() { step = DIM; t = 0; round = 1; shadowRoom = null; message = null; }

    /** For testing: skip the whole chase. */
    public void skip() { step = DONE; dark = 0; }

    // ------------------------------------------------------------------ one tick
    public void update(double dt, Player p, World w) {
        if (!active()) return;
        t += dt;
        clock += dt;
        Room room = w.getCurrent();
        switch (step) {
            case DIM:                                           // the lights flicker
                dark = ((int) (clock * 9)) % 3 == 0 ? 0.55 : 0.25;
                if (t >= 1.2) {
                    int[] spot = riseSpot(p, room);
                    shadow.place(spot[0], spot[1]);
                    shadow.setRise(0);
                    shadowRoom = room.getId();
                    message = "Something is behind me...";       // STORY: the shadow appears
                    begin(RISE);
                }
                break;
            case RISE:                                          // it comes up out of the floor
                dark = 0.35;
                shadow.setRise(t / 1.2);
                if (t >= 1.7) begin(LUNGE);
                break;
            case LUNGE:
                shadow.lunge(p.getX(), p.getY(), 3);
                dark = Math.min(1, dark + dt);
                if (shadow.touches(p) || t >= 0.8) begin(BLACK);
                break;
            case BLACK:
                dark = Math.min(1, dark + dt / 0.4);
                if (t >= 1.4) {
                    restart(p, w);
                    message = "Run!";                           // STORY: he wakes up in the Living Room, the shadow is there
                    begin(FADE_IN);
                }
                break;
            case FADE_IN:
                dark = Math.max(RUN_DARK, 1 - t / 0.8);
                if (t >= 0.8) begin(RUN);
                break;
            case RUN:
                dark = RUN_DARK;
                run(dt, p, w);
                break;
            case CAUGHT:
                dark = Math.min(1, t / 0.5);
                if (t >= 1.3) {
                    restart(p, w);
                    message = "Again... run!";                  // STORY: caught
                    begin(FADE_IN);
                }
                break;
            default:
                break;
        }
    }

    private void run(double dt, Player p, World w) {
        Room room = w.getCurrent();
        if (followT > 0) {                                      // the shadow is coming through the door he used
            followT -= dt;
            if (followT <= 0) { shadow.place(followX, followY); shadowRoom = room.getId(); }
        } else if (waitT > 0) {
            waitT -= dt;                                        // it gives him a moment to start running
        } else if (room.getId().equals(shadowRoom)) {
            shadow.chase(p, room);
            if (shadow.touches(p)) { message = "No-!"; begin(CAUGHT); return; }   // STORY: caught
        }
        if (round <= 3) updateDrops(dt, p, w);
    }

    // ------------------------------------------------------------------ doors
    /** The player walked into an open door while running. Where he comes out is decided here, not by the house's map. */
    public void travel(Door door, Player p, World w) {
        Room here = w.getCurrent();
        boolean inHub = here.getId().equals(LivingRoom.ID);
        if (door == escape) {                                   // the door that was never there: the chase is over
            w.enterAt(MemoryRoom.ID, p, MemoryRoom.ARRIVE_X, MemoryRoom.ARRIVE_Y);
            message = "The door... it's gone behind me.";       // STORY: the hidden room
            enteredHidden = true;
            dark = 0;
            step = DONE;
            return;
        }
        if (inHub && round <= 2 && door.getTargetRoomId().equals(GLOW[round - 1])) {
            // rounds 1 and 2: the house shuffles, and the glowing door brings him back into the Living Room through another door
            Door out = here.doorTo(COME_OUT[round - 1]);
            round++;
            arrive(w, p, LivingRoom.ID, out.getSpawnX(), out.getSpawnY());
            startRound(w);
            message = round == 2 ? "The doors... they don't go where they should." : "That door again. Keep going.";   // STORY
            return;
        }
        if (inHub && round == 3 && door.getTargetRoomId().equals(GLOW[2])) {
            round = 4;                                          // round 3 done: the bedroom, with a door that was never there
            Room bedroom = w.getRoom(MCBedroom.ID);
            if (escape == null) escape = new Door(ESCAPE_X, ESCAPE_Y, 8, 32, Direction.WEST, MemoryRoom.ID, MemoryRoom.ARRIVE_X, MemoryRoom.ARRIVE_Y).oneWay();
            bedroom.addDoorNow(escape);
            message = "My room... that door was never there.";  // STORY
        }
        if (!inHub) {
            // leaving a side room: the house shuffles, and he comes out of a random Living Room door
            Room hub = w.getRoom(LivingRoom.ID);
            Door out = hub.getDoors().get(rnd.nextInt(hub.getDoors().size()));
            arrive(w, p, LivingRoom.ID, out.getSpawnX(), out.getSpawnY());
            return;
        }
        Room next = w.getRoom(door.getTargetRoomId());          // a door of the Living Room: into that room as usual
        Door back = next.doorTo(LivingRoom.ID);
        arrive(w, p, next.getId(), back.getSpawnX(), back.getSpawnY());
    }

    /** He arrives in a room at (x, y); the shadow will come out at the same place FOLLOW_DELAY later. */
    private void arrive(World w, Player p, String roomId, int x, int y) {
        w.enterAt(roomId, p, x, y);
        shadowRoom = null;
        followT = FOLLOW_DELAY;
        followX = x; followY = y;
    }

    /** Back to the start of the chase: Living Room, round 1, nothing fallen, the shadow waiting at its place. */
    private void restart(Player p, World w) {
        for (String id : w.roomIds()) w.getRoom(id).clearTempSolids();
        if (escape != null) w.getRoom(MCBedroom.ID).removeDoor(escape);
        round = 1;
        w.enterAt(LivingRoom.ID, p, START_X, START_Y);
        p.face(Direction.SOUTH);
        shadow.place(SHADOW_X, SHADOW_Y);
        shadow.setRise(1);
        shadowRoom = LivingRoom.ID;
        followT = 0;
        waitT = HEAD_START;
        startRound(w);
    }

    // ------------------------------------------------------------------ falling furniture
    private void startRound(World w) {
        w.getRoom(LivingRoom.ID).clearTempSolids();
        dropT = 0;
        landed = new boolean[DROPS[round - 1].length];
    }

    /** The space a fallen thing takes on the floor: its bottom 10 px. */
    public static Rectangle foot(int[] d) {
        int h = d[2] == 0 ? 16 : 32;
        return new Rectangle(d[0] + 1, d[1] + h - 10, 14, 10);
    }

    private void updateDrops(double dt, Player p, World w) {
        Room hub = w.getRoom(LivingRoom.ID);
        int[][] drops = DROPS[round - 1];
        dropT += dt;
        for (int i = 0; i < drops.length; i++) {
            if (landed[i] || dropT < DROP_FIRST + i * DROP_GAP + DROP_WARN) continue;
            Rectangle f = foot(drops[i]);
            boolean hubNow = w.getCurrent() == hub;
            boolean under = hubNow && f.intersects(p.getBounds());
            boolean shadowUnder = LivingRoom.ID.equals(shadowRoom()) && f.intersects(shadow.getBounds());
            if (under || shadowUnder) continue;                 // it waits until nobody is standing there
            hub.addTempSolid(f);
            landed[i] = true;
        }
    }

    // ------------------------------------------------------------------ drawing (ROOM coordinates)
    /** front = false: before the player (the glow, the warnings, things behind him); front = true: after (things in front). */
    public void draw(Graphics2D g, Room room, int playerFeet, boolean front) {
        if (!active()) return;
        String id = room.getId();
        boolean hub = id.equals(LivingRoom.ID);
        if (!front && hub && step == RUN) glow(g, room.doorTo(glowTarget()).getBounds());
        if (!front && id.equals(MCBedroom.ID) && round >= 4 && DOOR != null) {
            g.drawImage(DOOR, ESCAPE_X, ESCAPE_Y, null);
            glow(g, new Rectangle(ESCAPE_X, ESCAPE_Y, 8, 32));
        }
        if (hub && round >= 1 && round <= 4) drawDrops(g, playerFeet, front);
        if (id.equals(shadowRoom()) && (shadow.feetY() > playerFeet) == front) shadow.draw(g);
    }

    private void drawDrops(Graphics2D g, int playerFeet, boolean front) {
        int[][] drops = DROPS[Math.min(round, 3) - 1];
        for (int i = 0; i < drops.length && i < landed.length; i++) {
            int[] d = drops[i];
            BufferedImage img = d[2] == 0 ? CRATE : CHAIR;
            if (img == null) continue;
            Rectangle f = foot(d);
            if (landed[i]) {
                if ((f.y + f.height > playerFeet) == front) g.drawImage(img, d[0], d[1], null);
                continue;
            }
            double start = DROP_FIRST + i * DROP_GAP;
            if (front || dropT < start) continue;
            if (((int) (clock * 8)) % 2 == 0) {                 // a blinking shadow where it will land (a checker, no transparency)
                g.setColor(Pal.DARK);
                for (int y = f.y; y < f.y + f.height; y++)
                    for (int x = f.x - 1; x < f.x + f.width + 1; x++) if ((x + y) % 2 == 0) g.fillRect(x, y, 1, 1);
            }
            double left = start + DROP_WARN - dropT;            // the last moment: it falls from above
            if (left < DROP_FALL) g.drawImage(img, d[0], d[1] - (int) (left / DROP_FALL * 60), null);
        }
    }

    /** A pulsing frame around a door: the way on. A 2 px frame, and a light checker over the door half of the time. */
    private void glow(Graphics2D g, Rectangle r) {
        boolean bright = ((int) (clock * 3)) % 2 == 0;
        g.setColor(Pal.LIGHT);
        g.fillRect(r.x - 2, r.y - 2, r.width + 4, 2);                  // top
        g.fillRect(r.x - 2, r.y + r.height, r.width + 4, 2);           // bottom
        g.fillRect(r.x - 2, r.y, 2, r.height);                         // left
        g.fillRect(r.x + r.width, r.y, 2, r.height);                   // right
        int step = bright ? 2 : 4;
        for (int y = r.y; y < r.y + r.height; y++)
            for (int x = r.x; x < r.x + r.width; x++) if ((x + y) % step == 0 && y % 2 == 0) g.fillRect(x, y, 1, 1);
    }

    // ------------------------------------------------------------------ helpers
    private void begin(int next) { step = next; t = 0; }

    /** A free spot right next to the player for the shadow to rise from. */
    private static int[] riseSpot(Player p, Room room) {
        int[][] tries = {{26, 0}, {-26, 0}, {0, -24}, {0, 24}, {18, 18}, {-18, -18}};
        for (int[] o : tries) {
            int x = p.getX() + o[0], y = p.getY() + o[1];
            if (!room.isBlocked(new Rectangle(x, y, 10, 10))) return new int[]{x, y};
        }
        return new int[]{p.getX(), p.getY()};
    }

    private static BufferedImage load(String file) {
        try { return ImageIO.read(new File(file)); } catch (Exception e) { return null; }
    }
}
