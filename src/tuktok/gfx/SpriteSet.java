package tuktok.gfx;

import java.awt.image.BufferedImage;

/**
 * Directional walk cycle. dir: 0=down 1=left 2=right 3=up.
 * frame: 0=standing, 1=step (one foot planted), 2=passing (body raised), 3=step (other foot planted).
 * The walking animation plays 1,2,3,2 so the body bobs smoothly.
 */
public final class SpriteSet {
    public static final int FRAMES = 4;
    public static final int[] WALK_CYCLE = {1, 2, 3, 2};
    private final BufferedImage[][] f = new BufferedImage[4][FRAMES];
    public void put(int dir, int frame, BufferedImage im) { f[dir][frame] = im; }
    public BufferedImage get(int dir, int frame) { return f[dir][frame]; }
}
