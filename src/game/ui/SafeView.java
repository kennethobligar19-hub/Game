package game.ui;

import game.ui.Fx;
import game.ui.Input;
import game.puzzle.Inventory;
import game.puzzle.Items;
import game.puzzle.SafePuzzle;
import game.puzzle.dots.ClueCase;
import game.puzzle.dots.Dot;

import java.awt.*;
import java.awt.event.KeyEvent;

/**
 * The office safe. Locked: a steel door with a keypad (click the buttons or type the digits, Backspace deletes,
 * E / Enter or OK tries the code). Open: the clue case inside, a grey panel of orange and blue dots.
 */
public final class SafeView implements View {
    private static final int W = Screen.PAGE_W, H = Screen.PAGE_H;
    private static final int BX = 190, BY = 68, BW = 24, BH = 17, SX = 28, SY = 21;
    private static final String[] KEYS = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "<", "0", "OK"};
    private static final Color OUT = Pal.c(0x23262e), STEEL = Pal.c(0x5d626d), STEEL_L = Pal.c(0x7a808c),
            STEEL_D = Pal.c(0x474b55), ORANGE = Pal.c(0xc9a15a), BLUE = Pal.c(0x475a5c), INK = Pal.c(0xc8c0d4);

    private final SafePuzzle safe; private final Inventory inv; private final ClueCase clue = new ClueCase();
    private final StringBuilder entered = new StringBuilder();
    private String msg; private double msgT, shake, t; private boolean done;

    public SafeView(SafePuzzle safe, Inventory inv) { this.safe = safe; this.inv = inv; clue.open(); }

    @Override public boolean done() { return done; }
    @Override public boolean usesNumberKeys() { return !safe.isOpen(); }
    private void say(String m) { msg = m; msgT = 2.6; }
    private static Rectangle button(int i) { return new Rectangle(BX + (i % 3) * SX, BY + (i / 3) * SY, BW, BH); }

    @Override public void update(double dt, Input in) {
        t += dt; if (msgT > 0) msgT -= dt; if (shake > 0) shake -= dt;
        if (in.tapBack()) { done = true; return; }
        if (safe.isOpen()) return;
        for (int d = 0; d <= 9; d++) if (in.tapped(KeyEvent.VK_0 + d) || in.tapped(KeyEvent.VK_NUMPAD0 + d)) press(d);
        if (in.tapped(KeyEvent.VK_BACK_SPACE) && entered.length() > 0) entered.deleteCharAt(entered.length() - 1);
        if (in.tapAct()) submit();
        if (in.clicked()) for (int i = 0; i < KEYS.length; i++) if (button(i).contains(in.mx(), in.my())) {
            if (i == 9) { if (entered.length() > 0) entered.deleteCharAt(entered.length() - 1); }
            else if (i == 11) submit();
            else press(KEYS[i].charAt(0) - '0');
        }
    }
    private void press(int d) { if (entered.length() < SafePuzzle.CODE.length()) entered.append(d); }
    private void submit() {
        if (entered.length() < SafePuzzle.CODE.length()) { say("Enter all " + SafePuzzle.CODE.length() + " digits."); return; }
        if (safe.tryCode(entered.toString())) {
            inv.remove(Items.CODE_PAPER.id);                       // the paper has done its job
            inv.addNote("The safe holds a clue case: a grey panel of orange and blue dots.");
            say("Click. The door swings open. Inside is a clue case.");
        } else { entered.setLength(0); shake = 0.35; say("Wrong code. The keypad buzzes."); }
    }

    @Override public void render(Graphics2D g) {
        Backdrop.draw(g, Backdrop.OFFICE);
        g.setFont(Fx.SMALL);
        if (safe.isOpen()) renderCase(g); else renderDoor(g);
        if (msgT > 0 && msg != null) Fx.textWrapC(g, msg, W / 2.0, 177, W - 16, true, Pal.LIGHT);
        Fx.text(g, "Esc: back", W - 6 - Fx.width(g, "Esc: back"), 12, INK);
    }

    private void renderDoor(Graphics2D g) {
        int ox = shake > 0 ? (int) (Math.sin(t * 60) * 2) : 0;
        g.translate(ox, 0);
        g.setColor(OUT); g.fillRoundRect(22, 20, 146, 140, 8, 8);
        g.setColor(STEEL); g.fillRoundRect(25, 23, 140, 134, 6, 6);
        g.setColor(STEEL_L); g.fillRect(28, 26, 134, 2); g.fillRect(28, 26, 2, 128);
        g.setColor(STEEL_D); g.fillRect(28, 152, 134, 2); g.fillRect(160, 26, 2, 128);
        g.setColor(OUT); for (int[] b : new int[][]{{34, 32}, {150, 32}, {34, 144}, {150, 144}}) g.fillOval(b[0], b[1], 6, 6);
        g.setColor(Pal.c(0xd8b050)); g.fillOval(64, 60, 62, 62);
        g.setColor(OUT); g.fillOval(68, 64, 54, 54);
        g.setColor(STEEL_L); g.fillOval(72, 68, 46, 46);
        g.setColor(Pal.c(0xd8b050)); g.fillRect(93, 76, 4, 30); g.fillRect(80, 89, 30, 4);
        g.translate(-ox, 0);
        // keypad
        g.setColor(OUT); g.fillRoundRect(182, 22, 98, 140, 6, 6);
        g.setColor(Pal.c(0x14161a)); g.fillRect(188, 28, 86, 26);
        for (int i = 0; i < SafePuzzle.CODE.length(); i++) {
            int x = 194 + i * 20;
            g.setColor(Pal.c(0x2a2e36)); g.fillRect(x, 33, 16, 16);
            if (i < entered.length()) Fx.textC(g, String.valueOf(entered.charAt(i)), x + 8, 45, Pal.c(0xd5b9aa));
        }
        Point m = new Point();
        for (int i = 0; i < KEYS.length; i++) {
            Rectangle r = button(i);
            g.setColor(OUT); g.fillRect(r.x - 1, r.y - 1, r.width + 2, r.height + 2);
            g.setColor(i == 11 ? Pal.c(0x4a7a52) : STEEL_L); g.fillRect(r.x, r.y, r.width, r.height);
            Fx.textC(g, KEYS[i], r.x + r.width / 2.0, r.y + 12, Pal.LIGHT);
        }
        Fx.text(g, "Type the code", 6, 10, INK);
    }

    private void renderCase(Graphics2D g) {
        g.setColor(OUT); g.fillRoundRect(64, 6, 160, 168, 8, 8);
        g.setColor(Pal.c(0x8a8e98)); g.fillRoundRect(67, 9, 154, 162, 6, 6);
        g.setColor(Pal.c(0x6a6e78)); g.fillRect(82, 18, 124, 144);
        g.setColor(Pal.c(0x585c66)); g.drawRect(82, 18, 123, 143);
        int[] cx = {112, 144, 176};
        for (Dot d : clue.ordered()) {
            int y = 30 + (int) Math.round((d.getY() - 520) * 120.0 / 316.0);
            int x = cx[d.getColumn().ordinal()];
            g.setColor(OUT); g.fillOval(x - 6, y - 6, 12, 12);
            g.setColor(d.symbol().equals("O") ? ORANGE : BLUE); g.fillOval(x - 5, y - 5, 10, 10);
            g.setColor(Pal.LIGHT); g.fillRect(x - 3, y - 3, 2, 2);
        }
        Fx.text(g, "The clue case", 6, 10, INK);
    }
}
