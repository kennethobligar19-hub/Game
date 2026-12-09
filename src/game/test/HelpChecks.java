package game.test;

import game.story.boss.BossFight;
import game.ui.hud.DialogueBox;
import game.ui.hud.GoalLine;
import game.ui.hud.InventoryPanel;
import game.ui.Screen;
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
import game.rooms.PresentLivingRoom;
import game.rooms.TangledRoom;
import game.story.Objectives;
import game.world.Door;
import game.world.Room;
import game.world.World;
import game.engine.Session;
import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import static game.test.PuzzleTest.*;
import static game.test.EndgameChecks.*;
import static game.test.StartChecks.*;
import static game.test.GoalChecks.*;

/** Help for the player: item descriptions, clues, the notebook. Run through game.test.PuzzleTest. */
@SuppressWarnings("unchecked")
final class HelpChecks {
    private HelpChecks() { }

    static void helpChecks() throws Exception {
        System.out.println("13) help for the player: item descriptions, clues, the notebook's done marks, the parents' whispers");
        java.awt.image.BufferedImage pic = new java.awt.image.BufferedImage(game.ui.Screen.VIEW_W, game.ui.Screen.VIEW_H, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D gg = pic.createGraphics();
        boolean described = true; int tallest = 0;
        for (Item it : allItems()) { described &= it.desc != null && !it.desc.isBlank(); tallest = Math.max(tallest, game.ui.hud.InventoryPanel.infoLines(gg, it).size()); }
        check(described && allItems().size() == 13 && tallest <= 5, "every item (" + allItems().size() + ") has a description, and its card is at most 5 lines (" + tallest + ")");
        Item radioPiece = Fragments.item(Fragments.RADIO, 1), mirrorPiece = Fragments.item(Fragments.MIRROR, 2);
        check(radioPiece.desc.contains("doors") && mirrorPiece.desc.contains("kitchen table") && radioPiece.clue != null && mirrorPiece.clue != null
              && radioPiece.name.equals(Fragments.label(1)) && Fragments.ITEMS[Fragments.VAULT].clue == null,
              "each fragment says which shadow fears it (the radio's: the doors; the mirror's: the kitchen table), keeps it under its number, and the vault's has no clue (the chase starts)");

        // a real game: the clue waits for the line on screen, shows in gold for longer, and stays in the room's notebook page
        World present = new World(); present.addRoom(new PresentLivingRoom()); present.start(PresentLivingRoom.ID);
        World past = new World();
        past.addRoom(new LivingRoom()); past.addRoom(new Bathroom()); past.addRoom(new Kitchen()); past.addRoom(new FathersOffice()); past.addRoom(new MCBedroom());
        past.start(LivingRoom.ID);
        Session s = new Session(present, past);
        Field wf = fld(Session.class, "world");
        Field pf = fld(Session.class, "prologue");
        Field invF = fld(Session.class, "inv");
        Field boxF = fld(Session.class, "box");
        Field objF = fld(Session.class, "objectives");
        Method sayM = mth(Session.class, "say", String.class);
        ((game.story.scenes.Prologue) pf.get(s)).skip(s.player());
        wf.set(s, past);
        game.ui.Input in = new game.ui.Input();
        for (int i = 0; i < 60 * 8; i++) s.update(0.016, in);                       // the banner has come and gone
        for (Door d : past.getRoom(LivingRoom.ID).getDoors()) d.unlock();            // the living room is done
        Inventory bag = (Inventory) invF.get(s);
        bag.add(Items.ID_CARD);                                                       // its clue points to the mirror, not solved yet
        sayM.invoke(s, Fragments.landed(2));
        s.update(0.016, in);
        boolean waited = Fragments.landed(2).equals(((game.ui.hud.DialogueBox) boxF.get(s)).text());
        String clueLine = null;
        for (int i = 0; i < 60 * 6 && clueLine == null; i++) { s.update(0.016, in); String t = ((game.ui.hud.DialogueBox) boxF.get(s)).text(); if (t != null && t.startsWith("Clue: ")) clueLine = t; }
        String[] g = s.goal();
        check(waited && ("Clue: " + Items.ID_CARD.clue).equals(clueLine), "a new item's clue waits until the line on screen has been read, then shows (\"Memory fragment 2 of 4 is in your bag.\" is not wiped out)");
        check(g != null && ("Clue: " + Items.ID_CARD.clue).equals(g[1]), "the room keeps its clue: once it is done, the goal line points on with it instead of \"all done here\"");
        bag.add(Items.HAIR_TIE);                                                      // the same words as the ID's
        int again = 0; for (int i = 0; i < 60 * 9; i++) { s.update(0.016, in); String t = ((game.ui.hud.DialogueBox) boxF.get(s)).text(); if (t != null && t.startsWith("Clue: ") && t != clueLine) again++; }
        check(again == 0, "each clue is given once, and the same words are not repeated for another item (the hair tie's)");
        bag.add(Items.OFFICE_KEY);                                                    // the office is already open: its clue is old news
        for (int i = 0; i < 60 * 8; i++) s.update(0.016, in);
        String[] g3 = s.goal();
        Objectives book = (Objectives) objF.get(s);
        check(g3 != null && ("Living Room: " + Session.DONE_HERE).equals(g3[1]) && book.clue(LivingRoom.ID) == null && Items.OFFICE_KEY.clue.equals(book.oldClue(LivingRoom.ID)),
              "a clue whose door is already open is never shown: the finished room says \"" + Session.DONE_HERE + "\" and the notebook crosses it out");
        Objectives k2 = new Objectives();
        k2.clue(Kitchen.ID, "where we ate", Objectives.Fact.TABLE_FREE);
        String live = k2.clue(Kitchen.ID);
        k2.learn(java.util.EnumSet.of(Objectives.Fact.TABLE_FREE));
        check("where we ate".equals(live) && k2.clue(Kitchen.ID) == null && "where we ate".equals(k2.oldClue(Kitchen.ID)),
              "a clue counts until what it points to is done (the mirror's fragment: until the table is free), then it is crossed out");

        // the notebook draws a finished room with its clue and a half-done one, and the goal line wraps a clue to 2 lines at most
        game.ui.hud.InventoryPanel panel = new game.ui.hud.InventoryPanel((Objectives) objF.get(s));
        panel.setHere(LivingRoom.ID); panel.toggleNotes(); panel.renderNotes(gg);
        Rectangle a = game.ui.hud.GoalLine.area(gg, "Memory fragments 1/4", "Clue: " + Fragments.ITEMS[0].clue + " " + Fragments.ITEMS[1].clue, true);
        check(a.height <= 48 && a.width <= 140, "the notebook draws a finished room; a long objective is cut to four lines of the side column (" + a.width + "x" + a.height + " px)");

        // the item card shows only while the mouse is over a slot (selecting an item alone shows none)
        Inventory cardBag = new Inventory();
        cardBag.add(Items.OFFICE_KEY);
        cardBag.select(0);
        game.ui.hud.InventoryPanel cardPanel = new game.ui.hud.InventoryPanel(new Objectives());
        game.ui.Input mouse = new game.ui.Input();
        java.awt.Point slot = game.ui.hud.InventoryPanel.slotCenter(0);
        mouse.mouse.mouseMoved(new java.awt.event.MouseEvent(new javax.swing.JPanel(), java.awt.event.MouseEvent.MOUSE_MOVED, 0, 0, 5, 5, 0, false));
        int away = cardPixels(cardPanel, cardBag, mouse, slot);
        mouse.mouse.mouseMoved(new java.awt.event.MouseEvent(new javax.swing.JPanel(), java.awt.event.MouseEvent.MOUSE_MOVED, 0, 0, slot.x, slot.y, 0, false));
        int over = cardPixels(cardPanel, cardBag, mouse, slot);
        check(away == 0 && over > 500, "an item's card shows only while the mouse is over its slot (selected, mouse away: " + away + " px; over it: " + over + " px)");

        // the boss: a parent whispers a hint when a phase starts, not again right after a hit, but after a hit once a while has passed
        World w = new World(); w.addRoom(new TangledRoom()); Room tangled = w.getRoom(TangledRoom.ID);
        String[] firstOf = new String[3];
        for (int ph = 0; ph < 3; ph++) {
            game.story.boss.BossFight b = bossAt(ph, tangled);
            Player h = hideIn(b);
            for (int i = 0; i < 110; i++) b.update(0.016, h, tangled);
            firstOf[ph] = b.whisper();
        }
        check(firstOf[0] != null && firstOf[0].contains("dark") && firstOf[1] != null && firstOf[1].contains("footprints") && firstOf[2] != null && firstOf[2].contains("One piece"),
              "each phase starts with a parent's whisper about that phase (" + firstOf[0] + ")");
        game.story.boss.BossFight b = bossAt(0, tangled);
        Player h = hideIn(b);
        for (int i = 0; i < 60 * 7; i++) b.update(0.016, h, tangled);                 // the first whisper (1.5 s) has come and gone
        boolean quiet = b.whisper() == null;
        int hearts = b.hearts();
        touchBoss(b, h, tangled);
        for (int i = 0; i < 60; i++) b.update(0.016, h, tangled);
        boolean cool = b.hearts() == hearts - 1 && b.whisper() == null;
        for (int i = 0; i < 60 * 3; i++) b.update(0.016, h, tangled);
        touchBoss(b, h, tangled);
        String second = null;
        for (int i = 0; i < 60 && second == null; i++) { b.update(0.016, h, tangled); second = b.whisper(); }
        check(quiet && cool && second != null && !second.equals(firstOf[0]),
              "a hit right after a whisper brings none (it cools down 8 s); a later hit brings the next line (" + second + ")");
        gg.dispose();
    }

    /** How many pixels the item card paints in the band left of its slot (0 when the card is hidden). */
    static int cardPixels(game.ui.hud.InventoryPanel cardPanel, Inventory cardBag, game.ui.Input mouse, java.awt.Point slot) {
        java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(game.ui.Screen.TOTAL_W, game.ui.Screen.VIEW_H, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D cg = im.createGraphics();
        cardPanel.render(cg, cardBag, mouse, true);
        cg.dispose();
        int n = 0;                                                        // painted pixels in the band left of the slot, below the name and the tags
        for (int y = slot.y - 6; y < slot.y + 30; y++) for (int x = game.ui.Screen.VIEW_W - 150; x < game.ui.Screen.VIEW_W - 50; x++) if ((im.getRGB(x, y) >>> 24) != 0) n++;
        return n;
    }
}
