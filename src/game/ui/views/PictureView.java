package game.ui.views;

import game.ui.Screen;
import game.ui.fx.Pal;
import game.ui.fx.Fx;
import game.ui.Input;

import game.Sound;
import game.Images;
import game.puzzle.Inventory;
import game.puzzle.Item;
import game.puzzle.PicturePuzzle;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * A close-up of the photo frame on the table of the emptied living room. Its glass is missing: four places are outlined with dots.
 * DRAG a memory fragment out of the bag onto the frame (like the bathroom mirror), or select it (click, 1-5) and click a place.
 * A piece only goes into its own place. When all four are in, the picture behind the glass slowly appears.
 * Sprites (src/tools/MakeEndgameArt.java): res/images/endgame/piece1..4.png (90x90 each, already in their place), picture.png (90x90).
 */
public final class PictureView implements View {
    private static final int W = Screen.PAGE_W, H = Screen.PAGE_H;
    private static final int FX = (W - 90) / 2, FY = 22, S = 90;          // where the glass sits on the page

    private final PicturePuzzle puzzle;
    private final Inventory inv;
    private final BufferedImage[] pieces = new BufferedImage[PicturePuzzle.PIECES];
    private final BufferedImage picture = Images.load("res/images/endgame/" + "picture.png");
    private final HeldItem drag = new HeldItem();
    private double mx = -99, my = -99, revealT;
    private final Note note = new Note();
    private boolean done;

    public PictureView(PicturePuzzle puzzle, Inventory inv) {
        this.puzzle = puzzle; this.inv = inv;
        for (int k = 0; k < pieces.length; k++) pieces[k] = Images.load("res/images/endgame/" + "piece" + (k + 1) + ".png");
        if (puzzle.solved()) revealT = 99;                                  // opened again later: the picture is already there
    }

    @Override public boolean done() { return done; }

    // ------------------------------------------------------------------ input
    @Override public void update(double dt, Input in) {
        note.tick(dt);
        if (puzzle.solved()) revealT += dt;
        mx = in.mx(); my = in.my();
        if (in.tapBack()) { if (inv.selected() != null) inv.deselect(); else done = true; return; }
        Item sel = inv.selected();
        if (in.clicked() && sel != null && slotAt(mx, my) >= 0) place(sel, slotAt(mx, my));
        else if (in.tapAct() && !puzzle.solved()) say("Drag a piece of glass from your bag into the frame.");
    }

    @Override public boolean takesBagDrops() { return true; }
    @Override public void bagHold(Item it, double x, double y) { drag.hold(it, x, y); }
    @Override public void bagDrop(Item it, double x, double y) { drag.release(); place(it, slotAt(x, y)); }

    private void place(Item it, int slot) {
        int had = puzzle.count();
        say(puzzle.place(it, slot, inv));
        if (puzzle.count() > had) Sound.play(puzzle.solved() ? "frame_whole" : "frame_place");   // the whole photo: a chime, then the rumble of the door
        if (puzzle.solved()) inv.deselect();
    }

    private void say(String m) { if (m != null) note.say(m, 3.2); }

    /** Which place of the glass is under (x, y) on the page, or -1. */
    private int slotAt(double x, double y) {
        int px = (int) Math.floor(x) - FX, py = (int) Math.floor(y) - FY;
        if (px < 0 || py < 0 || px >= S || py >= S) return -1;
        for (int k = 0; k < pieces.length; k++) if (pieces[k] != null && (pieces[k].getRGB(px, py) >>> 24) != 0) return k;
        return -1;
    }

    // ------------------------------------------------------------------ drawing
    @Override public void render(Graphics2D g) {
        Backdrop.draw(g, Backdrop.DESK);
        g.setFont(Fx.SMALL);
        // the frame: dark wood with a gold edge, and the empty dark back of the frame
        g.setColor(Pal.c(0x281f1f)); g.fillRect(FX - 10, FY - 10, S + 20, S + 20);
        g.setColor(Pal.c(0xc9a15a)); g.fillRect(FX - 8, FY - 8, S + 16, S + 16);
        g.setColor(Pal.c(0x5a3a26)); g.fillRect(FX - 6, FY - 6, S + 12, S + 12);
        g.setColor(Pal.c(0x2b3a3d)); g.fillRect(FX - 1, FY - 1, S + 2, S + 2);
        int hover = (drag.any() || inv.selected() != null) ? slotAt(drag.any() ? drag.x : mx, drag.any() ? drag.y : my) : -1;
        for (int k = 0; k < pieces.length; k++) {
            if (pieces[k] == null) continue;
            if (puzzle.isPlaced(k)) g.drawImage(pieces[k], FX, FY, null);
            else outline(g, pieces[k], k == hover);
        }
        if (puzzle.solved()) reveal(g);
        Fx.text(g, "The photo frame", 6, 12, Pal.DARK);
        String n = puzzle.count() + "/" + PicturePuzzle.PIECES;
        Fx.text(g, n, W - 6 - Fx.width(g, n), 12, Pal.DARK);
        String text = note.text() != null ? note.text()
                : puzzle.solved() ? PicturePuzzle.DONE_TEXT
                : "The glass is missing. Drag the pieces from your bag into the frame.";
        Fx.textWrapC(g, text, W / 2.0, FY + S + 22, W - 70, false, Fx.PALE);
        Fx.escHint(g, W, H - 4, Pal.PAGE_INK);
    }

    /** The edge of an empty place, in dots (solid when a piece is held over it). */
    private void outline(Graphics2D g, BufferedImage img, boolean lit) {
        g.setColor(lit ? Pal.LIGHT : Pal.c(0x6d8283));
        for (int y = 0; y < S; y++) {
            for (int x = 0; x < S; x++) {
                if ((img.getRGB(x, y) >>> 24) == 0) continue;
                boolean edge = x == 0 || y == 0 || x == S - 1 || y == S - 1
                        || (img.getRGB(x - 1, y) >>> 24) == 0 || (img.getRGB(x + 1, y) >>> 24) == 0
                        || (img.getRGB(x, y - 1) >>> 24) == 0 || (img.getRGB(x, y + 1) >>> 24) == 0;
                if (edge && (lit || (x + y) % 2 == 0)) g.fillRect(FX + x, FY + y, 1, 1);
            }
        }
    }

    /** The picture comes through the glass over about two seconds, in an ordered dither (no transparency). */
    private void reveal(Graphics2D g) {
        if (picture == null) return;
        int level = (int) Math.min(17, revealT / 2.0 * 17);
        for (int y = 0; y < S; y++) {
            for (int x = 0; x < S; x++) {
                int argb = picture.getRGB(x, y);
                if ((argb >>> 24) == 0 || Fx.BAYER[y & 3][x & 3] >= level) continue;
                g.setColor(new Color(argb));
                g.fillRect(FX + x, FY + y, 1, 1);
            }
        }
    }
}
