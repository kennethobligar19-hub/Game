package game.engine;

import game.Sound;
import game.entity.Player;
import game.puzzle.Fragments;
import game.puzzle.Interactions;
import game.puzzle.Inventory;
import game.puzzle.Item;
import game.puzzle.Items;
import game.puzzle.MirrorPuzzle;
import game.puzzle.PicturePuzzle;
import game.puzzle.SafePuzzle;
import game.puzzle.WaterPuzzle;
import game.puzzle.dots.PegPuzzle;
import game.puzzle.radio.Radio;
import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MemoryRoom;
import game.rooms.TangledRoom;
import game.story.BossFight;
import game.story.Chase;
import game.story.Objectives;
import game.ui.ObjectiveBanner;
import game.ui.GoalLine;
import game.story.Prologue;
import game.ui.FragmentFx;
import game.ui.Icons;
import game.ui.Fx;
import game.ui.Input;
import game.ui.InventoryPanel;
import game.ui.MirrorView;
import game.ui.PaintingView;
import game.ui.Pal;
import game.ui.PaperView;
import game.ui.PegPuzzleView;
import game.ui.PictureView;
import game.ui.RadioView;
import game.ui.SafeView;
import game.ui.Screen;
import game.ui.ShadowVeil;
import game.ui.View;
import game.ui.WaterPuzzleView;
import game.world.Direction;
import game.world.Door;
import game.world.Hotspot;
import game.world.Room;
import game.world.World;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Everything that happens while playing: walking, doors, the bag and the puzzles.
 * COMPOSITION: a Session HAS a World, a Player, an Inventory, the puzzles and the rules that tie them together.
 *
 * Items are never used automatically: select one, then press E on the thing it is for (rules in puzzle/Interactions).
 * Flow: the Present (Prologue) -> the Past (puzzles) -> after the 3rd fragment, the Chase -> the hidden room (MemoryRoom)
 * -> the photo frame opens the door to the boss (BossFight).
 */
public final class Session {
    /** Test shortcuts: F9 = the chase, F10 = the hidden room, F11 = the boss. Set to false for a real release. */
    public static final boolean DEBUG_SKIP = true;
    private static final String PICTURE = "picture";
    private static final double TOAST_SECONDS = 3.2;          // how long a line of text stays on screen
    private static final double CLUE_SECONDS = 6;             // a clue is a riddle: it stays longer
    private static final double FRAGMENT_WAIT = 1.5;          // pause before a new glass piece flies, so the puzzle is seen giving in
    private static final int THIRD_FRAGMENT = 3;              // the one that starts the chase
    private static final String[] BOSS_MUSIC = {"music/boss", "music/boss_2", "music/boss_3"};   // calmer as each memory goes back
    /** With no progress for STUCK_AFTER s of free play, the goal line shows one of the room's hints for HINT_SHOW s. */
    public static final double STUCK_AFTER = 90, HINT_SHOW = 10;

    private World world;                      // the house the player is in now: the Present first, then the Past
    private final World past;
    private final Prologue prologue = new Prologue();
    private final Chase chase = new Chase();
    private final BossFight boss = new BossFight();
    private final Objectives objectives = new Objectives();   // what to do in each room (announced once; then it is in the notebook: a bookmark per room in the Past)
    private final ObjectiveBanner banner = new ObjectiveBanner();   // the "NEW OBJECTIVE" notice (top left)
    private final GoalLine goalLine = new GoalLine();               // what to do now, the whole game (top right)
    private double stuckT, hintT;             // seconds of free play with no progress; seconds the current hint still shows
    private int hintNo;                       // which hint comes next (they take turns)
    private final PicturePuzzle picture = new PicturePuzzle();
    private boolean chaseArmed;               // the 3rd fragment has landed: the chase starts once its animation is over
    private boolean frag4Taken;               // the 4th fragment has been picked up in the hidden room
    private final Player player = new Player(Prologue.START_X, Prologue.START_Y);   // just inside the front door
    private final Inventory inv = new Inventory();
    private final WaterPuzzle water = new WaterPuzzle();
    private final SafePuzzle safe = new SafePuzzle();
    private final PegPuzzle pegs = new PegPuzzle();
    private final Radio radio = new Radio();
    private final MirrorPuzzle mirror = new MirrorPuzzle();
    private final Interactions rules = new Interactions(inv, water, safe, pegs, radio, mirror);
    private final InventoryPanel panel = new InventoryPanel(objectives);
    private View view, parentView;            // parentView: the screen a paper was opened over (the keypad), shown again afterwards
    private Hotspot nearUse, hoverUse;
    private Door nearDoor;                    // a LOCKED door the player is next to
    private int targetIndex = 0;              // which room the route display points at
    private final Fragments fragments = new Fragments();
    private final ArrayDeque<Integer> fragQueue = new ArrayDeque<>();
    private FragmentFx fragFx;                // the fragment currently flying to the bag
    private int flyingPiece = -1, flyingNumber;       // which puzzle's fragment is flying, and its number (how many the player has once it lands)
    private boolean fragGiven;
    private double fragWait = -1;
    private String toast;
    private double toastT, clock;
    private boolean toastIsClue;              // the line on screen is a clue (drawn in gold)
    private final Set<String> clued = new HashSet<>();            // the items whose clue was already given (once each)
    private final ArrayDeque<String> clueQueue = new ArrayDeque<>();   // clues waiting for the line on screen to end (FIFO)
    private final Set<String> cluesSaid = new HashSet<>();        // clue words already shown (the hair tie, ID and shoes share one)
    /** What each item's clue points to: once that fact is reached the clue is old news (Objectives.clue). */
    private static final Map<String, Objectives.Fact> CLUE_ENDS = Map.of(
        Items.CUP.id, Objectives.Fact.GLASS_FULL, Items.CUP_WATER.id, Objectives.Fact.WATER_SOLVED,
        Items.CODE_PAPER.id, Objectives.Fact.SAFE_OPEN, Items.OFFICE_KEY.id, Objectives.Fact.OFFICE_OPEN,
        Items.HAIR_TIE.id, Objectives.Fact.MIRROR_SOLVED, Items.ID_CARD.id, Objectives.Fact.MIRROR_SOLVED, Items.SHOES.id, Objectives.Fact.MIRROR_SOLVED,
        Fragments.ITEMS[Fragments.MIRROR].id, Objectives.Fact.TABLE_FREE, Fragments.ITEMS[Fragments.RADIO].id, Objectives.Fact.DOORS_FREE,
        Fragments.ITEMS[Fragments.HIDDEN].id, Objectives.Fact.FRAME_WHOLE);
    private String lastPrompt;                // the prompt shown last frame (a tick sounds when one appears)

