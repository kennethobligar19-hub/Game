package game.ui.views;

import game.items.Inventory;
import game.items.Item;
import game.media.Sound;
import game.media.Images;
import game.puzzle.Interactions;
import game.puzzle.MirrorPuzzle;
import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;



/**
 * A close-up of the fogged bathroom mirror. Move the mouse (or use the arrow keys) to wipe the glass: the steam gives way and shows
 * a SHADOW of the MC with red eyes, then slowly fogs over again.
 * The three things of the MC that the shadow is missing (hair tie, ID, shoes) are in the BAG, not in a tray here: DRAG one out of the
 * bag onto the glass. The glass has three parts: head (hair tie), body (ID) and legs (shoes). The right thing on the right part
 * reveals the MC's real sprite for that part for good; anything else changes nothing and stays in the bag.
 * Keyboard: select the thing with 1-5, move the cursor over the glass with the arrows, press E. A click on the glass with a thing
 * selected also places it. Esc puts the selection away, then leaves.
 * The two reflections are pixel sprites (res/images/ui/mirror_wrong.png = the shadow, mirror_truth.png = the MC's original sprite, from
 * src/tools/MakePuzzleArt.java); the steam is dithered with the same 4x4 pattern as the room vignette, so nothing here is semi-transparent.
 */
public final class MirrorView implements View {
    private static final int W = Screen.PAGE_W, H = Screen.PAGE_H;
    private static final int GX = 94, GY = 12, GW = 100, GH = 118;
    private static final int[] BAND_TOP = {0, 56, 83, GH};            // head, body, legs: the rows of the MC sprite (0-14, 15-23, 24-31) at 3x
    private static final int BASE = 232, RADIUS = 9;
    private static final double SQUEAK_GAP = 0.45;             // wiping squeaks at most this often (s)
    private static final Color STEAM_A = Pal.c(0xd5b9aa), STEAM_B = Pal.c(0xc0a69a), STEAM_C = Pal.c(0xac958b);

