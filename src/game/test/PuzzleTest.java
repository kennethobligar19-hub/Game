package game.test;

import game.Sound;
import game.engine.Session;
import game.entity.Remnant;
import game.puzzle.*;
import game.puzzle.dots.*;
import game.puzzle.radio.Radio;
import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.story.Objectives;
import game.world.Door;
import game.world.Hotspot;
import game.world.Room;
import game.world.World;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import static game.test.PastHouseChecks.*;
import static game.test.SoundChecks.*;
import static game.test.TextChecks.*;
import static game.test.HelpChecks.*;
import static game.test.GoalChecks.*;
import static game.test.StoryChecks.*;

/**
 * No window needed. Checks that every puzzle spot can be reached, and plays the whole chain through the rules.
 * Run: java -Djava.awt.headless=true -cp out game.test.PuzzleTest
 */
@SuppressWarnings("unchecked")
public class PuzzleTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "  ok   " : "  FAIL ") + what); if (!ok) fails++; }
    /** A private field / method of a class, made reachable (the tests look inside Session and the story classes). */
    static Field fld(Class<?> c, String name) throws Exception { Field f = c.getDeclaredField(name); f.setAccessible(true); return f; }
    static Method mth(Class<?> c, String name, Class<?>... params) throws Exception { Method m = c.getDeclaredMethod(name, params); m.setAccessible(true); return m; }
    /** A key press (down = true) or release, as the window would send it to Input. */
    static KeyEvent key(boolean down, int vk) {
        return new KeyEvent(new javax.swing.JPanel(), down ? KeyEvent.KEY_PRESSED : KeyEvent.KEY_RELEASED, 0, 0, vk, KeyEvent.CHAR_UNDEFINED);
    }

    static final Item radioPiece = Fragments.item(Fragments.RADIO, 1), mirrorPiece = Fragments.item(Fragments.MIRROR, 2);

    static {
        System.setProperty("debug", "true");                  // (kept for tests that read it)
    }

    public static void main(String[] args) throws Exception {
        World world = house();
        Room living = world.getRoom(LivingRoom.ID);
        Door office = living.doorTo(FathersOffice.ID);

        reachableChecks(world);
        freshGameChecks(world);
        lockedDoorChecks(living, office);
        shadowDoorChecks(living, office);
        kitchenShadowChecks(world);
        shadowDrawingChecks();
        remnantChecks(world);
        chainChecks(world, living, office);
        fragmentChecks();
        fragmentLockChecks();

        objectiveChecks(world);
        tagChecks();
        soundChecks();
        goalChecks();                // after the sounds: it plays a game, which leaves its music on
        helpChecks();
        textChecks();
        storyChecks();

        System.out.println(fails == 0 ? "ALL OK" : fails + " PROBLEM(S)");
        if (fails > 0) System.exit(1);
    }

    /** The house as Main builds it: the living room is the hub, the other four rooms open off it. */
    static World house() {
        World w = new World();
        w.addRoom(new LivingRoom()); w.addRoom(new Bathroom()); w.addRoom(new Kitchen()); w.addRoom(new FathersOffice()); w.addRoom(new MCBedroom());
        w.start(LivingRoom.ID);
        return w;
    }

    /** A new game, with the controls card closed by ENTER (as a player would), so the test starts in free play. */
    static Session freshGame() {
        Session s = new Session(house());
        game.ui.Input in = new game.ui.Input();
        closeControls(s, in);
        return s;
    }

    /** ENTER closes the controls card. */
    static void closeControls(Session s, game.ui.Input in) {
        if (!s.controlsUp()) return;
        in.keyPressed(key(true, KeyEvent.VK_ENTER));
        in.poll(); s.update(0.016, in);
        in.keyReleased(key(false, KeyEvent.VK_ENTER));
        in.poll(); s.update(0.016, in);
    }

    /** One tap of E, as the window would send it. */
    static void tapE(Session s, game.ui.Input in) {
        in.keyPressed(key(true, KeyEvent.VK_E));
        in.poll(); s.update(0.016, in);
        in.keyReleased(key(false, KeyEvent.VK_E));
        in.poll(); s.update(0.016, in);
    }

    /** `frames` ticks of 1/60 s with no key held. */
    static void idle(Session s, game.ui.Input in, int frames) {
        for (int i = 0; i < frames; i++) { in.poll(); s.update(1 / 60.0, in); }
    }

    /** The room as it is drawn with the player's feet at `feetY`. */
    static java.awt.image.BufferedImage frame(Room rm, int feetY) {
        java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(320, 192, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = im.createGraphics();
        rm.draw(g); rm.drawRemnants(g, feetY, false); rm.drawFront(g, feetY); rm.drawRemnants(g, feetY, true);
        g.dispose();
        return im;
    }

    /** Every position (key x*1000+y) the 10x10 box can stand on, walking 2 px steps from (x, y). */
    static Set<Integer> flood(Room room, int x, int y) {
        Set<Integer> seen = new HashSet<>(); Deque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{x, y}); seen.add(x * 1000 + y);
        while (!q.isEmpty()) {
            int[] p = q.poll();
            for (int[] d : new int[][]{{2,0},{-2,0},{0,2},{0,-2}}) {
                int nx = p[0] + d[0], ny = p[1] + d[1];
                if (seen.contains(nx * 1000 + ny) || room.isBlocked(new Rectangle(nx, ny, 10, 10))) continue;
                seen.add(nx * 1000 + ny); q.add(new int[]{nx, ny});
            }
        }
        return seen;
    }

    /** Every item the game defines: the ones in Items and the memory fragments. */
    static List<Item> allItems() throws Exception {
        List<Item> out = new ArrayList<>();
        for (Field f : Items.class.getFields()) if (f.getType() == Item.class) out.add((Item) f.get(null));
        out.addAll(Arrays.asList(Fragments.ITEMS));
        return out;
    }

    /** Adds every .java file below `dir` to `out` (plain recursion). */
    static void javaFiles(java.io.File dir, List<java.io.File> out) {
        java.io.File[] found = dir.listFiles();
        if (found == null) return;
        for (java.io.File f : found) {
            if (f.isDirectory()) javaFiles(f, out); else if (f.getName().endsWith(".java")) out.add(f);
        }
    }

    /** One key press and release, so the game sees it as a single tap. */
    static void pressKey(game.ui.Input in, int vk) {
        in.keyPressed(key(true, vk));
        in.keyReleased(key(false, vk));
    }

    // ------------------------------------------------------------------ small yes/no helpers (plain loops)
    static boolean hasHotspot(game.world.Room room, String id) {
        for (game.world.Hotspot h : room.getHotspots()) if (h.getId().equals(id)) return true;
        return false;
    }

    static boolean anyPickup(game.world.Room room) {
        for (game.world.Hotspot h : room.getHotspots()) if (h.isPickup()) return true;
        return false;
    }


    static boolean noBlank(List<String> texts) {
        for (String t : texts) if (t.isBlank()) return false;
        return true;
    }

    static boolean shortTabs(List<game.story.Objectives.Objective> pages) {
        for (game.story.Objectives.Objective o : pages) if (o.tab.length() > 8) return false;
        return true;
    }

    static long countOf(List<String> items, String wanted) {
        long n = 0;
        for (String s : items) if (s.equals(wanted)) n++;
        return n;
    }

    // ------------------------------------------------------------------ helpers the check classes share (they look inside Session)
    /** The pieces of glass earned and not yet flown (inside the session's FragmentDelivery). */
    @SuppressWarnings("unchecked")
    static ArrayDeque<Integer> fragQueue(Session s) throws Exception {
        Field d = fld(Session.class, "delivery");
        Object delivery = d.get(s);
        Field q = fld(delivery.getClass(), "queue");
        return (ArrayDeque<Integer>) q.get(delivery);
    }

    static boolean notesOpen(Session s) throws Exception {
        Field f = fld(Session.class, "panel"); return ((game.ui.hud.InventoryPanel) f.get(s)).notesOpen();
    }


}