    public Session(World present, World past) {
        this.world = present;
        this.past = past;
        player.face(Direction.NORTH);                                    // he has just come in, facing into the room
        say("Home. After all these years, I came back.");
    }

    public Player player() { return player; }
    public World world() { return world; }
    /** Still in the Present house (the prologue). */
    public boolean inPresent() { return prologue.inPresent(); }
    /** The prologue's scene is playing (no control, no room line at the top). */
    public boolean scenePlaying() { return prologue.playing() || (chase.active() && !chase.running()) || boss.playing(); }
    /** How black the play area is, 0..255 (the prologue's darkening, the blackouts of the chase and the boss fight). */
    public int darkness() { return Math.max(prologue.darkness(), Math.max(chase.darkness(), boss.darkness())); }

    /** A hit in the chase or the boss fight shakes the picture by this many pixels right now. */
    public int shakeX() { return boss.shakeX() + chase.shakeX(); }
    public int shakeY() { return boss.shakeY() + chase.shakeY(); }
    /** A white flash over the play area, 0..255 (a hit, the camera flash). */
    public int flash() { return Math.max(boss.flash(), chase.flash()); }
    /** True on the frames the MC is hidden: he blinks while he is safe after a hit. */
    public boolean playerBlinkedOut() { return boss.blinkedOut() || chase.blinkedOut(); }
    /** 0 outside the chase, otherwise the round (1 - 3): how strong the dream effect is. */
    public int chaseRound() { return chase.active() ? Math.min(chase.round(), 3) : 0; }

    /** Where the room is drawn inside the fixed play area (smaller rooms are centred). */
    public int roomX() { return (Screen.VIEW_W - world.getCurrent().getWidth()) / 2; }
    public int roomY() { return (Screen.VIEW_H - world.getCurrent().getHeight()) / 2; }

    // ------------------------------------------------------------------ rules -> screens
    private void say(String m) { if (m != null) { toast = m; toastT = TOAST_SECONDS; toastIsClue = false; Sound.play("text_tick"); } }

    /**
     * A new item in the bag with a clue (a riddle about where to go next): the clue waits until the line on screen has been read
     * (so it never wipes out "Memory fragment 2 of 4 is in your bag."), then shows for longer, in gold. The room it was found in
     * keeps it too, for the notebook and the goal line (Objectives.clue).
     */
    private void updateClues() {
        for (Item it : inv.items())
            if (clued.add(it.id) && it.clue != null) {
                Objectives.Fact until = CLUE_ENDS.get(it.id);
                objectives.clue(world.getCurrent().getId(), it.clue, until);
                if ((until == null || !objectives.reached(until)) && cluesSaid.add(it.clue)) clueQueue.add(it.clue);   // once, and only while it still points somewhere
            }
        if (toastT <= 0 && !clueQueue.isEmpty()) {
            say("Clue: " + clueQueue.poll());
            toastT = CLUE_SECONDS; toastIsClue = true;
        }
    }
    /** Everything in the bag now counts as already clued (the test shortcuts fill the bag; the chase has no time for riddles). */
    private void skipClues() { for (Item it : inv.items()) clued.add(it.id); clueQueue.clear(); }

