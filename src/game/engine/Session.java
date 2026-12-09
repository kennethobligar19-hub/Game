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
import game.rooms.LivingRoom;
import game.rooms.EmptyLivingRoom;
import game.rooms.PresentFathersOffice;
import game.rooms.PresentLivingRoom;
import game.rooms.TangledRoom;
import game.story.scenes.Aftermath;
import game.story.boss.BossFight;
import game.story.Chase;
import game.story.scenes.Ending;
import game.story.Objectives;
import game.ui.hud.ObjectiveBanner;
import game.ui.hud.GoalLine;
import game.story.scenes.Prologue;
import game.story.Script;
import game.story.scenes.ThatNight;
import game.story.ControlsCard;
import game.story.Tutorial;
import game.ui.hud.DialogueBox;
import game.ui.Icons;
import game.ui.hud.ChoiceBox;
import game.ui.fx.Fx;
import game.ui.Input;
import game.ui.hud.InventoryPanel;
import game.ui.views.MirrorView;
import game.ui.views.PaintingView;
import game.ui.fx.Pal;
import game.ui.views.PaperView;
import game.ui.views.PegPuzzleView;
import game.ui.views.PictureView;
import game.ui.views.RadioView;
import game.ui.views.SafeView;
import game.ui.Screen;
import game.ui.fx.ShadowVeil;
import game.ui.views.View;
import game.ui.views.WaterPuzzleView;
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
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Everything that happens while playing: walking, doors, the bag and the puzzles.
 * COMPOSITION: a Session HAS a World, a Player, an Inventory, the puzzles and the rules that tie them together.
 *
 * Items are never used automatically: select one, then press E on the thing it is for (rules in puzzle/Interactions).
 * Flow: the Present (Prologue) -> the Past (puzzles) -> after the 3rd fragment, the Chase -> that night, the knock (ThatNight)
 *   -> the emptied living room (EmptyLivingRoom)
 * -> the photo frame opens the door to the boss (BossFight).
 */
public final class Session {
    /** Test shortcuts (F9-F12 jumps), off in a real game: switch them on with -Ddebug=true (the tests do). */
    public static final boolean DEBUG_SKIP = Boolean.getBoolean("debug");
    private static final String PICTURE = "picture";

    private static final int THIRD_FRAGMENT = 3;              // the one that starts the chase
    private static final String[] BOSS_MUSIC = {"music/boss", "music/boss_2", "music/boss_3"};   // calmer as each memory goes back
    /** With no progress for STUCK_AFTER s of free play, the goal line shows one of the room's hints for HINT_SHOW s (HintTimer). */
    public static final double STUCK_AFTER = HintTimer.STUCK_AFTER, HINT_SHOW = HintTimer.HINT_SHOW;

    private World world;                      // the house the player is in now: the Present first, then the Past
    private final World present, past;
    private final Prologue prologue = new Prologue();
    private final Chase chase = new Chase();
    private final BossFight boss = new BossFight();
    private final Aftermath after = new Aftermath();         // the Present once the MC has woken: the key, the safe, the call, the way out
    private ChoiceBox choice;                                // the choice at the front door, while it is open (the game stands still)
    private Ending.Kind ending;                              // the ending picked there (GameFlow reads it and shows the scene)
    private final ThatNight night = new ThatNight();          // the knock after the chase; what came after the shot, after the boss
    private boolean shadowSpoke;              // the MC's shadow has said its words at the end of the boss fight
    private final Objectives objectives = new Objectives();   // what to do in each room (announced once; then it is in the notebook: a bookmark per room in the Past)
    private final ObjectiveBanner banner = new ObjectiveBanner();   // the "NEW OBJECTIVE" notice (top left)
    private final GoalLine goalLine = new GoalLine();               // what to do now, the whole game (top right)
    private final HintTimer hints = new HintTimer();           // free play with no progress, and the hints that then take turns
    private final PicturePuzzle picture = new PicturePuzzle();
    private boolean chaseArmed;               // the 3rd fragment has landed: the chase starts once its animation is over
    private boolean frag4Taken;               // the 4th fragment has been picked up (by the front door of the emptied living room)
    private boolean opening = true;           // the opening lines are playing: the MC stands still, E goes through them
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
    private final FragmentDelivery delivery = new FragmentDelivery();   // the glass pieces earned, waiting to fly and flying to the bag
    private final DialogueBox box = new DialogueBox();   // every line on screen: the MC's thoughts, the parents, game messages, clues
    private final Tutorial tutorial = new Tutorial();     // the Run card (the other controls are in the overlay below)
    private final ControlsCard controls = new ControlsCard();   // all the controls, over the game right after the opening scene, until ENTER
    private double clock;
    private final ClueTracker clues = new ClueTracker();      // the riddles that come with new items
    private final PastReplay replay;                     // Continue, in the Past: plays the steps a save says were done
    private String lastPrompt;                // the prompt shown last frame (a tick sounds when one appears)

