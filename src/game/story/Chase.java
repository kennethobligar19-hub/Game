package game.story;

import game.Images;
import game.Sound;
import game.entity.Player;
import game.entity.Shadow;
import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.rooms.MemoryRoom;
import game.ui.Fx;
import game.ui.Hurt;
import game.ui.Lantern;
import game.ui.Pal;
import game.world.Direction;
import game.world.Door;
import game.world.Room;
import game.world.World;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The shadow chase, after the 3rd memory fragment.
 *
 *  INTRO   the lights flicker, the MC's shadow rises out of the floor next to him and lunges. Blackout. He is in the Living Room.
 *  RUN     three rounds, about a minute each. The house is SCRAMBLED: every door leads to a door of another room (both ways, so
 *          it can be learned), and every door works the same. Directions stay true: out through a west door, he comes in
 *          through an east door, still facing west. Each round:
 *            - 3 light shards lie in 3 rooms, each with a faint glow that shows through the dark. His light (Lantern) shrinks slowly;
 *              a shard makes it bigger again.
 *            - after the 3rd, the way on opens: rounds 1 and 2, one door glows somewhere (through it: the house is scrambled
 *              again, the next round); round 3, the door that was never there appears in his bedroom (through it: the hidden room).
 *            - the shadow hunts him (faster than walking, slower than a sprint) and comes through every door after him.
 *              Close and in line with him, it stops, flickers, and lunges straight ahead; after a lunge it is dazed for a moment.
 *            - furniture falls where he walks: it blinks, then lands. On the shadow: it is stunned. On him: a heart.
 *            - Shift sprints while there is stamina; run out of it and he is winded until it is partly back.
 *  HIT     a touch, a lunge or furniture costs a heart (Hurt); the shadow then stands dazed for a moment. No hearts left:
 *          the round starts over (its shards back, the same doors, all the hearts). The intro is not shown again.
 *
 * Session calls steer() and update() every tick, travel() when the player walks into a door, and draws with draw(),
 * drawLantern() and drawHud(). STORY hooks: every line given to `message` is a placeholder (marked STORY).
 *
 * ENCAPSULATION: the round, the scrambled doors, the shards, the drops, the stamina and the shadow's state are private.
 * COMPOSITION: the chase HAS the Shadow, a Hurt (hearts, shake, flash) and the extra doors.
 * DSA: the scrambled house is a random matching of the west doors to the east doors (a shuffled list; an int array,
 * pair[i] = j and pair[j] = i), drawn again until breadth-first search over the rooms reaches all of them; the shadow's lunge is a
 * small state machine (an enum).
 */
public final class Chase {
    /** Where every round (re)starts in the Living Room, and where the shadow waits then. */
    public static final int START_X = 151, START_Y = 80;
    public static final int SHADOW_X = 30, SHADOW_Y = 64;
    /** The door that was never there, high on the bedroom's west wall (at the height of the Living Room's doors). */
    public static final int ESCAPE_X = 0, ESCAPE_Y = 48;
    /** The rooms of the chase. */
    public static final String[] ROOMS = {LivingRoom.ID, Bathroom.ID, Kitchen.ID, FathersOffice.ID, MCBedroom.ID};
    /**
     * One extra door in each side room while the chase is on (room, x, y, wall), so no room is a dead end. Each is on the wall
     * opposite the room's own door, which also makes 6 west doors and 6 east doors in the house (see scramble).
     */
    public static final Object[][] EXTRA_DOORS = {
        {Bathroom.ID, 136, 64, Direction.EAST},
        {Kitchen.ID, 0, 96, Direction.WEST},
        {FathersOffice.ID, 248, 96, Direction.EAST},
        {MCBedroom.ID, 0, 96, Direction.WEST},
    };
    /** Rounds 1 and 2: the extra door (index into EXTRA_DOORS) that glows once the shards are found. */
    public static final int[] WAY_ON = {0, 1};
    /** Per round, the 3 light shards: room, x, y (an 8x8 sprite; he picks one up by walking over it). */
    public static final Object[][][] SHARDS = {
        {{Kitchen.ID, 40, 64}, {FathersOffice.ID, 200, 112}, {MCBedroom.ID, 40, 104}},
        {{Bathroom.ID, 80, 64}, {LivingRoom.ID, 150, 176}, {FathersOffice.ID, 40, 56}},
        {{Kitchen.ID, 200, 120}, {Bathroom.ID, 24, 88}, {LivingRoom.ID, 24, 166}},
    };
    /** Where furniture can fall: room, x, y, kind (0 = crate 16x16, 1 = chair 16x32). Each falls once a round, when he comes near. */
    public static final Object[][] DROPS = {
        {LivingRoom.ID, 118, 62, 0}, {LivingRoom.ID, 230, 66, 0}, {LivingRoom.ID, 268, 126, 0},
        {Bathroom.ID, 56, 70, 0},
        {Kitchen.ID, 40, 100, 0}, {Kitchen.ID, 176, 100, 0},
        {FathersOffice.ID, 120, 96, 0}, {FathersOffice.ID, 60, 56, 1},
        {MCBedroom.ID, 120, 96, 0}, {MCBedroom.ID, 60, 88, 0},
    };

