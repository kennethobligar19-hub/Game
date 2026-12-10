package game.story;

import game.Images;
import game.Sound;
import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;

/**
 * The glass is mended, after the final encounter: the four memory fragments are the four pieces of the family photo, and the player
 * puts each one in its place in the frame. With the mouse a piece is dragged there. With the keys, A / D choose a piece, E lifts it,
 * A / D choose a place and E sets it down. A piece in the wrong place goes back; one that fits leaves the bag. When the photo is whole, the final memory follows.
 *
 * INHERITANCE: a GlassScene is a Scene.  COMPOSITION: it HAS four Pieces.
 * ENCAPSULATION: where each piece is and which are in stay private; the tests only ask where to click.
 * DSA: an array of pieces; a hit test on the pixels of each, the topmost first; a cursor that steps round the loose ones.
 */
public final class GlassScene extends Scene {
    private static final int SIZE = 90;                                  // the photo, in pixels of the play area
    private static final int FRAME_X = (Screen.VIEW_W - SIZE) / 2, FRAME_Y = 46;
    private static final int SNAP = 10;                                  // how near its place a dragged piece has to be dropped
    private static final int[][] TRAY = {{226, 104}, {34, 102}, {236, 34}, {24, 36}};   // where each piece lies at the start
    private static final double WHOLE_FOR = 5, FADE = 1;                 // seconds the whole photo stays; the last of them fade out
    private static final Color BACK = new Color(0x140e0c), WOOD = new Color(0x5a3a26), GILT = new Color(0xc9a15a), EMPTY = new Color(0x281f1f);
    private static final int BREAK = 0xffd5b9aa, GAP = 0xff7b665f;      // a piece's broken edge; the dotted outline of a missing one
    private static final BufferedImage PHOTO = Images.loadOrBlank("res/images/endgame/picture.png", SIZE, SIZE);
    private static final String[] LANDED = {"frag_land_1", "frag_land_2", "frag_land_3", "frag_land_4"};   // one for each piece that goes in

    /** One fragment: the part of the photo it carries, cut to its own size, and where it is now. */
    private static final class Piece {
        final BufferedImage face, outline;
        final int homeX, homeY, trayX, trayY;
        int x, y;
        boolean in;

        Piece(BufferedImage shape, int[] tray) {
            int left = SIZE, top = SIZE, right = 0, bottom = 0;
            for (int j = 0; j < SIZE; j++) {
                for (int i = 0; i < SIZE; i++) {
                    if (!solid(shape, i, j)) continue;
                    left = Math.min(left, i); right = Math.max(right, i);
                    top = Math.min(top, j); bottom = Math.max(bottom, j);
                }
            }
            int w = Math.max(1, right - left + 1), h = Math.max(1, bottom - top + 1);
            face = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            outline = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            for (int j = 0; j < h; j++) {
                for (int i = 0; i < w; i++) {
                    int px = left + i, py = top + j;
                    if (!solid(shape, px, py)) continue;
                    boolean edge = !solid(shape, px - 1, py) || !solid(shape, px + 1, py) || !solid(shape, px, py - 1) || !solid(shape, px, py + 1);
                    face.setRGB(i, j, edge ? BREAK : PHOTO.getRGB(px, py));
                    if (edge && (px + py) % 4 < 2) outline.setRGB(i, j, GAP);
                }
            }
            homeX = FRAME_X + left; homeY = FRAME_Y + top;
            trayX = tray[0]; trayY = tray[1];
            x = trayX; y = trayY;
        }

        private static boolean solid(BufferedImage im, int i, int j) {
            return i >= 0 && j >= 0 && i < im.getWidth() && j < im.getHeight() && (im.getRGB(i, j) >>> 24) != 0;
        }

        boolean covers(int px, int py) { return solid(face, px - x, py - y); }
    }

    private final Piece[] pieces = new Piece[4];
    private int held = -1, grabX, grabY;      // the piece the mouse is dragging, and where on it the mouse took hold
    private int chosen = 0, place = 0;        // the keys: the piece picked, and the place it is being taken to
    private boolean lifted, keysUsed, started;
    private double wholeFor;                  // seconds since the last piece went in

    public GlassScene() {
        for (int k = 0; k < pieces.length; k++) {
            pieces[k] = new Piece(Images.loadOrBlank("res/images/endgame/piece" + (k + 1) + ".png", SIZE, SIZE), TRAY[k]);
        }
    }

    @Override
    public void update(double dt, Stage st, Input in) {
        if (!started) { started = true; st.say("GLASS_1"); }
        if (solved()) {
            wholeFor += dt;
            if (Fx.crossed(wholeFor, dt, 1)) st.say("GLASS_2");
            return;
        }
        mouse(in);
        if (held < 0 && !solved()) keys(in);
    }

    private void mouse(Input in) {
        int mx = (int) in.mx(), my = (int) in.my();
        if (in.clicked() && held < 0) {
            int k = pieceAt(mx, my);
            if (k >= 0) {
                lifted = false; keysUsed = false; held = k;
                grabX = mx - pieces[k].x; grabY = my - pieces[k].y;
                Sound.play("prompt_tick");
            }
        }
        if (held < 0) return;
        Piece p = pieces[held];
        p.x = mx - grabX; p.y = my - grabY;
        if (in.mouseHeld()) return;
        int k = held;
        held = -1;
        drop(k, Math.abs(p.x - p.homeX) <= SNAP && Math.abs(p.y - p.homeY) <= SNAP);
    }

