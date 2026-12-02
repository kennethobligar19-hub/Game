package game;

import game.puzzle.Fragments;
import game.puzzle.Interactions;
import game.puzzle.Inventory;
import game.puzzle.Item;
import game.puzzle.MirrorPuzzle;
import game.puzzle.PicturePuzzle;
import game.puzzle.SafePuzzle;
import game.puzzle.WaterPuzzle;
import game.puzzle.dots.PegPuzzle;
import game.puzzle.radio.Radio;
import game.story.BossFight;
import game.story.Chase;
import game.story.Prologue;
import game.ui.FragmentFx;
import game.ui.Fx;
import game.ui.Input;
import game.ui.InventoryPanel;
import game.ui.MirrorView;
import game.ui.Pal;
import game.ui.PaintingView;
import game.ui.PaperView;
import game.ui.PegPuzzleView;
import game.ui.PictureView;
import game.ui.RadioView;
import game.ui.SafeView;
import game.ui.Screen;
import game.ui.View;
import game.ui.WaterPuzzleView;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;

/**
 * Everything that happens while playing: walking, doors, the inventory and the puzzles.
 * COMPOSITION: a Session HAS a World, a Player, an Inventory, the puzzles and the rules that tie them together.
 *
 * Items are NEVER used automatically: the player selects an item in the tab, then presses E on the thing it is for
 * (all of those rules are in puzzle/Interactions.java). Pressing E with nothing selected only does the thing's own plain action.
 * The one other way to use an item is to drag it out of the bag onto a screen that takes drops (the bathroom mirror).
 *
 * The game starts in the PRESENT house (one living room, every door locked). The Prologue runs that part: the three childhood
 * things, the collapse and the blackout. When the screen is black the Session switches to the PAST house, where the puzzles are.
 * When the 3rd memory fragment lands, story/Chase takes over (the shadow chase), ending in the hidden room (MemoryRoom: the 4th
 * fragment and the photo frame, puzzle/PicturePuzzle). The frame opens a door to the boss room, where story/BossFight runs.
 */
public final class Session {
    /** Test shortcuts: F9 = the chase, F10 = the hidden room, F11 = the boss. Set to false for a real release. */
    public static final boolean DEBUG_SKIP = true;
    private static final String PICTURE = "picture";

    private World world;                      // the house the player is in now: the Present first, then the Past
    private final World past;
    private final Prologue prologue = new Prologue();
    private final Chase chase = new Chase();
    private final BossFight boss = new BossFight();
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
    private final InventoryPanel panel = new InventoryPanel();
    private View view, parentView;            // parentView: the screen a paper was opened over (the keypad), shown again afterwards
    private Hotspot nearUse, hoverUse;
    private Door nearDoor;                    // a LOCKED door the player is next to
    private int targetIndex = 0;              // which room the route display points at
    private final Fragments frags = new Fragments();
    private final java.util.ArrayDeque<Integer> fragQueue = new java.util.ArrayDeque<>();
    private FragmentFx fragFx;                // the fragment currently flying to the bag
    private int fragIdx = -1, fragNo;       // which puzzle's fragment is flying, and its number (how many the player has once it lands)
    private boolean fragGiven;
    private double fragWait = -1;
    private String toast;
    private double toastT, clock;

    public Session(World present, World past) {
        this.world = present;
        this.past = past;
        player.face(Direction.NORTH);                                    // he has just come in, facing into the room
        say("Home. After all these years, I came back.");
    }

    public Player player() { return player; }
    public World world() { return world; }
    public Inventory inventory() { return inv; }
    public Interactions rules() { return rules; }
    public WaterPuzzle water() { return water; }
    public SafePuzzle safe() { return safe; }
    public PegPuzzle pegs() { return pegs; }
    public Radio radio() { return radio; }
    public MirrorPuzzle mirror() { return mirror; }
    public boolean viewOpen() { return view != null; }
    public Prologue prologue() { return prologue; }
    public Chase chase() { return chase; }
    public BossFight boss() { return boss; }
    public PicturePuzzle picture() { return picture; }
    /** Still in the Present house (the prologue). */
    public boolean inPresent() { return prologue.inPresent(); }
    /** The prologue's scene is playing (no control, no room line at the top). */
    public boolean scenePlaying() { return prologue.playing() || (chase.active() && !chase.running()) || boss.playing(); }
    /** How black the play area is, 0..255 (the prologue's darkening, the blackouts of the chase and the boss fight). */
    public int darkness() { return Math.max(prologue.darkness(), Math.max(chase.darkness(), boss.darkness())); }
    public int targetIndex() { return targetIndex; }
    public String target() { return world.roomIds().get(targetIndex); }

