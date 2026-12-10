package game.engine;

import game.entity.Player;
import game.items.Fragments;
import game.items.Inventory;
import game.items.Item;
import game.media.Sound;
import game.puzzle.Interactions;
import game.puzzle.MirrorPuzzle;
import game.puzzle.SafePuzzle;
import game.puzzle.WaterPuzzle;
import game.puzzle.dots.PegPuzzle;
import game.puzzle.radio.Radio;
import game.rooms.Kitchen;
import game.rooms.TangledRoom;
import game.save.Progress;
import game.story.Objectives;
import game.story.Part;
import game.story.Scene;
import game.story.Script;
import game.story.Stage;
import game.story.Story;
import game.story.StoryScenes;
import game.ui.Icons;
import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import game.ui.fx.ShadowVeil;
import game.ui.hud.ControlsCard;
import game.ui.hud.DialogueBox;
import game.ui.hud.GoalLine;
import game.ui.hud.InventoryPanel;
import game.ui.hud.ObjectiveBanner;
import game.ui.views.MirrorView;
import game.ui.views.PaintingView;
import game.ui.views.PaperView;
import game.ui.views.PegPuzzleView;
import game.ui.views.RadioView;
import game.ui.views.SafeView;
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
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.EnumSet;
import java.util.List;
import java.util.Properties;

/**
 * Everything that happens while playing: walking, doors, the bag and the puzzles.
 * COMPOSITION: a Session HAS a World, a Player, an Inventory, the puzzles and the rules that tie them together.
 *
 * Items are never used automatically: select one, then press E on the thing it is for (rules in puzzle/Interactions).
 * On its own it is the puzzle house: the controls card, then free play. tellStory() adds the story over it: the introduction, a
 * memory after each puzzle, the chase, the final encounter and the ending. While a Scene runs it has the game to itself.
 */
public final class Session {
    /** Where the MC starts: just inside the front door of the living room. */
    public static final int START_X = 155, START_Y = 174;

    private final World world;                // the house
    private final Objectives objectives = new Objectives();   // what to do in each room (announced once; then it is in the notebook: a bookmark per room)
    private final ObjectiveBanner banner = new ObjectiveBanner();   // the "NEW OBJECTIVE" notice (top left)
    private final GoalLine goalLine = new GoalLine();               // what to do now, the whole game (top right)
    private final HintTimer hints = new HintTimer();           // free play with no progress, and the hints that then take turns
    private final Player player = new Player(START_X, START_Y);
    private final Inventory inv = new Inventory();
    private final WaterPuzzle water = new WaterPuzzle();
    private final SafePuzzle safe = new SafePuzzle();
    private final PegPuzzle pegs = new PegPuzzle();
    private final Radio radio = new Radio();
    private final MirrorPuzzle mirror = new MirrorPuzzle();
    private final Interactions rules = new Interactions(inv, water, safe, pegs, mirror);
    private final InventoryPanel panel = new InventoryPanel(objectives);
    private View view, parentView;            // parentView: the screen a paper was opened over (the keypad), shown again afterwards
    private Hotspot nearUse, hoverUse;
    private Door nearDoor;                    // a LOCKED door the player is next to
    private final FragmentDelivery delivery = new FragmentDelivery();   // the glass pieces earned, waiting to fly and flying to the bag
    private final DialogueBox box = new DialogueBox();   // every line on screen: the MC's thoughts and game messages
    private final ControlsCard controls = new ControlsCard();   // all the controls, over the game at the start, until ENTER
    private double clock;
    private double keyFell = -1;                // when the office key fell onto its kitchen chair (clock s), or -1
    private boolean keyLanded = true;           // its clink has been heard
    private static final double KEY_FALL = 0.42, KEY_BOUNCE = 0.22;   // seconds the key falls, then bounces once on the seat
    private static final int KEY_DROP = 18;     // how far above the seat it falls from (px)
    private final ClueTracker clues = new ClueTracker();      // the riddles that come with new items, noted in the notebook
    private final Progress progress;          // writes all of this into a save slot, and reads it back
    private String lastPrompt;                // the prompt shown last frame (a tick sounds when one appears)
    private final Stage stage;                // what a scene may act on
    private Story story;                      // the memories the puzzles bring (null: the puzzle house alone)
    private Scene scene;                      // the part of the story on now, or null while the player explores
    private boolean lookHint, restart;        // "[E] Look around" until the first E; the story is over and a new game was asked for
    private boolean talking;                  // the answer to something the MC used is on screen: the MC stays put