    private void keys(Input in) {
        int step = (in.tapRight() ? 1 : 0) - (in.tapLeft() ? 1 : 0);
        if (step != 0) {
            keysUsed = true;
            if (lifted) place = nextLoose(place, step); else chosen = nextLoose(chosen, step);
            Sound.play("prompt_tick");
        }
        if (!in.tapAct()) return;
        keysUsed = true;
        if (!lifted) {
            lifted = true;
            place = nextLoose(pieces.length - 1, 1);          // the first empty place
            Sound.play("prompt_tick");
        } else {
            lifted = false;
            drop(chosen, place == chosen);
        }
    }

    /** Piece k is let go: in its own place it stays, anywhere else it goes back where it lay. */
    private void drop(int k, boolean fits) {
        Piece p = pieces[k];
        p.in = fits;
        p.x = fits ? p.homeX : p.trayX;
        p.y = fits ? p.homeY : p.trayY;
        Sound.play(fits ? LANDED[count() - 1] : "frag_crack");
        if (solved()) Sound.play("frag_shimmer");
        else if (pieces[chosen].in) chosen = nextLoose(chosen, 1);
    }

    /** The next piece that is not in yet (its place has the same number), stepping from i. */
    private int nextLoose(int i, int step) {
        for (int n = 0; n < pieces.length; n++) {
            i = Math.floorMod(i + step, pieces.length);
            if (!pieces[i].in) break;
        }
        return i;
    }

    private int pieceAt(int x, int y) {
        for (int k = pieces.length - 1; k >= 0; k--) if (!pieces[k].in && pieces[k].covers(x, y)) return k;
        return -1;
    }

    /** How many pieces are in the frame. */
    public int count() {
        int n = 0;
        for (Piece p : pieces) if (p.in) n++;
        return n;
    }

    private boolean solved() { return count() == pieces.length; }

    @Override public boolean done() { return wholeFor >= WHOLE_FOR; }
    @Override public Scene next() { return StoryScenes.finalMemory(); }
    @Override public Part part() { return solved() ? Part.NIGHT : Part.GLASS; }
    @Override public boolean playable() { return true; }
    @Override public boolean showsPlayer() { return false; }
    @Override public boolean fragmentUsed(int k) { return pieces[k].in; }      // piece k is fragment k: they were cut from one pane
    @Override public String music() { return "music/past"; }

    @Override
    public String prompt(Stage st) {
        if (solved() || !st.box().idle()) return null;
        return "Drag each piece into the frame, or use A / D and E";
    }

    @Override
    public void drawScreen(Graphics2D g) {
        g.setColor(BACK); g.fillRect(0, 0, Screen.VIEW_W, Screen.VIEW_H);
        g.setColor(GILT); g.fillRect(FRAME_X - 8, FRAME_Y - 8, SIZE + 16, SIZE + 16);
        g.setColor(WOOD); g.fillRect(FRAME_X - 6, FRAME_Y - 6, SIZE + 12, SIZE + 12);
        g.setColor(EMPTY); g.fillRect(FRAME_X, FRAME_Y, SIZE, SIZE);
        if (solved()) { drawWhole(g); return; }
        g.setFont(Fx.SMALL);
        Fx.textC(g, "Put the glass back together", Screen.VIEW_W / 2.0, 22, Fx.GOLD);
        for (Piece p : pieces) if (!p.in) g.drawImage(p.outline, p.homeX, p.homeY, null);
        for (Piece p : pieces) if (p.in) g.drawImage(p.face, p.x, p.y, null);
        for (int k = 0; k < pieces.length; k++) {                        // the loose ones, over those in the frame
            if (!pieces[k].in && k != held && !(lifted && k == chosen)) g.drawImage(pieces[k].face, pieces[k].x, pieces[k].y, null);
        }
        if (held >= 0) g.drawImage(pieces[held].face, pieces[held].x, pieces[held].y, null);
        if (lifted) g.drawImage(pieces[chosen].face, pieces[place].homeX, pieces[place].homeY - 4, null);
        else if (keysUsed && held < 0) {
            Piece p = pieces[chosen];
            g.setColor(Fx.GOLD);
            g.drawRect(p.x - 3, p.y - 3, p.face.getWidth() + 5, p.face.getHeight() + 5);
        }
    }

    /** The photo without a crack in it: a flash as the last piece goes in, then a slow fade to black. */
    private void drawWhole(Graphics2D g) {
        g.drawImage(PHOTO, FRAME_X, FRAME_Y, null);
        int flash = (int) (200 * Fx.clamp(1 - wholeFor / 0.6, 0, 1));
        g.setColor(new Color(0xd5, 0xb9, 0xaa, flash));
        g.fillRect(0, 0, Screen.VIEW_W, Screen.VIEW_H);
        g.setColor(new Color(0, 0, 0, Fx.darkAlpha((wholeFor - (WHOLE_FOR - FADE)) / FADE)));
        g.fillRect(0, 0, Screen.VIEW_W, Screen.VIEW_H);
    }

    /** For the tests: a point on piece k where it is now. */
    public Point grip(int k) { return new Point(pieces[k].x + pieces[k].face.getWidth() / 2, pieces[k].y + pieces[k].face.getHeight() / 2); }
    /** For the tests: where that point is when piece k is in its place. */
    public Point seat(int k) { return new Point(pieces[k].homeX + pieces[k].face.getWidth() / 2, pieces[k].homeY + pieces[k].face.getHeight() / 2); }
}
