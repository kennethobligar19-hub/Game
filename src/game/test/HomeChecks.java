package game.test;

import game.story.scenes.ThatNight;
import game.story.scenes.Aftermath;
import game.story.scenes.Ending;
import game.ui.hud.DialogueBox;
import game.ui.Screen;
import game.ui.Input;
import game.story.Script;
import game.Sound;
import game.puzzle.*;
import game.puzzle.dots.*;
import game.rooms.PresentLivingRoom;
import game.world.Door;
import game.world.Hotspot;
import game.engine.Session;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import static game.test.PuzzleTest.*;
import static game.test.EndgameChecks.*;
import static game.test.SaveChecks.*;
import static game.test.TextChecks.*;

/** The Present after waking: the key, the safe, the call, the two endings. Run through game.test.PuzzleTest. */
@SuppressWarnings("unchecked")
final class HomeChecks {
    private HomeChecks() { }

    /** 18) The Present after waking: the key, the office, the safe, the call, the front door, the two endings. */
    static void homeChecks() throws Exception {
        System.out.println("18) home again: the key, the office, the safe, the call, the choice, the endings");
        Session s = new Session(presentWorld(), endgameWorld());
        game.ui.Input in = new game.ui.Input();
        Method jump = mth(Session.class, "jump", int.class);
        jump.invoke(s, 4);
        Field invF = fld(Session.class, "inv");
        Inventory inv = (Inventory) invF.get(s);
        Field boxF = fld(Session.class, "box");
        game.ui.hud.DialogueBox box = (game.ui.hud.DialogueBox) boxF.get(s);
        PresentLivingRoom living = (PresentLivingRoom) s.world().getRoom(PresentLivingRoom.ID);
        game.rooms.PresentFathersOffice office = (game.rooms.PresentFathersOffice) s.world().getRoom(game.rooms.PresentFathersOffice.ID);
        List<String> texts = new ArrayList<>();

        check(s.inPresent() && s.darkness() == 0 && living.getDoors().isEmpty(), "just woken in the Present: no dream effect, and every doorway is still shut");
        boolean glassLeft = false;
        for (int i = 0; i < 4; i++) glassLeft |= inv.has(game.puzzle.Fragments.ITEMS[i].id);
        check(!glassLeft, "the memory glass stays behind in the Past: none of it is in the bag back in the Present");
        check(s.player().getX() == game.story.scenes.Prologue.FALL_X && s.player().getY() == game.story.scenes.Prologue.FALL_Y, "back in the Present the MC lies where the MC passed out at the start (in front of the old clock)");
        Sound.clearLog();
        runFrames(s, in, box, texts, 60 * 8);
        check(!living.getDoors().isEmpty() && Sound.recent().contains("key_drop") && texts.contains(game.story.Script.text("KEY_1")),
              "a key falls in the living room (a sound, a line), and the office doorway becomes a door");
        game.world.Door officeDoor = living.getDoors().get(0);
        check(officeDoor.isLocked() && "presentkey".equals(officeDoor.getLockItem()) && officeDoor.getTargetRoomId().equals(game.rooms.PresentFathersOffice.ID),
              "that door leads to the Present office and takes the key that fell");

        // the key: lying there, picked up with E
        int[] at = standNear(living, game.story.scenes.ThatNight.WAKE_X, game.story.scenes.ThatNight.WAKE_Y, "presentkey_spot");
        check(at != null, "the key can be reached from where the MC woke");
        s.player().moveTo(at[0], at[1]);
        runFrames(s, in, box, texts, 2); tapE(s, in); runFrames(s, in, box, texts, 30);
        check(inv.has("presentkey") && texts.contains(game.story.Script.text("KEY_2")), "E picks the key up (and says so)");

        // the door: select the key, E on the door
        int idx = 0; for (int i = 0; i < inv.items().size(); i++) if (inv.items().get(i).id.equals("presentkey")) idx = i;
        Rectangle db = officeDoor.getBounds();
        s.player().moveTo(db.x - 12, db.y + 8);
        inv.select(idx);
        runFrames(s, in, box, texts, 2); tapE(s, in); runFrames(s, in, box, texts, 20);
        check(!officeDoor.isLocked() && !inv.has("presentkey"), "the key opens the office door and is used up");
        s.world().travel(officeDoor, s.player());
        check(s.world().getCurrent() == office, "through the door: the Present office");

        // the safe: E, the papers, and then the call
        int[] atSafe = standNear(office, s.player().getX(), s.player().getY(), "papa_safe");
        check(atSafe != null, "the safe can be reached in the office");
        s.player().moveTo(atSafe[0], atSafe[1]);
        Sound.clearLog(); texts.clear();
        runFrames(s, in, box, texts, 2); tapE(s, in);
        boolean safeHeard = Sound.recent().contains("safe_unlock");
        int fx = s.player().getX(), fy = s.player().getY();
        boolean frozen = true;
        for (int i = 0; i < 60 * 40 && !(!s.scenePlaying() && s.goal() != null && s.goal()[0].contains("Leave")); i++) {
            in.poll(); s.update(1 / 60.0, in);
            String now = box.text(); if (now != null && (texts.isEmpty() || !texts.get(texts.size() - 1).equals(now))) texts.add(now);
            if (s.scenePlaying()) frozen &= s.player().getX() == fx && s.player().getY() == fy;
            if (i % 50 == 49 && s.scenePlaying()) tapE(s, in);                   // skips the line being typed, never the one after
        }
        List<String> want = new ArrayList<>();
        for (String id : new String[]{"DOC_1", "CALL_0", "CALL_1", "CALL_2", "CALL_3", "CALL_4", "CALL_END"}) want.add(game.story.Script.text(id));
        List<String> got = new ArrayList<>(texts); got.retainAll(want);
        List<String> heard = Sound.recent();
        check(inv.has("document") && safeHeard, "E on the safe opens it and takes Papa's papers");
        check(got.equals(want), "the papers, then the call: the MC answers, the voice warns about the mother, \"...Mama.\" " + got);
        check(heard.indexOf("phone_ring") >= 0 && heard.indexOf("phone_ring") < heard.indexOf("door_close"), "the phone rings first and the line clicks dead at the end");
        check(frozen && !s.scenePlaying() && s.goal()[0].contains("Leave") && !hasHotspot(office, "papa_safe"),
              "the MC stood still for the call, then walks free; the safe is empty; the goal says to leave");

        // the front door: the choice
        s.world().travel(office.getDoors().get(0), s.player());
        game.world.Hotspot front = null; for (game.world.Hotspot h : living.getHotspots()) if (h.getId().equals("entrance")) front = h;
        s.player().moveTo(front.getArea().x + 10, front.getArea().y);
        runFrames(s, in, box, texts, 2); tapE(s, in); runFrames(s, in, box, texts, 2);
        Field choiceF = fld(Session.class, "choice");
        check(choiceF.get(s) != null && s.ending() == null, "E on the front door opens the choice (the game stands still)");
        tapKey(s, in, KeyEvent.VK_S); tapE(s, in);
        check(s.ending() == game.story.scenes.Ending.Kind.LEAK_IT, "the second choice, let the truth out, picks the newspaper ending");

        // the other choice (a fresh run to the same point)
        Session s2 = new Session(presentWorld(), endgameWorld());
        jump.invoke(s2, 4);
        Field afterF = fld(Session.class, "after");
        game.story.scenes.Aftermath after2 = (game.story.scenes.Aftermath) afterF.get(s2);
        check(!after2.frontOpen(), "before the call, the front door is not open to the choice");
        s2.player().moveTo(front.getArea().x + 10, front.getArea().y);
        for (int i = 0; i < 4; i++) { in.poll(); s2.update(1 / 60.0, in); }
        tapE(s2, in);
        Field box2F = fld(Session.class, "box");
        check(choiceF.get(s2) == null && s2.ending() == null, "before the call, the front door only says it is locked (no choice)");

        // the endings, and back to the title menu
        Session s3 = new Session(presentWorld(), endgameWorld());
        jump.invoke(s3, 4);
        Field endF = fld(Session.class, "ending");
        endF.set(s3, game.story.scenes.Ending.Kind.LEAVE_IT);
        game.engine.GameFlow flow = new game.engine.GameFlow(new FixedSession(s3));
        for (int i = 0; i < 60; i++) { in.poll(); flow.update(0.016, in); }
        tapKeyFlow(flow, in, KeyEvent.VK_ENTER);
        for (int i = 0; i < 300 && flow.stage() == game.engine.GameFlow.Stage.TITLE; i++) { in.poll(); flow.update(0.016, in); }
        for (int i = 0; i < 60 * 40 && flow.stage() != game.engine.GameFlow.Stage.PLAY && flow.stage() != game.engine.GameFlow.Stage.ENDING; i++) { tapKeyFlow(flow, in, KeyEvent.VK_E); }
        in.poll(); flow.update(0.016, in);
        check(flow.stage() == game.engine.GameFlow.Stage.ENDING && flow.ending() != null, "an ending picked in the game starts the ending scene");
        List<String> apt = new ArrayList<>();
        for (int i = 0; i < 60 * 60 && flow.stage() == game.engine.GameFlow.Stage.ENDING; i++) {
            in.poll(); flow.update(1 / 60.0, in);
            String now = flow.ending() == null ? null : flow.ending().line(); if (now != null && (apt.isEmpty() || !apt.get(apt.size() - 1).equals(now))) apt.add(now);
        }
        check(apt.equals(List.of(game.story.Script.text("APT_1"), game.story.Script.text("APT_2"), game.story.Script.text("APT_3"))),
              "the apartment: the mother says her three lines (" + apt + ")");
        check(flow.stage() == game.engine.GameFlow.Stage.TITLE && flow.session() == null && flow.ending() == null, "then the title menu again, with no game kept");

        // the newspaper: the circled article about the father first (the headline, then the red pen); the mother's news below it, later
        int[][] banner = {{60, 12, 292, 38}}, below = {{20, 162, 332, 190}};
        check(differ(frame(in, 0.9, banner[0]), frame(in, 2.0, banner[0])), "the newspaper's headline banner comes in first");
        check(frame(in, 2.0, below[0]).length > 0 && !differ(frame(in, 2.0, below[0]), frame(in, 4.5, below[0])), "nothing is under the circle yet while the article is read (the pen circles it first)");
        check(differ(frame(in, 4.5, below[0]), frame(in, 8.0, below[0])), "later, under the circle, the news about the mother comes in");
        check(differ(frame(in, 2.0, new int[]{0, 70, 60, 120}), frame(in, 4.5, new int[]{0, 70, 60, 120})), "the red pen draws its circle round the article");
        check(game.story.scenes.Ending.HEADLINE.contains("TRUTH") && game.story.scenes.Ending.SUBHEAD.contains("Killing") && !String.join(" ", game.story.scenes.Ending.STORY).contains("widow")
              && !(game.story.scenes.Ending.HEADLINE + game.story.scenes.Ending.SUBHEAD).toUpperCase().contains("WIDOW") && game.story.scenes.Ending.ITEM_HEAD.contains("WIDOW"),
              "the circled article is about the father only; the widow is in the item below it");
    }
    static void tapKeyFlow(game.engine.GameFlow flow, game.ui.Input in, int key) {
        javax.swing.JPanel src = new javax.swing.JPanel();
        in.keyPressed(key(true, key));
        in.poll(); flow.update(0.016, in);
        in.keyReleased(key(false, key));
        in.poll(); flow.update(0.016, in);
    }

