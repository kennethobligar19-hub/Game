package game.ui;

import game.puzzle.Inventory;
import game.puzzle.Item;
import game.puzzle.PicturePuzzle;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * A close-up of the photo frame on the table in the hidden room. Its glass is missing: four places are outlined with dots.
 * DRAG a memory fragment out of the bag onto the frame (like the bathroom mirror), or select it (click, 1-5) and click a place.
 * A piece only goes into its own place. When all four are in, the picture behind the glass slowly appears.
 * Sprites (tools/make_endgame_art.py): res/endgame/piece1..4.png (90x90 each, already in their place), picture.png (90x90).
 */
public final class PictureView implements View {
    private static final int W = Screen.PAGE_W, H = Screen.PAGE_H;
    private static final int FX = (W - 90) / 2, FY = 22, S = 90;          // where the glass sits on the page
    private static final int[][] BAYER = {{0, 8, 2, 10}, {12, 4, 14, 6}, {3, 11, 1, 9}, {15, 7, 13, 5}};

    private final PicturePuzzle puzzle;
    private final Inventory inv;
    private final BufferedImage[] pieces = new BufferedImage[PicturePuzzle.PIECES];
    private final BufferedImage picture = load("picture.png");
    private Item held;
    private double holdX = -99, holdY = -99, mx = -99, my = -99, msgT, revealT;
    private String msg;
    private boolean done;

    public PictureView(PicturePuzzle puzzle, Inventory inv) {
        this.puzzle = puzzle; this.inv = inv;
        for (int k = 0; k < pieces.length; k++) pieces[k] = load("piece" + (k + 1) + ".png");
        if (puzzle.solved()) revealT = 99;                                  // opened again later: the picture is already there
    }

    @Override public boolean done() { return done; }

    // ------------------------------------------------------------------ input
    @Override public void update(double dt, Input in) {
        if (msgT > 0) msgT -= dt;
        if (puzzle.solved()) revealT += dt;
        mx = in.mx(); my = in.my();
        if (in.tapBack()) { if (inv.selected() != null) inv.deselect(); else done = true; return; }
        Item sel = inv.selected();
        if (in.clicked() && sel != null && slotAt(mx, my) >= 0) place(sel, slotAt(mx, my));
        else if (in.tapAct() && !puzzle.solved()) say("Drag a piece of glass from your bag into the frame.");
    }

    @Override public boolean takesBagDrops() { return true; }
    @Override public void bagHold(Item it, double x, double y) { held = it; holdX = x; holdY = y; }
    @Override public void bagDrop(Item it, double x, double y) { held = null; place(it, slotAt(x, y)); }

    private void place(Item it, int slot) {
        say(puzzle.place(it, slot, inv));
        if (puzzle.solved()) inv.deselect();
    }

    private void say(String m) { if (m != null) { msg = m; msgT = 3.2; } }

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
        int hover = (held != null || inv.selected() != null) ? slotAt(held != null ? holdX : mx, held != null ? holdY : my) : -1;
        for (int k = 0; k < pieces.length; k++) {
            if (pieces[k] == null) continue;
            if (puzzle.isPlaced(k)) g.drawImage(pieces[k], FX, FY, null);
            else outline(g, pieces[k], k == hover);
        }
        if (puzzle.solved()) reveal(g);
        Fx.text(g, "The photo frame", 6, 12, Pal.DARK);
        String n = puzzle.count() + "/" + PicturePuzzle.PIECES;
        Fx.text(g, n, W - 6 - Fx.width(g, n), 12, Pal.DARK);
        String text = msgT > 0 && msg != null ? msg
                : puzzle.solved() ? PicturePuzzle.DONE_TEXT
                : "The glass is missing. Drag the pieces from your bag into the frame.";
        int y = FY + S + 22;
        for (String line : wrap(g, text, W - 70)) { Fx.textC(g, line, W / 2.0, y, Fx.PALE); y += 9; }
        Fx.text(g, "Esc: back", W - 6 - Fx.width(g, "Esc: back"), H - 4, Pal.c(0xc8c0d4));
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
                if ((argb >>> 24) == 0 || BAYER[y & 3][x & 3] >= level) continue;
                g.setColor(new Color(argb));
                g.fillRect(FX + x, FY + y, 1, 1);
            }
        }
    }

    /** Splits a line into lines that fit in maxW pixels (whole words). */
    private static List<String> wrap(Graphics2D g, String s, int maxW) {
        List<String> out = new ArrayList<>();
        String cur = "";
        for (String w : s.split(" ")) {
            String t = cur.isEmpty() ? w : cur + " " + w;
            if (Fx.width(g, t) > maxW && !cur.isEmpty()) { out.add(cur); cur = w; } else cur = t;
        }
        if (!cur.isEmpty()) out.add(cur);
        return out;
    }

    private static BufferedImage load(String file) {
        try { return ImageIO.read(new File("res/endgame/" + file)); } catch (Exception e) { return null; }
    }
}
