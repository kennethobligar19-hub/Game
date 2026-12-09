package game.test;

import game.story.boss.BossFight;
import game.story.scenes.ThatNight;
import game.ui.hud.DialogueBox;
import game.ui.hud.GoalLine;
import game.ui.Screen;
import game.ui.fx.Pal;
import game.ui.Input;
import game.story.Script;
import game.Sound;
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
import game.story.Chase;
import game.world.World;
import game.engine.Session;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import static game.test.PuzzleTest.*;
import static game.test.EndgameChecks.*;
import static game.test.SaveChecks.*;
import static game.test.TextChecks.*;

/** That night's scenes and the end of the boss fight. Run through game.test.PuzzleTest. */
@SuppressWarnings("unchecked")
final class NightChecks {
    private NightChecks() { }

    /** The chase's few lines, the stranger's blue eyes, and the end: the shadow's words, what came after the shot, the Present. */
    static void nightChecks() throws Exception {
        System.out.println("16) the chase's lines, that night, and the end");
        // the chase: each line once a game; a death says only "Again..."
        World w = endgameWorld();
        Player p = new Player(Chase.START_X, Chase.START_Y);
        Chase c = new Chase();
        c.start();
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < 600 && !c.running(); i++) { c.update(0.016, p, w); game.story.Script.Line l = c.takeMessage(); if (l != null) lines.add(l.id()); }
        for (int death = 0; death < 2; death++) {
            c.putShadow(p.getX() + 14, p.getY(), w);
            for (int i = 0; i < 60 * 40 && c.running(); i++) { c.update(0.016, p, w); game.story.Script.Line l = c.takeMessage(); if (l != null) lines.add(l.id()); }
            for (int i = 0; i < 400 && !c.running(); i++) { c.update(0.016, p, w); game.story.Script.Line l = c.takeMessage(); if (l != null) lines.add(l.id()); }
        }
        check(lines.equals(List.of("CHASE_APPEAR", "CHASE_CAUGHT", "CHASE_CAUGHT")), "the chase says little: the shadow appears once; each death only \"Again...\" " + lines);

        // the goal line: the same goal back after a blackout is not news (only a new goal is bright)
        game.ui.hud.GoalLine gl = new game.ui.hud.GoalLine();
        boolean freshFirst = bar(gl, "Gather the light shards 0/3") == (game.ui.fx.Pal.LIGHT.getRGB() & 0xffffff);
        for (int i = 0; i < 60 * 6; i++) gl.tick(1 / 60.0);
        bar(gl, null);
        int again = bar(gl, "Gather the light shards 0/3"), gold = game.ui.fx.Pal.GOLD.getRGB() & 0xffffff;
        boolean settledAgain = dist(again, gold) < dist(again, game.ui.fx.Pal.LIGHT.getRGB() & 0xffffff);   // gold (drawn faintly), not the bright light
        boolean freshNew = bar(gl, "Gather the light shards 1/3") == (game.ui.fx.Pal.LIGHT.getRGB() & 0xffffff);
        check(freshFirst && settledAgain && freshNew, "the goal line flashes for a new goal, not for the same one back after a blackout");

