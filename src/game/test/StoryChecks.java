package game.test;

import game.engine.Session;
import game.puzzle.Interactions;
import game.puzzle.Inventory;
import game.puzzle.Items;
import game.puzzle.MirrorPuzzle;
import game.puzzle.WaterPuzzle;
import game.puzzle.dots.*;
import game.puzzle.radio.Radio;
import game.rooms.FathersOffice;
import game.rooms.LivingRoom;
import game.world.Direction;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.io.File;
import game.entity.Player;
import game.rooms.MCBedroom;
import game.story.Chase;
import game.story.ChaseScene;
import game.story.LookAround;
import game.world.Room;
import java.awt.Point;
import game.story.Scene;
import game.story.Script;
import game.story.Story;
import game.story.StoryScenes;
import game.story.boss.BossFight;
import game.story.boss.BossScene;
import game.ui.Input;
import game.ui.fx.Fx;
import game.ui.hud.DialogueBox;
import game.world.World;
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import static game.test.PuzzleTest.*;

/** The story, played from the introduction to "THE END" with no window. Run through game.test.PuzzleTest. */
final class StoryChecks {
    private StoryChecks() { }

    private static final List<String> HEARD = new ArrayList<>();       // every line the box has shown, in order

    static void storyChecks() throws Exception {
        System.out.println("18) the story, from the introduction to THE END");
        check(Script.problems().isEmpty() && Script.all().size() >= 40, "the script file loads (" + Script.all().size() + " lines) " + Script.problems());
        boolean linked = true;
        for (Script.Line l : Script.all()) linked &= l.next() == null || !Script.line(l.next()).text().startsWith("[");
        check(linked, "every Next names a line that exists");

        triggers();
        scriptIds();
        realPuzzles();

        Session s = new Session(house());
        s.tellStory();
        Input in = new Input();
        Scene intro = s.scene();
        check(intro != null && !s.controlsUp(), "a new game opens with the introduction");
        check("present".equals(look(s, LivingRoom.ID)), "the game opens in the Present");
        watch(s, in, intro);
        lookAround(s, in);
        watch(s, in, s.scene());
        heard("the introduction", "OPEN_1", "LOOK_PHOTO", "LOOK_PHOTO_2", "LOOK_RADIO", "LOOK_RADIO_2", "LOOK_TIE", "LOOK_TIE_2",
                "OPEN_2", "INTRO_1", "INTRO_2", "WAKE_1", "WAKE_2");
        check(s.scene() == null && s.controlsUp(), "then the controls card, and the house is the player's");
        closeControls(s, in);
        check("past".equals(look(s, LivingRoom.ID)) && "past".equals(look(s, MCBedroom.ID)) && s.pastAura(), "the MC wakes in the Past: faded, with the dream atmosphere");
        s.player().moveTo(150, 90);
        s.update(0.016, in);
        check("[E] Look around".equals(s.prompt()), "the prompt says [E] Look around " + s.prompt());

        Scene lullaby = StoryScenes.radio();
        HEARD.clear();
        fld(Session.class, "scene").set(s, lullaby);
        for (int i = 0; i < 600 && HEARD.isEmpty(); i++) step(s, in, i);
        check("memory".equals(look(s, MCBedroom.ID)) && !s.pastAura() && s.dream() == 0, "a memory shows the tidy room in the Present's colours, with no dream over it");
        watch(s, in, lullaby);
        check("past".equals(look(s, MCBedroom.ID)), "after the memory the house is in the Past again");
        heard("the radio's memory", "RADIO_1");
        run(s, in, StoryScenes.mirror());
        heard("the mirror's memory", "MIRROR_1", "MIRROR_2", "MIRROR_3", "MIRROR_4");
        run(s, in, StoryScenes.argument());
        heard("the argument", "KEY_1", "KEY_2", "KEY_3", "KEY_4", "KEY_5", "KEY_6", "KEY_7");
        run(s, in, StoryScenes.office());
        heard("the office, the voice and the choice", "VISION_1", "VISION_2", "VISION_3", "VISION_4", "CHOICE_STOP", "VISION_5", "VISION_6");

        check(s.scene() instanceof ChaseScene, "the chase follows");
        chase(s, in);
        check(s.scene() instanceof BossScene, "through the last door: the final encounter");
        boss(s, in);
        check(s.scene() != null && !(s.scene() instanceof BossScene), "three memories given back: Trauma shrinks and the reveal begins");
        HEARD.clear();
        watch(s, in, s.scene());
        heard("the reveal", "REVEAL_1", "REVEAL_2", "REVEAL_3", "REVEAL_4");
        check(((game.puzzle.Inventory) fld(Session.class, "inv").get(s)).has("frag4"), "the 4th memory fragment is in the bag");
        watch(s, in, s.scene());
        heard("the final memory", "NIGHT_1", "NIGHT_2");
        Scene ending = s.scene();
        for (int i = 0; i < 60 * 240 && !HEARD.contains(Script.text("DESK_1")) && s.scene() == ending; i++) step(s, in, i);
        check("present".equals(look(s, FathersOffice.ID)) && !s.pastAura(), "at the desk the MC is back in the Present");
        for (int i = 0; i < 60 * 240 && !s.restartWanted() && s.scene() == ending; i++) step(s, in, i);
        heard("the ending", "END_1", "END_2", "END_3", "END_4", "END_5", "END_6", "END_7", "END_8", "DESK_1", "DESK_2", "DESK_3", "LAST_1");
        for (int i = 0; i < 60 * 20; i++) s.update(0.016, in);
        press(s, in, KeyEvent.VK_ENTER);
        check(s.restartWanted(), "at THE END, ENTER asks for a new game");
    }

