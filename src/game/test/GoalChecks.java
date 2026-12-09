package game.test;

import game.story.boss.BossFight;
import game.ui.hud.GoalLine;
import game.ui.hud.InventoryPanel;
import game.ui.Screen;
import game.ui.hud.Tag;
import game.story.scenes.Prologue;
import game.ui.Input;
import game.entity.Player;
import game.puzzle.*;
import game.puzzle.dots.*;
import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.rooms.EmptyLivingRoom;
import game.rooms.PresentLivingRoom;
import game.rooms.TangledRoom;
import game.story.Objectives;
import game.world.Door;
import game.world.Room;
import game.world.World;
import game.engine.Session;
import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.util.*;
import static game.test.PuzzleTest.*;
import static game.test.EndgameChecks.*;
import static game.test.StartChecks.*;

/** The goal line, the hint when stuck, and the tags beside the bag. Run through game.test.PuzzleTest. */
@SuppressWarnings("unchecked")
final class GoalChecks {
    private GoalChecks() { }

    /** Puts him in the middle of the first dark patch (phase 1 cannot see him there; the other phases leave him alone a moment). */
    static Player hideIn(game.story.boss.BossFight b) {
        int[] r = game.story.boss.BossFight.darkPatches()[0];
        Player h = new Player(r[0] + r[2] / 2 - 4, r[1] + r[3] / 2 - 4);
        return h;
    }
    /** One tick standing on the boss's feet (a hit), then back where he was. */
    static void touchBoss(game.story.boss.BossFight b, Player h, Room tangled) {
        int x = h.getX(), y = h.getY();
        h.moveTo(b.bossX() - 4, b.giveY() - 22);
        b.update(0.016, h, tangled);
        h.moveTo(x, y);
    }

