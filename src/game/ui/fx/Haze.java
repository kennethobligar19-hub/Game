package game.ui.fx;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;

/**
 * Eyes that will not focus: the finished frame (room + people) made soft, with a second faint copy of it drifting beside it, so
 * the picture is blurred and unsteady. Used by the cutscenes (Scene.blur(): 0 = sharp, 1 = barely a shape).
 * ENCAPSULATION: the working images are private and reused every frame; GamePanel only calls apply().
 * DSA: a separable box blur (a 1xN pass then an Nx1 pass, ConvolveOp), so its cost grows with N, not N squared.
 */
public final class Haze {
    private static final int MAX_RADIUS = 4;          // the box is 2r+1 wide; r grows with the amount
    private static final double DRIFT_X = 3.0, DRIFT_Y = 1.5;   // how far the second copy wanders, in pixels, at full blur
    private static final double GHOST = 0.35;         // how strongly the second copy shows, at full blur

    private final BufferedImage across, soft, out;
    private final long start = System.nanoTime();

    public Haze(int w, int h) {
        across = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        soft = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    /** The frame as eyes at this `amount` (0..1) see it. The image returned is reused: draw it before the next call. */
    public BufferedImage apply(BufferedImage frame, double amount) {
        double a = Math.max(0, Math.min(1, amount));
        double t = (System.nanoTime() - start) / 1e9;
        int r = Math.max(1, (int) Math.round(a * MAX_RADIUS));
        new ConvolveOp(box(r, true), ConvolveOp.EDGE_NO_OP, null).filter(frame, across);
        new ConvolveOp(box(r, false), ConvolveOp.EDGE_NO_OP, null).filter(across, soft);
        Graphics2D g = out.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.drawImage(frame, 0, 0, null);
        g.setComposite(AlphaComposite.SrcOver.derive((float) Math.min(1, a * 1.4)));
        g.drawImage(soft, 0, 0, null);
        // the second copy: the eyes cannot hold the picture still
        int dx = (int) Math.round(Math.sin(t * 1.7) * DRIFT_X * a), dy = (int) Math.round(Math.cos(t * 1.1) * DRIFT_Y * a);
        g.setComposite(AlphaComposite.SrcOver.derive((float) (GHOST * a)));
        g.drawImage(soft, dx, dy, null);
        g.dispose();
        return out;
    }

    /** A flat kernel 2r+1 long, across (1 row) or down (1 column). */
    private static Kernel box(int r, boolean horizontal) {
        int n = 2 * r + 1;
        float[] k = new float[n];
        java.util.Arrays.fill(k, 1f / n);
        return horizontal ? new Kernel(n, 1, k) : new Kernel(1, n, k);
    }
}