    /** Where the room is drawn inside the fixed play area (smaller rooms are centred). */
    public int roomX() { return (Screen.VIEW_W - world.getCurrent().getWidth()) / 2; }
    public int roomY() { return (Screen.VIEW_H - world.getCurrent().getHeight()) / 2; }

    // ------------------------------------------------------------------ rules -> screens
    private void say(String m) { if (m != null) { toast = m; toastT = 3.2; } }

    private void openView(String id) {
        parentView = null;
        switch (id) {
            case Interactions.Result.WATER:    view = new WaterPuzzleView(water, inv); break;
            case Interactions.Result.SAFE:     view = new SafeView(safe, inv); break;
            case Interactions.Result.PEGS:     view = new PegPuzzleView(pegs, inv); break;
            case Interactions.Result.RADIO:    view = new RadioView(radio, inv); break;
            case Interactions.Result.PAINTING: view = new PaintingView(); break;
            case Interactions.Result.PAPER:    view = new PaperView(); break;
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
        if (res.view != null) openView(res.view);
    }

    // ------------------------------------------------------------------ memory fragments
    /** Solving the mirror, the radio or the dots puzzle sends a fragment of glass to the bag, a moment after the puzzle gives in. */
    private void updateFragments(double dt) {
        fragQueue.addAll(frags.newlyEarned(mirror, radio, pegs, frag4Taken));
        if (fragFx == null && !fragQueue.isEmpty()) {
            if (fragWait < 0) fragWait = 1.5;                       // let the player see the puzzle give in first
            fragWait -= dt;
            if (fragWait <= 0) {
                fragWait = -1; fragIdx = fragQueue.poll(); fragGiven = false; fragNo = frags.nextNumber();
                inv.ensureVisible(inv.items().size());                        // the slot it lands in must be on screen
                int slot = Math.min(inv.items().size() - inv.scroll(), game.puzzle.Inventory.VISIBLE - 1);
                fragFx = new FragmentFx(fragIdx, fragNo, Fragments.TOTAL, Fragments.ITEMS[fragIdx].icon, Fragments.SOURCE[fragIdx], slot);
            }
        }
        if (fragFx == null) return;
        fragFx.update(dt);
        if (fragFx.arrived() && !fragGiven) {
            fragGiven = true;
            inv.add(Fragments.item(fragIdx, fragNo)); inv.addNote(Fragments.note(fragIdx, fragNo));
            say(Fragments.landed(fragNo));
            if (fragNo == 3) chaseArmed = true;                     // all three puzzles done: the shadow comes for him
        }
        if (fragFx.finished()) fragFx = null;
    }
    public boolean fragmentFlying() { return fragFx != null; }

    // ------------------------------------------------------------------ one frame
    /** One game tick (about 16 ms). Walking is per tick, like the original loop. */
    public void update(double dt, Input in) {
        clock += dt;
        if (toastT > 0) toastT -= dt;
        in.origin(0, 0);
        if (DEBUG_SKIP) {
            if (in.tappedKey(KeyEvent.VK_F9)) { jump(1); return; }
            if (in.tappedKey(KeyEvent.VK_F10)) { jump(2); return; }
            if (in.tappedKey(KeyEvent.VK_F11)) { jump(3); return; }
        }

        // PROLOGUE: the Present, the collapse, and waking up in the Past
        prologue.update(dt, player, world.getCurrent());
        say(prologue.takeMessage());
        if (prologue.takeGoToPast()) world = past;                          // same room, same spot: only the time has changed
        if (prologue.playing()) {                                          // the scene has the controls
            nearUse = null; hoverUse = null; nearDoor = null;
            inv.deselect();
            if (panel.notesOpen()) panel.closeNotes();
            return;
        }

        // THE CHASE and THE BOSS take the controls while they run
        if (chaseArmed && fragFx == null) { chaseArmed = false; chase.start(); }
        if (chase.active()) { updateChase(dt, in); return; }
        if (boss.active()) { updateBoss(dt, in); return; }
        MemoryRoom hidden = memoryRoom();
        if (hidden != null) hidden.tick(dt);

        updateFragments(dt);
        panel.update(in, inv, view == null || !view.usesNumberKeys(), view != null && view.takesBagDrops());
        java.awt.Point dropAt = new java.awt.Point();
        Item dropped = panel.takeDrop(dropAt);                              // something dragged out of the bag and let go (the mirror takes these)
        if (dropped != null && view != null && view.takesBagDrops()) view.bagDrop(dropped, dropAt.x - Screen.PAGE_X, dropAt.y - Screen.PAGE_Y);
        Item toRead = inv.takeReadRequest();                               // a paper clicked in the bag is read right away
        if (toRead != null && !panel.notesOpen() && !(view instanceof PaperView)) { View under = view; openView(Interactions.Result.PAPER); parentView = under; }

        if (panel.notesOpen()) { if (in.tapBack()) panel.closeNotes(); return; }   // the notes are on top: they take the keys and the wheel, not the puzzle under them
        if (view != null) {
            in.origin(Screen.PAGE_X, Screen.PAGE_Y);
            if (view.takesBagDrops()) view.bagHold(panel.dragItem(inv), in.mx(), in.my());
            view.update(dt, in);
            in.origin(0, 0);
            if (view.done()) {
                view = view instanceof PaperView ? parentView : null; parentView = null;
                if (picture.solved() && hidden != null && !hidden.bossDoorOpen()) {     // the photo is whole: a door appears
                    hidden.openBossDoor(BossFight.START_X, BossFight.START_Y);
                    say("A door... where there was only wall.");                 // STORY: the way to the boss
                }
            }
            return;
        }
        if (panel.notesOpen()) { if (in.tapBack()) panel.closeNotes(); return; }
        if (in.tapBack()) { inv.deselect(); return; }
        if (in.tappedKey(KeyEvent.VK_B)) { world.goBack(player); return; }                          // DSA: stack of rooms
        if (in.tappedKey(KeyEvent.VK_T)) targetIndex = (targetIndex + 1) % world.roomIds().size();  // DSA: BFS target

        Room room = world.getCurrent();
        int dx = (in.right() ? 1 : 0) - (in.left() ? 1 : 0), dy = (in.down() ? 1 : 0) - (in.up() ? 1 : 0);
        player.step(dx, dy, room);

        // an open door is walked through; a locked one is a wall until the key has been used on it
        Door door = room.doorTouching(player.getBounds());
        if (door != null && !door.isLocked() && (dx != 0 || dy != 0)) {
            world.travel(door, player); nearUse = null; nearDoor = null;
            if (world.getCurrent().getId().equals(TangledRoom.ID)) boss.start(player);   // through the door from the hidden room
            return;
        }

        Rectangle pb = player.getBounds();
        // a pickup is only offered while its item is lying there; a childhood thing only until it has been looked at
        nearUse = room.hotspotNear(pb, h -> usable(h.getId()));
        nearDoor = room.lockedDoorNear(pb);
        if (nearDoor != null && nearUse != null) {                  // only the closer of the two is offered
            double dd = Math.hypot(nearDoor.getBounds().getCenterX() - pb.getCenterX(), nearDoor.getBounds().getCenterY() - pb.getCenterY());
            if (dd <= nearUse.distanceTo(pb)) nearUse = null; else nearDoor = null;
        }
        // clickable things (the vessels on the table) can also be used with the mouse; the item must still be selected first
        hoverUse = null;
        if (in.mx() >= 0 && in.mx() < Screen.VIEW_W) {
            int rx = (int) in.mx() - roomX(), ry = (int) in.my() - roomY();
            for (Hotspot h : room.getHotspots()) if (h.isClickable() && h.contains(rx, ry)) hoverUse = h;
        }
        if (in.clicked() && hoverUse != null) { use(hoverUse); return; }
        if (!in.tapAct()) return;
        if (nearDoor != null) {
            Interactions.Result res = rules.door(nearDoor, inv.selected());
            say(res.message);
        } else if (nearUse != null) {
            use(nearUse);
        }
    }

    /** Is this spot offered now? (a pickup only while its item lies there, a childhood thing only until looked at) */
    private boolean usable(String id) {
        if (id.equals("frag4_spot")) return !frag4Taken;
        return rules.available(id) && prologue.available(id);
    }

    private MemoryRoom memoryRoom() { return (MemoryRoom) past.getRoom(MemoryRoom.ID); }

    // ------------------------------------------------------------------ the chase and the boss
    /** The chase: walking only (no E, no bag); every door goes through Chase.travel, which decides where it leads. */
    private void updateChase(double dt, Input in) {
        view = null; parentView = null; nearUse = null; hoverUse = null; nearDoor = null;
        inv.deselect();
        if (panel.notesOpen()) panel.closeNotes();
        chase.update(dt, player, world);
        say(chase.takeMessage());
        if (!chase.running()) return;
        Room room = world.getCurrent();
        int dx = (in.right() ? 1 : 0) - (in.left() ? 1 : 0), dy = (in.down() ? 1 : 0) - (in.up() ? 1 : 0);
        player.step(dx, dy, room);
        Door door = room.doorTouching(player.getBounds());
        if (door != null && !door.isLocked() && (dx != 0 || dy != 0)) {
            chase.travel(door, player, world);
            say(chase.takeMessage());
            if (chase.takeEnteredHidden() && memoryRoom() != null) memoryRoom().enter();
        }
    }

    /** The boss fight: walking, and E to pick up / give back the memories. */
    private void updateBoss(double dt, Input in) {
        view = null; parentView = null; nearUse = null; hoverUse = null; nearDoor = null;
        boss.update(dt, player, world.getCurrent());
        say(boss.takeMessage());
        if (boss.playing()) return;
        int dx = (in.right() ? 1 : 0) - (in.left() ? 1 : 0), dy = (in.down() ? 1 : 0) - (in.up() ? 1 : 0);
        player.step(dx, dy, world.getCurrent());
        if (in.tapAct()) say(boss.use(player));
    }

    /** Test shortcuts (DEBUG_SKIP): 1 = the chase, 2 = the hidden room, 3 = the boss. */
    private void jump(int to) {
        prologue.skip(player);
        world = past;
        view = null; parentView = null; fragFx = null; fragQueue.clear(); chaseArmed = false;
        if (panel.notesOpen()) panel.closeNotes();
        Door office = past.getRoom(LivingRoom.ID).doorTo(FathersOffice.ID);
        if (office != null) office.unlock();
        for (int i = 0; i < 3; i++) if (!inv.has(Fragments.ITEMS[i].id) && !picture.isPlaced(i)) inv.add(Fragments.item(i, frags.nextNumber()));
        if (to == 1) { chase.start(); return; }
        chase.skip();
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

    /** Drawn in ROOM coordinates, after the player: the items lying around (once the mirror has called for them), then a small marker over the thing that can be used. */
    public void drawWorldOverlay(Graphics2D g) {
        if (view != null) return;
        for (Object[] pr : world.getCurrent().getProps()) g.drawImage(game.ui.Icons.img((String) pr[0]), (Integer) pr[1], (Integer) pr[2], null);
        for (Hotspot p : world.getCurrent().getHotspots()) {
            if (!p.isPickup() || !usable(p.getId())) continue;
            java.awt.image.BufferedImage spr = game.ui.Icons.img(p.getSprite());
            g.drawImage(spr, p.getSpriteX(), p.getSpriteY(), null);
            // a faint glint on the item (palette light colour, 1 px, never anything softer)
            int phase = (int) (clock * 2.2 + p.getSpriteX() * 0.13) % 6;
            if (phase < 2) {
                int gx = p.getSpriteX() + spr.getWidth() - 3, gy = p.getSpriteY() + 1;
                g.setColor(Pal.LIGHT); g.fillRect(gx, gy - 1, 1, 3); g.fillRect(gx - 1, gy, 3, 1);
            }
        }
        Hotspot h = nearUse != null ? nearUse : hoverUse;
        if (h == null) return;
        Rectangle a = h.isPickup() ? new Rectangle(h.getSpriteX(), h.getSpriteY(), game.ui.Icons.img(h.getSprite()).getWidth(), game.ui.Icons.img(h.getSprite()).getHeight()) : h.getArea();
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
            java.util.List<String> lines = Fx.wrap(vg, toast, maxW);
            double wd = 0;
            for (String l : lines) wd = Math.max(wd, Fx.width(vg, l));
            int lastY = Screen.VIEW_H - 24, boxH = lines.size() * Fx.LINE + 4;
            vg.setColor(new Color(0, 0, 0, (int) (190 * Math.min(1, toastT * 2))));
            vg.fillRect((int) (Screen.VIEW_W / 2.0 - wd / 2 - 5), lastY + 3 - boxH, (int) wd + 10, boxH);
            Fx.textWrapC(vg, toast, Screen.VIEW_W / 2.0, lastY, maxW, true, Color.WHITE);
        }
        boss.drawHud(vg);
        if (boss.ended()) Fx.textC(vg, "To be continued...", Screen.VIEW_W / 2.0, Screen.VIEW_H / 2.0, Fx.PALE);   // STORY: the end
        if (panel.notesOpen()) panel.renderNotes(vg, inv);
        vg.dispose();
        g.setFont(Fx.SMALL);
        panel.render(g, inv, in, view == null);
        if (fragFx != null) fragFx.render(g);                       // on top of everything, even the bag it flies into
    }

    /** The prompt line for whatever the mouse is over or the player is next to, or null. */
    public String prompt() {
        if (boss.active()) { String b = boss.prompt(player); return b == null ? null : "[E] " + b; }
        if (hoverUse != null) return "[Click] " + Interactions.prompt(hoverUse.getLabel(), inv.selected());
        if (nearDoor != null) return "[E] " + Interactions.prompt("Locked door", inv.selected());
        if (nearUse != null) return "[E] " + Interactions.prompt(nearUse.getLabel(), inv.selected());
        return null;
    }
}
