package game.test;

import game.story.Tutorial;
import game.ui.TitleScreen;
import game.ui.hud.DialogueBox;
import game.ui.Screen;
import game.ui.fx.Pal;
import game.story.scenes.Prologue;
import game.story.scenes.SirenIntro;
import game.ui.Input;
import game.story.Script;
import game.Sound;
import game.puzzle.*;
import game.puzzle.dots.*;
import game.rooms.EmptyLivingRoom;
import game.rooms.PresentLivingRoom;
import game.rooms.TangledRoom;
import game.story.Chase;
import game.story.Objectives;
import game.world.World;
import game.engine.Session;
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import static game.test.PuzzleTest.*;
import static game.test.EndgameChecks.*;
import static game.test.NightChecks.*;
import static game.test.SaveChecks.*;
import static game.test.TextChecks.*;

/** Objectives, and the start of the game: title, siren, tutorial, whispers. Run through game.test.PuzzleTest. */
@SuppressWarnings("unchecked")
final class StartChecks {
    private StartChecks() { }

    /* The Present living room and the prologue that leads into the Past. */
    /** Objectives: every room has one, it is given once only (first visit); the notebook shows it only after that, as a bookmark per room in the Past, and plainly in the Present and the endgame. */
    static void objectiveChecks(World past) {
        System.out.println("9) objectives: once per room; the notebook shows them only after the notification; bookmarks only in the Past house");
        game.story.Objectives obj = new game.story.Objectives();
        game.story.Objectives.Phase P = game.story.Objectives.Phase.PRESENT;
        // the Present: no bookmarks, just the current objective, and only after it was announced
        obj.phase(P);
        check(!obj.tabbed() && obj.pages().isEmpty(), "the Present: no bookmarks, and nothing in the notebook before the notification");
        check(obj.firstVisit(game.rooms.PresentLivingRoom.ID) != null && obj.pages().size() == 1 && !obj.tabbed(), "the Present: after the notification the notebook shows the one current objective, no bookmarks");
        obj.phase(game.story.Objectives.Phase.PAST);
        check(obj.tabbed() && obj.pages().isEmpty(), "waking up in the Past: the Present's objective is gone and no room bookmark exists yet");
        // the Past: one bookmark per room, each only after its notification
        int n = 0;
        for (String id : past.roomIds()) {
            check(game.story.Objectives.has(id), id + " has an objective");
            game.story.Objectives.Objective first = obj.firstVisit(id);
            check(first != null && obj.firstVisit(id) == null, id + ": announced the first time only");
            check(first != null && !first.title().isBlank() && !first.questions().isEmpty() && noBlank(first.questions()), id + ": it has a title and at least one hint (statement or question)");
            check(obj.pages().size() == ++n && obj.pages().contains(first), id + ": its bookmark appears only after its notification");
        }
        check(obj.pages().size() == past.roomIds().size() && shortTabs(obj.pages()), "every room of the Past has its own bookmark with a short label");
        // the chase begins: the bookmarks go, the new objectives are shown like in the Present (the newest one only)
        obj.phase(game.story.Objectives.Phase.ENDGAME);
        check(!obj.tabbed() && obj.pages().isEmpty(), "the chase begins: the room bookmarks are gone");
        check(obj.firstVisit(EmptyLivingRoom.ID) != null && obj.pages().size() == 1 && obj.pages().get(0).room.contains("Living"), "the emptied living room: shown plainly after its notification");
        check(obj.firstVisit(game.rooms.TangledRoom.ID) != null && obj.pages().size() == 1 && obj.pages().get(0).room.contains("Tangled"), "tangled house: the new objective replaces the old one");
        check(obj.firstVisit("No_Such_Room") == null, "a room without an objective says nothing");
    }


    /* Objectives that move on with progress, the goal line (always on, out of the way) and the hint when the MC is stuck. */
    /** Every item of the game: the ones in Items and the four memory fragments. */
    static List<Item> allItems() throws Exception {
        List<Item> out = new ArrayList<>();
        for (Field f : Items.class.getFields()) if (f.getType() == Item.class) out.add((Item) f.get(null));
        out.addAll(Arrays.asList(Fragments.ITEMS));
        return out;
    }