    public Session(World world) {
        this.world = world;
        this.stage = new Stage(world, player, box);
        this.progress = new Progress(world, player, inv, rules, radio, mirror, water, safe, pegs, delivery, objectives, clues);
        player.face(Direction.NORTH);                                    // the MC has just come in, facing into the room
        controls.show();
    }

    /** The whole game: the introduction first, then the house, with the story along the way. */
    public void tellStory() {
        story = new Story();
        world.addRoom(new TangledRoom());                                 // where the final encounter happens
        controls.hide();                                                  // it comes up after the introduction
        player.moveTo(StoryScenes.STOP_X, StoryScenes.STOP_Y);           // where the walk-in ends and the player takes over
        player.face(Direction.SOUTH);
        scene = StoryScenes.intro();
    }

    /** The part of the story on now, or null. */
    public boolean restartWanted() { return restart; }
    /** The room on screen: the player's, unless a scene shows another. */
    public Room shownRoom() { return scene != null && scene.room() != null ? scene.room() : world.getCurrent(); }
    public boolean showsPlayer() { return scene == null || scene.showsPlayer(); }
    public boolean showsRemnants() { return scene == null || scene.showsRemnants(); }
    public int darkness() { return scene == null ? 0 : scene.darkness(); }
    public int flash() { return scene == null ? 0 : scene.flash(); }
    public Color flashColor() { return scene == null ? Color.WHITE : scene.flashColor(); }
    /** A scene has taken the room away: only its people are drawn, in the dark. */
    public boolean inVoid() { return scene != null && scene.inVoid(); }
    public int shakeX() { return scene == null ? 0 : scene.shakeX(); }
    public int shakeY() { return scene == null ? 0 : scene.shakeY(); }
    public int dream() { return scene == null ? 0 : scene.dream(); }
    /** How blurred the picture is, 0..1 (a cutscene's eyes that will not focus). */
    public double blur() { return scene == null ? 0 : scene.blur(); }
    /** Seconds since a cutscene's picture began to break like a mirror, or -1. */
    public double shatter() { return scene == null ? -1 : scene.shatter(); }
    /** How close a cutscene's camera is (1: the whole picture), and the place in the room it is on. */
    public double zoom() { return scene == null ? 1 : scene.zoom(); }
    public java.awt.Point focus() { return scene == null ? null : scene.focus(); }
    /** The room on screen is in the faded Past, so the dream atmosphere lies over it. */
    public boolean pastAura() { return shownRoom().faded(); }

    public Player player() { return player; }

    /** Where the room is drawn inside the fixed play area (smaller rooms are centred). */
    public int roomX() { return (Screen.VIEW_W - shownRoom().getWidth()) / 2; }
    public int roomY() { return (Screen.VIEW_H - shownRoom().getHeight()) / 2; }