    // ---- per round (1, 2, 3) ----
    private static final double[] FOLLOW_DELAY = {1.6, 1.2, 0.8};   // the shadow comes through a door this long after him
    private static final double[] SHADOW_SPEED = {2.2, 2.4, 2.6};   // px a tick (he walks 2, sprints 3)
    private static final double[] LUNGE_COOL = {3.0, 2.5, 2.0};     // seconds between two lunges
    private static final int[] LIGHT_MAX = {95, 80, 68};             // how far he can see at the start of the round (px)
    // ---- the light ----
    private static final double LIGHT_MIN = 40, LIGHT_DRAIN = 0.7, SHARD_LIGHT = 30;   // px; px a second; px a shard gives back
    private static final int HALO = 11;                       // px: how far the faint glow around a shard reaches
    private static final double HALO_STRENGTH = 0.55;         // how thick the glow is at its middle (0 - 1): faint
    private static final int LIGHT_DARK = 205;                       // how dark the room is outside his light (0 - 255)
    private static final double NEAR_RANGE = 90, NEAR_DARK = 0.30;   // the screen gets up to this much darker as the shadow comes within this many px
    // ---- the sprint ----
    private static final double STAMINA = 2.5, REFILL = 0.6, WIND_BACK = 0.4;   // seconds of sprint; refilled a second; winded until this part is back
    // ---- the shadow ----
    private static final double HEAD_START = 1.0;                    // after "Run!" the shadow stands still this long
    private static final int LUNGE_RANGE = 56, LUNGE_LINE = 8, DASH_PX = 6;   // a dash outruns a walk in its line: step aside, or sprint
    private static final double LUNGE_WARN = 0.4, DASH_TIME = 0.5, DAZE = 0.8, HIT_DAZE = 1.0, STUN = 2.0;
    private static final int STEP_TICKS = 20;                        // the shadow's footstep sounds every this many ticks while it hunts him,
    private static final double STEP_HEARD = 160;                    // and fades out over this many px
    // ---- furniture ----
    private static final double DROP_NEAR = 40, DROP_WARN = 1.0, DROP_FALL = 0.25;
    // ---- the intro and the blackouts ----
    private static final double DIM_TIME = 1.2, RISE_TIME = 1.7;     // seconds the lights flicker, then the shadow rises (cumulative)
    private static final double RUN_DARK = 0.12;                     // the house stays a little darker while the shadow is out
    private static final int HEARTS = 3;
    private static final String[] SHARD_SOUNDS = {"frag_land_1", "frag_land_2", "frag_land_3"};   // a higher glass tink for each

    private static final BufferedImage CRATE = Images.load("res/endgame/crate.png"), CHAIR = Images.load("res/endgame/chair.png");
    private static final BufferedImage DOOR = Images.load("res/endgame/door_west.png"), DOOR_EAST = Images.load("res/endgame/door_east.png");
    private static final BufferedImage SHARD = Images.load("res/endgame/shard.png");

    private static final int OFF = 0, DIM = 1, RISE = 2, LUNGE = 3, BLACK = 4, FADE_IN = 5, RUN = 6, CAUGHT = 7, SHUFFLE = 8, DONE = 9;
    /** What the shadow is doing while it is in his room. */
    private enum Hunt { HUNT, WARN, DASH, DAZED }
    private static final int READY = 0, FALLING = 1, LANDED = 2, BROKEN = 3;   // a drop spot

    private int step = OFF;
    private double t, clock, dark;
    private int round;                                  // 1..3
    private final Shadow shadow = new Shadow();
    private final Hurt hurt = new Hurt(HEARTS);
    private String shadowRoom;                          // the room the shadow is in, or null while it is coming through a door
    private double followT, waitT;                      // the shadow comes through a door in followT s; it waits waitT s more
    private int followX, followY;
    private Hunt hunt = Hunt.HUNT;
    private double huntT, dazeFor, lungeCool;
    private int dashX, dashY, stepTick;
    // the house
    private final List<Door> extras = new ArrayList<>();       // the extra doors (EXTRA_DOORS)
    private final List<Door> doors = new ArrayList<>();        // every door of the chase, in a fixed order
    private final List<String> doorRooms = new ArrayList<>();  // the room each one is in
    private int[] pair = new int[0];                           // the scrambled house: door i leads to door pair[i]
    private Door escape;
    private boolean wayOpen, enteredHidden;
    private String wayRoom;                                    // the name of the room the way on is in (for goal())
    // the round
    private final boolean[] found = new boolean[3];
    private final int[] dropState = new int[DROPS.length];
    private final double[] dropT = new double[DROPS.length];
    private double light, stamina = STAMINA;
    private boolean sprintHeld, moving, sprinting, winded;
    private String message;

