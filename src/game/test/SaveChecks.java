package game.test;

import game.ui.TitleScreen;
import game.ui.hud.DialogueBox;
import game.story.scenes.Prologue;
import game.ui.Input;
import game.puzzle.*;
import game.puzzle.dots.*;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.rooms.EmptyLivingRoom;
import game.rooms.PresentLivingRoom;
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
import static game.test.PuzzleTest.*;
import static game.test.NightChecks.*;

/** Save points and Continue. Run through game.test.PuzzleTest. */
@SuppressWarnings("unchecked")
final class SaveChecks {
    private SaveChecks() { }

    /** 19) Save points: what is saved, that Continue plays a new game forward to it exactly, the file, and the menu. */
    static void saveChecks() throws Exception {
        System.out.println("19) save points: saved at calm moments, Continue rebuilds the same game, the file and the menu");
        game.ui.Input in = new game.ui.Input();
        Method factsNow = mth(Session.class, "facts");
        Field invF = fld(Session.class, "inv");
        game.engine.SaveGame.Stage PAST = game.engine.SaveGame.Stage.PAST;

        // the Past: every step of the chain, in the order the house allows them. Loading each prefix must give a game whose own
        // state (worked out fresh from the puzzles, the bag and the doors) is exactly those steps
        Objectives.Fact[] chain = {Objectives.Fact.RADIO_SOLVED, Objectives.Fact.DOORS_FREE, Objectives.Fact.MIRROR_SEEN, Objectives.Fact.MIRROR_ITEMS,
                Objectives.Fact.MIRROR_SOLVED, Objectives.Fact.TABLE_FREE, Objectives.Fact.HAS_GLASS, Objectives.Fact.GLASS_FULL,
                Objectives.Fact.WATER_SOLVED, Objectives.Fact.KEY_TAKEN, Objectives.Fact.OFFICE_OPEN, Objectives.Fact.SAFE_OPEN};
        boolean allSame = true; String firstWrong = "";
        EnumSet<Objectives.Fact> done = EnumSet.noneOf(Objectives.Fact.class);
        for (int i = 0; i <= chain.length; i++) {
            if (i > 0) done.add(chain[i - 1]);
            Session s = new Session(presentWorld(), pastWorld());
            s.restore(new game.engine.SaveGame(PAST, done, Set.of(LivingRoom.ID), null, 0, 0));
            Object now = factsNow.invoke(s);
            if (!now.equals(done) && allSame) { allSame = false; firstWrong = done + " came back as " + now; }
        }
        check(allSame, "every step of the Past, loaded, gives a game whose puzzles, bag and doors say exactly those steps " + firstWrong);

        Session s = new Session(presentWorld(), pastWorld());
        s.restore(new game.engine.SaveGame(PAST, done, Set.of(LivingRoom.ID, Kitchen.ID), null, 0, 0));
        Inventory bag = (Inventory) invF.get(s);
        check(bag.has(Fragments.ITEMS[Fragments.RADIO].id) && bag.has(Fragments.ITEMS[Fragments.MIRROR].id) && bag.has(Items.CODE_PAPER.id)
                && !bag.has(Items.OFFICE_KEY.id) && !bag.has(Items.CUP_WATER.id) && !bag.has(Items.HAIR_TIE.id),
              "the bag after the whole chain: the two fragments and the code paper; the key, the glass and the mirror's things used up");
        check(s.world().getCurrent().getId().equals(LivingRoom.ID) && s.player().getX() == Prologue.FALL_X, "with no room saved he stands where he woke in the Past");
        game.engine.SaveGame here = s.savePoint();
        check(here != null && here.stage == PAST && here.facts.equals(done) && here.rooms.contains(Kitchen.ID), "a loaded game saves the same point again (stage, steps, rooms announced)");
        idle(s, in, 30);
        check(s.savePoint() != null && !s.savePoint().isAheadOf(here), "standing still is not progress: nothing new to save");
        Field boxF = fld(Session.class, "box");
        check(Session.CONTINUED.equals(((game.ui.hud.DialogueBox) boxF.get(s)).text()), "a continued game opens on the line: Continued from the last save point.");
        Field pegF = fld(Session.class, "pegs");
        for (Move m : new Solver().solve(Board.startState())) ((PegPuzzle) pegF.get(s)).rotate(m.hub(), !m.label().endsWith("counter-clockwise"));
        check(s.savePoint() == null, "once the vault is solved no Past save is made: the chase round 1 is the next save point");

        // where he stood: kept when it is free floor, else he wakes by the clock
        Door bedDoor = pastWorld().getRoom(MCBedroom.ID).doorTo(LivingRoom.ID);
        Session at = new Session(presentWorld(), pastWorld());
        at.restore(new game.engine.SaveGame(PAST, done, Set.of(), MCBedroom.ID, bedDoor.getSpawnX(), bedDoor.getSpawnY()));
        check(at.world().getCurrent().getId().equals(MCBedroom.ID) && at.player().getX() == bedDoor.getSpawnX(), "the room and the spot he was in come back");
        Session bad = new Session(presentWorld(), pastWorld());
        bad.restore(new game.engine.SaveGame(PAST, done, Set.of(), MCBedroom.ID, -50, -50));
        check(bad.world().getCurrent().getId().equals(LivingRoom.ID), "a spot inside a wall is never used: he wakes by the clock instead");

        // the endgame stages: each one loads into the right place, and once it is calm it saves itself as the same stage
        for (game.engine.SaveGame.Stage st : game.engine.SaveGame.Stage.values()) {
            if (st == PAST) continue;
            Session e = new Session(presentWorld(), pastWorld());
            e.restore(new game.engine.SaveGame(st, EnumSet.noneOf(Objectives.Fact.class), Set.of(), null, 0, 0));
            idleUntilSaved(e, in, 60 * 8);
            game.engine.SaveGame got = e.savePoint();
            check(got != null && got.stage == st, st + ": loaded, it is the same save point again (" + (got == null ? "none" : got.stage) + ")");
        }
        Session photo = new Session(presentWorld(), pastWorld());
        photo.restore(new game.engine.SaveGame(game.engine.SaveGame.Stage.EMPTY_ROOM, EnumSet.of(Objectives.Fact.FRAME_WHOLE), Set.of(), null, 0, 0));
        check(((EmptyLivingRoom) photo.world().getRoom(EmptyLivingRoom.ID)).frontDoorOpen(), "the emptied living room with the photo whole: the door to the boss is open");

        // the file: written and read back the same; broken or missing means no save, never a crash
        here.write();
        game.engine.SaveGame back = game.engine.SaveGame.load();
        check(back != null && back.stage == here.stage && back.facts.equals(here.facts) && back.rooms.equals(here.rooms) && !back.isAheadOf(here) && !here.isAheadOf(back),
              "a save point is written to the file and read back the same");
        java.nio.file.Files.writeString(TEST_SAVE, "stage=NO_SUCH_STAGE\nfacts=WHAT\n");
        check(game.engine.SaveGame.load() == null && !game.engine.SaveGame.exists(), "a broken save file is no save (no crash)");
        java.nio.file.Files.deleteIfExists(TEST_SAVE);
        check(!game.engine.SaveGame.exists(), "no file: nothing to continue");

        // the menu: Continue only when there is a save, first; New game second; Quit always last
        check(new TitleScreen().options().equals(List.of("PLAY", "QUIT")) && new TitleScreen(true).options().equals(List.of("CONTINUE", "NEW GAME", "QUIT")),
              "the menu shows Continue and New game only when there is a save point");
        javax.swing.JPanel src = new javax.swing.JPanel();
        new game.engine.SaveGame(game.engine.SaveGame.Stage.CHASE_2, EnumSet.noneOf(Objectives.Fact.class), Set.of(), null, 0, 0).write();
        game.engine.GameFlow flow = new game.engine.GameFlow(new FreshSessions(false));
        check(flow.title().options().get(0).equals("CONTINUE"), "with a save on disk the title menu opens on Continue");
        pressKey(in, KeyEvent.VK_E);
        for (int i = 0; i < 120 && flow.stage() == game.engine.GameFlow.Stage.TITLE; i++) { in.poll(); flow.update(1 / 60.0, in); }
        check(flow.stage() == game.engine.GameFlow.Stage.PLAY && flow.intro() == null, "Continue skips the siren scene and goes straight into the game");
        for (int i = 0; i < 60 * 3; i++) { in.poll(); flow.update(1 / 60.0, in); }
        check(flow.session().chaseRound() == 2 && game.engine.SaveGame.load().stage == game.engine.SaveGame.Stage.CHASE_2,
              "... at the save point: the chase, round 2 (and the save still says so)");

        // a new game saves itself: Play, the siren scene skipped (Esc), the opening read, then the F10 jump to the emptied living room
        java.nio.file.Files.deleteIfExists(TEST_SAVE);
        game.engine.GameFlow fresh = new game.engine.GameFlow(new FreshSessions(false));
        pressKey(in, KeyEvent.VK_E);
        for (int i = 0; i < 120 && fresh.stage() == game.engine.GameFlow.Stage.TITLE; i++) { in.poll(); fresh.update(1 / 60.0, in); }
        in.keyPressed(key(true, KeyEvent.VK_ESCAPE));
        in.keyReleased(key(false, KeyEvent.VK_ESCAPE));
        for (int i = 0; i < 300 && fresh.stage() != game.engine.GameFlow.Stage.PLAY; i++) { in.poll(); fresh.update(1 / 60.0, in); }
        for (int i = 0; i < 60 * 10; i++) { in.poll(); fresh.update(1 / 60.0, in); }
        check(fresh.stage() == game.engine.GameFlow.Stage.PLAY && !game.engine.SaveGame.exists(), "the Present (before the collapse) is never saved");
        pressKey(in, KeyEvent.VK_ENTER);                                  // the controls overlay (after the opening) waits for ENTER
        for (int i = 0; i < 5; i++) { in.poll(); fresh.update(1 / 60.0, in); }
        in.keyPressed(key(true, KeyEvent.VK_F10));
        in.keyReleased(key(false, KeyEvent.VK_F10));
        for (int i = 0; i < 60 * 3; i++) { in.poll(); fresh.update(1 / 60.0, in); }
        game.engine.SaveGame auto = game.engine.SaveGame.load();
        check(auto != null && auto.stage == game.engine.SaveGame.Stage.EMPTY_ROOM, "the game saved itself on reaching the emptied living room (" + (auto == null ? "no save" : auto.stage) + ")");
        java.nio.file.Files.deleteIfExists(TEST_SAVE);
    }