    /** Runs `frames` ticks, collecting each new line of dialogue the box shows into `texts`. */
    static void runFrames(Session s, game.ui.Input in, game.ui.hud.DialogueBox box, List<String> texts, int frames) {
        for (int i = 0; i < frames; i++) {
            in.poll();
            s.update(1 / 60.0, in);
            String now = box.text();
            if (now != null && (texts.isEmpty() || !texts.get(texts.size() - 1).equals(now))) texts.add(now);
        }
    }

    /** The pixels of `area` {x0, y0, x1, y1} of the leak-it ending, `secs` seconds in. */
    static int[] frame(game.ui.Input in, double secs, int[] area) {
        game.story.scenes.Ending e = new game.story.scenes.Ending(game.story.scenes.Ending.Kind.LEAK_IT);
        for (double t = 0; t < secs; t += 1 / 60.0) { in.poll(); e.update(1 / 60.0, in); }
        java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(game.ui.Screen.TOTAL_W, game.ui.Screen.VIEW_H, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = im.createGraphics(); e.draw(g); g.dispose();
        int[] px = new int[(area[2] - area[0]) * (area[3] - area[1])];
        im.getRGB(area[0], area[1], area[2] - area[0], area[3] - area[1], px, 0, area[2] - area[0]);
        return px;
    }

    static boolean differ(int[] a, int[] b) { return !java.util.Arrays.equals(a, b); }
}