    /** How a room looks now: "present", "past" (faded) or "memory" (tidy, in full colour). */
    private static String look(Session s, String roomId) throws Exception {
        Room room = s.world().getRoom(roomId);
        if ((Boolean) fld(Room.class, "remembering").get(room)) return "memory";
        return room.faded() ? "past" : "present";
    }

    /** A wrong line ID shows "[ID]" on screen, so every ID the code asks for is looked up in the script. */
    private static void scriptIds() throws Exception {
        Set<String> known = new HashSet<>();
        for (Script.Line l : Script.all()) known.add(l.id());
        Pattern call = Pattern.compile("\\b(?:line|text|beat|say|sayOnce|choice)\\(([^;]*)");
        Pattern id = Pattern.compile("\"([A-Z]+(?:_[A-Z0-9]+)+)\"");
        Set<String> asked = new TreeSet<>();
        List<Path> sources = new ArrayList<>();
        collect(new File("src/game"), sources);
        for (Path p : sources) {
            if (!p.toString().endsWith(".java") || p.startsWith(Path.of("src", "game", "test"))) continue;
            for (Matcher c = call.matcher(Files.readString(p)); c.find(); ) for (Matcher m = id.matcher(c.group(1)); m.find(); ) asked.add(m.group(1));
        }
        Set<String> unknown = new TreeSet<>(asked);
        unknown.removeAll(known);
        check(asked.size() > 30 && unknown.isEmpty(), "the " + asked.size() + " line IDs the code names are all in the script " + unknown);
    }

    /** Every file under `dir`. DSA: depth-first, by recursion. */
    private static void collect(File dir, List<Path> into) {
        for (File f : dir.listFiles()) if (f.isDirectory()) collect(f, into); else into.add(f.toPath());
    }