    public Session(World present, World past) {
        this.world = present;
        this.present = present;
        this.past = past;
        this.replay = new PastReplay(past, player, inv, rules, radio, mirror, water, safe, pegs, delivery.book());
        player.face(Direction.NORTH);                                    // the MC has just come in, facing into the room
        box.show(Script.beat("PRO_OPEN"));                                // the opening line (res/script/script.txt); the siren scene before it is story/scenes/SirenIntro
    }

    public Player player() { return player; }
    public World world() { return world; }
    /* Still in the Present house (the prologue). */
    /** In the Present: the start of the game, and again once the MC has woken from that night (no dream effect, the Present's steps). */
    public boolean inPresent() { return prologue.inPresent() || world == present; }
    /** The ending the player picked at the front door, or null while the game goes on. */
    public Ending.Kind ending() { return ending; }
    /** The prologue's scene is playing (no control, no room line at the top). */
    public boolean scenePlaying() { return prologue.playing() || openingPlays() || (chase.active() && !chase.running()) || boss.playing() || night.playing() || after.playing(); }
    /** The controls overlay is up (it follows the opening scene; the game waits behind it until ENTER). */
    public boolean controlsUp() { return controls.active(); }
    /** The opening beat is still on screen in the Present (a skip to the Past, as the tests and F9-F11 do, ends it). */
    private boolean openingPlays() { return opening && inPresent(); }
    /** How black the play area is, 0..255 (the prologue's darkening, the blackouts of the chase and the boss fight). */
    public int darkness() { return Math.max(Math.max(prologue.darkness(), night.darkness()), Math.max(chase.darkness(), boss.darkness())); }

    /** A hit in the chase or the boss fight shakes the picture by this many pixels right now. */
    public int shakeX() { return boss.shakeX() + chase.shakeX() + night.shakeX(); }
    public int shakeY() { return boss.shakeY() + chase.shakeY() + night.shakeY(); }
    /** A white flash over the play area, 0..255 (a hit, the camera flash). */
    public int flash() { return Math.max(Math.max(boss.flash(), chase.flash()), night.flash()); }
    /** True on the frames the MC is hidden: the MC blinks while the MC is safe after a hit. */
    public boolean playerBlinkedOut() { return boss.blinkedOut() || chase.blinkedOut() || night.hidesPlayer(); }   // (and not drawn in that night's scenes)
    /** 0 outside the chase, otherwise the round (1 - 3): how strong the dream effect is. */
    public int chaseRound() { return chase.active() ? Math.min(chase.round(), 3) : 0; }

    /** Where the room is drawn inside the fixed play area (smaller rooms are centred). */
    public int roomX() { return (Screen.VIEW_W - world.getCurrent().getWidth()) / 2; }
    public int roomY() { return (Screen.VIEW_H - world.getCurrent().getHeight()) / 2; }