    // ------------------------------------------------------------------ questions from the Session
    /** The chase is on (from the intro until he is in the hidden room). */
    public boolean active() { return step != OFF && step != DONE; }
    /** The player can run (not during the intro or a blackout). */
    public boolean running() { return step == RUN; }
    public boolean finished() { return step == DONE; }
    public int round() { return round; }
    public Shadow shadow() { return shadow; }
    public String shadowRoom() { return followT > 0 ? null : shadowRoom; }
    public int darkness() { return Fx.darkAlpha(dark); }
    public String takeMessage() { String m = message; message = null; return m; }
    /** True once, when he has gone through the door that was never there. */
    public boolean takeEnteredHidden() { boolean e = enteredHidden; enteredHidden = false; return e; }
    public int hearts() { return hurt.hearts(); }
    public int shardsFound() { int n = 0; for (boolean f : found) if (f) n++; return n; }
    /** What he has to do now, one short line for the corner of the screen (Session draws it with ui/GoalLine), or null. */
    public String goal() {
        if (step != RUN) return null;
        if (!wayOpen) return "Gather the light shards " + shardsFound() + "/" + found.length;
        return round == 3 ? "Find the new door in your room" : "Find the open door: " + wayRoom;
    }
    /** The way on is open (all 3 shards of the round found). */
    public boolean wayOpen() { return wayOpen; }
    /** The door that glows once the way on is open (rounds 1 and 2; round 3 it is the escape door), or null. */
    public Door wayOn() { return round == 3 ? escape : extras.isEmpty() ? null : extras.get(WAY_ON[round - 1]); }
    /** Where door number i of doors() leads: the index of its pair. */
    public int pairOf(int i) { return pair[i]; }
    public List<Door> doors() { return new ArrayList<>(doors); }
    public String roomOfDoor(int i) { return doorRooms.get(i); }
    public double stamina() { return stamina / STAMINA; }
    public boolean winded() { return winded; }
    public boolean shadowDazed() { return hunt == Hunt.DAZED; }
    public boolean shadowLunging() { return hunt == Hunt.WARN || hunt == Hunt.DASH; }
    public int lightRadius() { return (int) light; }
    // how the screen reacts to a hit (Session hands these to GamePanel)
    public int shakeX() { return hurt.shakeX(); }
    public int shakeY() { return hurt.shakeY(); }
    public int flash() { return hurt.flash(); }
    public boolean blinkedOut() { return active() && hurt.blinkedOut(); }

    /** The 3rd fragment has landed: the intro begins in the room he is in. */
    public void start() { step = DIM; t = 0; round = 1; shadowRoom = null; message = null; }

    /** For testing: skip the whole chase. */
    public void skip(World w) { step = DONE; dark = 0; clearExtras(w); }

    /** For testing: the shadow stands at (x, y) in the room he is in, hunting him now and ready to lunge. */
    public void putShadow(int x, int y, World w) {
        shadow.place(x, y);
        shadowRoom = w.getCurrent().getId();
        followT = 0; waitT = 0; lungeCool = 0;
        setHunt(Hunt.HUNT);
    }

    // ------------------------------------------------------------------ one tick
    /** The keys this tick: Shift held, and whether he is trying to move. */
    public void steer(boolean sprint, boolean move) { sprintHeld = sprint; moving = move; }

    /** How far he moves this tick, in px: a sprint while Shift is held and there is stamina, otherwise a walk. */
    public int playerSpeed() { return sprinting ? Player.SPRINT : Player.SPEED; }
    public boolean sprinting() { return sprinting; }