    private void openView(String id) {
        parentView = null;
        switch (id) {
            case Interactions.Result.WATER:    view = new WaterPuzzleView(water, inv); break;
            case Interactions.Result.SAFE:     view = new SafeView(safe, inv); break;
            case Interactions.Result.PEGS:     view = new PegPuzzleView(pegs); break;
            case Interactions.Result.RADIO:    view = new RadioView(radio); break;
            case Interactions.Result.PAINTING: view = new PaintingView(); break;
            case Interactions.Result.PAPER:    view = new PaperView(); Sound.play("paper_read"); break;
            case Interactions.Result.MIRROR:   view = new MirrorView(mirror, inv, rules); break;
            case PICTURE:                      view = new PictureView(picture, inv); break;
            default: break;
        }
    }

    private void use(Hotspot spot) {
        if (prologue.handles(spot.getId())) { say(prologue.use(spot.getId(), inv)); return; }   // the Present's spots
        if (spot.getId().equals("frag4_spot")) {                     // the hidden room: the last piece of glass (it flies to the bag)
            if (!frag4Taken) { frag4Taken = true; say("A piece of glass... the last one."); }
            return;
        }
        if (spot.getId().equals("photo_frame")) { openView(PICTURE); return; }
        Interactions.Result res = rules.use(spot.getId(), inv.selected());
        say(res.message);
        Sound.play(res.sound);
        if (res.view != null) openView(res.view);
    }

    // ------------------------------------------------------------------ memory fragments
    /** Solving the mirror, the radio or the dots puzzle sends a fragment of glass to the bag, a moment after the puzzle gives in. */
    private void updateFragments(double dt) {
        fragQueue.addAll(fragments.newlyEarned(mirror, radio, pegs, frag4Taken));
        if (fragFx == null && !fragQueue.isEmpty()) {
            if (fragWait < 0) { fragWait = FRAGMENT_WAIT; Sound.play("frag_crack"); }   // the puzzle gives in
            fragWait -= dt;
            if (fragWait <= 0) {
                fragWait = -1; flyingPiece = fragQueue.poll(); fragGiven = false; flyingNumber = fragments.nextNumber();
                inv.ensureVisible(inv.items().size());                        // the slot it lands in must be on screen
                int slot = Math.min(inv.items().size() - inv.scroll(), Inventory.VISIBLE - 1);
                fragFx = new FragmentFx(flyingPiece, flyingNumber, Fragments.TOTAL, Fragments.ITEMS[flyingPiece].icon, Fragments.SOURCE[flyingPiece], slot);
            }
        }
        if (fragFx == null) return;
        fragFx.update(dt);
        if (fragFx.arrived() && !fragGiven) {
            fragGiven = true;
            inv.add(Fragments.item(flyingPiece, flyingNumber));
            say(Fragments.landed(flyingNumber));
            if (flyingNumber == THIRD_FRAGMENT) {                    // all three puzzles done: the shadow comes for him
                chaseArmed = true;
                Sound.play("frag3_drone");
                past.dismissRemnants();                              // and the parents fade away for good
            }
        }
        if (fragFx.finished()) fragFx = null;
    }

    /** A fragment is waiting to fly or its animation is still playing (the landing flash too). */
    private boolean fragmentOnTheWay() { return !fragQueue.isEmpty() || fragFx != null; }

    /** Stand idle: no walking, no doors, no "press E" prompt. */
    private void freezePlayer() {
        player.step(0, 0, world.getCurrent());
        nearUse = null; hoverUse = null; nearDoor = null;
    }