    // ------------------------------------------------------------------ rules -> screens
    /** A game message (no speaker). */
    private void say(String m) { if (m != null) box.show(Script.Line.plain(m)); }
    /** A line of the script (the MC's thought, or Mama or Papa). */
    private void say(Script.Line l) { box.show(l); }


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
        if (spot.getId().equals("entrance") && after.frontOpen()) {   // the front door, once the call is over: leave, and the choice
            choice = new ChoiceBox("Leave the house?", "Leave the truth behind.", "Let the truth out.");
            return;
        }
        if (spot.getId().equals("presentkey_spot")) {                // the key that fell
            if (!after.keyTaken()) { inv.add(Items.PRESENT_KEY); after.onKeyTaken(); Sound.play("item_pickup"); }
            return;
        }
        if (spot.getId().equals("papa_safe")) {                      // the Present safe: the MC remembers the code; the papers, then the call
            inv.add(Items.DOCUMENT);
            ((PresentFathersOffice) world.getCurrent()).safeEmptied();
            Sound.play("safe_unlock");
            after.onDocument();
            return;
        }
        if (prologue.handles(spot.getId())) { say(prologue.use(spot.getId(), inv)); return; }   // the Present's spots
        if (spot.getId().equals("frag4_spot")) {                     // the emptied living room: the last piece of glass (it flies to the bag)
            if (!frag4Taken) { frag4Taken = true; say(Script.line("FRAG4")); }
            return;
        }
        if (spot.getId().equals("photo_frame")) { openView(PICTURE); return; }
        Interactions.Result res = rules.use(spot.getId(), inv.selected());
        say(res.message);
        Sound.play(res.sound);
        if (res.view != null) openView(res.view);
    }

    // ------------------------------------------------------------------ memory fragments
    /** Solving the mirror, the radio or the dots puzzle sends a fragment of glass to the bag (FragmentDelivery); the 3rd one starts the chase. */
    private void updateFragments(double dt) {
        int landed = delivery.update(dt, inv, mirror, radio, pegs, frag4Taken);
        if (landed == 0) return;
        say(Fragments.landed(landed));
        if (landed == THIRD_FRAGMENT) {                          // all three puzzles done: the shadow comes for the MC
            chaseArmed = true;
            Sound.play("frag3_drone");
            past.dismissRemnants();                              // and the parents fade away for good
        }
    }

    /** A fragment is waiting to fly or its animation is still playing (the landing flash too). */
    private boolean fragmentOnTheWay() { return delivery.onTheWay(); }

    /** Stand idle: no walking, no doors, no "press E" prompt. */
    private void freezePlayer() {
        player.step(0, 0, world.getCurrent());
        nearUse = null; hoverUse = null; nearDoor = null;
    }

    // ------------------------------------------------------------------ one frame
    /** One game tick (about 16 ms). Walking is per tick, like the original loop. */
    public void update(double dt, Input in) {
        clock += dt;
        if (opening && (box.idle() || !inPresent())) {                 // checked before E: the press that ends it never also opens a door
            opening = false;
            if (inPresent()) controls.show();                              // the opening scene is over: the controls come up
        }
        box.tick(dt);
        if (scenePlaying() && (in.tapAct() || in.clicked())) {            // a scene: E or a click finishes the line, then goes on
            if (prologue.whispering()) prologue.skipWhisper(); else box.skip();
        }
        updateSound();                                                // first: the returns below must not skip it
        if (controls.update(in)) { freezePlayer(); return; }              // the controls are up: the game waits for ENTER
        if (view == null && !scenePlaying()) banner.tick(dt);          // it only counts down while it can be seen
        goalLine.tick(dt);
        hints.tick(dt);
        in.origin(0, 0);
        if (choice != null) { updateChoice(dt, in); return; }              // the choice at the front door: nothing else moves
        if (DEBUG_SKIP && debugJump(in)) return;
        if (updatePrologue(dt)) return;
        if (openingPlays()) { freezePlayer(); return; }                  // the opening lines first (the objective banner waits too)
        tutorial.update(dt, new Tutorial.Now(scenePlaying() || view != null, chase.active() && chase.running(), in.run()));

        objectives.phase(prologue.inPresent() ? Objectives.Phase.PRESENT : chase.active() || chase.finished() ? Objectives.Phase.ENDGAME : Objectives.Phase.PAST);
        if (objectives.learn(facts()) || fragmentOnTheWay()) hints.progress();   // progress: no hint needed
        announceRoom();
        panel.setHere(world.getCurrent().getId());

        // the chase, that night's scenes and the boss take the controls while they run
        if (chaseArmed && !delivery.flying()) { chaseArmed = false; clues.skip(inv); chase.start(); }
        if (chase.active()) { updateChase(dt, in); return; }
        if (night.active()) { updateNight(dt); return; }
        if (boss.active()) { updateBoss(dt, in); return; }
        if (night.awake() && updateAfter(dt)) return;                        // the Present again: the key, the safe, the call
        EmptyLivingRoom hidden = emptyRoom();
        if (hidden != null) hidden.tick(dt);

        updateFragments(dt);
        clues.update(inv, objectives, world.getCurrent().getId(), box, view != null);
        updateBag(in);
        if (panel.notesOpen()) { if (in.tapBack()) panel.closeNotes(); return; }   // the notes are on top: they take the keys, not the puzzle under them
        if (view != null) { updateView(dt, in, hidden); return; }
        if (fragmentOnTheWay()) { freezePlayer(); return; }                 // the MC stands still until the glass has landed and its flash is over
        if (in.tapBack()) { if (inv.selected() != null) Sound.play("bag_putaway"); inv.deselect(); return; }
        if (in.tappedKey(KeyEvent.VK_B)) { if (world.goBack(player)) Sound.play("door_close"); return; }                          // DSA: stack of rooms
        if (in.tappedKey(KeyEvent.VK_T)) targetIndex = (targetIndex + 1) % world.roomIds().size();  // DSA: BFS target
        updateStuck(dt);
        updateWalking(in);
    }

    /** Free play with no progress: after STUCK_AFTER s the goal line shows the room's next hint, then the wait starts again. */
    private void updateStuck(double dt) {
        if (hints.waited(dt, objectives, world.getCurrent().getId())) Sound.play("prompt_tick");
    }

    /** What is true in the game now, for the objectives' steps (see GameFacts). */
    private EnumSet<Objectives.Fact> facts() { return GameFacts.of(past, inv, rules, water, safe, pegs, radio, mirror, picture); }

    /**
     * The goal line now: {main, sub}, or null when it should not show (a puzzle screen, the notebook, a scene, or the
     * "NEW OBJECTIVE" banner, which says the same thing for a moment). Main: the chase's or the boss's goal, or in the Past
     * the memory fragments so far; else the room's step. Sub (Past only): the room's current step, or a hint when stuck.
     */
    public String[] goal() {
        if (view != null || panel.notesOpen() || scenePlaying()) return null;
        if (chase.active()) return new String[]{chase.goal(), null};
        if (night.awake()) return new String[]{after.goal(), null};        // back in the Present: the safe, then the way out
        if (boss.active()) return new String[]{boss.goal(), null};
        if (banner.visible()) return null;
        String id = world.getCurrent().getId();
        Objectives.Step step = objectives.current(id);
        Objectives.Objective o = Objectives.of(id);
        if (inPresent() || chase.finished()) return new String[]{step == null ? null : step.text, null};
        String main = "Memory fragments " + delivery.book().delivered() + "/" + Fragments.TOTAL;
        if (o == null) return new String[]{main, null};
        String hint = hints.current(objectives, id);
        String clue = objectives.clue(id);
        String sub = hint != null ? hint + "  (Q: notebook)" : step != null ? o.room + ": " + step.text
                   : clue != null ? "Clue: " + clue : o.room + ": " + DONE_HERE;   // a finished room points on with its clue
        return new String[]{main, sub};
    }
    /** The goal line's words for a room with every step done and no clue. */
    public static final String DONE_HERE = "all done here";
    /** Where the MC's sprite (16x32, feet on the MC's box) is on the screen: the goal line steps aside when it would cover the MC. */
    public Rectangle playerOnScreen() {
        Rectangle b = player.getBounds();
        return new Rectangle(roomX() + b.x + b.width / 2 - 8, roomY() + b.y + b.height - 32, 16, 32);
    }
    /** The goal line's sub line is a hint now (it pulses). */
    public boolean hinting() { return hints.showing(); }

    /**
     * The music and the loops that should sound now, worked out fresh every frame from the state of the game, so a loop never outlives
     * its reason (an Esc, a door, a jump key). And a tiny tick when a "press E" prompt appears.
     */
    private void updateSound() {
        Sound.music(musicNow());
        if (view instanceof RadioView && !radio.isSolved()) Sound.loop("radio_static");
        if (nearDoor != null && nearDoor.whispers() || nearUse != null && rules.shadowed(nearUse.getId())) Sound.loop("shadow_whisper");
        if (delivery.hanging()) Sound.loop("frag_shimmer");
        if (night.sirenOn()) Sound.loop("siren");                           // the black after the call: only the sirens
        if (chase.shadowNear(player, world.getCurrent())) Sound.loop("chase_heartbeat");
        Sound.endFrame();
        String p = view == null ? prompt() : null;
        if (p != null && lastPrompt == null) Sound.play("prompt_tick");
        lastPrompt = p;
    }

    /** The music for where the story is: the quiet Present, the darkening, the Past, the chase, the emptied living room, the boss, that night, the Present again. */
    private String musicNow() {
        if (prologue.inPresent()) return prologue.blackingOut() ? null : prologue.remembered() > 0 ? "music/darkening" : "music/present_room";
        if (night.active()) return null;                                    // that night: no music, only what is heard in the room
        if (night.awake()) return "music/present_room";
        if (boss.active()) return boss.won() ? "music/ending" : BOSS_MUSIC[Math.min(boss.phase(), BOSS_MUSIC.length - 1)];
        if (chase.active()) return "music/chase";
        if (world.getCurrent().getId().equals(EmptyLivingRoom.ID)) return "music/hidden_room";
        return "music/past";
    }

    /** One tick of walking; a footstep sounds when a foot comes down and the MC really moved (not while the MC pushes against a wall). */
    private void walk(int dx, int dy, Room room, String stepSound) { walk(dx, dy, room, stepSound, Player.SPEED); }

    private void walk(int dx, int dy, Room room, String stepSound, double speed) {
        int x = player.getX(), y = player.getY();
        player.step(dx, dy, room, speed);
        if ((player.getX() != x || player.getY() != y) && player.footDown()) Sound.play(stepSound);
    }

    /** F9 / F10 / F11 / F12 jump to the chase / emptied living room / boss / the Present after waking. True if one was pressed. */
    private boolean debugJump(Input in) {
        if (in.tappedKey(KeyEvent.VK_F12)) jump(4);
        else if (in.tappedKey(KeyEvent.VK_F9)) jump(1);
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
    private void updateView(double dt, Input in, EmptyLivingRoom hidden) {
        in.origin(Screen.PAGE_X, Screen.PAGE_Y);
        if (view.takesBagDrops()) view.bagHold(panel.dragItem(inv), in.mx(), in.my());
        view.update(dt, in);
        in.origin(0, 0);
        if (!view.done()) return;
        view = view instanceof PaperView ? parentView : null; parentView = null;
        if (picture.solved() && hidden != null && !hidden.frontDoorOpen()) {    // the photo is whole: the front door opens
            hidden.openFrontDoor(BossFight.START_X, BossFight.START_Y);
            Sound.play("door_open");
            say(Script.line("BOSS_DOOR"));                               // the way to the boss
        }
    }

    /** Walk, go through an open door, find what is near, and use it on E or a click. */
    private void updateWalking(Input in) {
        Room room = world.getCurrent();
        int[] d = direction(in);
        int dx = d[0], dy = d[1];
        walk(dx, dy, room, inPresent() ? "step_present" : "step_wood");
        room.updateRemnants(player.getBounds());                            // the parents fade away when the MC comes near

        // an open door is walked through; a locked one is a wall until the key has been used on it
        Door door = room.doorTouching(player.getBounds());
        if (door != null && !door.isLocked() && (dx != 0 || dy != 0)) {
            world.travel(door, player); nearUse = null; nearDoor = null;
            Sound.play("door_open");
            if (world.getCurrent().getId().equals(TangledRoom.ID)) boss.start(player);   // through the front door of the emptied living room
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
        nearUse = null;
        for (Hotspot h : room.hotspotsNear(feet)) if (usable(h.getId())) { nearUse = h; break; }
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
        if (id.equals("presentkey_spot")) return after.keyLanded();
        if (id.equals("papa_safe")) return !after.documentTaken();
        return rules.available(id) && prologue.available(id);
    }

    /** The first time the MC comes into a room: show its objective (top left). Once only; not during the chase. */
    private void announceRoom() {
        if (chase.active()) return;
        Objectives.Objective o = objectives.firstVisit(world.getCurrent().getId());
        if (o == null) return;
        Objectives.Step now = objectives.current(o.id);
        banner.show(o.room, now != null ? now.text : o.title());
        Sound.play("objective_chime");
        panel.notesUpdated();                                            // the objective is now in the notebook
    }

    private EmptyLivingRoom emptyRoom() { return (EmptyLivingRoom) past.getRoom(EmptyLivingRoom.ID); }
    private PresentLivingRoom presentRoom() { return (PresentLivingRoom) present.getRoom(PresentLivingRoom.ID); }

    /** The Present after waking: the key falls, the papers, the call. True while the call has the controls. */
    private boolean updateAfter(double dt) {
        after.update(dt, true, box.idle());
        if (after.takeDropped()) presentRoom().openOfficeDoor();               // the key falls: the office doorway becomes a door
        List<Script.Line> lines = after.takeLines();
        if (lines != null) box.show(lines);
        if (!after.playing()) return false;
        takeControls();
        freezePlayer();
        return true;
    }

    /** The choice at the front door is open: it takes the keys. */
    private void updateChoice(double dt, Input in) {
        freezePlayer();
        int r = choice.update(dt, in);
        if (r == ChoiceBox.CANCEL) choice = null;
        else if (r >= 0) {
            ending = r == 0 ? Ending.Kind.LEAVE_IT : Ending.Kind.LEAK_IT;
            choice = null;
            Sound.play("door_open");
        }
    }

    // ------------------------------------------------------------------ the chase and the boss
    /** The chase: walking and Shift to sprint (no E, no bag); every door goes through Chase.travel, which decides where it leads. */
    private void updateChase(double dt, Input in) {
        takeControls();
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
            if (chase.takeEscaped()) night.playKnock(past, player);        // the chase is over: that night, the knock
        }
    }

    /** That night's scenes: the controls are taken; the world switches while the screen is black. */
    private void updateNight(double dt) {
        takeControls();
        night.update(dt, player, world.getCurrent(), box.idle());
        List<Script.Line> lines = night.takeLines();
        if (lines != null) box.show(lines);
        if (night.takeGoToEmpty()) world.enterAt(EmptyLivingRoom.ID, player, EmptyLivingRoom.ARRIVE_X, EmptyLivingRoom.ARRIVE_Y);
        if (night.takeGoToPresent()) {                                      // back in the Present, lying where the MC fell
            world = present;
            world.enterAt(PresentLivingRoom.ID, player, ThatNight.WAKE_X, ThatNight.WAKE_Y);
            prologue.backHome();
        }
    }

    /** The arrow keys / WASD as {dx, dy}, each -1, 0 or 1. */
    private static int[] direction(Input in) {
        return new int[]{(in.right() ? 1 : 0) - (in.left() ? 1 : 0), (in.down() ? 1 : 0) - (in.up() ? 1 : 0)};
    }

    /** Forget any open screen and any spot the player was next to. */
    private void clearFocus() { view = null; parentView = null; nearUse = null; hoverUse = null; nearDoor = null; }
    /** A scene or a fight takes over: forget any open screen, the selected item and the open notebook. */
    private void takeControls() { clearFocus(); inv.deselect(); if (panel.notesOpen()) panel.closeNotes(); }

    /** The boss fight: walking, and E to pick up / give back the memories. */
    private void updateBoss(double dt, Input in) {
        clearFocus();
        boss.update(dt, player, world.getCurrent());
        say(boss.takeMessage());
        List<Script.Line> talk = boss.takeTalk();
        if (talk != null) { box.show(talk); shadowSpoke = true; }
        if (shadowSpoke && boss.ended() && box.idle()) {                     // the shadow has told it all: what came after the shot
            boss.close();
            night.playAfter(past, player);
            return;
        }
        if (boss.playing()) return;
        int[] d = direction(in);
        if (boss.mayStep()) walk(d[0], d[1], world.getCurrent(), "step_run");       // carrying a memory makes the MC slower
        if (in.tapAct()) say(boss.use(player));
    }

    /** Test shortcuts (DEBUG_SKIP): 1 = the chase, 2 = the emptied living room, 3 = the boss, 4 = the Present after waking. */
    private void jump(int to) {
        toEndgame();
        if (to == 1) { chase.start(); return; }
        chase.skip(past);
        if (to == 4) wakeHome();
        else if (to == 2) world.enterAt(EmptyLivingRoom.ID, player, EmptyLivingRoom.ARRIVE_X, EmptyLivingRoom.ARRIVE_Y);
        else { photoWhole(); enterBoss(0); }
    }

    /** The Past after the three puzzles: every door open, the parents gone, the three fragments in the bag (the jumps and the late save points). */
    private void toEndgame() {
        opening = false;                                                         // a jump or a continue never shows the controls
        prologue.skip(player);
        world = past;
        view = null; parentView = null; delivery.clear(); chaseArmed = false;
        if (panel.notesOpen()) panel.closeNotes();
        for (Door d : past.getRoom(LivingRoom.ID).getDoors()) d.unlock();       // the office, and the two shadowed doors
        past.dismissRemnants();
        for (int i = 0; i < 3; i++) if (!inv.has(Fragments.ITEMS[i].id) && !picture.isPlaced(i)) inv.add(Fragments.item(i, delivery.book().nextNumber()));
        clues.skip(inv);
    }
    /** The Present again, just woken: the key is about to fall. */
    private void wakeHome() {
        night.skipToAwake();
        for (int i = 0; i < 4; i++) inv.remove(Fragments.ITEMS[i].id);        // the glass stays behind in the Past: nothing of it comes home
        delivery.clear();
        world = present;
        world.enterAt(PresentLivingRoom.ID, player, ThatNight.WAKE_X, ThatNight.WAKE_Y);
        prologue.backHome();
    }
    /** The 4th fragment found and the photo whole: the front door of the emptied living room is open. */
    private void photoWhole() {
        picture.solveAll();
        for (int i = 0; i < 4; i++) inv.remove(Fragments.ITEMS[i].id);
        frag4Taken = true;
        emptyRoom().openFrontDoor(BossFight.START_X, BossFight.START_Y);
    }
    /** Into the boss room, the memories before `phase` already given back. */
    private void enterBoss(int phase) {
        world.enterAt(TangledRoom.ID, player, BossFight.START_X, BossFight.START_Y);
        boss.startAt(phase, player);
    }

    // ------------------------------------------------------------------ save points
    /** The line shown when a game is continued (it replaces the opening line). */
    public static final String CONTINUED = "Continued from the last save point.";

    /**
     * The save point for where the story is now, or null when this is no moment to save: before the Past, or while a puzzle screen,
     * a scene, the front door's choice or a flying fragment is on screen (a save is only ever made at a calm moment).
     */
    public SaveGame savePoint() {
        if (view != null || choice != null || ending != null || scenePlaying() || fragmentOnTheWay() || chaseArmed || night.active()) return null;
        SaveGame.Stage stage;
        if (night.awake()) stage = SaveGame.Stage.HOME;
        else if (boss.active()) {
            if (boss.won()) return null;
            stage = SaveGame.Stage.values()[SaveGame.Stage.BOSS_1.ordinal() + boss.phase()];
        } else if (chase.active()) {
            if (!chase.running()) return null;
            stage = SaveGame.Stage.values()[SaveGame.Stage.CHASE_1.ordinal() + Math.min(chase.round(), 3) - 1];
        } else if (chase.finished()) stage = SaveGame.Stage.EMPTY_ROOM;
        else if (prologue.inPresent() || world != past) return null;
        else if (objectives.reached(Objectives.Fact.VAULT_SOLVED) || pegs.solved()) return null;   // the chase is about to start: its first round is the next save
        else stage = SaveGame.Stage.PAST;
        String room = stage == SaveGame.Stage.PAST ? world.getCurrent().getId() : null;
        return new SaveGame(stage, objectives.reached(), objectives.announced(), room, player.getX(), player.getY());
    }

    /**
     * Continue: a new game is played forward to the save point, through the same rules the player uses (the radio is tuned, the
     * fragment is used on the doors, the water is poured ...), so the bag, the doors and the puzzles always agree with each other.
     * The opening line is replaced by CONTINUED.
     */
    public void restore(SaveGame s) {
        opening = false;
        box.show(Script.Line.plain(CONTINUED));
        objectives.announced(s.rooms);
        if (s.stage == SaveGame.Stage.PAST) { restorePast(s); return; }
        toEndgame();
        switch (s.stage) {
            case CHASE_1: case CHASE_2: case CHASE_3:
                chase.resume(s.stage.ordinal() - SaveGame.Stage.CHASE_1.ordinal() + 1, player, past);
                break;
            case EMPTY_ROOM:
                chase.skip(past);
                if (s.facts.contains(Objectives.Fact.FRAME_WHOLE)) photoWhole();
                world.enterAt(EmptyLivingRoom.ID, player, EmptyLivingRoom.ARRIVE_X, EmptyLivingRoom.ARRIVE_Y);
                break;
            case BOSS_1: case BOSS_2: case BOSS_3:
                chase.skip(past); photoWhole(); enterBoss(s.stage.ordinal() - SaveGame.Stage.BOSS_1.ordinal());
                break;
            default:                                                          // HOME
                chase.skip(past); wakeHome();
                break;
        }
        objectives.learn(s.facts);
    }

    /** The Past: the steps done are played again (PastReplay), then the MC stands where they were. */
    private void restorePast(SaveGame s) {
        opening = false;                                                         // a jump or a continue never shows the controls
        prologue.skip(player);
        world = past;
        replay.replay(s);
        clues.skip(inv);
        objectives.learn(s.facts);
        replay.place(s);
    }

    // ------------------------------------------------------------------ drawing
    /** In ROOM coordinates, with front = false before the player and front = true after: the childhood things (Present),
     *  the chase (the shadow, the glowing door, falling furniture) and the boss fight. */
    public void drawThings(Graphics2D g, int feetY, boolean front) {
        prologue.drawThings(g, feetY, front);
        chase.draw(g, world.getCurrent(), feetY, front);
        if (world.getCurrent().getId().equals(TangledRoom.ID)) boss.draw(g, feetY, front, player);
        if (front) night.draw(g, world.getCurrent());                       // Papa and the stranger, over the room's depth layer
    }

    /** Drawn in ROOM coordinates, over everything: in the chase, the room goes dark around a small pool of light. */
    public void drawLantern(Graphics2D g) { chase.drawLantern(g, world.getCurrent(), player); }

    /** Drawn in ROOM coordinates, after the player: the items lying around (once the mirror has called for them), then a small marker over the thing that can be used. */
    public void drawWorldOverlay(Graphics2D g) {
        if (view != null) return;
        if (world == present) after.drawKey(g, clock);                  // the key falling in the living room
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
        box.draw(vg, scenePlaying());
        if (choice != null) choice.draw(vg);                                // the choice at the front door
        prologue.drawWhisper(vg);                                           // the voice in the dark after the MC passes out (over the black)
        drawObjective(vg);
        boss.drawHud(vg);
        chase.drawHud(vg);
        String[] goal = goal();
        goalLine.draw(vg, goal == null ? null : goal[0], goal == null ? null : goal[1], hinting(), playerOnScreen(), !chase.active() && !boss.active());   // top left in the Past (the bag's tags are on the right), top right in the chase and the boss (their hearts are on the left)

        if (panel.notesOpen()) panel.renderNotes(vg);
        if (view == null && !scenePlaying()) tutorial.draw(vg);              // the control card (above the notebook: it teaches its keys)
        controls.draw(vg);                                                    // over everything in the play area
        vg.dispose();
        g.setFont(Fx.SMALL);
        if (openingPlays()) panel.renderHidden(g);                          // the opening scene at the start: no bag, book or tags yet
        else panel.render(g, inv, in, view == null && !chase.active() && !boss.active());   // no tags or item names over a fight (its goal is top right)
        delivery.render(g);                       // on top of everything, even the bag it flies into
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