    public void update(double dt, Player p, World w) {
        if (!active()) return;
        t += dt;
        clock += dt;
        hurt.tick(dt);
        Room room = w.getCurrent();
        switch (step) {
            case DIM:                                           // the lights flicker
                dark = ((int) (clock * 9)) % 3 == 0 ? 0.55 : 0.25;
                if (t >= DIM_TIME) {
                    int[] spot = riseSpot(p, room);
                    shadow.place(spot[0], spot[1]);
                    shadow.setRise(0);
                    shadowRoom = room.getId();
                    message = "Something is behind me...";       // STORY: the shadow appears
                    Sound.play("shadow_appear");
                    begin(RISE);
                }
                break;
            case RISE:                                          // it comes up out of the floor
                dark = 0.35;
                shadow.setRise(t / DIM_TIME);
                if (t >= RISE_TIME) begin(LUNGE);
                break;
            case LUNGE:
                shadow.lunge(p.getX(), p.getY(), 3);
                dark = Math.min(1, dark + dt);
                if (shadow.touches(p) || t >= 0.8) begin(BLACK);
                break;
            case BLACK:
                dark = Math.min(1, dark + dt / 0.4);
                if (t >= 1.4) {
                    addExtras(w);
                    scramble(1);
                    restart(p, w, 1);
                    message = "Run! ...and find the light.";     // STORY: he wakes up in the Living Room, the shadow is there
                    begin(FADE_IN);
                }
                break;
            case FADE_IN:
                dark = Math.max(RUN_DARK, 1 - t / 0.8);
                if (t >= 0.8) begin(RUN);
                break;
            case RUN:
                dark += (RUN_DARK + proximity(p, room) - dark) * Math.min(1, dt * 6);   // the nearer the shadow, the darker
                run(dt, p, w);
                break;
            case CAUGHT:                                        // no hearts left: this round again
            case SHUFFLE:                                       // through the way on: the house is scrambled, the next round
                dark = Math.min(1, t / 0.5);
                if (t >= 1.3) {
                    restart(p, w, round);
                    message = step == CAUGHT ? "Again... run!"                                   // STORY: caught
                            : round == 3 ? "Everything moved again. My room... I need to get there." // STORY: round 3
                            : "The doors... they've moved.";                                      // STORY: round 2
                    begin(FADE_IN);
                }
                break;
            default:
                break;
        }
        sprinting = false;
        if (step == RUN) updateStamina(dt);
    }

    private void run(double dt, Player p, World w) {
        Room room = w.getCurrent();
        light = Math.max(LIGHT_MIN, light - LIGHT_DRAIN * dt);
        if (lungeCool > 0) lungeCool -= dt;
        if (followT > 0) {                                      // the shadow is coming through the door he used
            followT -= dt;
            if (followT <= 0) { shadow.place(followX, followY); shadowRoom = room.getId(); }
        } else if (waitT > 0) {
            waitT -= dt;                                        // it gives him a moment to start running
        } else if (room.getId().equals(shadowRoom)) {
            hunt(dt, p, room);
            if (step != RUN) return;
        }
        pickShards(p, w);
        updateDrops(dt, p, w);
    }

    /** The shadow in his room: it hunts him, and when he is close and in line, it lunges. */
    private void hunt(double dt, Player p, Room room) {
        huntT += dt;
        switch (hunt) {
            case HUNT:
                shadow.chase(p, room);
                if (++stepTick % STEP_TICKS == 0) Sound.play("shadow_steps", Math.max(0.15, 1 - distance(p) / STEP_HEARD));
                if (lungeCool <= 0 && lineUp(p)) { setHunt(Hunt.WARN); Sound.play("boss_windup"); }
                break;
            case WARN:                                          // it stands and flickers: the moment to step out of its line
                shadow.setWarning(((int) (huntT * 12)) % 2 == 0);
                if (huntT >= LUNGE_WARN) { shadow.setWarning(false); setHunt(Hunt.DASH); Sound.play("shadow_lunge"); }
                break;
            case DASH:
                if (!shadow.dash(dashX, dashY, DASH_PX, room) || huntT >= DASH_TIME) daze(DAZE);
                break;
            case DAZED:
                if (huntT >= dazeFor) { setHunt(Hunt.HUNT); lungeCool = LUNGE_COOL[level()]; }
                return;                                         // dazed, it cannot hurt him
        }
        if (shadow.touches(p) && hitPlayer()) daze(HIT_DAZE);   // it backs off for a moment, so one touch is not three hits
    }

    /** Close and in line (same row or column): which way to lunge, kept in dashX / dashY. */
    private boolean lineUp(Player p) {
        int dx = p.getX() - shadow.getX(), dy = p.getY() - shadow.getY();
        if (Math.abs(dy) <= LUNGE_LINE && Math.abs(dx) < LUNGE_RANGE && dx != 0) { dashX = Integer.signum(dx); dashY = 0; return true; }
        if (Math.abs(dx) <= LUNGE_LINE && Math.abs(dy) < LUNGE_RANGE && dy != 0) { dashX = 0; dashY = Integer.signum(dy); return true; }
        return false;
    }

    private void setHunt(Hunt h) { hunt = h; huntT = 0; }

