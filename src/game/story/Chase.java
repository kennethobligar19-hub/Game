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
import game.ui.fx.Fx;
import game.ui.hud.Hurt;
import game.ui.fx.Lantern;
import game.ui.fx.Pal;
import game.world.Direction;
import game.world.Door;
import game.world.Room;
import game.world.World;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The shadow chase, after the 3rd memory fragment.
 *
 *  INTRO   the lights flicker, the MC's shadow rises out of the floor next to the MC and lunges. Blackout. The MC is in the Living Room.
 *  RUN     three rounds, about a minute each. The house is SCRAMBLED: every door leads to a door of another room (both ways, so
 *          it can be learned), and every door works the same. Directions stay true: out through a west door, the MC comes in
 *          through an east door, still facing west. Each round:
 *            - 3 light shards lie in 3 rooms, each with a faint glow that shows through the dark. The MC's light (Lantern) shrinks slowly;
 *              a shard makes it bigger again.
 *            - after the 3rd, the way on opens: rounds 1 and 2, one door glows somewhere (through it: the house is scrambled
 *              again, the next round); round 3, the door that was never there appears in the MC's bedroom (through it: the chase ends, and story/scenes/ThatNight plays).
 *            - the shadow hunts the MC (faster than walking, slower than a sprint) and comes through every door after the MC.
 *              Close and in line with the MC, it stops, flickers, and lunges straight ahead; after a lunge it is dazed for a moment.
 *            - furniture falls where the MC walks: it blinks, then lands. On the shadow: it is stunned. On the MC: a heart.
 *            - Shift sprints while there is stamina; run out of it and the MC is winded until it is partly back.
 *  HIT     a touch, a lunge or furniture costs a heart (Hurt); the shadow then stands dazed for a moment. No hearts left:
 *          the round starts over (its shards back, the same doors, all the hearts). The intro is not shown again.
 *
 * Session calls steer() and update() every tick, travel() when the player walks into a door, and draws with draw(),
 * drawLantern() and drawHud(). The lines given to `message` are in res/script/script.txt (CHASE_*).
 *
 * ENCAPSULATION: the round, the scrambled doors, the shards, the drops, the stamina and the shadow's state are private.
 * COMPOSITION: the chase HAS the Shadow, a Hurt (hearts, shake, flash), a ChaseHouse (the extra doors and the scrambled pairing), a Stamina and the FallingFurniture.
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
    /** The rooms of the chase (ChaseHouse). */
    public static final String[] ROOMS = ChaseHouse.ROOMS;
    /** One extra door in each side room while the chase is on (room, x, y, wall); see ChaseHouse. */
    public static final Object[][] EXTRA_DOORS = ChaseHouse.EXTRA_DOORS;
    /** Rounds 1 and 2: the extra door (index into EXTRA_DOORS) that glows once the shards are found. */
    public static final int[] WAY_ON = {0, 1};
    /** Per round, the 3 light shards: room, x, y (an 8x8 sprite; the MC picks one up by walking over it). */
    public static final Object[][][] SHARDS = {
        {{Kitchen.ID, 40, 64}, {FathersOffice.ID, 200, 112}, {MCBedroom.ID, 40, 104}},
        {{Bathroom.ID, 80, 64}, {LivingRoom.ID, 150, 176}, {FathersOffice.ID, 40, 56}},
        {{Kitchen.ID, 200, 120}, {Bathroom.ID, 24, 88}, {LivingRoom.ID, 24, 166}},
    };
    /** Where furniture can fall: room, x, y, kind (0 = crate 16x16, 1 = chair 16x32). Each falls once a round, when the MC comes near. */
    public static final Object[][] DROPS = FallingFurniture.DROPS;

    // ---- per round (1, 2, 3) ----
    private static final double[] FOLLOW_DELAY = {1.6, 1.2, 0.8};   // the shadow comes through a door this long after the MC
    private static final double[] SHADOW_SPEED = {1.925, 2.1, 2.275};   // px a tick (the MC walks 1.75, sprints 3): 1.1, 1.2 and 1.3 times a walk
    private static final double[] LUNGE_COOL = {3.0, 2.5, 2.0};     // seconds between two lunges
    private static final int[] LIGHT_MAX = {95, 80, 68};             // how far the MC can see at the start of the round (px)
    // ---- the light ----
    private static final double LIGHT_MIN = 40, LIGHT_DRAIN = 0.7, SHARD_LIGHT = 30;   // px; px a second; px a shard gives back
    private static final int LIGHT_DARK = 205;                       // how dark the room is outside the MC's light (0 - 255)
    private static final double NEAR_RANGE = 90, NEAR_DARK = 0.30;   // the screen gets up to this much darker as the shadow comes within this many px
    // ---- the sprint ----
    // ---- the shadow ----
    private static final double HEAD_START = 1.0;                    // after "Run!" the shadow stands still this long
    private static final int LUNGE_RANGE = 56, LUNGE_LINE = 8, DASH_PX = 6;   // a dash outruns a walk in its line: step aside, or sprint
    private static final double LUNGE_WARN = 0.4, DASH_TIME = 0.5, DAZE = 0.8, HIT_DAZE = 1.0, STUN = 2.0;
    private static final int STEP_TICKS = 20;                        // the shadow's footstep sounds every this many ticks while it hunts the MC,
    private static final double STEP_HEARD = 160;                    // and fades out over this many px
    // ---- furniture ----
    // ---- the intro and the blackouts ----
    private static final double DIM_TIME = 1.2, RISE_TIME = 1.7;     // seconds the lights flicker, then the shadow rises (cumulative)
    private static final double RUN_DARK = 0.12;                     // the house stays a little darker while the shadow is out
    private static final int HEARTS = 3;
    private static final String[] SHARD_SOUNDS = {"frag_land_1", "frag_land_2", "frag_land_3"};   // a higher glass tink for each

    private static final BufferedImage DOOR = Images.load("res/images/endgame/door_west.png"), DOOR_EAST = Images.load("res/images/endgame/door_east.png");
    private static final BufferedImage SHARD = Images.load("res/images/endgame/shard.png");

    private static final int OFF = 0, DIM = 1, RISE = 2, LUNGE = 3, BLACK = 4, FADE_IN = 5, RUN = 6, CAUGHT = 7, SHUFFLE = 8, DONE = 9;
    /** What the shadow is doing while it is in the MC's room. */
    private enum Hunt { HUNT, WARN, DASH, DAZED }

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
    private final ChaseHouse house = new ChaseHouse();     // the extra doors and the scrambled pairing of every door
    private Door escape;
    private boolean wayOpen, escaped;
    private final Set<String> said = new HashSet<>();          // the lines said this game: each is said once (but "Again...")
    private String wayRoom;                                    // the name of the room the way on is in (for goal())
    // the round
    private final boolean[] found = new boolean[3];
    private final FallingFurniture drops = new FallingFurniture();   // the furniture that falls
    private final Stamina stamina = new Stamina();          // the sprint
    private double light;
    private boolean sprintHeld, moving, sprinting;
    private Script.Line message;

    // ------------------------------------------------------------------ questions from the Session
    /** The chase is on (from the intro until the MC goes through the door that was never there). */
    public boolean active() { return step != OFF && step != DONE; }
    /** The player can run (not during the intro or a blackout). */
    public boolean running() { return step == RUN; }
    public boolean finished() { return step == DONE; }
    public int round() { return round; }
    public Shadow shadow() { return shadow; }
    public String shadowRoom() { return followT > 0 ? null : shadowRoom; }
    public int darkness() { return Fx.darkAlpha(dark); }
    public Script.Line takeMessage() { Script.Line m = message; message = null; return m; }
    /** True once, when the MC has gone through the door that was never there (Session then plays story/scenes/ThatNight). */
    public boolean takeEscaped() { boolean e = escaped; escaped = false; return e; }
    public int hearts() { return hurt.hearts(); }
    public int shardsFound() { int n = 0; for (boolean f : found) if (f) n++; return n; }
    /** What the MC has to do now, one short line for the corner of the screen (Session draws it with ui/hud/GoalLine), or null. */
    public String goal() {
        if (step != RUN) return null;
        if (!wayOpen) return "Gather the light shards " + shardsFound() + "/" + found.length;
        return round == 3 ? "Find the new door in your room" : "Find the open door: " + wayRoom;
    }
    /** The way on is open (all 3 shards of the round found). */
    public boolean wayOpen() { return wayOpen; }
    /** The door that glows once the way on is open (rounds 1 and 2; round 3 it is the escape door), or null. */
    public Door wayOn() { return round == 3 ? escape : house.extras().isEmpty() ? null : house.extras().get(WAY_ON[round - 1]); }
    /** Where door number i of doors() leads: the index of its pair. */
    public int pairOf(int i) { return house.pairOf(i); }
    public List<Door> doors() { return house.doors(); }
    public String roomOfDoor(int i) { return house.roomOf(i); }
    public double stamina() { return stamina.fraction(); }
    public boolean winded() { return stamina.winded(); }
    public boolean shadowDazed() { return hunt == Hunt.DAZED; }
    public boolean shadowLunging() { return hunt == Hunt.WARN || hunt == Hunt.DASH; }
    public int lightRadius() { return (int) light; }
    // how the screen reacts to a hit (Session hands these to GamePanel)
    public int shakeX() { return hurt.shakeX(); }
    public int shakeY() { return hurt.shakeY(); }
    public int flash() { return hurt.flash(); }
    public boolean blinkedOut() { return active() && hurt.blinkedOut(); }

    /** The 3rd fragment has landed: the intro begins in the room the MC is in. */
    public void start() { step = DIM; t = 0; round = 1; shadowRoom = null; message = null; said.clear(); }

    /** Says a line, unless it was said before this game: a retry never repeats what the player has already read. */
    private void sayOnce(String id) { if (said.add(id)) message = Script.line(id); }

    /** A loaded save point: round `r` from its start, in a house scrambled for it; the intro was already seen, so it is not played. */
    public void resume(int r, Player p, World w) {
        start();
        addExtras(w);
        house.scramble(r);
        restart(p, w, r);
        dark = 1;
        begin(FADE_IN);
    }

    /** For testing: skip the whole chase. */
    public void skip(World w) { step = DONE; dark = 0; clearExtras(w); }

    /** For testing: the shadow stands at (x, y) in the room the MC is in, hunting the MC now and ready to lunge. */
    public void putShadow(int x, int y, World w) {
        shadow.place(x, y);
        shadowRoom = w.getCurrent().getId();
        followT = 0; waitT = 0; lungeCool = 0;
        setHunt(Hunt.HUNT);
    }

    // ------------------------------------------------------------------ one tick
    /** The keys this tick: Shift held, and whether the MC is trying to move. */
    public void steer(boolean sprint, boolean move) { sprintHeld = sprint; moving = move; }

    /** How far the MC moves this tick, in px: a sprint while Shift is held and there is stamina, otherwise a walk. */
    public double playerSpeed() { return sprinting ? Player.SPRINT : Player.SPEED; }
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
                    sayOnce("CHASE_APPEAR");                    // the shadow appears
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
                    house.scramble(1);
                    restart(p, w, 1);                           // no line: the Shift card and the goal line say what to do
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
                    if (step == CAUGHT) message = Script.line("CHASE_CAUGHT");
                    else sayOnce(round == 3 ? "CHASE_ROUND_3" : "CHASE_ROUND_2");
                    begin(FADE_IN);
                }
                break;
            default:
                break;
        }
        sprinting = false;
        if (step == RUN) sprinting = stamina.update(dt, sprintHeld, moving);
    }

    private void run(double dt, Player p, World w) {
        Room room = w.getCurrent();
        light = Math.max(LIGHT_MIN, light - LIGHT_DRAIN * dt);
        if (lungeCool > 0) lungeCool -= dt;
        if (followT > 0) {                                      // the shadow is coming through the door the MC used
            followT -= dt;
            if (followT <= 0) { shadow.place(followX, followY); shadowRoom = room.getId(); }
        } else if (waitT > 0) {
            waitT -= dt;                                        // it gives the MC a moment to start running
        } else if (room.getId().equals(shadowRoom)) {
            hunt(dt, p, room);
            if (step != RUN) return;
        }
        pickShards(p, w);
        updateDrops(dt, p, w);
    }

    /** The shadow in the MC's room: it hunts the MC, and when the MC is close and in line, it lunges. */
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
                return;                                         // dazed, it cannot hurt the MC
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

    /** Something hit the MC: a heart (false while the MC is still safe from the last hit). No hearts left: caught. */
    private boolean hitPlayer() {
        if (!hurt.hit()) return false;
        if (hurt.out()) begin(CAUGHT);                          // "Again..." comes as the round starts over
        return true;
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
            if (shardsFound() == shards.length) openWay(w);     // (the count is on the HUD and the goal line, so no line)
        }
    }

    private static Rectangle shardBox(Object[] s) { return new Rectangle((int) s[1], (int) s[2], 8, 8); }

    /** All 3 shards: the way on opens somewhere in the house. */
    private void openWay(World w) {
        wayOpen = true;
        Sound.play("door_extra");
        if (round == 3) {
            // where it leads is decided in travel() (the chase ends there), so its target is only a placeholder
            if (escape == null) escape = new Door(ESCAPE_X, ESCAPE_Y, 8, 32, Direction.WEST, LivingRoom.ID, START_X, START_Y).oneWay();
            w.getRoom(MCBedroom.ID).addDoorNow(escape);
        } else {
            wayRoom = w.getRoom((String) EXTRA_DOORS[WAY_ON[round - 1]][0]).getName();
        }                                                       // (the goal line says where the way on is: no line)
    }

    // ------------------------------------------------------------------ doors
    /** The player walked into an open door while running. Where the MC comes out is decided here, not by the house's map. */
    public void travel(Door door, Player p, World w) {
        if (door == escape) { finish(w); return; }
        if (wayOpen && door == wayOn()) { Sound.play("door_wrong"); round++; house.scramble(round); begin(SHUFFLE); return; }
        int i = house.indexOf(door);
        if (i < 0) return;
        Door to = house.door(house.pairOf(i));
        Sound.play("door_open");
        arrive(w, p, house.roomOf(house.pairOf(i)), to.getSpawnX(), to.getSpawnY());
        p.face(door.getSide());                                 // still facing the way the MC walked through it
    }

    /** The door that was never there: the chase is over, and Session plays that night (story/scenes/ThatNight). */
    private void finish(World w) {
        Sound.play("door_slam");                            // and the chase music cuts out
        escaped = true;
        clearExtras(w);
        for (String id : w.roomIds()) w.getRoom(id).clearTempSolids();
        dark = 0;
        step = DONE;
    }

    /**
     * The MC arrives in a room at (x, y); the shadow will come out at the same place FOLLOW_DELAY later. If it is already coming
     * through a door, it keeps the time it has left (and comes out where the MC is now), so hopping back and forth does not hold it off.
     */
    private void arrive(World w, Player p, String roomId, int x, int y) {
        w.enterAt(roomId, p, x, y);
        if (shadowRoom() != null) followT = FOLLOW_DELAY[level()];
        shadowRoom = null;
        followX = x; followY = y;
        setHunt(Hunt.HUNT);
        shadow.setWarning(false);
    }

    /** The extra doors go in once, when the chase begins (ChaseHouse makes the list of every door from the rooms then). */
    private void addExtras(World w) {
        clearExtras(w);
        house.build(w);
    }

    private void clearExtras(World w) {
        house.clear(w);
        if (escape != null) w.getRoom(MCBedroom.ID).removeDoor(escape);
    }

    /**
     * Round `toRound` (again): nothing fallen, no shard found, all the hearts, full stamina, the light of that round. The MC is in the
     * Living Room and the shadow waits at its place. The doors stay as they are (scramble() is called only for a new round).
     */
    private void restart(Player p, World w, int toRound) {
        for (String id : w.roomIds()) w.getRoom(id).clearTempSolids();
        if (escape != null) w.getRoom(MCBedroom.ID).removeDoor(escape);
        round = toRound;
        wayOpen = false;
        Arrays.fill(found, false);
        drops.reset();
        hurt.refill();
        stamina.refill();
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
    public static Rectangle foot(Object[] d) { return FallingFurniture.foot(d); }

    /** Furniture falls where the MC walks (FallingFurniture); what it hits is handled here: a stun for the shadow, a heart for the MC. */
    private void updateDrops(double dt, Player p, World w) {
        drops.update(dt, p, w, shadowRoom(), shadow.getBounds(), new DropHits());
    }

    /** What a falling thing does when it lands: stuns the shadow, hurts the MC, and tells whether the round is still running. */
    private final class DropHits implements FallingFurniture.Impact {
        @Override public void onShadow() { daze(STUN); Sound.play("boss_stagger"); sayOnce("CHASE_STUN"); }
        @Override public void onPlayer() { hitPlayer(); }
        @Override public boolean roundRuns() { return step == RUN; }
    }

    // ------------------------------------------------------------------ drawing (ROOM coordinates)
    /** front = false: before the player (the glow, the shards, the warnings, things behind the MC); front = true: after (things in front). */
    public void draw(Graphics2D g, Room room, int playerFeet, boolean front) {
        if (!active()) return;
        String id = room.getId();
        if (!front && step == RUN) {
            drawExtras(g, room);
            if (id.equals(MCBedroom.ID) && wayOpen && round == 3 && DOOR != null) g.drawImage(DOOR, ESCAPE_X, ESCAPE_Y, null);
            drawShards(g, id);
        }
        if (step == RUN || step == FADE_IN) drops.draw(g, id, playerFeet, front, clock);
        if (id.equals(shadowRoom()) && (shadow.feetY() > playerFeet) == front) shadow.draw(g);
    }

    private void drawExtras(Graphics2D g, Room room) {
        for (Door d : house.extras()) {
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
     * Drawn last, over the whole room (ROOM coordinates): the room goes dark except a pool of light around the MC, which shrinks as the
     * round goes on. The way on (once open) is drawn again over the dark so the MC can always find it, and each shard twinkles through it.
     */
    public void drawLantern(Graphics2D g, Room room, Player p) {
        if (step != RUN && step != FADE_IN) return;
        Rectangle b = p.getBounds();
        int radius = (int) light / 4 * 4;                       // in steps of 4 px, so Lantern caches only a few masks
        Lantern.draw(g, b.x + b.width / 2, b.y + b.height / 2, radius, LIGHT_DARK, room.getWidth(), room.getHeight());
        Door way = wayOpen ? wayOn() : null;
        if (way != null && room.getDoors().contains(way)) ChaseArt.glow(g, way.getBounds(), clock);
        Object[][] shards = SHARDS[level()];
        for (int i = 0; i < shards.length; i++) {
            if (found[i] || !room.getId().equals(shards[i][0])) continue;
            int x = (int) shards[i][1], y = (int) shards[i][2] - ((int) (clock * 3 + i)) % 2;
            ChaseArt.halo(g, x + 4, y + 4, clock + i);
            if (SHARD != null) g.drawImage(SHARD, x, y, null);       // it gives off light, so it shows through the dark
            if (((int) (clock * 2 + i)) % 3 == 0) { g.setColor(Pal.LIGHT); g.fillRect(x + 3, y + 3, 2, 2); }
        }
    }

    /** SCREEN coordinates, top left: the hearts, the stamina bar under them, and the shards found this round. */
    public void drawHud(Graphics2D g) {
        if (step != RUN && step != FADE_IN && step != CAUGHT) return;
        hurt.drawHearts(g, 6, 14);
        int w = 28, filled = (int) Math.round(w * stamina.fraction());
        g.setColor(Pal.DARK);
        g.fillRect(6, 22, w + 2, 4);
        g.setColor(stamina.winded() && ((int) (clock * 6)) % 2 == 0 ? Pal.MID : stamina.winded() ? Pal.INK : Pal.LIGHT);
        g.fillRect(7, 23, filled, 2);
        for (int i = 0; i < found.length; i++) ChaseArt.diamond(g, 42 + i * 8, 14, found[i]);
    }

    // ------------------------------------------------------------------ helpers
    private void begin(int next) { step = next; t = 0; }

    /** The shadow hunts the MC in this room and is close: the MC's heart pounds (Session loops the heartbeat). */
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