    // ------------------------------------------------------------------ one frame
    /** One game tick (about 16 ms). Walking is per tick, like the original loop. */
    public void update(double dt, Input in) {
        clock += dt;
        if (toastT > 0) toastT -= dt;
        updateSound();                                                // first: the returns below must not skip it
        if (view == null && !scenePlaying()) banner.tick(dt);          // it only counts down while it can be seen
        goalLine.tick(dt);
        if (hintT > 0) hintT -= dt;
        in.origin(0, 0);
        if (DEBUG_SKIP && debugJump(in)) return;
        if (updatePrologue(dt)) return;

        objectives.phase(inPresent() ? Objectives.Phase.PRESENT : chase.active() || chase.finished() ? Objectives.Phase.ENDGAME : Objectives.Phase.PAST);
        if (objectives.learn(facts()) || fragmentOnTheWay()) { stuckT = 0; hintT = 0; }   // progress: no hint needed
        announceRoom();
        panel.setHere(world.getCurrent().getId());

        // the chase and the boss take the controls while they run
        if (chaseArmed && fragFx == null) { chaseArmed = false; skipClues(); chase.start(); }
        if (chase.active()) { updateChase(dt, in); return; }
        if (boss.active()) { updateBoss(dt, in); return; }
        MemoryRoom hidden = memoryRoom();
        if (hidden != null) hidden.tick(dt);

        updateFragments(dt);
        updateClues();
        updateBag(in);
        if (panel.notesOpen()) { if (in.tapBack()) panel.closeNotes(); return; }   // the notes are on top: they take the keys, not the puzzle under them
        if (view != null) { updateView(dt, in, hidden); return; }
        if (fragmentOnTheWay()) { freezePlayer(); return; }                 // he stands still until the glass has landed and its flash is over
        if (in.tapBack()) { if (inv.selected() != null) Sound.play("bag_putaway"); inv.deselect(); return; }
        if (in.tappedKey(KeyEvent.VK_B)) { if (world.goBack(player)) Sound.play("door_close"); return; }                          // DSA: stack of rooms
        if (in.tappedKey(KeyEvent.VK_T)) targetIndex = (targetIndex + 1) % world.roomIds().size();  // DSA: BFS target
        updateStuck(dt);
        updateWalking(in);
    }

    /** Free play with no progress: after STUCK_AFTER s the goal line shows the room's next hint, then the wait starts again. */
    private void updateStuck(double dt) {
        stuckT += dt;
        if (stuckT < STUCK_AFTER) return;
        stuckT = 0;
        if (objectives.hint(world.getCurrent().getId(), hintNo) == null) return;
        hintT = HINT_SHOW;
        Sound.play("prompt_tick");
    }

    /**
     * What is true in the game now, for the objectives' steps (Objectives.learn keeps them once reached).
     * DSA: an EnumSet filled from the puzzles' own questions; the doors are a linear scan of the living room's doors.
     */
    private EnumSet<Objectives.Fact> facts() {
        EnumSet<Objectives.Fact> f = EnumSet.noneOf(Objectives.Fact.class);
        boolean shadowLeft = false, officeLocked = false;
        for (Door d : past.getRoom(LivingRoom.ID).getDoors()) {
            if (!d.isLocked()) continue;
            String to = d.getTargetRoomId();
            if (to.equals(Kitchen.ID) || to.equals(Bathroom.ID)) shadowLeft = true;
            if (to.equals(FathersOffice.ID)) officeLocked = true;
        }
        int mirrorItems = mirror.count();
        for (Item it : new Item[]{Items.HAIR_TIE, Items.ID_CARD, Items.SHOES}) if (inv.has(it.id)) mirrorItems++;
        boolean glassFull = inv.has(Items.CUP_WATER.id) || water.started();
        if (radio.isSolved()) f.add(Objectives.Fact.RADIO_SOLVED);
        if (!shadowLeft) f.add(Objectives.Fact.DOORS_FREE);
        if (!officeLocked) f.add(Objectives.Fact.OFFICE_OPEN);
        if (rules.mirrorUsed()) f.add(Objectives.Fact.MIRROR_SEEN);
        if (mirrorItems >= 3) f.add(Objectives.Fact.MIRROR_ITEMS);
        if (mirror.solved()) f.add(Objectives.Fact.MIRROR_SOLVED);
        if (rules.tableFree()) f.add(Objectives.Fact.TABLE_FREE);
        if (glassFull || inv.has(Items.CUP.id)) f.add(Objectives.Fact.HAS_GLASS);
        if (glassFull) f.add(Objectives.Fact.GLASS_FULL);
        if (water.solved()) f.add(Objectives.Fact.WATER_SOLVED);
        if (water.keyTaken()) f.add(Objectives.Fact.KEY_TAKEN);
        if (safe.isOpen()) f.add(Objectives.Fact.SAFE_OPEN);
        if (pegs.solved()) f.add(Objectives.Fact.VAULT_SOLVED);
        if (picture.solved()) f.add(Objectives.Fact.FRAME_WHOLE);
        return f;
    }