    /** The shadow stands still for `secs` (after a lunge, a hit, or furniture on it). */
    private void daze(double secs) {
        shadow.setWarning(false);
        shadow.halt();
        setHunt(Hunt.DAZED);
        dazeFor = secs;
    }

    /** Something hit him: a heart (false while he is still safe from the last hit). No hearts left: caught. */
    private boolean hitPlayer() {
        if (!hurt.hit()) return false;
        if (hurt.out()) { message = "No-!"; begin(CAUGHT); }    // STORY: caught
        return true;
    }

    private void updateStamina(double dt) {
        sprinting = sprintHeld && moving && !winded && stamina > 0;
        if (sprinting) stamina -= dt; else stamina = Math.min(STAMINA, stamina + REFILL * dt);
        if (stamina <= 0 && !winded) { stamina = 0; winded = true; sprinting = false; Sound.play("winded"); }   // that tick is a walk already
        if (winded && stamina >= WIND_BACK * STAMINA) winded = false;
    }

    // ------------------------------------------------------------------ shards
    private void pickShards(Player p, World w) {
        String here = w.getCurrent().getId();
        Object[][] shards = SHARDS[level()];
        for (int i = 0; i < shards.length; i++) {
            if (found[i] || !here.equals(shards[i][0]) || !shardBox(shards[i]).intersects(p.getBounds())) continue;
            found[i] = true;
            light = Math.min(LIGHT_MAX[level()], light + SHARD_LIGHT);
            Sound.play(SHARD_SOUNDS[shardsFound() - 1]);
            if (shardsFound() == shards.length) openWay(w);
            else message = shardsFound() + " of 3. More light...";   // STORY: a shard
        }
    }

    private static Rectangle shardBox(Object[] s) { return new Rectangle((int) s[1], (int) s[2], 8, 8); }

    /** All 3 shards: the way on opens somewhere in the house. */
    private void openWay(World w) {
        wayOpen = true;
        Sound.play("door_extra");
        if (round == 3) {
            if (escape == null) escape = new Door(ESCAPE_X, ESCAPE_Y, 8, 32, Direction.WEST, MemoryRoom.ID, MemoryRoom.ARRIVE_X, MemoryRoom.ARRIVE_Y).oneWay();
            w.getRoom(MCBedroom.ID).addDoorNow(escape);
            message = "Something opened... in my room. A door that was never there.";   // STORY
        } else {
            wayRoom = w.getRoom((String) EXTRA_DOORS[WAY_ON[round - 1]][0]).getName();
            message = "A door is open... in the " + wayRoom + ".";   // STORY
        }
    }

    // ------------------------------------------------------------------ doors
    /** The player walked into an open door while running. Where he comes out is decided here, not by the house's map. */
    public void travel(Door door, Player p, World w) {
        if (door == escape) { enterHiddenRoom(p, w); return; }
        if (wayOpen && door == wayOn()) { Sound.play("door_wrong"); round++; scramble(round); begin(SHUFFLE); return; }
        int i = doors.indexOf(door);
        if (i < 0) return;
        Door to = doors.get(pair[i]);
        Sound.play("door_open");
        arrive(w, p, doorRooms.get(pair[i]), to.getSpawnX(), to.getSpawnY());
        p.face(door.getSide());                                 // still facing the way he walked through it
    }

    /** The door that was never there: the chase is over. */
    private void enterHiddenRoom(Player p, World w) {
        w.enterAt(MemoryRoom.ID, p, MemoryRoom.ARRIVE_X, MemoryRoom.ARRIVE_Y);
        message = "The door... it's gone behind me.";       // STORY: the hidden room
        Sound.play("door_slam");                            // and the chase music cuts out (Session picks the hidden room's)
        enteredHidden = true;
        clearExtras(w);
        for (String id : w.roomIds()) w.getRoom(id).clearTempSolids();
        dark = 0;
        step = DONE;
    }

    /**
     * He arrives in a room at (x, y); the shadow will come out at the same place FOLLOW_DELAY later. If it is already coming
     * through a door, it keeps the time it has left (and comes out where he is now), so hopping back and forth does not hold it off.
     */
    private void arrive(World w, Player p, String roomId, int x, int y) {
        w.enterAt(roomId, p, x, y);
        if (shadowRoom() != null) followT = FOLLOW_DELAY[level()];
        shadowRoom = null;
        followX = x; followY = y;
        setHunt(Hunt.HUNT);
        shadow.setWarning(false);
    }

