package game.test;

import game.engine.Session;
import game.story.Script;
import game.ui.Input;
import game.ui.hud.DialogueBox;
import java.awt.event.KeyEvent;
import static game.test.PuzzleTest.*;

/** Line lengths, and the MC standing still while one is read. Run through game.test.PuzzleTest. */
final class TextChecks {
    private TextChecks() { }

    /** 17) No line is cut off before it can be read; the MC does not walk off while one is answering them. */
    static void textChecks() throws Exception {
        System.out.println("17) text: every line gets its time");
        Script.Line shortLine = Script.Line.plain("Hm."), longLine = Script.Line.plain("x".repeat(120));
        check(DialogueBox.secondsFor(shortLine) > 0 && DialogueBox.secondsFor(longLine) > DialogueBox.secondsFor(shortLine) + 2,
              "a long line stays up longer than a short one (" + DialogueBox.secondsFor(shortLine) + " s / " + DialogueBox.secondsFor(longLine) + " s)");

        DialogueBox box = new DialogueBox();
        game.Sound.clearLog();
        box.show(Script.Line.plain("Hello there."));
        box.tick(0.1);
        check(box.typing() && game.Sound.recent().contains("text_tick"), "a line types out with a soft tick");
        box.skip();
        check(!box.typing() && "Hello there.".equals(box.text()), "E in a scene finishes the typing");
        for (int i = 0; i < 60 * 12 && !box.idle(); i++) box.tick(0.016);
        check(box.idle(), "the line goes by itself, and the box is empty after it");

        // the MC is held where they are while the answer to something they used is on screen
        Session s = freshGame();
        Input in = new Input();
        DialogueBox said = (DialogueBox) fld(Session.class, "box").get(s);
        fld(Session.class, "lookHint").setBoolean(s, true);                      // "[E] Look around": something that answers
        s.player().moveTo(150, 90);
        s.update(0.016, in);
        pressKey(in, KeyEvent.VK_E);
        in.poll(); s.update(0.016, in);
        int x = s.player().getX(), y = s.player().getY();
        in.keyPressed(key(true, KeyEvent.VK_D));
        for (int i = 0; i < 20; i++) { in.poll(); s.update(0.016, in); }
        check(!said.idle() && s.player().getX() == x && s.player().getY() == y, "while the answer is on screen, the walking keys do nothing");
        for (int i = 0; i < 2; i++) { pressKey(in, KeyEvent.VK_E); in.poll(); s.update(0.016, in); }
        check(said.idle(), "E finishes the line, and E again puts it away");
        for (int i = 0; i < 20; i++) { in.poll(); s.update(0.016, in); }
        check(s.player().getX() > x, "then the MC walks again");
        in.keyReleased(key(false, KeyEvent.VK_D));
    }
}