    /** 15) The start of the game: the title menu, the siren scene, the Present's control cards (Run in the chase), the whisper. */
    static void startChecks() throws Exception {
        System.out.println("15) the title menu, the siren scene, the control cards and the whisper after the blackout");
        javax.swing.JPanel src = new javax.swing.JPanel();
        int W = KeyEvent.VK_W, S = KeyEvent.VK_S, E = KeyEvent.VK_E;

        // the menu: the choice wraps, Quit quits, Play fades out and then plays
        game.ui.TitleScreen ts = new game.ui.TitleScreen();
        game.ui.Input in = new game.ui.Input();
        pressKey(in, S); in.poll(); ts.update(0.016, in);
        boolean down = ts.selected() == 1;
        pressKey(in, S); in.poll(); ts.update(0.016, in);
        boolean wrapped = ts.selected() == 0;
        pressKey(in, W); in.poll(); ts.update(0.016, in);
        check(down && wrapped && ts.selected() == 1, "the menu: S moves down, wraps from Quit to Play, W wraps back up");
        pressKey(in, E); in.poll();
        check(ts.update(0.016, in) == game.ui.TitleScreen.Choice.QUIT, "E on Quit quits");
        ts = new game.ui.TitleScreen();
        Sound.clearLog();
        for (int i = 0; i < 60 * 14; i++) { in.poll(); ts.update(1 / 60.0, in); }
        long knocks1 = countOf(Sound.recent(), "boss_knock_1");
        check(knocks1 == 2 && Sound.recent().contains("boss_knock_2") && Sound.recent().contains("boss_knock_3") && game.ui.TitleScreen.MUSIC.equals(Sound.musicNow()),
                "the menu knocks three times every 10 s (" + knocks1 + " rounds in 14 s) over its music");
        pressKey(in, E); in.poll();
        game.ui.TitleScreen.Choice c = ts.update(0.016, in);
        boolean waits = c == game.ui.TitleScreen.Choice.NONE && ts.leaving();
        for (int i = 0; i < 60 && c != game.ui.TitleScreen.Choice.PLAY; i++) { in.poll(); c = ts.update(0.016, in); }
        check(waits && c == game.ui.TitleScreen.Choice.PLAY, "E on Play fades to black first, then plays");

        // what it draws: the carved logo in the dark panel on the left, the picture on the right, and only its own words
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(game.ui.Screen.TOTAL_W, game.ui.Screen.VIEW_H, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = img.createGraphics();
        game.ui.TitleScreen shown = new game.ui.TitleScreen();
        for (int i = 0; i < 120; i++) { in.poll(); shown.update(0.016, in); }
        shown.draw(g);
        g.dispose();
        int drips = 0, brass = 0; long panelLight = 0, panelPx = 0;
        Set<Integer> doorColours = new HashSet<>();
        for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
            int rgb = img.getRGB(x, y) & 0xffffff;
            if (x > 165 && rgb == 0x6b3a37) drips++;                                       // the red drips under the gouged letters
            if (Math.hypot(x - 300, y - 82) < 17 && rgb == 0xc9a15a) brass++;              // the brass peephole (the O)
            if (x > 165 && y < 170) doorColours.add(rgb);
            if (x >= 8 && x < 130 && y >= 100 && y < 114) { panelLight += (rgb >> 16 & 255) + (rgb >> 8 & 255) + (rgb & 255); panelPx++; }
        }
        check(drips > 30 && brass > 20 && doorColours.size() >= 6 && panelLight / panelPx / 3 < 30,
                "the door after the deck's art fills the right (" + drips + " px of drips, " + brass + " of brass, " + doorColours.size() + " colours) under a dark title panel on the left");
        Set<String> literals = new TreeSet<>();
        java.util.regex.Matcher lit = java.util.regex.Pattern.compile("\"([^\"]*)\"").matcher(java.nio.file.Files.readString(java.nio.file.Path.of("src", "game", "ui", "TitleScreen.java")));
        while (lit.find()) literals.add(lit.group(1));
        for (Iterator<String> it = literals.iterator(); it.hasNext(); ) {
            String l = it.next();
            if (l.startsWith("res/") || l.startsWith("music/") || l.matches("boss_knock_\\d|prompt_tick|door_open")) it.remove();
        }
        check(literals.equals(new TreeSet<>(game.ui.TitleScreen.TEXTS)), "the menu shows only its title, subtitle, tagline, choices and key hint: no names " + literals);

        // the siren scene: its three lines in order over the siren, red and blue in turn, then it ends
        game.story.scenes.SirenIntro si = new game.story.scenes.SirenIntro();
        List<String> said = new ArrayList<>();
        boolean sirenOn = true;
        Sound.clearLog();
        for (int i = 0; i < 60 * 40 && !si.done(); i++) {
            in.poll(); si.update(1 / 60.0, in);
            String l = si.line();
            if (l != null && (said.isEmpty() || !said.get(said.size() - 1).equals(l))) said.add(l);
            if (l != null) sirenOn &= Sound.loopsNow().contains("siren");
        }
        List<String> introTexts = new ArrayList<>();
        for (game.story.Script.Line l : game.story.Script.beat("INTRO_1")) introTexts.add(l.text());
        check(said.equals(introTexts) && sirenOn && si.done() && !Sound.loopsNow().contains("siren") && Sound.musicNow() == null,
                "the siren scene says INTRO_1..3 in order while the siren loops (no music), then ends and the siren stops " + said);
        si = new game.story.scenes.SirenIntro();
        for (int i = 0; i < 120; i++) { in.poll(); si.update(1 / 60.0, in); }
        pressKey(in, KeyEvent.VK_ESCAPE);
        for (int i = 0; i < 40 && !si.done(); i++) { in.poll(); si.update(1 / 60.0, in); }
        check(si.done(), "Esc skips the siren scene");
        si = new game.story.scenes.SirenIntro();
        for (int i = 0; i < 60 * 3; i++) { in.poll(); si.update(1 / 60.0, in); }
        java.awt.image.BufferedImage sf = new java.awt.image.BufferedImage(game.ui.Screen.TOTAL_W, game.ui.Screen.VIEW_H, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D sg = sf.createGraphics(); si.draw(sg); sg.dispose();
        int middle = 0, low = 0;
        for (int y = 0; y < game.ui.Screen.VIEW_H; y++) for (int x = 0; x < game.ui.Screen.TOTAL_W; x++) {
            int rgb = sf.getRGB(x, y) & 0xffffff;
            boolean light = rgb == (game.ui.fx.Pal.SIREN_RED.getRGB() & 0xffffff) || rgb == (game.ui.fx.Pal.SIREN_BLUE.getRGB() & 0xffffff);
            if (rgb != 0 && !light && Math.abs(y - game.ui.Screen.VIEW_H / 2) < 12) middle++;
            if (rgb != 0 && !light && y > game.ui.Screen.VIEW_H - 40) low++;
        }
        check(si.line() != null && middle > 200 && low == 0, "the siren's words are in the middle of the screen, nothing at the bottom (" + middle + " px)");
        int[] red = new int[3], blue = new int[3];
        si = new game.story.scenes.SirenIntro();
        for (int i = 0; i < 90; i++) {
            in.poll(); si.update(1 / 60.0, in);
            int litNow = si.lit();
            java.awt.image.BufferedImage f = new java.awt.image.BufferedImage(game.ui.Screen.TOTAL_W, game.ui.Screen.VIEW_H, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D fg = f.createGraphics(); si.draw(fg); fg.dispose();
            for (int y = 0; y < game.ui.Screen.VIEW_H; y += 2) for (int x = 0; x < game.ui.Screen.VIEW_W; x += 2) {
                int rgb = f.getRGB(x, y) & 0xffffff;
                if (rgb == (game.ui.fx.Pal.SIREN_RED.getRGB() & 0xffffff)) red[litNow]++;
                if (rgb == (game.ui.fx.Pal.SIREN_BLUE.getRGB() & 0xffffff)) blue[litNow]++;
            }
        }
        check(red[1] > 0 && blue[1] == 0 && blue[2] > 0 && red[2] == 0 && red[0] == 0 && blue[0] == 0, "only the siren's light is seen: red, then blue, never both, dark between strobes");

        // the whole start: menu -> siren scene -> the game; one press of Play does not skip the first siren line
        FreshSessions made = new FreshSessions(true);
        game.engine.GameFlow flow = new game.engine.GameFlow(made);
        for (int i = 0; i < 60; i++) { in.poll(); flow.update(0.016, in); }
        pressKey(in, KeyEvent.VK_ENTER);
        for (int i = 0; i < 300 && flow.stage() == game.engine.GameFlow.Stage.TITLE; i++) { in.poll(); flow.update(0.016, in); }
        boolean noGameYet = flow.stage() == game.engine.GameFlow.Stage.INTRO && flow.session() == null;
        for (int i = 0; i < 300 && flow.intro().line() == null; i++) { in.poll(); flow.update(0.016, in); }
        boolean introTyping = introTexts.get(0).equals(flow.intro().line());
        check(noGameYet && introTyping, "Play opens the siren scene (no game yet), and its first line is not skipped by that press");
        for (int i = 0; i < 60 * 40 && flow.stage() != game.engine.GameFlow.Stage.PLAY; i++) { pressKey(in, E); in.poll(); flow.update(1 / 60.0, in); }
        Session fs = flow.session();
        Field boxF = fld(Session.class, "box");
        in.poll(); flow.update(0.016, in);
        game.ui.hud.DialogueBox fb = (game.ui.hud.DialogueBox) boxF.get(fs);
        check(fs != null && fs.inPresent() && game.story.Script.text("PRO_OPEN").equals(fb.text()) && fb.typing(),
                "the game starts after the scene, in the Present, typing \"Home...\" (the presses in the scene never reach it)");

        // the controls: one overlay right after the opening scene, closed only by ENTER; no tutorial cards in the Present
        Session s = new Session(presentWorld(), endgameWorld());
        Field tf = fld(Session.class, "tutorial");
        game.story.Tutorial tut = (game.story.Tutorial) tf.get(s);
        Field pf = fld(Session.class, "prologue");
        Field invF = fld(Session.class, "inv");
        game.story.scenes.Prologue pr = (game.story.scenes.Prologue) pf.get(s);
        in = new game.ui.Input();
        boolean tutorialSilent = true;
        in.poll(); s.update(0.016, in);
        boolean noneInScene = !s.controlsUp();
        for (int i = 0; i < 30; i++) { in.poll(); s.update(0.016, in); noneInScene &= !s.controlsUp(); }
        for (int i = 0; i < 200 && s.scenePlaying(); i++) tapE(s, in);
        boolean up = s.controlsUp();
        double x0 = s.player().getX(), y0 = s.player().getY();
        in.keyPressed(key(true, KeyEvent.VK_D));
        for (int i = 0; i < 60; i++) { in.poll(); s.update(0.016, in); }
        in.keyReleased(key(false, KeyEvent.VK_D));
        boolean frozen = s.player().getX() == x0 && s.player().getY() == y0;
        tapE(s, in); pressKey(in, KeyEvent.VK_ESCAPE); in.poll(); s.update(0.016, in); in.poll(); s.update(0.016, in);
        boolean stillUp = s.controlsUp();
        in.mouse.mousePressed(new java.awt.event.MouseEvent(src, java.awt.event.MouseEvent.MOUSE_PRESSED, 0, 0, 20, 20, 1, false, java.awt.event.MouseEvent.BUTTON1));
        in.poll(); s.update(0.016, in);
        in.mouse.mouseReleased(new java.awt.event.MouseEvent(src, java.awt.event.MouseEvent.MOUSE_RELEASED, 0, 0, 20, 20, 1, false, java.awt.event.MouseEvent.BUTTON1));
        in.poll(); s.update(0.016, in);
        stillUp &= s.controlsUp();
        pressKey(in, KeyEvent.VK_ENTER); in.poll(); s.update(0.016, in); in.poll(); s.update(0.016, in);
        boolean closed = !s.controlsUp();
        in.keyPressed(key(true, KeyEvent.VK_D));
        for (int i = 0; i < 60; i++) { in.poll(); s.update(0.016, in); tutorialSilent &= tut.card() == null; }
        in.keyReleased(key(false, KeyEvent.VK_D));
        check(noneInScene && up, "no controls while the opening plays; they come up as soon as it is over");
        check(frozen && stillUp, "the game waits behind them, and only ENTER closes them (not E, Esc or a click)");
        check(closed && s.player().getX() != x0 && tutorialSilent, "ENTER closes them for good, the MC can walk, and no tutorial card follows in the Present");

        // Run: only when the chase first lets the player run, once
        s = new Session(presentWorld(), endgameWorld());
        tut = (game.story.Tutorial) tf.get(s);
        Method jump = mth(Session.class, "jump", int.class);
        jump.invoke(s, 1);
        boolean pastNoCard = true;
        game.story.Chase ch = (game.story.Chase) chaseField().get(s);
        for (int i = 0; i < 60 * 20 && !ch.running(); i++) { in.poll(); s.update(0.016, in); pastNoCard &= tut.card() == null; }
        for (int i = 0; i < 5; i++) { in.poll(); s.update(0.016, in); }
        boolean runCard = tut.card() == game.story.Tutorial.Step.RUN;
        in.keyPressed(key(true, KeyEvent.VK_SHIFT));
        for (int i = 0; i < 90; i++) { in.poll(); s.update(0.016, in); }
        in.keyReleased(key(false, KeyEvent.VK_SHIFT));
        boolean gone = tut.card() == null, again = false;
        for (int i = 0; i < 60 * 5; i++) { in.poll(); s.update(0.016, in); again |= tut.card() == game.story.Tutorial.Step.RUN; }
        check(pastNoCard && runCard && gone && !again, "no Present card in the Past; the Run card comes when the chase lets the player run, Shift passes it, and it never comes back");

        // the whisper in the black after the MC passes out
        s = new Session(presentWorld(), endgameWorld());
        pr = (game.story.scenes.Prologue) pf.get(s);
        skipOpening(s, in);
        for (int k = 0; k < 3; k++) { pr.use(game.story.scenes.Prologue.THINGS[k].id, (game.puzzle.Inventory) invF.get(s)); for (int i = 0; i < 60; i++) { in.poll(); s.update(0.016, in); } }
        for (int i = 0; i < 60 * 30 && !pr.whispering(); i++) { in.poll(); s.update(0.016, in); }
        boolean blackAndPresent = s.inPresent() && s.darkness() == 255 && s.scenePlaying();
        Sound.clearLog();
        List<String> whispered = new ArrayList<>();
        for (int i = 0; i < 60 * 30 && (pr.whispering() || whispered.isEmpty()); i++) {
            String w = pr.whisperText();
            if (w != null && (whispered.isEmpty() || !whispered.get(whispered.size() - 1).equals(w))) whispered.add(w);
            in.poll(); s.update(0.016, in);
        }
        List<String> whTexts = new ArrayList<>();
        for (game.story.Script.Line l : game.story.Script.beat("PRO_WHISPER_1")) whTexts.add(l.text());
        boolean stillPresent = s.inPresent(), silentTyping = !Sound.recent().contains("text_tick");
        String wake = null;
        for (int i = 0; i < 60 * 10 && wake == null; i++) { in.poll(); s.update(0.016, in); String t = ((game.ui.hud.DialogueBox) boxF.get(s)).text(); if (t != null && t.equals(game.story.Script.text("PRO_WAKE"))) wake = t; }
        check(blackAndPresent && whispered.equals(whTexts) && stillPresent && silentTyping,
                "after the blackout Papa whispers in the black, untyped by ticks, before the Past: " + whispered);
        check(!s.inPresent() && wake != null, "then the Past lights up and the MC wakes (PRO_WAKE)");
        s = new Session(presentWorld(), endgameWorld());
        pr = (game.story.scenes.Prologue) pf.get(s);
        skipOpening(s, in);
        for (int k = 0; k < 3; k++) { pr.use(game.story.scenes.Prologue.THINGS[k].id, (game.puzzle.Inventory) invF.get(s)); for (int i = 0; i < 60; i++) { in.poll(); s.update(0.016, in); } }
        for (int i = 0; i < 60 * 30 && !pr.whispering(); i++) { in.poll(); s.update(0.016, in); }
        int steps = 0;
        for (int i = 0; i < 20 && pr.whispering(); i++) { tapE(s, in); steps++; }
        check(!pr.whispering() && steps <= 6, "E goes through the whisper like any scene (" + steps + " presses)");
    }

}