    /** The extra doors go in once, when the chase begins; the list of every door is made from the rooms then. */
    private void addExtras(World w) {
        clearExtras(w);
        for (Object[] e : EXTRA_DOORS) {
            int x = (int) e[1], y = (int) e[2];
            boolean west = e[3] == Direction.WEST;
            Door d = new Door(x, y, 8, 32, (Direction) e[3], LivingRoom.ID, west ? x + 12 : x - 16, y + 11);   // spawn: in front of it
            w.getRoom((String) e[0]).addDoorNow(d);
            extras.add(d);
        }
        doors.clear(); doorRooms.clear();
        for (String id : ROOMS) for (Door d : w.getRoom(id).getDoors()) { doors.add(d); doorRooms.add(id); }
    }

    private void clearExtras(World w) {
        for (Door d : extras) for (String id : w.roomIds()) w.getRoom(id).removeDoor(d);
        extras.clear();
        if (escape != null) w.getRoom(MCBedroom.ID).removeDoor(escape);
    }

    /**
     * A new scrambled house for this round. Like a real house, a door on a west wall leads to a door on an east wall, and the other
     * way round: out through a west door, he comes in through an east door, still walking west. So the west doors are paired with
     * the east doors in a shuffled order (pair[i] = j, pair[j] = i). A pair in one room, or a house where some room cannot be
     * reached, is drawn again. The seed is the round, so each round is always the same house (a round that starts over keeps what
     * he learned). There are as many west doors as east doors (EXTRA_DOORS is chosen so).
     */
    private void scramble(int forRound) {
        Random rnd = new Random(1000 + forRound);
        List<Integer> west = new ArrayList<>(), east = new ArrayList<>();
        for (int i = 0; i < doors.size(); i++) (doors.get(i).getSide() == Direction.WEST ? west : east).add(i);
        do {
            Collections.shuffle(east, rnd);
            pair = new int[doors.size()];
            for (int k = 0; k < west.size(); k++) { pair[west.get(k)] = east.get(k); pair[east.get(k)] = west.get(k); }
        } while (!fair());
    }

    /** No door leads into its own room, and from the Living Room every room can be reached (breadth-first search over the rooms). */
    private boolean fair() {
        for (int i = 0; i < pair.length; i++) if (doorRooms.get(i).equals(doorRooms.get(pair[i]))) return false;
        Set<String> seen = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        queue.add(LivingRoom.ID);
        seen.add(LivingRoom.ID);
        while (!queue.isEmpty()) {
            String r = queue.poll();
            for (int i = 0; i < pair.length; i++) {
                String next = doorRooms.get(pair[i]);
                if (doorRooms.get(i).equals(r) && seen.add(next)) queue.add(next);
            }
        }
        return seen.size() == ROOMS.length;
    }

    /**
     * Round `toRound` (again): nothing fallen, no shard found, all the hearts, full stamina, the light of that round. He is in the
     * Living Room and the shadow waits at its place. The doors stay as they are (scramble() is called only for a new round).
     */
    private void restart(Player p, World w, int toRound) {
        for (String id : w.roomIds()) w.getRoom(id).clearTempSolids();
        if (escape != null) w.getRoom(MCBedroom.ID).removeDoor(escape);
        round = toRound;
        wayOpen = false;
        Arrays.fill(found, false);
        Arrays.fill(dropState, READY);
        hurt.refill();
        stamina = STAMINA; winded = false;
        light = LIGHT_MAX[level()];
        shadow.setRise(1);
        shadow.setSpeed(SHADOW_SPEED[level()]);
        w.enterAt(LivingRoom.ID, p, START_X, START_Y);
        shadow.place(SHADOW_X, SHADOW_Y);
        shadowRoom = LivingRoom.ID;
        followT = 0;
        waitT = HEAD_START;
        setHunt(Hunt.HUNT);
        lungeCool = LUNGE_COOL[level()];
        p.face(Direction.SOUTH);
    }

    /** 0, 1 or 2: the difficulty step of the round. */
    private int level() { return Math.max(1, Math.min(round, 3)) - 1; }

    // ------------------------------------------------------------------ falling furniture
    /** The space a fallen thing takes on the floor: its bottom 10 px. */
    public static Rectangle foot(Object[] d) {
        int h = (int) d[3] == 0 ? 16 : 32;
        return new Rectangle((int) d[1] + 1, (int) d[2] + h - 10, 14, 10);
    }

    /** A spot starts to fall when he comes near it, and lands DROP_WARN s later, wherever he is by then. */
    private void updateDrops(double dt, Player p, World w) {
        Room here = w.getCurrent();
        Rectangle pb = p.getBounds();
        for (int i = 0; i < DROPS.length; i++) {
            Rectangle f = foot(DROPS[i]);
            if (dropState[i] == READY && here.getId().equals(DROPS[i][0])
                    && Math.hypot(f.getCenterX() - pb.getCenterX(), f.getCenterY() - pb.getCenterY()) < DROP_NEAR) {
                dropState[i] = FALLING;
                dropT[i] = 0;
            }
            if (dropState[i] != FALLING) continue;
            dropT[i] += dt;
            if (dropT[i] >= DROP_WARN) land(i, p, w);
            if (step != RUN) return;
        }
    }