    /** The puzzles themselves, solved in a story game: each brings its memory, and its glass flies afterwards. */
    private static void realPuzzles() throws Exception {
        Session s = new Session(house());
        s.tellStory();
        Input in = new Input();
        watch(s, in, s.scene());
        lookAround(s, in);
        watch(s, in, s.scene());
        closeControls(s, in);
        HEARD.clear();
        Inventory inv = (Inventory) fld(Session.class, "inv").get(s);
        Radio radio = (Radio) fld(Session.class, "radio").get(s);
        MirrorPuzzle mirror = (MirrorPuzzle) fld(Session.class, "mirror").get(s);
        WaterPuzzle water = (WaterPuzzle) fld(Session.class, "water").get(s);
        PegPuzzle pegs = (PegPuzzle) fld(Session.class, "pegs").get(s);
        Interactions rules = (Interactions) fld(Session.class, "rules").get(s);

        s.world().enterAt(MCBedroom.ID, s.player(), 94, 84);                // at the radio, its screen open
        s.player().face(Direction.NORTH);
        run(s, in, 5);
        press(s, in, KeyEvent.VK_E);
        check(fld(Session.class, "view").get(s) != null, "E at the radio opens it");
        for (int stop : Radio.SECRET) { radio.use("dial", "" + stop); radio.use("knob", ""); }
        memory(s, in, "the radio solved");
        check(!inv.has("frag2"), "its glass has not flown before the memory is over");
        watch(s, in, s.scene());
        check(s.scene() == null && fld(Session.class, "view").get(s) == null, "after it the player is back in the room");
        run(s, in, 600);
        check(inv.has("frag2"), "then the radio's glass is in the bag");

        rules.use("mirror", null);
        rules.use("hairtie_spot", null); rules.use("id_spot", null); rules.use("shoes_spot", null);
        rules.placeOnMirror(Items.HAIR_TIE, 0); rules.placeOnMirror(Items.ID_CARD, 1); rules.placeOnMirror(Items.SHOES, 2);
        memory(s, in, "the mirror solved");
        check(!inv.has("frag1"), "its glass has not flown before the memory is over");
        watch(s, in, s.scene());
        run(s, in, 600);
        check(inv.has("frag1"), "then the mirror's glass is in the bag");

        water.start();
        for (int[] pour : WaterPuzzle.solution()) water.pour(pour[0], pour[1]);
        run(s, in, 200);
        check(water.keyAvailable() && s.scene() == null, "the water puzzle alone brings nothing: the key has to be taken");
        water.takeKey();
        memory(s, in, "the key taken");
        watch(s, in, s.scene());

        s.world().enterAt(FathersOffice.ID, s.player(), 120, 100);
        for (Move m : new Solver().solve(Board.startState())) pegs.rotate(m.hub(), !m.label().endsWith("counter-clockwise"));
        run(s, in, 5);
        check(pegs.solved() && s.scene() == null, "the nodes solved: the glass flies first");
        for (int i = 0; i < 60 * 20 && s.scene() == null; i++) { in.poll(); s.update(0.016, in); }
        check(s.scene() != null && inv.has("frag3"), "with the glass in the bag, the office memory starts");
        watch(s, in, s.scene());
        check(s.scene() instanceof ChaseScene, "and the chase follows it");
        HEARD.clear();
    }

    private static void run(Session s, Input in, int frames) {
        for (int i = 0; i < frames; i++) { in.poll(); s.update(0.016, in); }
    }

    /** A memory starts within a few seconds. */
    private static void memory(Session s, Input in, String after) {
        for (int i = 0; i < 60 * 5 && s.scene() == null; i++) { in.poll(); s.update(0.016, in); }
        check(s.scene() != null, after + ": its memory starts");
    }

    /** Each solved puzzle brings its memory once, after a short pause. */
    private static void triggers() {
        Story story = new Story();
        check(story.update(1, false, false, false, false) == null && !story.waiting(), "nothing solved: no memory");
        check(story.update(0.1, true, false, false, false) == null && story.waiting(), "the radio solved: a memory is due after a pause");
        check(story.update(2, true, false, false, false) != null, "...and it starts");
        check(story.update(2, true, false, false, false) == null && !story.waiting(), "...once only");
    }

    /** One frame, with an E now and then to hurry the lines (it also picks the first choice and reaches out). */
    private static void step(Session s, Input in, int i) throws Exception {
        if (i % 40 == 39) press(s, in, KeyEvent.VK_E);
        else { in.poll(); s.update(0.016, in); }
        DialogueBox box = (DialogueBox) fld(Session.class, "box").get(s);
        String now = box.text();
        if (now != null && (HEARD.isEmpty() || !HEARD.get(HEARD.size() - 1).equals(now))) HEARD.add(now);
    }

    private static void press(Session s, Input in, int code) {
        in.keyPressed(key(true, code));
        in.poll(); s.update(0.016, in);
        in.keyReleased(key(false, code));
        in.poll(); s.update(0.016, in);
    }

    /** The part of the introduction the player plays: each of the three things is reached, looked at and read. */
    private static void lookAround(Session s, Input in) throws Exception {
        check(s.scene() instanceof LookAround && s.showsPlayer(), "after coming in, the player walks and looks around");
        LookAround look = (LookAround) s.scene();
        DialogueBox box = (DialogueBox) fld(Session.class, "box").get(s);
        Room room = s.world().getCurrent();
        for (int i = 0; i < look.count(); i++) {
            Point at = look.standBy(i);
            check(!room.findPath(StoryScenes.STOP_X, StoryScenes.STOP_Y, at.x, at.y).isEmpty(), "thing " + i + " can be walked to");
            s.player().moveTo(at.x, at.y);
            in.poll(); s.update(0.016, in);
            check(s.prompt() != null && s.prompt().startsWith("[E] Look at"), "next to thing " + i + " the prompt offers it: " + s.prompt());
            press(s, in, KeyEvent.VK_E);
            check(look.seen() == i + 1, "E looks at it");
            for (int k = 0; k < 1200 && !box.idle(); k++) step(s, in, k);
        }
        in.poll(); s.update(0.016, in);
        check(s.scene() != look, "after the third thing, the headache");
    }

