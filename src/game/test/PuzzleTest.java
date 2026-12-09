package game.test;

import game.story.boss.BossFight;
import game.story.Tutorial;
import game.ui.TitleScreen;
import game.story.scenes.ThatNight;
import game.story.scenes.Aftermath;
import game.story.scenes.Ending;
import game.ui.hud.DialogueBox;
import game.ui.hud.GoalLine;
import game.ui.hud.InventoryPanel;
import game.ui.Screen;
import game.ui.fx.Pal;
import game.ui.hud.Tag;
import game.story.scenes.Prologue;
import game.story.scenes.SirenIntro;
import game.ui.Input;
import game.story.Keepsake;
import game.story.Script;

import game.Sound;
import game.entity.Player;
import game.entity.Remnant;
import game.entity.Shadow;
import game.puzzle.*;
import game.puzzle.dots.*;
import game.puzzle.radio.Radio;
import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.rooms.EmptyLivingRoom;
import game.rooms.PresentLivingRoom;
import game.rooms.TangledRoom;
import game.story.Chase;
import game.story.Objectives;
import game.world.Door;
import game.world.Hotspot;
import game.world.Room;
import game.world.World;
import game.engine.Session;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import static game.test.PastHouseChecks.*;
import static game.test.SoundChecks.*;
import static game.test.EndgameChecks.*;
import static game.test.StartChecks.*;
import static game.test.ScriptChecks.*;
import static game.test.NightChecks.*;
import static game.test.SaveChecks.*;
import static game.test.HomeChecks.*;
import static game.test.TextChecks.*;
import static game.test.HelpChecks.*;
import static game.test.GoalChecks.*;
import static game.test.PrologueChecks.*;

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

    /** The player's own save file is never written by a test run: every save goes to a temp file (SaveGame reads save.file). */
    static final java.nio.file.Path TEST_SAVE;
    static final String realSave = saveStamp(java.nio.file.Path.of("save.txt"));
    static {
        try { TEST_SAVE = java.nio.file.Files.createTempFile("tuktok_save", ".txt"); } catch (java.io.IOException e) { throw new RuntimeException(e); }
        System.setProperty("save.file", TEST_SAVE.toString());
        System.setProperty("debug", "true");                  // the F9-F12 jumps the tests press (Session.DEBUG_SKIP is off in a real game)
    }
    /** "none", or the file's size and time: enough to see whether it was written. */
    static String saveStamp(java.nio.file.Path p) {
        try { return java.nio.file.Files.exists(p) ? java.nio.file.Files.size(p) + "@" + java.nio.file.Files.getLastModifiedTime(p) : "none"; }
        catch (java.io.IOException e) { return "?"; }
    }

    public static void main(String[] args) throws Exception {
        java.nio.file.Files.deleteIfExists(TEST_SAVE);                       // no save yet: the menus below show Play / Quit
        World world = new World();
        world.addRoom(new LivingRoom()); world.addRoom(new Bathroom()); world.addRoom(new Kitchen());
        world.addRoom(new FathersOffice()); world.addRoom(new MCBedroom());
        world.start(LivingRoom.ID);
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

        prologueChecks(world);
        objectiveChecks(world);
        tagChecks();
        endgameChecks();
        soundChecks();
        goalChecks();                // after the sounds: it plays a game, which leaves its music on
        helpChecks();
        scriptChecks();
        startChecks();
        nightChecks();
        textChecks();
        homeChecks();
        saveChecks();

        check(realSave.equals(saveStamp(java.nio.file.Path.of("save.txt"))), "the tests never touched the player's own save.txt");
        System.out.println(fails == 0 ? "ALL OK" : fails + " PROBLEM(S)");
        if (fails > 0) System.exit(1);
    }


    /** Adds every .java file below `dir` to `out` (plain recursion). */
    static void javaFiles(java.io.File dir, List<java.io.File> out) {
        java.io.File[] found = dir.listFiles();
        if (found == null) return;
        for (java.io.File f : found) {
            if (f.isDirectory()) javaFiles(f, out); else if (f.getName().endsWith(".java")) out.add(f);
        }
    }

    // ------------------------------------------------------------------ small classes the checks hand to the game (in place of lambdas)
    /** Always gives the same game (what GameFlow's "new game" hands out in a test that only needs one). */
    static final class FixedSession implements java.util.function.Supplier<Session> {
        private final Session session;
        FixedSession(Session session) { this.session = session; }
        @Override public Session get() { return session; }
    }

    /** A fresh present + past each time; remembers the last present world it made. */
    static final class FreshSessions implements java.util.function.Supplier<Session> {
        private final boolean endgame;
        World lastPresent;
        FreshSessions(boolean endgame) { this.endgame = endgame; }
        @Override public Session get() {
            lastPresent = SaveChecks.presentWorld();
            return new Session(lastPresent, endgame ? EndgameChecks.endgameWorld() : NightChecks.pastWorld());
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

    static boolean allMc(List<game.story.Script.Line> lines) {
        for (game.story.Script.Line l : lines) if (!l.isMc()) return false;
        return true;
    }

    static boolean allParent(List<game.story.Script.Line> lines) {
        for (game.story.Script.Line l : lines) if (!l.isParent()) return false;
        return true;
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

    static Field chaseField() throws Exception {
        Field f = fld(Session.class, "chase"); return f;
    }

}