        // the knock: the stranger in the doorway has blue eyes, not the shadow's red
        w = endgameWorld();
        p = new Player(10, 10);
        game.story.scenes.ThatNight night = new game.story.scenes.ThatNight();
        night.playKnock(w, p);
        int blue = 0, red = 0, papa = 0, blood = 0;
        int bloodRgb = 0x592f2f;
        for (int i = 0; i < 60 * 30 && !night.takeGoToEmpty(); i++) {
            night.update(1 / 60.0, p, w.getCurrent(), true);
            if (i % 10 != 0) continue;
            java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(320, 192, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = im.createGraphics(); night.draw(g, w.getCurrent()); g.dispose();
            for (int y = 0; y < 192; y++) for (int x = 0; x < 320; x++) {
                int rgb = im.getRGB(x, y) & 0xffffff;
                if (rgb == (game.ui.fx.Pal.STRANGER_EYE.getRGB() & 0xffffff)) blue++;
                if (rgb == 0xdc1824) red++;
                if (rgb == bloodRgb) blood++;
                if ((im.getRGB(x, y) >>> 24) != 0) papa++;
            }
        }
        check(blue > 0 && red == 0 && papa > 0, "that night: Papa is there, and the stranger at the door has blue eyes, not the shadow's red (" + blue + " px)");
        check(blood > 0, "the shot: Papa falls, and his blood spreads on the floor (" + blood + " px)");

        // the end, in a real game: win the boss -> the shadow's words -> after the shot -> the Present
        World past = endgameWorld();
        Session s = new Session(presentWorld(), past);
        game.ui.Input in = new game.ui.Input();
        Method jump = mth(Session.class, "jump", int.class);
        jump.invoke(s, 3);
        Field bossF = fld(Session.class, "boss");
        game.story.boss.BossFight boss = (game.story.boss.BossFight) bossF.get(s);
        Field stepF = fld(game.story.boss.BossFight.class, "step");
        Field tF = fld(game.story.boss.BossFight.class, "t");
        stepF.setInt(boss, 5); tF.setDouble(boss, 0);                        // DISSOLVE: the last memory has just gone back
        Field boxF = fld(Session.class, "box");
        game.ui.hud.DialogueBox box = (game.ui.hud.DialogueBox) boxF.get(s);
        List<String> texts = new ArrayList<>();
        boolean siren = false;
        Sound.clearLog();
        for (int i = 0; i < 60 * 120 && (s.scenePlaying() || boss.active()); i++) {
            in.poll(); s.update(1 / 60.0, in);
            if (i % 40 == 39) tapE(s, in);
            String now = box.text();
            if (now != null && (texts.isEmpty() || !texts.get(texts.size() - 1).equals(now))) texts.add(now);
            siren |= Sound.loopsNow().contains("siren");
        }
        List<String> want = new ArrayList<>();
        for (String id : new String[]{"SHADOW_1", "SHADOW_2", "SHADOW_3", "SHADOW_4", "SHADOW_5", "NIGHT_CALL", "WAKE_1", "WAKE_2"}) want.add(game.story.Script.text(id));
        List<String> got = new ArrayList<>(texts);
        got.retainAll(want);
        check(got.equals(want), "after the boss: the shadow tells what Papa said, the stranger's call, then the MC remembers " + got);
        check(game.story.Script.text("SHADOW_3").contains("safe"), "Papa said the papers are in the safe");
        List<String> heard = Sound.recent();
        int gun = heard.indexOf("gun_set"), sofa = heard.indexOf("sofa_stuff"), dial = heard.indexOf("phone_dial");
        check(gun >= 0 && gun < sofa && sofa < dial && siren, "after the shot: the gun, the sofa, the call, then the sirens in the dark");
        check(s.world().getCurrent().getId().equals(PresentLivingRoom.ID) && !s.scenePlaying() && !boss.active() && s.darkness() == 0,
              "the MC wakes in the Present and can move again");
        String[] goal = s.goal();
        check(goal != null && goal[0] != null && goal[0].contains("safe"), "the goal points to the safe: " + (goal == null ? null : goal[0]));
        boolean noEnd = true;
        for (game.story.Script.Line l : game.story.Script.all()) noEnd &= !l.text().toLowerCase().contains("continued");
        check(noEnd, "\"To be continued\" is gone");
    }

    /** E through the opening lines (a scene), then ENTER to close the controls, so the test starts in free play, as a player would. */
    static void skipOpening(Session s, game.ui.Input in) {
        for (int i = 0; i < 200 && s.scenePlaying(); i++) tapE(s, in);
        if (!s.controlsUp()) return;
        in.keyPressed(key(true, java.awt.event.KeyEvent.VK_ENTER));
        in.poll(); s.update(0.016, in);
        in.keyReleased(key(false, java.awt.event.KeyEvent.VK_ENTER));
        in.poll(); s.update(0.016, in);
    }
    /** The Past as Main builds it: every door as the story starts (the office locked, two doors shadowed), plus the endgame rooms. */
    static World pastWorld() {
        World w = new World();
        w.addRoom(new LivingRoom()); w.addRoom(new Bathroom()); w.addRoom(new Kitchen()); w.addRoom(new FathersOffice());
        w.addRoom(new MCBedroom()); w.addRoom(new EmptyLivingRoom()); w.addRoom(new TangledRoom());
        w.start(LivingRoom.ID);
        return w;
    }
    /** `frames` ticks of 1/60 s with no key held. */
    static void idle(Session s, game.ui.Input in, int frames) {
        for (int i = 0; i < frames; i++) { in.poll(); s.update(1 / 60.0, in); }
    }

    /** The same, but stops as soon as the game has a save point. */
    static void idleUntilSaved(Session s, game.ui.Input in, int frames) {
        for (int i = 0; i < frames && s.savePoint() == null; i++) { in.poll(); s.update(1 / 60.0, in); }
    }


    /** The colour of the goal line's edge bar, drawn on a clean picture. */
    static int bar(game.ui.hud.GoalLine gl, String goalText) {
        java.awt.image.BufferedImage gi = new java.awt.image.BufferedImage(game.ui.Screen.VIEW_W, 40, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D gg = gi.createGraphics(); gl.draw(gg, goalText, null, false, null, false); gg.dispose();
        return gi.getRGB(game.ui.Screen.VIEW_W - 1, 2) & 0xffffff;
    }

    /** How far apart two colours are (the sum of the red, green and blue differences). */
    static int dist(int a, int b) {
        return Math.abs((a >> 16) - (b >> 16)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255));
    }
}