    /** Plays `scene` until the session moves on from it. */
    private static void watch(Session s, Input in, Scene scene) throws Exception {
        for (int i = 0; i < 60 * 240 && s.scene() == scene; i++) step(s, in, i);
        check(s.scene() != scene, "the scene ends");
    }

    private static void run(Session s, Input in, Scene scene) throws Exception {
        HEARD.clear();
        Field f = fld(Session.class, "scene");
        f.set(s, scene);
        watch(s, in, scene);
    }

    /** The lines were shown, in this order. */
    private static void heard(String what, String... ids) {
        int at = 0;
        String missing = null;
        for (String id : ids) {
            int found = -1;
            for (int i = at; i < HEARD.size() && found < 0; i++) if (HEARD.get(i).equals(Script.text(id))) found = i;
            if (found < 0) { missing = id; break; }
            at = found + 1;
        }
        check(missing == null, what + ": its lines come in the script's order" + (missing == null ? "" : " (missing " + missing + " in " + HEARD + ")"));
        HEARD.clear();
    }

    /** The chase, played: each round's three shards are walked onto, then the way on is taken. */
    private static void chase(Session s, Input in) throws Exception {
        ChaseScene scene = (ChaseScene) s.scene();
        Chase c = scene.chase();
        Player p = s.player();
        World w = s.world();
        check(c.darkness() == Fx.darkAlpha(1), "the screen stays black from the office into the chase: no second attack");
        for (int round = 1; round <= 3; round++) {
            for (int i = 0; i < 600 && !(c.running() && c.round() == round); i++) { in.poll(); s.update(0.016, in); }
            check(c.running() && c.round() == round, "chase round " + round + " runs");
            if (round == 1) check(Script.text("CHASE_APPEAR").equals(((DialogueBox) fld(Session.class, "box").get(s)).text()), "and the chase opens with its line");
            for (Object[] shard : Chase.SHARDS[round - 1]) {
                w.enterAt((String) shard[0], p, (int) shard[1] - 1, (int) shard[2] - 1);
                in.poll(); s.update(0.016, in);
            }
            check(c.wayOpen(), "its three shards open the way on");
            if (round < 3) { c.travel(c.wayOn(), p, w); }
        }
        w.enterAt(MCBedroom.ID, p, 10, Chase.ESCAPE_Y + 3);
        in.keyPressed(key(true, KeyEvent.VK_LEFT));
        for (int i = 0; i < 60 && s.scene() == scene; i++) { in.poll(); s.update(0.016, in); }
        in.keyReleased(key(false, KeyEvent.VK_LEFT));
        in.poll();
    }

    /** The encounter, played by being put where each memory lies and then in front of Trauma. */
    private static void boss(Session s, Input in) throws Exception {
        BossScene scene = (BossScene) s.scene();
        in.poll(); s.update(0.016, in);
        BossFight b = scene.fight();
        Player p = s.player();
        for (int i = 0; i < 60 * 60 && s.scene() == scene && !b.won(); i++) {
            if (!b.playing()) {
                int phase = b.phase();
                if (!b.carrying()) {
                    if (phase < BossFight.SPOTS.length) { p.moveTo(BossFight.SPOTS[phase][0] + 1, BossFight.SPOTS[phase][1] + 1); b.use(p); }
                    else {
                        int next = b.piecesHeld();
                        if (next < BossFight.pieceHomes().length) p.moveTo((int) b.pieceX(next), (int) b.pieceY(next));
                    }
                }
                if (b.carrying()) { p.moveTo(b.giveX() - 5, b.giveY() - 5); b.use(p); }
            }
            in.poll(); s.update(0.016, in);
        }
        check(b.won(), "all three stages can be won");
        for (int i = 0; i < 60 * 20 && s.scene() == scene; i++) { in.poll(); s.update(0.016, in); }
    }
}
