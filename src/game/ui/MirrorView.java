package game.ui;

import game.ui.Fx;
import game.ui.Input;
import game.puzzle.Interactions;
import game.puzzle.Inventory;
import game.puzzle.Item;
import game.puzzle.MirrorPuzzle;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import java.util.ArrayList;
import java.util.List;

/**
 * A close-up of the fogged bathroom mirror. Move the mouse (or use the arrow keys) to wipe the glass: the steam gives way and shows
 * a SHADOW of the MC with red eyes, then slowly fogs over again.
 * The three things of the MC that the shadow is missing (hair tie, ID, shoes) are in the BAG, not in a tray here: DRAG one out of the
 * bag onto the glass. The glass has three parts: head (hair tie), body (ID) and legs (shoes). The right thing on the right part
 * reveals the MC's real sprite for that part for good; anything else changes nothing and stays in the bag.
 * Keyboard: select the thing with 1-5, move the cursor over the glass with the arrows, press E. A click on the glass with a thing
 * selected also places it. Esc puts the selection away, then leaves.
 * The two reflections are pixel sprites (res/ui/mirror_wrong.png = the shadow, mirror_truth.png = the MC's original sprite, from
 * tools/make_puzzle_art.py); the steam is dithered with the same 4x4 pattern as the room vignette, so nothing here is semi-transparent.
 */
public final class MirrorView implements View {
    private static final int W = Screen.PAGE_W, H = Screen.PAGE_H;
    private static final int GX = 94, GY = 12, GW = 100, GH = 118;
    private static final int[] BAND_TOP = {0, 56, 83, GH};            // head, body, legs: the rows of the MC sprite (0-14, 15-23, 24-31) at 3x
    private static final int BASE = 232, RADIUS = 9;
    private static final int[][] BAYER = {{0, 8, 2, 10}, {12, 4, 14, 6}, {3, 11, 1, 9}, {15, 7, 13, 5}};
    private static final Color STEAM_A = Pal.c(0xd5b9aa), STEAM_B = Pal.c(0xc0a69a), STEAM_C = Pal.c(0xac958b);

    private final MirrorPuzzle puzzle;
    private final Inventory inv;
    private final Interactions rules;
    private Item held;                                       // the thing being dragged out of the bag right now, or null
    private double holdX = -99, holdY = -99, msgT;           // where the mouse is while dragging (this screen's coordinates)
    private String msg;
    private final int[] fog = new int[GW * GH], fogRgb = new int[GW * GH];
    private final BufferedImage fogImg = new BufferedImage(GW, GH, BufferedImage.TYPE_INT_ARGB);
    private final BufferedImage truth = new BufferedImage(GW, GH, BufferedImage.TYPE_INT_ARGB);
    private final BufferedImage wrong = new BufferedImage(GW, GH, BufferedImage.TYPE_INT_ARGB);
    private int freshBand;
    private double lastMx = -99, lastMy = -99, kx = GW / 2.0, ky = GH / 2.0, regrow, flashT, t;
    private boolean done, usedKeys;

    public MirrorView(MirrorPuzzle puzzle, Inventory inv, Interactions rules) {
        this.puzzle = puzzle; this.inv = inv; this.rules = rules;
        freshBand = puzzle.takeFresh();
        if (freshBand >= 0) flashT = 1.3;
        for (int i = 0; i < fog.length; i++) {
            fog[i] = BASE;
            int x = i % GW, y = i / GW, h = (x * 73856093) ^ (y * 19349663), n = (h >>> 8) & 15;
            int tone = n < 9 ? 0 : n < 14 ? 1 : 2;                                  // three palette greys of steam
            if ((x % 17 == 3 && y > 20) || (x % 29 == 11 && y > 50)) tone = 2;       // streaks where the steam has run
            fogRgb[i] = tone == 0 ? STEAM_A.getRGB() : tone == 1 ? STEAM_B.getRGB() : STEAM_C.getRGB();
        }
        buildReflections();
    }

    @Override public boolean done() { return done; }

    // ------------------------------------------------------------------ the two reflections
    private static BufferedImage sprite(String file) {
        try { return ImageIO.read(new File("res/ui/" + file)); }
        catch (Exception e) { return new BufferedImage(GW, GH, BufferedImage.TYPE_INT_ARGB); }
    }
    private void buildReflections() {
        // what the fog hides: taller than she is, grey, with the wrong eyes; and what she really looks like, with what belongs to her
        Graphics2D g = wrong.createGraphics(); g.drawImage(sprite("mirror_wrong.png"), 0, 0, null); g.dispose();
        g = truth.createGraphics(); g.drawImage(sprite("mirror_truth.png"), 0, 0, null); g.dispose();
    }

