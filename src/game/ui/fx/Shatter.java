package game.ui.fx;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * A memory breaking like a mirror: the finished frame (room + people) freezes, a crack starts in the middle and runs along the
 * seams of the glass, then the pieces fall out of the picture and leave black. Used by the cutscenes (Scene.shatter(): the
 * seconds since the glass was struck, -1 = whole). It cuts up whatever is on screen, so it needs no art of its own.
 * ENCAPSULATION: the frozen picture and the pieces are private; GamePanel only calls apply().
 * DSA: the pieces are the cells of a Voronoi diagram on a jittered grid (a hash gives each grid cell one seed; a pixel's piece is
 * its nearest seed among the 3x3 cells around it), each cut once into its own small image; a piece's fall is the closed formula
 * y = g t^2 / 2, so nothing but the cut is kept between frames.
 */
public final class Shatter {
    private static final double CRACK = 1.2;           // seconds the crack runs before the first piece lets go
    private static final int CELL = 34;                // px: about the size of a piece
    private static final double GRAVITY = 240;         // px/s^2
    private static final Color SHINE = Pal.c(0xd5b9aa), SHADE = Pal.c(0x140e0c);

    private final int w, h, impactX, impactY;          // where it is struck: the middle, where the memory fragment then appears
    private final double reach;                        // from there to the farthest corner
    private final BufferedImage out;
    private int[] owner;                               // which piece each pixel belongs to; null while the picture is whole
    private BufferedImage frozen;
    private Piece[] pieces;

    /** One piece: its picture, where its box is, when it lets go and how it drifts sideways. */
    private static final class Piece {
        BufferedImage img;
        int x, y;
        double delay, vx;
    }

    public Shatter(int w, int h) {
        this.w = w; this.h = h;
        impactX = w / 2; impactY = h / 2 - 6;
        reach = Math.hypot(w / 2.0, h / 2.0) + 12;
        out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    /**
     * The frame as it looks `t` seconds after the glass was struck; with t below 0 it is the frame itself, untouched.
     * The picture is frozen on the first call. The image returned is reused: draw it before the next call.
     */
    public BufferedImage apply(BufferedImage frame, double t) {
        if (t < 0) { owner = null; frozen = null; pieces = null; return frame; }
        if (owner == null) cut(frame);
        Graphics2D g = out.createGraphics();
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, w, h);
        if (t < CRACK) {
            int shake = (int) Math.round(Math.sin(t * 70) * Math.min(1.6, t / CRACK * 2.4));   // the glass trembles as it cracks
            g.drawImage(frozen, shake, 0, null);
            cracks(g, shake, t / CRACK);
        } else fall(g, t - CRACK);
        g.dispose();
        return out;
    }

    /** The seams of the glass lighting up outwards from where it was struck, with a star at that point at first. */
    private void cracks(Graphics2D g, int ox, double u) {
        double far = reach * (1 - (1 - u) * (1 - u));
        for (int y = 0; y < h - 1; y++) {
            for (int x = 0; x < w - 1; x++) {
                int me = owner[y * w + x];
                if (me == owner[y * w + x + 1] && me == owner[(y + 1) * w + x]) continue;
                if (Math.hypot(x - impactX, y - impactY) + hash(x, y, 9) * 9 >= far) continue;   // a ragged front, not a circle
                g.setColor(SHADE); g.fillRect(ox + x + 1, y + 1, 1, 1);
                g.setColor(SHINE); g.fillRect(ox + x, y, 1, 1);
            }
        }
        if (u < 0.25) {
            int r = (int) (u * 4 * 14);
            g.setColor(SHINE);
            g.fillRect(ox + impactX - r, impactY, 2 * r + 1, 1);
            g.fillRect(ox + impactX, impactY - r, 1, 2 * r + 1);
        }
    }

    /** Every piece hops a little, then drops out of the picture. */
    private void fall(Graphics2D g, double t) {
        for (Piece p : pieces) {
            double u = t - p.delay;
            int dx = 0, dy = 0;
            if (u > 0) {
                dx = (int) Math.round(p.vx * u);
                dy = (int) Math.round(GRAVITY * u * u / 2 - 3 * Math.min(1, u * 6));
            }
            if (p.y + dy < h) g.drawImage(p.img, p.x + dx, p.y + dy, null);
        }
    }

    /** Freezes the frame and cuts it into pieces. */
    private void cut(BufferedImage frame) {
        frozen = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D fg = frozen.createGraphics();
        fg.drawImage(frame, 0, 0, null);
        fg.dispose();
        owner = new int[w * h];
        Map<Integer, Integer> ids = new HashMap<>();                       // grid cell -> piece number
        java.util.List<int[]> boxes = new java.util.ArrayList<>();         // {minX, minY, maxX, maxY} of each piece
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int cx = x / CELL, cy = y / CELL, nearest = 0;
                double best = Double.MAX_VALUE;
                for (int j = cy - 1; j <= cy + 1; j++) {
                    for (int i = cx - 1; i <= cx + 1; i++) {
                        double d = Math.hypot((i + hash(i, j, 1)) * CELL - x, (j + hash(i, j, 2)) * CELL - y);
                        if (d < best) { best = d; nearest = (j + 1) * 1000 + i + 1; }
                    }
                }
                Integer id = ids.get(nearest);
                if (id == null) { id = boxes.size(); ids.put(nearest, id); boxes.add(new int[]{x, y, x, y}); }
                int[] b = boxes.get(id);
                b[0] = Math.min(b[0], x); b[1] = Math.min(b[1], y); b[2] = Math.max(b[2], x); b[3] = Math.max(b[3], y);
                owner[y * w + x] = id;
            }
        }
        pieces = new Piece[boxes.size()];
        for (int id = 0; id < pieces.length; id++) {
            int[] b = boxes.get(id);
            Piece p = new Piece();
            p.x = b[0]; p.y = b[1];
            p.img = new BufferedImage(b[2] - b[0] + 1, b[3] - b[1] + 1, BufferedImage.TYPE_INT_ARGB);
            double fromX = (b[0] + b[2]) / 2.0 - impactX, fromY = (b[1] + b[3]) / 2.0 - impactY;
            p.delay = Math.min(1, Math.hypot(fromX, fromY) / reach) * 0.5 + hash(id, 3, 4) * 0.35;   // the middle lets go first
            p.vx = fromX * 0.35 + (hash(id, 5, 6) - 0.5) * 24;
            pieces[id] = p;
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int me = owner[y * w + x];
                boolean edge = x + 1 < w && owner[y * w + x + 1] != me || y + 1 < h && owner[(y + 1) * w + x] != me;
                Piece p = pieces[me];
                p.img.setRGB(x - p.x, y - p.y, edge && ((x + y) & 1) == 0 ? SHINE.getRGB() : frozen.getRGB(x, y));   // the cut edge catches the light
            }
        }
    }

    /** A fixed pseudo-random number 0..1: the same every time, so the same crack and the same pieces every frame. */
    private static double hash(int a, int b, int salt) {
        int n = a * 374761393 + b * 668265263 + salt * 1274126177;
        n = (n ^ (n >>> 13)) * 1274126177;
        n ^= n >>> 16;
        return (n & 0xffff) / 65536.0;
    }
}