    /**
     * The goal line now: {main, sub}, or null when it should not show (a puzzle screen, the notebook, a scene, or the
     * "NEW OBJECTIVE" banner, which says the same thing for a moment). Main: the chase's or the boss's goal, or in the Past
     * the memory fragments so far; else the room's step. Sub (Past only): the room's current step, or a hint when stuck.
     */
    public String[] goal() {
        if (view != null || panel.notesOpen() || scenePlaying()) return null;
        if (chase.active()) return new String[]{chase.goal(), null};
        if (boss.active()) return new String[]{boss.goal(), null};
        if (banner.visible()) return null;
        String id = world.getCurrent().getId();
        Objectives.Step step = objectives.current(id);
        Objectives.Objective o = Objectives.of(id);
        if (inPresent() || chase.finished()) return new String[]{step == null ? null : step.text, null};
        String main = "Memory fragments " + fragments.delivered() + "/" + Fragments.TOTAL;
        if (o == null) return new String[]{main, null};
        String hint = hintT > 0 ? objectives.hint(id, hintNo) : null;
        String clue = objectives.clue(id);
        String sub = hint != null ? hint + "  (Q: notebook)" : step != null ? o.room + ": " + step.text
                   : clue != null ? "Clue: " + clue : o.room + ": " + DONE_HERE;   // a finished room points on with its clue
        return new String[]{main, sub};
    }
    /** The goal line's words for a room with every step done and no clue. */
    public static final String DONE_HERE = "all done here";
    /** Where the MC's sprite (16x32, feet on his box) is on the screen: the goal line steps aside when it would cover him. */
    public Rectangle playerOnScreen() {
        Rectangle b = player.getBounds();
        return new Rectangle(roomX() + b.x + b.width / 2 - 8, roomY() + b.y + b.height - 32, 16, 32);
    }
    /** The goal line's sub line is a hint now (it pulses). */
    public boolean hinting() { return hintT > 0; }

    /**
     * The music and the loops that should sound now, worked out fresh every frame from the state of the game, so a loop never outlives
     * its reason (an Esc, a door, a jump key). And a tiny tick when a "press E" prompt appears.
     */
    private void updateSound() {
        Sound.music(musicNow());
        if (view instanceof RadioView && !radio.isSolved()) Sound.loop("radio_static");
        if (nearDoor != null && nearDoor.whispers() || nearUse != null && rules.shadowed(nearUse.getId())) Sound.loop("shadow_whisper");
        if (fragFx != null && fragFx.hanging()) Sound.loop("frag_shimmer");
        if (chase.shadowNear(player, world.getCurrent())) Sound.loop("chase_heartbeat");
        Sound.endFrame();
        String p = view == null ? prompt() : null;
        if (p != null && lastPrompt == null) Sound.play("prompt_tick");
        lastPrompt = p;
    }

    /** The music for where the story is: the quiet Present, the darkening, the Past, the chase, the hidden room, the boss, the end. */
    private String musicNow() {
        if (prologue.inPresent()) return prologue.blackingOut() ? null : prologue.remembered() > 0 ? "music/darkening" : "music/present_room";
        if (boss.active()) return boss.won() ? "music/ending" : BOSS_MUSIC[Math.min(boss.phase(), BOSS_MUSIC.length - 1)];
        if (chase.active()) return "music/chase";
        if (world.getCurrent().getId().equals(MemoryRoom.ID)) return "music/hidden_room";
        return "music/past";
    }

    /** One tick of walking; a footstep sounds when a foot comes down and he really moved (not while he pushes against a wall). */
    private void walk(int dx, int dy, Room room, String stepSound) { walk(dx, dy, room, stepSound, Player.SPEED); }

    private void walk(int dx, int dy, Room room, String stepSound, int speed) {
        int x = player.getX(), y = player.getY();
        player.step(dx, dy, room, speed);
        if ((player.getX() != x || player.getY() != y) && player.footDown()) Sound.play(stepSound);
    }

    /** F9 / F10 / F11 jump to the chase / hidden room / boss. True if one was pressed. */
    private boolean debugJump(Input in) {
        if (in.tappedKey(KeyEvent.VK_F9)) jump(1);
        else if (in.tappedKey(KeyEvent.VK_F10)) jump(2);
        else if (in.tappedKey(KeyEvent.VK_F11)) jump(3);
        else return false;
        return true;
    }

    /** The Present, the collapse and waking up in the Past. True while the scene has the controls. */
    private boolean updatePrologue(double dt) {
        prologue.update(dt, player, world.getCurrent());
        say(prologue.takeMessage());
        if (prologue.takeGoToPast()) world = past;                          // same room, same spot: only the time has changed
        if (!prologue.playing()) return false;
        nearUse = null; hoverUse = null; nearDoor = null;
        inv.deselect();
        if (panel.notesOpen()) panel.closeNotes();
        return true;
    }

    /** The bag and the notebook: clicks, drags dropped on a screen, a paper clicked to read, the Q / N / Tab keys. */
    private void updateBag(Input in) {
        panel.update(in, inv, view == null || !view.usesNumberKeys(), view != null && view.takesBagDrops());
        Point dropAt = new Point();
        Item dropped = panel.takeDrop(dropAt);                              // something dragged out of the bag and let go (the mirror takes these)
        if (dropped != null && view != null && view.takesBagDrops()) view.bagDrop(dropped, dropAt.x - Screen.PAGE_X, dropAt.y - Screen.PAGE_Y);
        Item toRead = inv.takeReadRequest();                               // a paper clicked in the bag is read right away
        if (toRead != null && !panel.notesOpen() && !(view instanceof PaperView)) { View under = view; openView(Interactions.Result.PAPER); parentView = under; }
        if (in.tappedKey(KeyEvent.VK_Q) || in.tappedKey(KeyEvent.VK_N)) panel.toggleNotes();   // Q sits next to WASD; N still works
        if (panel.notesOpen() && in.tappedKey(KeyEvent.VK_TAB)) panel.flipPage();   // the next room's bookmark
    }