    // ------------------------------------------------------------------ wiping
    private static int bandOf(int y) { return y < BAND_TOP[1] ? 0 : y < BAND_TOP[2] ? 1 : 2; }
    private void wipe(double cx, double cy) {
        int x0 = (int) cx, y0 = (int) cy;
        for (int y = Math.max(0, y0 - RADIUS); y <= Math.min(GH - 1, y0 + RADIUS); y++) {
            if (puzzle.isCleared(bandOf(y))) continue;
            for (int x = Math.max(0, x0 - RADIUS); x <= Math.min(GW - 1, x0 + RADIUS); x++) {
                double d = Math.hypot(x - cx, y - cy);
                if (d > RADIUS) continue;
                int i = y * GW + x;
                fog[i] = Math.max(0, fog[i] - (int) (70 + 190 * (1 - d / RADIUS)));
            }
        }
    }
    private void wipeLine(double x0, double y0, double x1, double y1) {
        int n = Math.max(1, (int) (Math.hypot(x1 - x0, y1 - y0) / 3));
        for (int s = 1; s <= n; s++) wipe(x0 + (x1 - x0) * s / n, y0 + (y1 - y0) * s / n);
    }

    @Override public void update(double dt, Input in) {
        t += dt; if (flashT > 0) flashT -= dt; if (msgT > 0) msgT -= dt;
        if (in.tapBack()) { if (inv.selected() != null) inv.deselect(); else done = true; return; }
        handleSelected(in);
        double mx = in.mx() - GX, my = in.my() - GY;
        if (in.mx() != lastMx || in.my() != lastMy) {
            usedKeys = false;
            if (mx >= 0 && my >= 0 && mx < GW && my < GH) {
                if (lastMx > -50) wipeLine(lastMx - GX, lastMy - GY, mx, my); else wipe(mx, my);
            }
        }
        lastMx = in.mx(); lastMy = in.my();
        double dx = (in.right() ? 1 : 0) - (in.left() ? 1 : 0), dy = (in.down() ? 1 : 0) - (in.up() ? 1 : 0);
        if (dx != 0 || dy != 0) {
            usedKeys = true;
            double nx = Fx.clamp(kx + dx * 80 * dt, 0, GW - 1), ny = Fx.clamp(ky + dy * 80 * dt, 0, GH - 1);
            wipeLine(kx, ky, nx, ny); kx = nx; ky = ny;
        }
        regrow += dt * 30;                                   // the steam slowly returns wherever it was wiped
        int add = (int) regrow; regrow -= add;
        if (add > 0) for (int i = 0; i < fog.length; i++) if (fog[i] < BASE) fog[i] = Math.min(BASE, fog[i] + add);
    }

    // ------------------------------------------------------------------ putting the three things on the glass
    private void say(String m) { if (m != null) { msg = m; msgT = 3.2; } }
    private boolean overGlass(double x, double y) { return x >= GX && y >= GY && x < GX + GW && y < GY + GH; }
    /** Does the player carry a thing that still has to go on the glass. */
    private boolean carryingAny() {
        for (int i = 0; i < MirrorPuzzle.PATCHES; i++) if (inv.has(MirrorPuzzle.ITEM[i]) && !puzzle.isCleared(i)) return true;
        return false;
    }

    @Override public boolean takesBagDrops() { return true; }
    @Override public void bagHold(Item it, double x, double y) { held = it; holdX = x; holdY = y; }
    /** A thing dragged out of the bag and let go: on the glass it is placed there, anywhere else it simply stays in the bag. */
    @Override public void bagDrop(Item it, double x, double y) { held = null; if (overGlass(x, y)) place(it, y); }

    /** Where the hand is: the cursor moved with the arrow keys, or the mouse. */
    private double handX() { return usedKeys ? GX + kx : lastMx; }
    private double handY() { return usedKeys ? GY + ky : lastMy; }

    /** Without dragging: a click on the glass, or E, places the thing that is selected in the bag. */
    private void handleSelected(Input in) {
        Item sel = inv.selected();
        if (in.clicked() && sel != null && overGlass(in.mx(), in.my())) { place(sel, in.my()); return; }
        if (in.tapAct()) {
            if (sel != null) place(sel, overGlass(handX(), handY()) ? handY() : GY + ky);
            else if (carryingAny()) say("Pick a thing in your bag (1-5) or drag it onto the glass.");
        }
    }

    /** Puts `it` on the part of the glass at height y. */
    private void place(Item it, double y) {
        int part = puzzle.patchFor(it);
        boolean was = part >= 0 && puzzle.isCleared(part);
        say(rules.placeOnMirror(it, bandOf((int) (y - GY))));
        if (part >= 0 && !was && puzzle.isCleared(part)) { freshBand = part; flashT = 1.3; }
    }