    // ------------------------------------------------------------------ rules -> screens
    /** A game message (no speaker). */
    private void say(String m) { if (m != null) box.show(Script.Line.plain(m)); }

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
            default: break;
        }
    }

    private void use(Hotspot spot) {
        Interactions.Result res = rules.use(spot.getId(), inv.selected());
        say(res.message);
        holdStill();
        Sound.play(res.sound);
        if (res.view != null) openView(res.view);
    }

    /** The MC has just used something: if there is an answer on screen, the MC stays put until it has been read. */
    private void holdStill() { talking = !box.idle(); }

    /** Standing there reading the answer: E or a click finishes it, then goes on. False once there is nothing left to read. */
    private boolean listening(Input in) {
        talking = talking && !box.idle();
        if (!talking) return false;
        if (in.tapAct() || in.clicked()) box.skip();
        freezePlayer();
        return true;
    }

    // ------------------------------------------------------------------ memory fragments
    /** Solving the mirror, the radio or the dots puzzle sends a fragment of glass to the bag (FragmentDelivery). */
    private void updateFragments(double dt) {
        int landed = delivery.update(dt, inv, mirror, radio, pegs);
        if (landed != 0) say(Fragments.landed(landed));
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
        box.tick(dt);
        if (view == null) banner.tick(dt);                              // it only counts down while it can be seen
        updateSound();                                                  // first: the returns below must not skip it
        if (scene != null) { updateScene(dt, in); return; }
        if (controls.update(in)) { freezePlayer(); return; }              // the controls are up: the game waits for ENTER
        goalLine.tick(dt);
        hints.tick(dt);
        in.origin(0, 0);

        if (objectives.learn(facts()) || fragmentOnTheWay()) hints.progress();   // progress: no hint needed
        announceRoom();
        panel.setHere(world.getCurrent().getId());

        if (story != null && story.played(Story.KEY) && water.solved() && !water.keyTaken() && water.keyChair() < 0) dropKey();
        if (!keyLanded && clock - keyFell >= KEY_FALL) { keyLanded = true; Sound.play("key_drop"); }
        if (story != null) {                                            // a puzzle just solved may bring a memory
            Scene due = story.update(dt, radio.isSolved(), mirror.solved(), water.solved(),
                    pegs.solved());                                             // the node puzzle: its glass comes out of the memory, at Tatay's drawer
            if (due != null) { scene = due; box.clear(); return; }          // a message left over would sit over the memory
            if (story.waiting()) {                                          // a puzzle's screen stays alive: it is seen giving in
                if (view != null) updateView(dt, in); else freezePlayer();
                return;
            }
        }
        updateFragments(dt);
        clues.update(inv, objectives, world.getCurrent().getId());
        updateBag(in);
        if (panel.notesOpen()) { if (in.tapBack()) panel.closeNotes(); return; }   // the notes are on top: they take the keys, not the puzzle under them
        if (view != null) { updateView(dt, in); return; }
        if (fragmentOnTheWay()) { freezePlayer(); return; }                 // the MC stands still until the glass has landed and its flash is over
        if (listening(in)) return;                                          // ... and while the answer to what was used is on screen
        if (in.tapBack()) { if (inv.selected() != null) Sound.play("bag_putaway"); inv.deselect(); return; }
        if (in.tappedKey(KeyEvent.VK_B)) { if (world.goBack(player)) Sound.play("door_close"); return; }                          // DSA: stack of rooms
        updateStuck(dt);
        updateWalking(in);
    }

    /** A scene has the game: no bag, no puzzle screen, no doors. It says when it is over, and what follows. */
    private void updateScene(double dt, Input in) {
        view = null; parentView = null; nearUse = null; hoverUse = null; nearDoor = null;
        talking = false;
        inv.deselect();
        if (panel.notesOpen()) panel.closeNotes();
        goalLine.tick(dt);
        in.origin(0, 0);
        scene.update(dt, stage, in);
        int piece = scene.takeFragment();
        if (piece >= 0) delivery.give(piece);
        for (int k = 0; k < Fragments.TOTAL; k++) if (scene.fragmentUsed(k)) inv.remove(Fragments.ITEMS[k].id);
        if (delivery.onTheWay()) updateFragments(dt);
        if (scene.restartWanted()) restart = true;
        if (!scene.done()) return;
        boolean card = scene.thenControls();
        scene = scene.next();                                             // POLYMORPHISM: each scene knows what follows it
        if (scene == null && card) { controls.show(); lookHint = true; }
    }

    /**
     * After the argument (the memory the water puzzle brings), the office key falls onto the kitchen chair nearest the MC. A game
     * loaded from before the key fell drops it the same way; one loaded outside the kitchen just has it on the north chair.
     */
    private void dropKey() {
        boolean here = world.getCurrent().getId().equals(Kitchen.ID);
        water.dropKey(here ? nearestChair() : 0);
        if (here) { keyFell = clock; keyLanded = false; }
    }

    /** The kitchen chair (Kitchen.CHAIRS) whose middle is nearest the MC's feet. */
    private int nearestChair() {
        Rectangle feet = player.getBounds();
        int best = 0;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < Kitchen.CHAIRS.length; i++) {
            int[] c = Kitchen.CHAIRS[i];
            double d = Math.hypot(c[0] + c[2] / 2.0 - feet.getCenterX(), c[1] + c[3] / 2.0 - feet.getCenterY());
            if (d < bestDist) { bestDist = d; best = i; }
        }
        return best;
    }

    /** How far above its seat the falling key is drawn now (px): it drops, then bounces once. 0 once it lies still. */
    private int keyLift() {
        if (keyFell < 0) return 0;
        double s = clock - keyFell;
        if (s < KEY_FALL) { double u = s / KEY_FALL; return (int) Math.round(KEY_DROP * (1 - u * u)); }   // falling faster and faster
        double v = (s - KEY_FALL) / KEY_BOUNCE;
        return v < 1 ? (int) Math.round(3 * Math.sin(Math.PI * v)) : 0;
    }

    /** Past the house: every door open, every memory seen, and this scene on. */
    private void jumpTo(Scene to) {
        for (String id : world.roomIds()) for (Door d : world.getRoom(id).getDoors()) d.unlock();
        world.setPast(true);
        story.skipAll();
        controls.hide();
        player.setPose(null);
        scene = to;
    }

    // ------------------------------------------------------------------ pause and save
    /** False while a cutscene plays: it is watched through. Walking about and the parts the player plays can be paused. */
    public boolean canPause() { return scene == null || scene.playable(); }

    /** True when Esc has something to close here (the notebook, a puzzle screen, the held item), so it must not pause. */
    public boolean usesEsc() {
        if (scene != null || controls.active()) return false;
        if (panel.notesOpen() || view != null) return true;
        return inv.selected() != null && !fragmentOnTheWay() && !(talking && !box.idle());
    }

    /** Where the game is now, as the entries of a save slot (SaveSlots writes them). */
    public Properties savePoint() {
        Part part = scene == null ? Part.HOUSE : scene.part();
        Properties p = new Properties();
        p.setProperty("part", part.name());
        p.setProperty("stage", String.valueOf(scene == null ? 0 : scene.checkpoint()));
        progress.write(p);
        p.setProperty("fragments.delivered", String.valueOf(part.compareTo(Part.HOUSE) > 0 ? part.fragmentsFound() : fragmentsInBag()));
        List<String> seen = new java.util.ArrayList<>();
        for (int i = 0; story != null && i < story.count(); i++) {
            boolean onNow = scene != null && part == Part.HOUSE && story.latest() == i;   // saved during it: it plays again
            if (story.played(i) && !onNow) seen.add(String.valueOf(i));
        }
        p.setProperty("memories", String.join(",", seen));
        return p;
    }

    private int fragmentsInBag() {
        int n = 0;
        for (Item it : inv.items()) if (Fragments.indexOf(it.id) >= 0) n++;
        return n;
    }

    /** Loads a save into this new game (the story has been started: tellStory). */
    public void restore(Properties p) {
        Part part = Part.valueOf(p.getProperty("part"));
        if (part == Part.INTRO) return;                                 // a new game starts there anyway
        if (part == Part.HOUSE) {
            world.setPast(true);
            controls.hide();
            player.setPose(null);
            scene = null;
            progress.readHouse(p);
            for (String i : Progress.list(p, "memories")) story.markPlayed(Integer.parseInt(i));
        } else {
            jumpTo(part.resume(Integer.parseInt(p.getProperty("stage", "0"))));
            progress.readLater(p, part);
        }
    }

    /** Free play with no progress: after STUCK_AFTER s the goal line shows the room's next hint, then the wait starts again. */
    private void updateStuck(double dt) {
        if (hints.waited(dt, objectives, world.getCurrent().getId())) Sound.play("prompt_tick");
    }

    /** What is true in the house now, for the objectives' steps (see GameFacts). */
    private EnumSet<Objectives.Fact> facts() { return GameFacts.of(world, inv, rules, water, safe, pegs, radio, mirror); }

    /**
     * The goal line now: {main, sub}, or null when it should not show (a puzzle screen, the notebook, or the "NEW OBJECTIVE"
     * banner, which says the same thing for a moment). Main: the memory fragments so far. Sub: the room's current step, or a hint when stuck.
     */
    public String[] goal() {
        if (scene != null) return scene.goal();
        if (view != null || panel.notesOpen() || banner.visible()) return null;
        String id = world.getCurrent().getId();
        Objectives.Step step = objectives.current(id);
        Objectives.Objective o = Objectives.of(id);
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
     * its reason (an Esc, a door). And a tiny tick when a "press E" prompt appears.
     */
    private void updateSound() {
        if (scene != null) {
            Sound.music(scene.music());
            scene.loops(stage);
            if (delivery.hanging()) Sound.loop("frag_shimmer");
            Sound.endFrame();
            lastPrompt = null;
            return;
        }
        Sound.music("music/past");
        if (view instanceof RadioView && !radio.isSolved()) Sound.loop("radio_static");
        if (nearDoor != null && nearDoor.whispers() || nearUse != null && rules.shadowed(nearUse.getId())) Sound.loop("shadow_whisper");
        if (delivery.hanging()) Sound.loop("frag_shimmer");
        Sound.endFrame();
        String p = view == null ? prompt() : null;
        if (p != null && lastPrompt == null) Sound.play("prompt_tick");
        lastPrompt = p;
    }

    /** One tick of walking; a footstep sounds when a foot comes down and the MC really moved (not while the MC pushes against a wall). */
    private void walk(int dx, int dy, Room room, String stepSound) {
        int x = player.getX(), y = player.getY();
        player.step(dx, dy, room, Player.SPEED);
        if ((player.getX() != x || player.getY() != y) && player.footDown()) Sound.play(stepSound);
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

    /** A puzzle screen is open: it gets the keys. */
    private void updateView(double dt, Input in) {
        in.origin(Screen.PAGE_X, Screen.PAGE_Y);
        if (view.takesBagDrops()) view.bagHold(panel.dragItem(inv), in.mx(), in.my());
        view.update(dt, in);
        in.origin(0, 0);
        if (!view.done()) return;
        view = view instanceof PaperView ? parentView : null; parentView = null;
    }

    /** Walk, go through an open door, find what is near, and use it on E or a click. */
    private void updateWalking(Input in) {
        Room room = world.getCurrent();
        int dx = (in.right() ? 1 : 0) - (in.left() ? 1 : 0), dy = (in.down() ? 1 : 0) - (in.up() ? 1 : 0);
        walk(dx, dy, room, "step_wood");
        room.updateRemnants(player.getBounds());                            // the faint memories fade when the MC comes near

        // an open door is walked through; a locked one is a wall until the key has been used on it
        Door door = room.doorTouching(player.getBounds());
        if (door != null && !door.isLocked() && (dx != 0 || dy != 0)) {
            world.travel(door, player); nearUse = null; nearDoor = null;
            Sound.play("door_open");
            return;
        }

        findNearThings(room, in);
        if (in.clicked() && hoverUse != null) { use(hoverUse); return; }
        if (!in.tapAct()) return;
        boolean look = lookHint && nearDoor == null && nearUse == null;
        lookHint = false;
        if (look) { say(room.describe()); holdStill(); return; }
        if (nearDoor != null) { Interactions.Result r = rules.door(nearDoor, inv.selected()); say(r.message); holdStill(); Sound.play(r.sound); }
        else if (nearUse != null) use(nearUse);
    }

    /** Sets nearUse / nearDoor (the closer one wins) and hoverUse (a clickable thing under the mouse). */
    private void findNearThings(Room room, Input in) {
        Rectangle feet = player.getBounds();
        // a pickup is only offered while its item is lying there; a childhood thing only until it has been looked at
        nearUse = null;
        for (Hotspot h : room.hotspotsNear(feet)) {
            if (!rules.available(h.getId())) continue;
            if (nearUse == null) nearUse = h;
            if (h.getId().startsWith(Kitchen.KEY_SPOT)) { nearUse = h; break; }   // the fallen key comes before the table it lies by
        }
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

    /** The first time the MC comes into a room: show its objective (top left). Once only. */
    private void announceRoom() {
        Objectives.Objective o = objectives.firstVisit(world.getCurrent().getId());
        if (o == null) return;
        Objectives.Step now = objectives.current(o.id);
        banner.show(o.room, now != null ? now.text : o.title());
        Sound.play("objective_chime");
        panel.notesUpdated();                                            // the objective is now in the notebook
    }

    // ------------------------------------------------------------------ drawing
    /** Drawn in ROOM coordinates, after the player: the items lying around (once the mirror has called for them), then a small marker over the thing that can be used. */
    public void drawWorldOverlay(Graphics2D g) {
        if (view != null) return;
        if (!inVoid()) for (Object[] prop : shownRoom().getProps()) g.drawImage(Icons.img((String) prop[0]), (Integer) prop[1], (Integer) prop[2], null);
        if (scene != null) { scene.drawOver(g, stage); return; }
        long now = System.currentTimeMillis();
        for (Hotspot p : world.getCurrent().getHotspots()) {            // a shadow over a spot (the kitchen table) lies over its props
            Rectangle a = p.getShadow();
            if (a == null || !rules.hasShadow(p.getId())) continue;
            double scream = ShadowVeil.progress(rules.shadowLiftedAt(p.getId()), now);   // 0 while it holds; once driven off it screams and is gone
            if (scream < 1) ShadowVeil.over(g, a, now / 1000.0, scream);
        }
        for (Hotspot p : world.getCurrent().getHotspots()) {
            if (!p.isPickup() || !rules.available(p.getId())) continue;
            BufferedImage spr = Icons.img(p.getSprite());
            int lift = p.getId().startsWith(Kitchen.KEY_SPOT) ? keyLift() : 0;   // the key, still falling onto its chair
            g.drawImage(spr, p.getSpriteX(), p.getSpriteY() - lift, null);
            if (lift == 0) Fx.glint(g, p.getSpriteX(), p.getSpriteY(), spr.getWidth(), clock);
        }
        Hotspot h = nearUse != null ? nearUse : hoverUse;
        if (h == null) return;
        Rectangle a = h.isPickup() ? new Rectangle(h.getSpriteX(), h.getSpriteY(), Icons.img(h.getSprite()).getWidth(), Icons.img(h.getSprite()).getHeight()) : h.getArea();
        int bob = (int) Math.round(Math.sin(clock * 6) * 1.5);
        int cx = a.x + a.width / 2, top = Math.max(1, a.y - 7) + bob;
        g.setColor(Pal.DARK); g.fillPolygon(new int[]{cx - 4, cx + 4, cx}, new int[]{top - 1, top - 1, top + 6}, 3);
        g.setColor(Pal.GOLD); g.fillPolygon(new int[]{cx - 3, cx + 3, cx}, new int[]{top, top, top + 4}, 3);
    }

    /** Drawn in ROOM coordinates around the player: the people and things of the scene on now (front = false: behind the player). */
    public void drawThings(Graphics2D g, int feetY, boolean front) { if (scene != null) scene.drawThings(g, stage, feetY, front); }

    /** Drawn in SCREEN coordinates (352 x 192, scaled by the window): prompt, message, puzzle screen, notes and the inventory tab. */
    public void drawOverlay(Graphics2D g, Input in) {
        g.setFont(Fx.SMALL);
        Graphics2D vg = (Graphics2D) g.create();
        vg.setClip(0, 0, Screen.VIEW_W, Screen.VIEW_H);
        if (scene != null) { drawSceneOverlay(g, vg, in); return; }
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
        box.draw(vg, talking);                                              // while the MC is held, a marker says E goes on
        if (view == null) banner.draw(vg, 4, 4);                            // the objective notice, top left: it slides in, waits, and slides out
        String[] goal = goal();
        goalLine.draw(vg, goal == null ? null : goal[0], goal == null ? null : goal[1], hinting(), playerOnScreen(), true);   // top left (the bag's tags are on the right)

        if (panel.notesOpen()) panel.renderNotes(vg);
        controls.draw(vg);                                                    // over everything in the play area
        vg.dispose();
        g.setFont(Fx.SMALL);
        panel.render(g, inv, in, view == null);
        delivery.render(g);                       // on top of everything, even the bag it flies into
    }

    /** Over a scene: its pictures, its prompt, the lines being said and its goal. */
    private void drawSceneOverlay(Graphics2D g, Graphics2D vg, Input in) {
        scene.drawScreen(vg);
        vg.setFont(Fx.SMALL);
        String p = scene.prompt(stage);
        if (p != null) Fx.textWrapC(vg, p, Screen.VIEW_W / 2.0, Screen.VIEW_H - 8, Screen.VIEW_W - 16, true, Fx.PALE);
        Graphics2D said = (Graphics2D) vg.create();
        said.translate(0, -scene.lineLift());
        box.draw(said, !scene.playable());
        said.dispose();
        String[] goal = scene.goal();
        goalLine.draw(vg, goal == null ? null : goal[0], goal == null ? null : goal[1], false, playerOnScreen(), false);   // top right: the hearts are on the left
        vg.dispose();
        g.setFont(Fx.SMALL);
        panel.render(g, inv, in, false);
        delivery.render(g);
    }

    /** The prompt line for whatever the mouse is over or the player is next to, or null. */
    public String prompt() {
        if (scene != null) return scene.prompt(stage);
        if (hoverUse != null) return "[Click] " + Interactions.prompt(labelOf(hoverUse), inv.selected());
        if (nearDoor != null) return "[E] " + Interactions.prompt(nearDoor.label(), inv.selected());
        if (nearUse != null) return "[E] " + Interactions.prompt(labelOf(nearUse), inv.selected());
        return lookHint ? "[E] Look around" : null;
    }

    /** What the prompt calls a spot: a shadowed one says so ("Shadowed kitchen table"). */
    private String labelOf(Hotspot h) { return rules.shadowed(h.getId()) ? "Shadowed " + h.getLabel().toLowerCase() : h.getLabel(); }
}