    /** A puzzle screen is open: it gets the keys. When it closes, the photo frame may open the boss door. */
    private void updateView(double dt, Input in, MemoryRoom hidden) {
        in.origin(Screen.PAGE_X, Screen.PAGE_Y);
        if (view.takesBagDrops()) view.bagHold(panel.dragItem(inv), in.mx(), in.my());
        view.update(dt, in);
        in.origin(0, 0);
        if (!view.done()) return;
        view = view instanceof PaperView ? parentView : null; parentView = null;
        if (picture.solved() && hidden != null && !hidden.bossDoorOpen()) {     // the photo is whole: a door appears
            hidden.openBossDoor(BossFight.START_X, BossFight.START_Y);
            say("A door... where there was only wall.");                 // STORY: the way to the boss
        }
    }

    /** Walk, go through an open door, find what is near, and use it on E or a click. */
    private void updateWalking(Input in) {
        Room room = world.getCurrent();
        int[] d = direction(in);
        int dx = d[0], dy = d[1];
        walk(dx, dy, room, inPresent() ? "step_present" : "step_wood");
        room.updateRemnants(player.getBounds());                            // the parents fade away when he comes near

        // an open door is walked through; a locked one is a wall until the key has been used on it
        Door door = room.doorTouching(player.getBounds());
        if (door != null && !door.isLocked() && (dx != 0 || dy != 0)) {
            world.travel(door, player); nearUse = null; nearDoor = null;
            Sound.play("door_open");
            if (world.getCurrent().getId().equals(TangledRoom.ID)) boss.start(player);   // through the door from the hidden room
            return;
        }

        findNearThings(room, in);
        if (in.clicked() && hoverUse != null) { use(hoverUse); return; }
        if (!in.tapAct()) return;
        if (nearDoor != null) { Interactions.Result r = rules.door(nearDoor, inv.selected()); say(r.message); Sound.play(r.sound); }
        else if (nearUse != null) use(nearUse);
    }

    /** Sets nearUse / nearDoor (the closer one wins) and hoverUse (a clickable thing under the mouse). */
    private void findNearThings(Room room, Input in) {
        Rectangle feet = player.getBounds();
        // a pickup is only offered while its item is lying there; a childhood thing only until it has been looked at
        nearUse = room.hotspotNear(feet, h -> usable(h.getId()));
        nearDoor = room.lockedDoorNear(feet);
        if (nearDoor != null && nearUse != null) {
            double doorDist = Math.hypot(nearDoor.getBounds().getCenterX() - feet.getCenterX(), nearDoor.getBounds().getCenterY() - feet.getCenterY());
            if (doorDist <= nearUse.distanceTo(feet)) nearUse = null; else nearDoor = null;
        }
        // clickable things (the vessels on the table) can also be used with the mouse; the item must still be selected first
        hoverUse = null;
        if (in.mx() >= 0 && in.mx() < Screen.VIEW_W) {
            int rx = (int) in.mx() - roomX(), ry = (int) in.my() - roomY();
            for (Hotspot h : room.getHotspots()) if (h.isClickable() && h.contains(rx, ry)) hoverUse = h;
        }
    }

    /** Is this spot offered now? (a pickup only while its item lies there, a childhood thing only until looked at) */
    private boolean usable(String id) {
        if (id.equals("frag4_spot")) return !frag4Taken;
        return rules.available(id) && prologue.available(id);
    }

    /** The first time he comes into a room: show its objective (top left). Once only; not during the chase. */
    private void announceRoom() {
        if (chase.active()) return;
        Objectives.Objective o = objectives.firstVisit(world.getCurrent().getId());
        if (o == null) return;
        Objectives.Step now = objectives.current(o.id);
        banner.show(o.room, now != null ? now.text : o.title());
        Sound.play("objective_chime");
        panel.notesUpdated();                                            // the objective is now in the notebook
    }

    private MemoryRoom memoryRoom() { return (MemoryRoom) past.getRoom(MemoryRoom.ID); }

    // ------------------------------------------------------------------ the chase and the boss
    /** The chase: walking and Shift to sprint (no E, no bag); every door goes through Chase.travel, which decides where it leads. */
    private void updateChase(double dt, Input in) {
        clearFocus();
        inv.deselect();
        if (panel.notesOpen()) panel.closeNotes();
        int[] d = direction(in);
        int dx = d[0], dy = d[1];
        chase.steer(in.run(), dx != 0 || dy != 0);
        chase.update(dt, player, world);
        say(chase.takeMessage());
        if (!chase.running()) return;
        Room room = world.getCurrent();
        walk(dx, dy, room, chase.sprinting() ? "step_run" : "step_wood", chase.playerSpeed());
        Door door = room.doorTouching(player.getBounds());
        if (door != null && !door.isLocked() && (dx != 0 || dy != 0)) {
            chase.travel(door, player, world);
            say(chase.takeMessage());
            if (chase.takeEnteredHidden() && memoryRoom() != null) memoryRoom().enter();
        }
    }