    static void goalChecks() throws Exception {
        System.out.println("12) objectives move on, the goal line, and a hint when stuck");
        java.util.EnumSet<Objectives.Fact> used = java.util.EnumSet.noneOf(Objectives.Fact.class);
        boolean texts = true;
        for (Objectives.Objective o : Objectives.all()) {
            texts &= !o.steps().isEmpty();
            for (Objectives.Step s : o.steps()) texts &= s.text != null && !s.text.isBlank();
        }
        for (Objectives.Fact f : Objectives.Fact.values()) {
            Objectives one = new Objectives();
            one.learn(java.util.EnumSet.of(f));
            for (Objectives.Objective o : Objectives.all()) if (!one.done(o.id).isEmpty()) used.add(f);
        }
        check(texts && used.size() == Objectives.Fact.values().length, "every objective has steps with words, and every fact finishes at least one step");

        Objectives k = new Objectives();
        String kitchen = Kitchen.ID;
        String first = k.current(kitchen).text;
        boolean grew = k.learn(java.util.EnumSet.of(Objectives.Fact.HAS_GLASS));
        boolean again = k.learn(java.util.EnumSet.of(Objectives.Fact.HAS_GLASS));
        check(grew && !again && k.current(kitchen).text.equals(first) && k.done(kitchen).size() == 1,
              "a step done out of order is ticked, but the first step not done stays the current one (and learning it twice is no progress)");
        k.learn(java.util.EnumSet.of(Objectives.Fact.TABLE_FREE));
        String afterTable = k.current(kitchen).text;
        k.learn(java.util.EnumSet.noneOf(Objectives.Fact.class));                          // the glass was poured out: nothing is forgotten
        check("Fill it.".equals(afterTable) && "Fill it.".equals(k.current(kitchen).text) && k.done(kitchen).size() == 2,
              "the kitchen moves on: table, glass, then \"Fill it.\"; a fact that is no longer true keeps its step done");
        check(!k.hints(kitchen).isEmpty() && k.hints(kitchen).get(0).equals(Objectives.of(kitchen).steps().get(2).hints().get(0)),
              "the hints start with the current step's own, then the room's");
        k.learn(java.util.EnumSet.of(Objectives.Fact.GLASS_FULL, Objectives.Fact.WATER_SOLVED, Objectives.Fact.KEY_TAKEN));
        check(k.finished(kitchen) && k.current(kitchen) == null, "every kitchen step done: the room is finished");
        k.learn(java.util.EnumSet.allOf(Objectives.Fact.class));
        boolean allDone = true;
        for (String id : new String[]{LivingRoom.ID, Kitchen.ID, Bathroom.ID, MCBedroom.ID, FathersOffice.ID, EmptyLivingRoom.ID}) allDone &= k.finished(id);
        check(allDone && !k.finished(PresentLivingRoom.ID), "every fact reached: every room of the Past and the emptied living room are done (the Present's goal is its scene's)");

        // the goal line in a real game: the Past, the living room
        World present = new World(); present.addRoom(new PresentLivingRoom()); present.start(PresentLivingRoom.ID);
        World past = new World();
        past.addRoom(new LivingRoom()); past.addRoom(new Bathroom()); past.addRoom(new Kitchen()); past.addRoom(new FathersOffice()); past.addRoom(new MCBedroom());
        past.start(LivingRoom.ID);
        Session s = new Session(present, past);
        Field wf = fld(Session.class, "world");
        Field pf = fld(Session.class, "prologue");
        ((game.story.scenes.Prologue) pf.get(s)).skip(s.player());
        wf.set(s, past);
        game.ui.Input in = new game.ui.Input();
        s.update(0.016, in);
        boolean quietWhileBanner = s.goal() == null;
        for (int i = 0; i < 60 * 8; i++) s.update(0.016, in);
        String[] g0 = s.goal();
        check(quietWhileBanner && g0 != null && "Memory fragments 0/4".equals(g0[0])
              && ("Living Room: " + Objectives.of(LivingRoom.ID).steps().get(0).text).equals(g0[1]),
              "the Past: the goal line waits for the NEW OBJECTIVE banner, then shows the fragments (0/4) and the room's current step");
        for (Door d : past.getRoom(LivingRoom.ID).getDoors()) if (!d.getTargetRoomId().equals(FathersOffice.ID)) d.unlock();
        s.update(0.016, in);
        String[] g1 = s.goal();
        check(g1 != null && ("Living Room: " + Objectives.of(LivingRoom.ID).steps().get(1).text).equals(g1[1]), "the shadowed doors are free: the living room's step moves on to the locked door");
        boolean hintSeen = false; double t = 0;
        for (int i = 0; i < 60 * 95 && !hintSeen; i++) { s.update(0.016, in); t += 0.016; String[] g = s.goal(); hintSeen = s.hinting() && g != null && g[1].endsWith("(Q: notebook)"); }
        check(hintSeen && t >= Session.STUCK_AFTER - 0.1, "no progress for " + (int) Session.STUCK_AFTER + " s: the sub line shows a hint (after " + Math.round(t) + " s)");
        past.getRoom(LivingRoom.ID).doorTo(FathersOffice.ID).unlock();
        s.update(0.016, in);
        String[] g2 = s.goal();
        check(!s.hinting() && g2 != null && ("Living Room: " + Session.DONE_HERE).equals(g2[1]), "progress ends the hint at once, and a finished room says so");

        // out of the way: the goal line never covers floor he can walk on; where his head can reach it, it steps aside
        java.awt.image.BufferedImage pic = new java.awt.image.BufferedImage(game.ui.Screen.VIEW_W, game.ui.Screen.VIEW_H, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D gg = pic.createGraphics();
        String longest = "Memory fragments 4/4", longSub = "";
        for (Objectives.Objective o : Objectives.all()) {
            for (Objectives.Step st : o.steps()) if ((o.room + ": " + st.text).length() > longSub.length()) longSub = o.room + ": " + st.text;
            for (String h : new Objectives().hints(o.id)) if ((h + "  (Q: notebook)").length() > longSub.length()) longSub = h + "  (Q: notebook)";
        }
        for (Item it : allItems()) if (it.clue != null && ("Clue: " + it.clue).length() > longSub.length()) longSub = "Clue: " + it.clue;   // a finished room shows its clue
        // the Past: a side column on the left (title + objective); the chase and the boss: only a title, on the right
        String fightTitle = "Give it back to the shadow";
        for (String ft : new String[]{"Find the new door in your room", "Gather the light shards 3/3", "Gather the torn clipping 4/4", "Give it back to the shadow", "Follow the slippers' prints"})
            if (game.ui.hud.GoalLine.area(gg, ft, null, false).height >= game.ui.hud.GoalLine.area(gg, fightTitle, null, false).height) fightTitle = ft;
        Rectangle band = game.ui.hud.GoalLine.area(gg, longest, longSub, true), bandR = game.ui.hud.GoalLine.area(gg, fightTitle, null, false);
        boolean fits = band.width <= 140 && band.height <= 48 && bandR.x >= game.ui.Screen.VIEW_W / 2, clearFloor = true;
        Room[] rooms = {new LivingRoom(), new Bathroom(), new Kitchen(), new FathersOffice(), new MCBedroom(), new EmptyLivingRoom(), new TangledRoom()};
        for (Room r : rooms) {
            r.setup();
            int ox = (game.ui.Screen.VIEW_W - r.getWidth()) / 2, oy = (game.ui.Screen.VIEW_H - r.getHeight()) / 2;
            Door d0 = r.getDoors().isEmpty() ? null : r.getDoors().get(0);
            int fx = d0 == null ? game.story.boss.BossFight.START_X : d0.getSpawnX(), fy = d0 == null ? game.story.boss.BossFight.START_Y : d0.getSpawnY();
            for (int key : flood(r, fx, fy)) {
                Rectangle box = new Rectangle(key / 1000 + ox, key % 1000 + oy, 10, 10);
                boolean full = r.getWidth() >= game.ui.Screen.VIEW_W;   // a room the size of the view: the column reaches its floor, and steps aside (below)
                if ((!full && box.intersects(band)) || box.intersects(bandR)) { clearFloor = false; System.out.println("    covers floor in " + r.getId() + " at " + box); break; }
            }
        }
        check(fits && clearFloor, "the goal line is a narrow side column (" + band.width + "x" + band.height + " px at most) that covers no floor in the smaller rooms; the fights' title (right) covers none anywhere");
        game.ui.hud.GoalLine line = new game.ui.hud.GoalLine();
        Rectangle him = new Rectangle(band.x + 20, 0, 16, 32);
        for (int i = 0; i < 60; i++) { line.draw(gg, longest, longSub, false, null, true); line.tick(0.016); }
        double clear = line.shown();
        for (int i = 0; i < 60; i++) { line.draw(gg, longest, longSub, false, him, true); line.tick(0.016); }
        double over = line.shown();
        check(over < clear * 0.3, "standing under it, the goal line fades almost away (" + Math.round(clear * 100) + "% -> " + Math.round(over * 100) + "%)");
        gg.dispose();
    }
    /** The tags beside the tab: "In use" follows the selected item (and hides when it is scrolled out of view); "Notes updated" stays until the book is opened. */
    static void tagChecks() {
        System.out.println("10) tags beside the tab: In use, Notes updated");
        Inventory bag = new Inventory();
        game.ui.hud.Tag.InUseTag inUse = new game.ui.hud.Tag.InUseTag();
        check(inUse.text(bag) == null, "In use: nothing selected, no tag");
        for (int i = 0; i < 7; i++) bag.add(new Item("it" + i, "Thing " + i, "i_key"));
        bag.scrollBy(-Inventory.CAPACITY);                                                  // adding scrolled to the newest item: back to the top
        bag.select(2);
        check("In use".equals(inUse.text(bag)) && inUse.centerY(bag) == game.ui.hud.InventoryPanel.slotCenter(2).y, "In use: sits level with the selected slot");
        bag.select(2);
        check(inUse.text(bag) == null, "In use: gone when the item is put away");
        bag.select(0); bag.scrollBy(1);
        check(inUse.text(bag) == null, "In use: hidden while the selected item is scrolled out of view");
        bag.scrollBy(-1);
        check(inUse.text(bag) != null, "In use: back when it scrolls into view");
        game.ui.hud.Tag.NotesTag notes = new game.ui.hud.Tag.NotesTag();
        check(notes.text(bag) == null, "Notes updated: not showing at first");
        notes.mark();
        check("Notes updated".equals(notes.text(bag)) && notes.centerY(bag) == game.ui.hud.InventoryPanel.BOOK_CENTER_Y, "Notes updated: shows beside the notebook after an update");
        notes.clear();
        check(notes.text(bag) == null, "Notes updated: gone once the notebook has been opened");
        game.ui.hud.Tag any = inUse;
        any = notes;                                                                        // polymorphism: both are drawn through the one Tag type
        check(any.text(bag) == null, "both kinds are used through Tag");
    }

}
