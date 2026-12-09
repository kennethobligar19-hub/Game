package game.test;

import game.story.boss.BossFight;
import game.ui.hud.DialogueBox;
import game.story.scenes.Prologue;
import game.ui.Input;
import game.story.Keepsake;
import game.story.Script;
import game.entity.Player;
import game.puzzle.*;
import game.puzzle.dots.*;
import game.world.Room;
import game.engine.Session;
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import static game.test.PuzzleTest.*;
import static game.test.EndgameChecks.*;
import static game.test.NightChecks.*;
import static game.test.SaveChecks.*;

/** Line lengths, clues, whispers. Run through game.test.PuzzleTest. */
@SuppressWarnings("unchecked")
final class TextChecks {
    private TextChecks() { }

    /* One tap of E, as the window would send it. */
    /** 17) No line is cut off before it can be read; a clue never shows once it is done; the whispers stay long enough. */
    static void textChecks() throws Exception {
        System.out.println("17) text: every line gets its time");
        // the keepsakes: the next line (PRO_AFTER_*, then PRO_HEADACHE) waits until the keepsake's own line has been read
        game.story.scenes.Prologue pr = new game.story.scenes.Prologue();
        Inventory pinv = new Inventory();
        Room pRoom = presentWorld().getCurrent();
        Player pp = new Player(game.story.scenes.Prologue.START_X, game.story.scenes.Prologue.START_Y);
        boolean keepsakesRead = true;
        StringBuilder waits = new StringBuilder();
        for (game.story.Keepsake k : game.story.scenes.Prologue.THINGS) {
            game.story.Script.Line said = pr.use(k.id, pinv);
            double t = 0;
            game.story.Script.Line next = null;
            for (int i = 0; i < 60 * 15 && next == null; i++) { pr.update(1 / 60.0, pp, pRoom); next = pr.takeMessage(); t += 1 / 60.0; }
            double need = game.ui.hud.DialogueBox.secondsFor(said);
            keepsakesRead &= next != null && t >= need - 1 / 60.0;
            waits.append(String.format(" %.1f/%.1f", t, need));
        }
        check(keepsakesRead, "the keepsakes' lines are read to the end before the next line comes (s waited / s needed:" + waits + ")");

        // the boss's end: the last memory's line, "It's... getting smaller.", "That shape... it's me." and the shadow's words each get their time
        Session s = new Session(presentWorld(), endgameWorld());
        game.ui.Input in = new game.ui.Input();
        Method jump = mth(Session.class, "jump", int.class);
        jump.invoke(s, 3);
        Field bossF = fld(Session.class, "boss");
        game.story.boss.BossFight boss = (game.story.boss.BossFight) bossF.get(s);
        for (int i = 0; i < 60 * 8 && !boss.mayStep(); i++) { in.poll(); s.update(1 / 60.0, in); }   // the boss has appeared
        for (String[] f : new String[][]{{"phase", "2"}, {"carrying", "true"}}) {
            Field bf = fld(game.story.boss.BossFight.class, f[0]);
            if (f[1].equals("true")) bf.setBoolean(boss, true); else bf.setInt(boss, Integer.parseInt(f[1]));
        }
        Field phasesF = fld(game.story.boss.BossFight.class, "phases");
        Object wind = ((Object[]) phasesF.get(boss))[2];
        Method reset = mth(Class.forName("game.story.boss.BossPhase"), "reset");
        reset.invoke(wind);                                                       // the clipping's phase, as if the slippers had just gone back
        Field boxF = fld(Session.class, "box");
        game.ui.hud.DialogueBox box = (game.ui.hud.DialogueBox) boxF.get(s);
        for (int i = 0; i < 60 * 6 && !box.idle(); i++) { in.poll(); s.update(1 / 60.0, in); }
        s.player().moveTo(boss.giveX(), boss.giveY());
        tapE(s, in);                                                              // the clipping goes back
        String shown = box.text();
        double on = 0;
        List<String> order = new ArrayList<>();
        boolean noneCut = shown != null && shown.equals(game.story.Script.text("BOSS_GIVE_3"));
        StringBuilder cut = new StringBuilder();
        for (int i = 0; i < 60 * 30 && order.size() < 4; i++) {
            in.poll(); s.update(1 / 60.0, in);
            on += 1 / 60.0;
            String now = box.text();
            if (now != null && !now.equals(shown)) {
                double need = shown == null ? 0 : game.ui.hud.DialogueBox.secondsFor(game.story.Script.Line.plain(shown));
                if (on < need - 0.05) { noneCut = false; cut.append(" [").append(shown).append(" cut at ").append(String.format("%.1f", on)).append("]"); }
                order.add(now); shown = now; on = 0;
            } else if (now == null && shown != null) { order.add("(none)"); shown = null; }
        }
        check(noneCut && order.contains(game.story.Script.text("BOSS_SHRINK_1")) && order.contains(game.story.Script.text("BOSS_SHRINK_2"))
                && order.contains(game.story.Script.text("SHADOW_1")),
              "the boss's end: no line cuts off the one before it" + cut + " " + order);

        // the parents' whispers in the boss fight stay up long enough to read, the longest too
        int longest = 0;
        for (int ph = 1; ph <= 3; ph++) for (String id : game.story.Script.ids("WHISPER_" + ph + "_")) longest = Math.max(longest, game.story.Script.text(id).length());
        game.story.Script.Line longLine = game.story.Script.Line.plain("x".repeat(longest));
        check(Math.max(5, game.ui.hud.DialogueBox.secondsFor(longLine) + 0.6) >= 1 + longest / 15.0,
              "the longest whisper (" + longest + " letters) stays up long enough to read");

        // a clue whose item is used up before it could show is dropped: pouring at once gives no "Water for the table"
        Session k = new Session(presentWorld(), endgameWorld());
        Field invF = fld(Session.class, "inv");
        Inventory kinv = (Inventory) invF.get(k);
        game.ui.hud.DialogueBox kbox = (game.ui.hud.DialogueBox) boxF.get(k);
        kbox.show(game.story.Script.Line.plain("You fill the glass with water."));
        kinv.add(Items.CUP_WATER);
        in.poll(); k.update(1 / 60.0, in);                                       // its clue is waiting for the line on screen
        kinv.remove(Items.CUP_WATER.id);                                          // poured into the pitcher before it showed
        boolean clueShown = false;
        for (int i = 0; i < 60 * 12; i++) { in.poll(); k.update(1 / 60.0, in); String now = kbox.text(); clueShown |= now != null && now.contains("Water for the table"); }
        check(!clueShown, "a clue that waited is dropped once its item is used up (no \"Water for the table\" after pouring)");
    }

    static void tapE(Session s, game.ui.Input in) {
        javax.swing.JPanel src = new javax.swing.JPanel();
        in.keyPressed(key(true, KeyEvent.VK_E));
        in.poll(); s.update(0.016, in);
        in.keyReleased(key(false, KeyEvent.VK_E));
        in.poll(); s.update(0.016, in);
    }

}