    /** The arrow keys / WASD as {dx, dy}, each -1, 0 or 1. */
    private static int[] direction(Input in) {
        return new int[]{(in.right() ? 1 : 0) - (in.left() ? 1 : 0), (in.down() ? 1 : 0) - (in.up() ? 1 : 0)};
    }

    /** Forget any open screen and any spot the player was next to. */
    private void clearFocus() { view = null; parentView = null; nearUse = null; hoverUse = null; nearDoor = null; }

    /** The boss fight: walking, and E to pick up / give back the memories. */
    private void updateBoss(double dt, Input in) {
        clearFocus();
        boss.update(dt, player, world.getCurrent());
        say(boss.takeMessage());
        if (boss.playing()) return;
        int[] d = direction(in);
        if (boss.mayStep()) walk(d[0], d[1], world.getCurrent(), "step_run");       // carrying a memory makes him slower
        if (in.tapAct()) say(boss.use(player));
    }

    /** Test shortcuts (DEBUG_SKIP): 1 = the chase, 2 = the hidden room, 3 = the boss. */
    private void jump(int to) {
        prologue.skip(player);
        world = past;
        view = null; parentView = null; fragFx = null; fragQueue.clear(); chaseArmed = false;
        if (panel.notesOpen()) panel.closeNotes();
        for (Door d : past.getRoom(LivingRoom.ID).getDoors()) d.unlock();       // the office, and the two shadowed doors
        past.dismissRemnants();
        for (int i = 0; i < 3; i++) if (!inv.has(Fragments.ITEMS[i].id) && !picture.isPlaced(i)) inv.add(Fragments.item(i, fragments.nextNumber()));
        skipClues();
        if (to == 1) { chase.start(); return; }
        chase.skip(past);
        MemoryRoom m = memoryRoom();
        if (to == 2) {
            world.enterAt(MemoryRoom.ID, player, MemoryRoom.ARRIVE_X, MemoryRoom.ARRIVE_Y);
            m.enter();
            return;
        }
        picture.solveAll();
        for (int i = 0; i < 4; i++) inv.remove(Fragments.ITEMS[i].id);
        frag4Taken = true;
        m.openBossDoor(BossFight.START_X, BossFight.START_Y);
        world.enterAt(TangledRoom.ID, player, BossFight.START_X, BossFight.START_Y);
        boss.start(player);
    }

    // ------------------------------------------------------------------ drawing
    /** In ROOM coordinates, with front = false before the player and front = true after: the childhood things (Present),
     *  the chase (the shadow, the glowing door, falling furniture) and the boss fight. */
    public void drawThings(Graphics2D g, int feetY, boolean front) {
        prologue.drawThings(g, feetY, front);
        chase.draw(g, world.getCurrent(), feetY, front);
        if (world.getCurrent().getId().equals(TangledRoom.ID)) boss.draw(g, feetY, front, player);
    }

    /** Drawn in ROOM coordinates, over everything: in the chase, the room goes dark around a small pool of light. */
    public void drawLantern(Graphics2D g) { chase.drawLantern(g, world.getCurrent(), player); }

    /** Drawn in ROOM coordinates, after the player: the items lying around (once the mirror has called for them), then a small marker over the thing that can be used. */
    public void drawWorldOverlay(Graphics2D g) {
        if (view != null) return;
        for (Object[] prop : world.getCurrent().getProps()) g.drawImage(Icons.img((String) prop[0]), (Integer) prop[1], (Integer) prop[2], null);
        long now = System.currentTimeMillis();
        for (Hotspot p : world.getCurrent().getHotspots()) {            // a shadow over a spot (the kitchen table) lies over its props
            Rectangle a = p.getShadow();
            double fade = a != null && rules.hasShadow(p.getId()) ? ShadowVeil.fade(rules.shadowLiftedAt(p.getId()), now) : 0;
            if (fade > 0) ShadowVeil.over(g, a, now / 1000.0, fade);
        }
        for (Hotspot p : world.getCurrent().getHotspots()) {
            if (!p.isPickup() || !usable(p.getId())) continue;
            BufferedImage spr = Icons.img(p.getSprite());
            g.drawImage(spr, p.getSpriteX(), p.getSpriteY(), null);
            Fx.glint(g, p.getSpriteX(), p.getSpriteY(), spr.getWidth(), clock);
        }
        Hotspot h = nearUse != null ? nearUse : hoverUse;
        if (h == null) return;
        Rectangle a = h.isPickup() ? new Rectangle(h.getSpriteX(), h.getSpriteY(), Icons.img(h.getSprite()).getWidth(), Icons.img(h.getSprite()).getHeight()) : h.getArea();
        int bob = (int) Math.round(Math.sin(clock * 6) * 1.5);
        int cx = a.x + a.width / 2, top = Math.max(1, a.y - 7) + bob;
        g.setColor(Pal.DARK); g.fillPolygon(new int[]{cx - 4, cx + 4, cx}, new int[]{top - 1, top - 1, top + 6}, 3);
        g.setColor(Pal.GOLD); g.fillPolygon(new int[]{cx - 3, cx + 3, cx}, new int[]{top, top, top + 4}, 3);
    }