    static World presentWorld() {
        World w = new World(); w.addRoom(new PresentLivingRoom()); w.addRoom(new game.rooms.PresentFathersOffice()); w.start(PresentLivingRoom.ID); return w;
    }
    static void tapKey(Session s, game.ui.Input in, int key) {
        javax.swing.JPanel src = new javax.swing.JPanel();
        in.keyPressed(key(true, key));
        in.poll(); s.update(0.016, in);
        in.keyReleased(key(false, key));
        in.poll(); s.update(0.016, in);
    }
    /** Where in `room` the player's 10x10 box can stand next to the hotspot `id`, walking from (x, y) (breadth-first), or null. */
    static int[] standNear(Room room, int x, int y, String id) {
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>(); Set<Integer> seen = new HashSet<>();
        q.add(new int[]{x, y}); seen.add(x * 1000 + y);
        while (!q.isEmpty()) {
            int[] p = q.poll();
            Hotspot h = room.hotspotNear(new Rectangle(p[0], p[1], 10, 10));
            if (h != null && h.getId().equals(id)) return p;
            for (int[] d : new int[][]{{2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
                int nx = p[0] + d[0], ny = p[1] + d[1];
                if (nx < 0 || ny < 0 || nx > 310 || ny > 182 || seen.contains(nx * 1000 + ny) || room.isBlocked(new Rectangle(nx, ny, 10, 10))) continue;
                seen.add(nx * 1000 + ny); q.add(new int[]{nx, ny});
            }
        }
        return null;
    }

}
