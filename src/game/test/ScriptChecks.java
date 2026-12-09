package game.test;

import game.ui.hud.DialogueBox;
import game.ui.Screen;
import game.ui.fx.Pal;
import game.ui.Input;
import game.story.Script;
import game.Sound;
import game.puzzle.*;
import game.puzzle.dots.*;
import game.rooms.LivingRoom;
import game.rooms.PresentLivingRoom;
import game.world.World;
import game.engine.Session;
import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.util.*;
import static game.test.PuzzleTest.*;
import static game.test.EndgameChecks.*;
import static game.test.NightChecks.*;
import static game.test.SaveChecks.*;
import static game.test.TextChecks.*;

/** The script file and the dialogue box. Run through game.test.PuzzleTest. */
@SuppressWarnings("unchecked")
final class ScriptChecks {
    private ScriptChecks() { }

    /** 14) The script file and the dialogue box. */
    static void scriptChecks() throws Exception {
        System.out.println("14) the script (res/script/script.txt) and the dialogue box");
        Collection<game.story.Script.Line> all = game.story.Script.all();
        check(all.size() >= 40 && game.story.Script.problems().isEmpty(), "the script loads (" + all.size() + " lines), every row has its columns and no ID is used twice " + game.story.Script.problems());
        Set<String> ids = new HashSet<>();
        for (game.story.Script.Line l : all) ids.add(l.id());
        boolean nextsOk = true, speakersOk = true, loops = false;
        for (game.story.Script.Line l : all) {
            nextsOk &= l.next() == null || ids.contains(l.next());
            speakersOk &= l.isMc() || l.isNamed();
            loops |= l.next() != null && game.story.Script.beat(l.id()).size() > all.size() - 1;
        }
        check(nextsOk && !loops, "every Next names a line that exists, and no beat goes round in a loop");
        check(speakersOk, "every line is spoken by the MC, Mama, Papa, the shadow or the stranger");
        Set<String> asked = new TreeSet<>();                    // every script ID the game's code names
        java.util.regex.Pattern id = java.util.regex.Pattern.compile("\"([A-Z][A-Z0-9]*_[A-Z0-9_]*[A-Z0-9]|END)\"");
        List<java.io.File> sources = new ArrayList<>();
        javaFiles(new java.io.File("src/game"), sources);
        for (java.io.File f : sources) {
            if (f.getPath().replace(java.io.File.separatorChar, '/').startsWith("src/game/test")) continue;
            String src = java.nio.file.Files.readString(f.toPath());
            if (!src.contains("Script.")) continue;
            for (java.util.regex.Matcher m = id.matcher(src); m.find(); ) asked.add(m.group(1));
        }
        for (Iterator<String> it = asked.iterator(); it.hasNext(); ) {
            String a = it.next();
            if (ids.contains(a) || a.matches("(PRO|KEEP|CHASE|BOSS|FRAG|PHOTO|WHISPER|INTRO|KNOCK|ROOM|SHADOW|NIGHT|WAKE|KEY|DOC|CALL|APT).*")) continue;
            it.remove();   // other constants in those files
        }
        Set<String> missing = new TreeSet<>(asked); missing.removeAll(ids);
        check(asked.size() >= 30 && missing.isEmpty(), "every line the code asks for (" + asked.size() + ") is in the script " + missing);
        boolean whispers = true;
        for (int p = 1; p <= 3; p++) {
            List<String> w = game.story.Script.ids("WHISPER_" + p + "_");
            whispers &= !w.isEmpty();
            for (String wid : w) whispers &= game.story.Script.line(wid).isParent();
        }
        check(whispers, "every boss phase has whispers, and only Mama and Papa whisper");
        List<game.story.Script.Line> intro = game.story.Script.beat("INTRO_1"), open = game.story.Script.beat("PRO_OPEN");
        check(intro.size() == 3 && intro.get(0).text().contains("sirens") && allMc(intro), "the siren scene is a beat of three MC lines");
        check(open.size() == 1 && open.get(0).text().startsWith("Home."), "the game itself opens with one line, \"Home...\"");
        List<game.story.Script.Line> wh = game.story.Script.beat("PRO_WHISPER_1");
        check(wh.size() == 3 && allParent(wh) && wh.get(1).text().startsWith("Remember"), "the whisper after the blackout is three of Papa's lines: \"Remember...\"");
        check(game.story.Script.text("NO_SUCH_LINE").equals("[NO_SUCH_LINE]"), "a missing line shows as [ID] instead of breaking the game");
        check(game.story.Script.Line.plain("{n} of 3").fill("{n}", 2).text().equals("2 of 3"), "{n} is filled in (2 of 3)");

        // the box on its own
        game.ui.hud.DialogueBox box = new game.ui.hud.DialogueBox();
        Sound.clearLog();
        box.show(intro);
        box.tick(0.1);
        check(box.typing() && box.text().equals(intro.get(0).text()) && Sound.recent().contains("text_tick"), "a line types out with a soft tick");
        box.skip();
        check(!box.typing() && box.text().equals(intro.get(0).text()), "E in a scene first finishes the typing...");
        box.skip();
        check(box.text().equals(intro.get(1).text()), "...and a second press goes on to the next line of the beat");
        for (int i = 0; i < 60 * 12 && !box.idle(); i++) box.tick(0.016);
        check(box.idle(), "the beat plays to its end by itself, and the box is empty after it");
        box.clue("Clue: test");
        check(box.speaker() == null && "Clue: test".equals(box.text()), "a clue has no speaker");

        // its looks: a parent has a gold name tab, the MC's thought has no name
        int[] gold = new int[2];
        String[] who = {"WHISPER_1_1", "PRO_OPEN"};
        Rectangle drawn = null;
        for (int k = 0; k < 2; k++) {
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(game.ui.Screen.VIEW_W, game.ui.Screen.VIEW_H, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = img.createGraphics();
            game.ui.hud.DialogueBox b = new game.ui.hud.DialogueBox();
            b.show(game.story.Script.line(who[k]));
            b.skip();
            b.draw(g, false);
            g.dispose();
            for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
                int rgb = img.getRGB(x, y);
                if ((rgb & 0xffffff) == (game.ui.fx.Pal.GOLD.getRGB() & 0xffffff) && (rgb >>> 24) == 255) gold[k]++;
                if (k == 1 && (rgb >>> 24) != 0) drawn = drawn == null ? new Rectangle(x, y, 1, 1) : drawn.union(new Rectangle(x, y, 1, 1));
            }
        }
        check(gold[0] > 20 && gold[1] == 0, "a parent's line has a gold name tab (" + gold[0] + " px); the MC's thought has no name (" + gold[1] + ")");
        check(drawn != null && drawn.y > game.ui.Screen.VIEW_H / 2 && drawn.getMaxY() <= game.ui.Screen.VIEW_H - 16, "the box sits low in the play area, above the E prompt " + drawn);

        // in a real game: the opening beat plays line by line
        World present = new World(); present.addRoom(new PresentLivingRoom()); present.start(PresentLivingRoom.ID);
        World past = new World(); past.addRoom(new LivingRoom()); past.start(LivingRoom.ID);
        Session s = new Session(present, past);
        Field boxF = fld(Session.class, "box");
        game.ui.hud.DialogueBox sb = (game.ui.hud.DialogueBox) boxF.get(s);
        game.ui.Input in = new game.ui.Input();
        List<String> heard = new ArrayList<>();
        for (int i = 0; i < 60 * 20; i++) { String now = sb.text(); if (now != null && (heard.isEmpty() || !heard.get(heard.size() - 1).equals(now))) heard.add(now); s.update(0.016, in); }
        check(heard.equals(List.of(open.get(0).text())), "the game opens with its line " + heard);
        check("MC".equals(open.get(0).speaker()), "the opening is the MC's thought");

        // E: in a scene it goes through the lines; in free play it never touches them
        s = new Session(present = presentWorld(), past);
        sb = (game.ui.hud.DialogueBox) boxF.get(s);
        int startX = s.player().getX(), startY = s.player().getY();
        for (int i = 0; i < 20; i++) s.update(0.016, in);
        boolean wasTyping = sb.typing();
        tapE(s, in);
        boolean firstDone = !sb.typing() && open.get(0).text().equals(sb.text());
        check(s.scenePlaying() && wasTyping && firstDone, "the opening is a scene: E (even on the front door) first finishes the line, which stays");
        check(s.player().getX() == startX && s.player().getY() == startY && !game.story.Script.text("PRO_ENTRANCE").equals(sb.text()), "...and the MC stands still: the E never reaches the front door");
        for (int i = 0; i < 60 * 12 && s.scenePlaying(); i++) { tapE(s, in); }
        check(!s.scenePlaying(), "the last press ends the opening, and the player can move");
        String[] free = null;
        for (int[] at : new int[][]{{150, 110}, {120, 120}, {180, 100}, {100, 100}, {200, 120}}) {
            s.player().moveTo(at[0], at[1]); s.update(0.016, in);
            if (s.prompt() == null) { free = new String[]{"yes"}; break; }
        }
        sb.show(intro);
        tapE(s, in); tapE(s, in);
        check(free != null && intro.get(0).text().equals(sb.text()) && sb.typing(), "in free play E never skips a line (it is for using things)");
    }

}