    /** Drawn in SCREEN coordinates (352 x 192, scaled by the window): prompt, message, puzzle screen, notes and the inventory tab. */
    public void drawOverlay(Graphics2D g, Input in) {
        g.setFont(Fx.SMALL);
        Graphics2D vg = (Graphics2D) g.create();
        vg.setClip(0, 0, Screen.VIEW_W, Screen.VIEW_H);
        if (view != null) {
            vg.setColor(Color.BLACK); vg.fillRect(0, 0, Screen.VIEW_W, Screen.VIEW_H);
            vg.translate(Screen.PAGE_X, Screen.PAGE_Y);
            vg.setClip(0, 0, Screen.PAGE_W, Screen.PAGE_H);
            vg.setFont(Fx.SMALL);
            view.render(vg);
            vg.setClip(null);
            vg.translate(-Screen.PAGE_X, -Screen.PAGE_Y);
        } else {
            String p = prompt();
            if (p != null) Fx.textWrapC(vg, p, Screen.VIEW_W / 2.0, Screen.VIEW_H - 8, Screen.VIEW_W - 16, true, Fx.PALE);
        }
        if (toastT > 0 && toast != null) {
            vg.setFont(Fx.SMALL);
            int maxW = Screen.VIEW_W - 24;                          // the text stays 12 px away from both edges
            List<String> lines = Fx.wrap(vg, toast, maxW);
            double wd = 0;
            for (String l : lines) wd = Math.max(wd, Fx.width(vg, l));
            int lastY = Screen.VIEW_H - 24, boxH = lines.size() * Fx.LINE + 4;
            vg.setColor(new Color(0, 0, 0, (int) (190 * Math.min(1, toastT * 2))));
            vg.fillRect((int) (Screen.VIEW_W / 2.0 - wd / 2 - 5), lastY + 3 - boxH, (int) wd + 10, boxH);
            Fx.textWrapC(vg, toast, Screen.VIEW_W / 2.0, lastY, maxW, true, toastIsClue ? Pal.GOLD : Color.WHITE);
        }
        drawObjective(vg);
        boss.drawHud(vg);
        chase.drawHud(vg);
        String[] goal = goal();
        goalLine.draw(vg, goal == null ? null : goal[0], goal == null ? null : goal[1], hinting(), playerOnScreen(), !chase.active() && !boss.active());   // top left in the Past (the bag's tags are on the right), top right in the chase and the boss (their hearts are on the left)
        if (boss.ended()) Fx.textC(vg, "To be continued...", Screen.VIEW_W / 2.0, Screen.VIEW_H / 2.0, Fx.PALE);   // STORY: the end
        if (panel.notesOpen()) panel.renderNotes(vg);
        vg.dispose();
        g.setFont(Fx.SMALL);
        panel.render(g, inv, in, view == null && !chase.active() && !boss.active());   // no tags or item names over a fight (its goal is top right)
        if (fragFx != null) fragFx.render(g);                       // on top of everything, even the bag it flies into
    }

    /** The objective notice, top left (below the hearts in the chase and the boss fight): it slides in, waits, and slides out. */
    private void drawObjective(Graphics2D g) {
        if (view != null || scenePlaying()) return;
        banner.draw(g, 4, boss.active() || chase.active() ? 30 : 4);
    }

    /** The prompt line for whatever the mouse is over or the player is next to, or null. */
    public String prompt() {
        if (boss.active()) { String b = boss.prompt(player); return b == null ? null : "[E] " + b; }
        if (hoverUse != null) return "[Click] " + Interactions.prompt(labelOf(hoverUse), inv.selected());
        if (nearDoor != null) return "[E] " + Interactions.prompt(nearDoor.label(), inv.selected());
        if (nearUse != null) return "[E] " + Interactions.prompt(labelOf(nearUse), inv.selected());
        return null;
    }

    /** What the prompt calls a spot: a shadowed one says so ("Shadowed kitchen table"). */
    private String labelOf(Hotspot h) { return rules.shadowed(h.getId()) ? "Shadowed " + h.getLabel().toLowerCase() : h.getLabel(); }
}