    private final MirrorPuzzle puzzle;
    private final Inventory inv;
    private final Interactions rules;
    private final HeldItem drag = new HeldItem();            // the thing being dragged out of the bag right now
    private final Note note = new Note();
    private final int[] fog = new int[GW * GH], fogRgb = new int[GW * GH];
    private final BufferedImage fogImg = new BufferedImage(GW, GH, BufferedImage.TYPE_INT_ARGB);
    private final BufferedImage truth = new BufferedImage(GW, GH, BufferedImage.TYPE_INT_ARGB);
    private final BufferedImage wrong = new BufferedImage(GW, GH, BufferedImage.TYPE_INT_ARGB);
    private int freshBand;
    private double lastMx = -99, lastMy = -99, kx = GW / 2.0, ky = GH / 2.0, regrow, flashT, squeakT;
    private boolean done, usedKeys, wiped;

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
        try { return ImageIO.read(new File(Images.resolve("res/images/ui/" + file))); }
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
        wiped = true;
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
        if (flashT > 0) flashT -= dt;
        note.tick(dt);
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
        squeakT -= dt;
        if (wiped && squeakT <= 0 && !puzzle.solved()) { Sound.play("mirror_wipe"); squeakT = SQUEAK_GAP; }
        wiped = false;
        regrow += dt * 30;                                   // the steam slowly returns wherever it was wiped
        int add = (int) regrow; regrow -= add;
        if (add > 0) for (int i = 0; i < fog.length; i++) if (fog[i] < BASE) fog[i] = Math.min(BASE, fog[i] + add);
    }

    // ------------------------------------------------------------------ putting the three things on the glass
    private void say(String m) { if (m != null) note.say(m, 3.2); }
    private boolean overGlass(double x, double y) { return x >= GX && y >= GY && x < GX + GW && y < GY + GH; }
    /** Does the player carry a thing that still has to go on the glass. */
    private boolean carryingAny() {
        for (int i = 0; i < MirrorPuzzle.PATCHES; i++) if (inv.has(MirrorPuzzle.ITEM[i]) && !puzzle.isCleared(i)) return true;
        return false;
    }

    @Override public boolean takesBagDrops() { return true; }
    @Override public void bagHold(Item it, double x, double y) { drag.hold(it, x, y); }
    /** A thing dragged out of the bag and let go: on the glass it is placed there, anywhere else it simply stays in the bag. */
    @Override public void bagDrop(Item it, double x, double y) { drag.release(); if (overGlass(x, y)) place(it, y); }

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
        if (part >= 0 && !was && puzzle.isCleared(part)) { freshBand = part; flashT = 1.3; Sound.play(puzzle.solved() ? "mirror_done" : "mirror_place"); }
    }

    // ------------------------------------------------------------------ drawing
    @Override public void render(Graphics2D g) {
        Backdrop.draw(g, Backdrop.BATHROOM);
        g.setFont(Fx.SMALL);
        drawFrameAndReflection(g);
        drawFog(g);
        drawFlash(g);
        drawTargetBand(g);
        drawHandRing(g);
        drawTexts(g);
    }

    /** The frame sprite, and each part of the glass showing the shadow or the real MC. */
    private void drawFrameAndReflection(Graphics2D g) {
        Sprites.draw(g, "mirror_frame", GX - 8, GY - 8);
        g.setColor(Pal.c(0x14101c)); g.fillRect(GX, GY, GW, GH);
        Shape old = g.getClip();
        for (int b = 0; b < 3; b++) {
            g.setClip(old); g.clipRect(GX, GY + BAND_TOP[b], GW, BAND_TOP[b + 1] - BAND_TOP[b]);
            g.drawImage(puzzle.isCleared(b) ? truth : wrong, GX, GY, null);
        }
        g.setClip(old);
    }

    /** The steam: ordered dither, so a pixel is steam or it is not. */
    private void drawFog(Graphics2D g) {
        for (int i = 0; i < fog.length; i++) {
            int x = i % GW, y = i / GW;
            boolean steam = !puzzle.isCleared(bandOf(y)) && fog[i] * 17 / (BASE + 1) > Fx.BAYER[y & 3][x & 3];
            fogImg.setRGB(x, y, steam ? fogRgb[i] : 0);
        }
        g.drawImage(fogImg, GX, GY, null);
    }

    /** A checkerboard flash over the part that was just cleared: dense first, then sparser as it fades. */
    private void drawFlash(Graphics2D g) {
        if (flashT <= 0 || freshBand < 0) return;
        g.setColor(Pal.LIGHT);
        int mod = flashT > 0.65 ? 2 : 4;                  // relative to the glass, not the screen, so the pattern stays as it was
        for (int yy = BAND_TOP[freshBand]; yy < BAND_TOP[freshBand + 1]; yy++)
            for (int xx = 0; xx < GW; xx++) if ((xx + yy) % mod == 0) g.fillRect(GX + xx, GY + yy, 1, 1);
    }

    /** While a thing is held over the glass, the part it would land on is outlined with dots. */
    private void drawTargetBand(Graphics2D g) {
        Item active = drag.any() ? drag.item : inv.selected();
        double ax = drag.any() ? drag.x : handX(), ay = drag.any() ? drag.y : handY();
        if (active == null || !overGlass(ax, ay)) return;
        int band = bandOf((int) (ay - GY)), y0 = GY + BAND_TOP[band], y1 = GY + BAND_TOP[band + 1];
        g.setColor(Pal.LIGHT);
        for (int x = GX; x < GX + GW; x += 2) { g.fillRect(x, y0, 1, 1); g.fillRect(x, y1 - 1, 1, 1); }
        for (int y = y0; y < y1; y += 2) { g.fillRect(GX, y, 1, 1); g.fillRect(GX + GW - 1, y, 1, 1); }
    }

    /** A ring of single pixels where the hand is. */
    private void drawHandRing(Graphics2D g) {
        double px = drag.any() ? drag.x : handX(), py = drag.any() ? drag.y : handY();
        if (!overGlass(px, py) || puzzle.solved()) return;
        g.setColor(Pal.LIGHT);
        for (int k = 0; k < 12; k++) g.fillRect((int) Math.round(px + Math.cos(k * Math.PI / 6) * RADIUS), (int) Math.round(py + Math.sin(k * Math.PI / 6) * RADIUS), 1, 1);
    }

    /** Light text on a small dark plaque, so it reads over the dithered wall. */
    private static void label(Graphics2D g, String text, double x) {
        g.setColor(Pal.DARK);
        g.fillRect((int) x - 3, 2, (int) Math.ceil(Fx.width(g, text)) + 6, 14);
        Fx.text(g, text, x, 12, Fx.PALE);
    }

    /** The title, the count, the memory (or the hint) and the Esc hint. */
    private void drawTexts(Graphics2D g) {
        label(g, "The mirror", 6);
        String n = puzzle.count() + "/" + MirrorPuzzle.PATCHES;       // how many of the three parts are clear
        label(g, n, W - 6 - Fx.width(g, n));
        String text; Color tc = Fx.PALE;
        if (note.text() != null) text = note.text();
        else if (puzzle.solved() && freshBand < 0) text = MirrorPuzzle.DONE_TEXT;
        else if (freshBand >= 0) text = puzzle.fragment(freshBand);
        else if (puzzle.latest() >= 0) text = puzzle.fragment(puzzle.latest());
        else if (carryingAny()) { text = "Drag a thing from your bag onto its place in the reflection: head, body or legs. (Keys: 1-5 select, arrows move, E places.)"; tc = Pal.c(0xd5b9aa); }
        else { text = "Wipe the glass with the mouse. A shadow with red eyes stands where you should be. Find your items in the house."; tc = Pal.c(0xc0a69a); }
        Fx.textWrapC(g, text, W / 2.0, GY + GH + 24, W - 16, false, tc);
        Fx.escHint(g, W, H - 4, Pal.PAGE_INK);
    }
}