    /** It lands: on the shadow it stuns it, on him it costs a heart (and it breaks either way); on bare floor it stays and blocks. */
    private void land(int i, Player p, World w) {
        String roomId = (String) DROPS[i][0];
        Room r = w.getRoom(roomId);
        Rectangle f = foot(DROPS[i]);
        boolean hereNow = w.getCurrent() == r;
        boolean onHim = hereNow && f.intersects(p.getBounds());
        boolean onShadow = roomId.equals(shadowRoom()) && f.intersects(shadow.getBounds());
        Sound.play("furniture_crash", hereNow ? 1 : 0.4);       // heard from the next room too, softer
        dropState[i] = onHim || onShadow ? BROKEN : LANDED;
        if (dropState[i] == LANDED) r.addTempSolid(f);
        if (onShadow) { daze(STUN); Sound.play("boss_stagger"); message = "It's stunned... go!"; }   // STORY
        if (onHim) hitPlayer();
    }

    // ------------------------------------------------------------------ drawing (ROOM coordinates)
    /** front = false: before the player (the glow, the shards, the warnings, things behind him); front = true: after (things in front). */
    public void draw(Graphics2D g, Room room, int playerFeet, boolean front) {
        if (!active()) return;
        String id = room.getId();
        if (!front && step == RUN) {
            drawExtras(g, room);
            if (id.equals(MCBedroom.ID) && wayOpen && round == 3 && DOOR != null) g.drawImage(DOOR, ESCAPE_X, ESCAPE_Y, null);
            drawShards(g, id);
        }
        if (step == RUN || step == FADE_IN) drawDrops(g, id, playerFeet, front);
        if (id.equals(shadowRoom()) && (shadow.feetY() > playerFeet) == front) shadow.draw(g);
    }

    private void drawExtras(Graphics2D g, Room room) {
        for (Door d : extras) {
            BufferedImage img = d.getSide() == Direction.WEST ? DOOR : DOOR_EAST;
            if (img != null && room.getDoors().contains(d)) g.drawImage(img, d.getX(), d.getY(), null);
        }
    }

    private void drawShards(Graphics2D g, String roomId) {
        Object[][] shards = SHARDS[level()];
        for (int i = 0; i < shards.length; i++) {
            if (found[i] || !roomId.equals(shards[i][0]) || SHARD == null) continue;
            int bob = ((int) (clock * 3 + i)) % 2;              // it floats a little
            g.drawImage(SHARD, (int) shards[i][1], (int) shards[i][2] - bob, null);
        }
    }

    /**
     * Drawn last, over the whole room (ROOM coordinates): the room goes dark except a pool of light around him, which shrinks as the
     * round goes on. The way on (once open) is drawn again over the dark so he can always find it, and each shard twinkles through it.
     */
    public void drawLantern(Graphics2D g, Room room, Player p) {
        if (step != RUN && step != FADE_IN) return;
        Rectangle b = p.getBounds();
        int radius = (int) light / 4 * 4;                       // in steps of 4 px, so Lantern caches only a few masks
        Lantern.draw(g, b.x + b.width / 2, b.y + b.height / 2, radius, LIGHT_DARK, room.getWidth(), room.getHeight());
        Door way = wayOpen ? wayOn() : null;
        if (way != null && room.getDoors().contains(way)) glow(g, way.getBounds());
        Object[][] shards = SHARDS[level()];
        for (int i = 0; i < shards.length; i++) {
            if (found[i] || !room.getId().equals(shards[i][0])) continue;
            int x = (int) shards[i][1], y = (int) shards[i][2] - ((int) (clock * 3 + i)) % 2;
            halo(g, x + 4, y + 4, clock + i);
            if (SHARD != null) g.drawImage(SHARD, x, y, null);       // it gives off light, so it shows through the dark
            if (((int) (clock * 2 + i)) % 3 == 0) { g.setColor(Pal.LIGHT); g.fillRect(x + 3, y + 3, 2, 2); }
        }
    }

    /**
     * A faint glow around a shard: single warm pixels in an ordered dither, thick near the middle and thinning out to
     * HALO px, breathing slowly. No transparency, so it stays inside the palette.
     * DSA: per pixel, the distance to the middle sets a level that is compared with the 4x4 Bayer matrix (ui/Fx.BAYER).
     */
    private static void halo(Graphics2D g, int cx, int cy, double time) {
        double breath = 0.75 + 0.25 * Math.sin(time * 2.2);
        g.setColor(Pal.GOLD);
        for (int dy = -HALO; dy <= HALO; dy++)
            for (int dx = -HALO; dx <= HALO; dx++) {
                double d = Math.hypot(dx, dy);
                if (d > HALO || d < 3) continue;
                double level = (1 - d / HALO) * HALO_STRENGTH * breath;
                int x = cx + dx, y = cy + dy;
                if (Fx.BAYER[Math.floorMod(y, 4)][Math.floorMod(x, 4)] < level * 16) g.fillRect(x, y, 1, 1);
            }
    }