    // ------------------------------------------------------------------ drawing
    @Override public void render(Graphics2D g) {
        Backdrop.draw(g, Backdrop.BATHROOM);
        g.setFont(Fx.SMALL);
        g.setColor(Pal.c(0x3a2a20)); g.fillRect(GX - 7, GY - 7, GW + 14, GH + 14);
        g.setColor(Pal.c(0x6a5040)); g.fillRect(GX - 5, GY - 5, GW + 10, GH + 10);
        g.setColor(Pal.c(0x14101c)); g.fillRect(GX, GY, GW, GH);
        Shape old = g.getClip();
        for (int b = 0; b < 3; b++) {
            g.setClip(old); g.clipRect(GX, GY + BAND_TOP[b], GW, BAND_TOP[b + 1] - BAND_TOP[b]);
            g.drawImage(puzzle.isCleared(b) ? truth : wrong, GX, GY, null);
        }
        g.setClip(old);
        for (int i = 0; i < fog.length; i++) {
            int x = i % GW, y = i / GW;
            boolean steam = !puzzle.isCleared(bandOf(y)) && fog[i] * 17 / (BASE + 1) > BAYER[y & 3][x & 3];   // ordered dither: a pixel is steam or it is not
            fogImg.setRGB(x, y, steam ? fogRgb[i] : 0);
        }
        g.drawImage(fogImg, GX, GY, null);
        if (flashT > 0 && freshBand >= 0) {
            g.setColor(Pal.LIGHT);                                     // a checkerboard flash (no transparency)
            int mod = flashT > 0.65 ? 2 : 4;                           // dense checkerboard first, then sparser as it fades
            for (int yy = BAND_TOP[freshBand]; yy < BAND_TOP[freshBand + 1]; yy++)
                for (int xx = 0; xx < GW; xx++) if ((xx + yy) % mod == 0) g.fillRect(GX + xx, GY + yy, 1, 1);
        }
        // while a thing is held over the glass (dragged, or selected with the hand over it), the part of the glass it would land on is outlined with dots
        Item active = held != null ? held : inv.selected();
        double ax = held != null ? holdX : handX(), ay = held != null ? holdY : handY();
        if (active != null && overGlass(ax, ay)) {
            int band = bandOf((int) (ay - GY)), y0 = GY + BAND_TOP[band], y1 = GY + BAND_TOP[band + 1];
            g.setColor(Pal.LIGHT);
            for (int x = GX; x < GX + GW; x += 2) { g.fillRect(x, y0, 1, 1); g.fillRect(x, y1 - 1, 1, 1); }
            for (int y = y0; y < y1; y += 2) { g.fillRect(GX, y, 1, 1); g.fillRect(GX + GW - 1, y, 1, 1); }
        }
        // a small ring where the hand is
        double px = held != null ? holdX : handX(), py = held != null ? holdY : handY();
        if (px >= GX && py >= GY && px < GX + GW && py < GY + GH && !puzzle.solved()) {
            g.setColor(Pal.LIGHT);                                      // a ring of single pixels where the hand is
            for (int k = 0; k < 12; k++) g.fillRect((int) Math.round(px + Math.cos(k * Math.PI / 6) * RADIUS), (int) Math.round(py + Math.sin(k * Math.PI / 6) * RADIUS), 1, 1);
        }
        Color ink = Pal.DARK;
        Fx.text(g, "The mirror", 6, 12, ink);
        String n = puzzle.count() + "/" + MirrorPuzzle.PATCHES;
        Fx.text(g, n, W - 6 - Fx.width(g, n), 12, ink);
        // the memory
        String text; Color tc = Fx.PALE;
        if (msgT > 0 && msg != null) text = msg;
        else if (puzzle.solved() && freshBand < 0) text = MirrorPuzzle.DONE_TEXT;
        else if (freshBand >= 0) text = puzzle.fragment(freshBand);
        else if (puzzle.latest() >= 0) text = puzzle.fragment(puzzle.latest());
        else if (carryingAny()) { text = "Drag a thing from your bag onto its place in the reflection: head, body or legs. (Keys: 1-5 select, arrows move, E places.)"; tc = Pal.c(0xd5b9aa); }
        else { text = "Wipe the glass with the mouse. A shadow with red eyes stands where you should be. Find your hair tie, ID and shoes in the house, then drag them from your bag onto the glass."; tc = Pal.c(0xc0a69a); }
        int y = GY + GH + 24;
        for (String line : wrap(g, text, W - 16)) { Fx.textC(g, line, W / 2.0, y, tc); y += 9; }
        Fx.text(g, "Esc: back", W - 6 - Fx.width(g, "Esc: back"), H - 4, Pal.c(0xc8c0d4));
    }

    private static List<String> wrap(Graphics2D g, String s, int maxW) {
        List<String> out = new ArrayList<>(); StringBuilder cur = new StringBuilder();
        for (String w : s.split(" ")) {
            String t = cur.length() == 0 ? w : cur + " " + w;
            if (Fx.width(g, t) > maxW && cur.length() > 0) { out.add(cur.toString()); cur = new StringBuilder(w); } else { cur = new StringBuilder(t); }
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }
}