    private void drawDrops(Graphics2D g, String roomId, int playerFeet, boolean front) {
        for (int i = 0; i < DROPS.length; i++) {
            Object[] d = DROPS[i];
            if (!roomId.equals(d[0]) || dropState[i] == READY || dropState[i] == BROKEN) continue;
            BufferedImage img = (int) d[3] == 0 ? CRATE : CHAIR;
            if (img == null) continue;
            int x = (int) d[1], y = (int) d[2];
            Rectangle f = foot(d);
            if (dropState[i] == LANDED) {
                if ((f.y + f.height > playerFeet) == front) g.drawImage(img, x, y, null);
                continue;
            }
            if (front) continue;
            if (((int) (clock * 8)) % 2 == 0) {                 // a blinking shadow where it will land (a checker, no transparency)
                g.setColor(Pal.DARK);
                for (int yy = f.y; yy < f.y + f.height; yy++)
                    for (int xx = f.x - 1; xx < f.x + f.width + 1; xx++) if ((xx + yy) % 2 == 0) g.fillRect(xx, yy, 1, 1);
            }
            double left = DROP_WARN - dropT[i];                 // the last moment: it falls from above
            if (left < DROP_FALL) g.drawImage(img, x, y - (int) (left / DROP_FALL * 60), null);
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
        int k = bright ? 2 : 4;
        for (int y = r.y; y < r.y + r.height; y++)
            for (int x = r.x; x < r.x + r.width; x++) if ((x + y) % k == 0 && y % 2 == 0) g.fillRect(x, y, 1, 1);
    }

    /** SCREEN coordinates, top left: the hearts, the stamina bar under them, and the shards found this round. */
    public void drawHud(Graphics2D g) {
        if (step != RUN && step != FADE_IN && step != CAUGHT) return;
        hurt.drawHearts(g, 6, 14);
        int w = 28, filled = (int) Math.round(w * stamina / STAMINA);
        g.setColor(Pal.DARK);
        g.fillRect(6, 22, w + 2, 4);
        g.setColor(winded && ((int) (clock * 6)) % 2 == 0 ? Pal.MID : winded ? Pal.INK : Pal.LIGHT);
        g.fillRect(7, 23, filled, 2);
        for (int i = 0; i < found.length; i++) diamond(g, 42 + i * 8, 14, found[i]);
    }

    /** A 5x7 shard mark: filled once found. */
    private static void diamond(Graphics2D g, int x, int y, boolean full) {
        int[] half = {0, 1, 2, 2, 2, 1, 0};
        for (int j = 0; j < half.length; j++) {
            for (int i = -half[j]; i <= half[j]; i++) {
                boolean edge = Math.abs(i) == half[j] || j == 0 || j == half.length - 1;
                if (!edge && !full) continue;
                g.setColor(edge ? Pal.DARK : Pal.LIGHT);
                g.fillRect(x + 2 + i, y + j, 1, 1);
            }
        }
    }

    // ------------------------------------------------------------------ helpers
    private void begin(int next) { step = next; t = 0; }

    /** The shadow hunts him in this room and is close: his heart pounds (Session loops the heartbeat). */
    public boolean shadowNear(Player p, Room room) { return step == RUN && proximity(p, room) > 0; }

    /** 0 .. NEAR_DARK: how much darker the screen gets because the shadow (in the same room) is close. */
    private double proximity(Player p, Room room) {
        if (!room.getId().equals(shadowRoom())) return 0;
        return NEAR_DARK * Math.max(0, 1 - distance(p) / NEAR_RANGE);
    }

    private double distance(Player p) { return Math.hypot(p.getX() - shadow.getX(), p.getY() - shadow.getY()); }

    /** A free spot right next to the player for the shadow to rise from. */
    private static int[] riseSpot(Player p, Room room) {
        int[][] tries = {{26, 0}, {-26, 0}, {0, -24}, {0, 24}, {18, 18}, {-18, -18}};
        for (int[] o : tries) {
            int x = p.getX() + o[0], y = p.getY() + o[1];
            if (!room.isBlocked(new Rectangle(x, y, 10, 10))) return new int[]{x, y};
        }
        return new int[]{p.getX(), p.getY()};
    }
}
