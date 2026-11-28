package tuktok.gfx;

import java.awt.image.BufferedImage;

/** Draws a 16x21 humanoid for any palette, direction and walk frame (palette swap = new character). */
public final class CharacterFactory {
    private CharacterFactory() {}
    public static final int W = 16, H = 21, FEET = 20, HC = 17;   // adult / child image heights
    private static final int OUTLINE = 0x140e1c;

    /** style: 0 hoodie, 1 blouse, 2 collared shirt. */
    public static final class Palette {
        final int hair, skin, top, shade, pants, shoes, style; final boolean longHair;
        public Palette(int hair, int skin, int top, int shade, int pants, int shoes, boolean longHair, int style) {
            this.hair = hair; this.skin = skin; this.top = top; this.shade = shade; this.pants = pants; this.shoes = shoes; this.longHair = longHair; this.style = style;
        }
    }
    public static final Palette PLAYER = new Palette(0x2b1d1a, 0xd9a77a, 0x3f7f8a, 0x2d5c66, 0x2a3050, 0x161616, false, 0);
    public static final Palette MOTHER = new Palette(0x1c1618, 0xd2a07a, 0x8a3a4a, 0x6a2a38, 0x3a2a3a, 0x201820, true, 1);
    public static final Palette FATHER = new Palette(0x1a1414, 0xc99872, 0xdad6cc, 0xb0aca2, 0x3a3a44, 0x1a1a1a, false, 2);

    public static SpriteSet buildSet(Palette p) { return buildSet(p, false); }
    /** Child = same head, shorter torso, arms and legs (a bigger head-to-body ratio). */
    public static SpriteSet buildSet(Palette p, boolean child) {
        SpriteSet s = new SpriteSet();
        for (int d = 0; d < 4; d++) for (int f = 0; f < SpriteSet.FRAMES; f++) s.put(d, f, frame(p, d, f, child));
        return s;
    }

    private static int mix(int a, int b, double t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t), g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t), bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }
    private static int light(int c) { return mix(c, 0xffffff, 0.22); }
    private static int dark(int c) { return mix(c, 0x000000, 0.28); }

    public static BufferedImage frame(Palette p, int dir, int frame, boolean child) {
        if (dir == 2) return flip(frame(p, 1, frame, child));
        Pix c = new Pix(W, child ? HC : H);
        int b = frame == 2 ? -1 : 0;                        // body is raised on the passing frame
        int th = child ? 3 : 6;                             // torso height
        if (dir == 1) side(c, p, frame, b, th); else frontBack(c, p, dir, frame, b, th);
        return outline(c.done());
    }

    // ---- front (0) and back (3) ---------------------------------------------------------------
    private static void frontBack(Pix c, Palette p, int dir, int frame, int b, int th) {
        int legTop = 9 + th, legH = th == 6 ? 3 : 2, arm = th - 1;
        int liftL = frame == 3 ? 1 : 0, liftR = frame == 1 ? 1 : 0;       // the trailing foot lifts
        leg(c, 5, liftL, b, p, legTop, legH); leg(c, 8, liftR, b, p, legTop, legH);
        int aL = frame == 1 ? -1 : (frame == 3 ? 1 : 0), aR = -aL;          // arms swing against the legs
        // torso
        c.r(4, 9 + b, 8, th, p.top).r(4, 8 + th + b, 8, 1, p.shade).p(4, 9 + b, light(p.top)).p(11, 9 + b, light(p.top));
        c.r(2, 10 + b + aL, 2, arm, p.top).r(2, 10 + arm + b + aL, 2, 1, p.skin).p(2, 10 + b + aL, light(p.top));
        c.r(12, 10 + b + aR, 2, arm, p.top).r(12, 10 + arm + b + aR, 2, 1, p.skin).p(13, 10 + b + aR, light(p.top));
        int h = 1 + b;
        if (dir == 0) {
            style(c, p, b, th);
            c.r(4, h, 8, 8, p.skin);
            c.r(4, h, 8, 3, p.hair).r(4, h + 3, 1, 3, p.hair).r(11, h + 3, 1, 3, p.hair).r(5, h + 3, 3, 1, p.hair).p(9, h + 3, p.hair);
            c.p(6, h, light(p.hair)).p(7, h, light(p.hair)).p(5, h + 1, light(p.hair));
            c.p(6, h + 4, dark(p.hair)).p(9, h + 4, dark(p.hair));
            c.p(6, h + 5, 0x201018).p(9, h + 5, 0x201018);
            c.p(7, h + 7, mix(p.skin, 0x602020, 0.28)).p(8, h + 7, mix(p.skin, 0x602020, 0.28));
            if (p.longHair) c.r(3, h + 3, 1, 9, p.hair).r(12, h + 3, 1, 9, p.hair).p(3, h + 11, dark(p.hair)).p(12, h + 11, dark(p.hair));
        } else {
            c.r(4, h, 8, 8, p.hair).r(6, h + 1, 4, 1, light(p.hair)).r(4, h + 7, 8, 1, dark(p.hair));
            if (p.longHair) c.r(3, h + 2, 10, 10, p.hair).r(6, h + 3, 3, 1, light(p.hair)).r(3, h + 11, 10, 1, dark(p.hair));
        }
    }
    private static void leg(Pix c, int x, int lift, int b, Palette p, int legTop, int legH) {
        int shoeY = legTop + legH;
        c.r(x, legTop + b - lift, 3, legH - b, p.pants).r(x, shoeY - lift, 3, 2, p.shoes).r(x, shoeY + 1 - lift, 3, 1, light(p.shoes));
    }
    private static void style(Pix c, Palette p, int b, int th) {
        boolean adult = th >= 6;
        if (p.style == 0) {            // hoodie: collar, drawstrings, pocket
            c.r(5, 9 + b, 6, 1, p.shade).r(7, 9 + b, 2, 1, p.skin);
            c.p(6, 10 + b, 0xe8e0d0).p(9, 10 + b, 0xe8e0d0);
            if (adult) c.p(6, 11 + b, 0xe8e0d0).p(9, 11 + b, 0xe8e0d0).r(5, 12 + b, 6, 2, p.shade).p(8, 12 + b, dark(p.shade));
        } else if (p.style == 1) {     // blouse: soft collar and a belt
            c.p(6, 9 + b, 0xf0e8e8).p(9, 9 + b, 0xf0e8e8).r(7, 9 + b, 2, 1, p.skin);
            c.r(4, 7 + th + b, 8, 1, dark(p.top)).p(8, 7 + th + b, 0xd8c070);
        } else {                       // shirt: white collar, buttons
            c.r(5, 9 + b, 6, 1, 0xf4f0e8).p(8, 9 + b, p.skin);
            c.p(8, 11 + b, 0x806868); if (adult) c.p(8, 13 + b, 0x806868);
        }
    }

    // ---- side (facing left; right is a mirror) ---------------------------------------------------
    private static void side(Pix c, Palette p, int frame, int b, int th) {
        int legTop = 9 + th, legH = th == 6 ? 3 : 2, arm = th - 1;
        int nearX = frame == 1 ? 5 : (frame == 3 ? 9 : 7), farX = frame == 1 ? 9 : (frame == 3 ? 5 : 7);
        int liftNear = frame == 3 ? 1 : 0, liftFar = frame == 1 ? 1 : 0;
        sideLeg(c, farX, liftFar, b, dark(p.pants), p, legTop, legH);
        int armX = frame == 1 ? 9 : (frame == 3 ? 5 : 7);
        c.r(armX, 10 + b, 2, arm, dark(p.top)).r(armX, 10 + arm + b, 2, 1, dark(p.skin));          // far arm (behind)
        c.r(5, 9 + b, 6, th, p.top).r(5, 8 + th + b, 6, 1, p.shade).p(5, 9 + b, light(p.top));
        if (p.style == 0 && th >= 6) c.r(6, 12 + b, 3, 2, p.shade);
        if (p.style == 1) c.r(5, 7 + th + b, 6, 1, dark(p.top));
        if (p.style == 2) { c.p(5, 11 + b, 0x806868); if (th >= 6) c.p(5, 13 + b, 0x806868); }
        sideLeg(c, nearX, liftNear, b, p.pants, p, legTop, legH);
        int nArm = frame == 1 ? 8 : (frame == 3 ? 6 : 7);
        c.r(nArm, 10 + b, 2, arm, p.top).r(nArm, 10 + arm + b, 2, 1, p.skin).p(nArm, 10 + b, light(p.top));
        int h = 1 + b;
        c.r(4, h, 8, 8, p.skin);
        c.r(4, h, 8, 3, p.hair).r(8, h + 3, 4, 5, p.hair).r(4, h + 3, 2, 1, p.hair).r(5, h, 3, 1, light(p.hair));
        c.p(5, h + 4, dark(p.hair)).p(5, h + 5, 0x201018).p(8, h + 5, dark(p.skin)).p(4, h + 7, dark(p.skin));
        if (p.longHair) c.r(8, h + 3, 5, 9, p.hair).r(9, h + 4, 1, 3, light(p.hair)).r(8, h + 11, 5, 1, dark(p.hair));
    }
    private static void sideLeg(Pix c, int x, int lift, int b, int pants, Palette p, int legTop, int legH) {
        int shoeY = legTop + legH;
        c.r(x, legTop + b - lift, 3, legH - b, pants).r(x - 1, shoeY - lift, 4, 2, p.shoes).r(x - 1, shoeY + 1 - lift, 4, 1, light(p.shoes));
    }

    // ---- helpers ----------------------------------------------------------------------------------
    private static BufferedImage outline(BufferedImage in) {
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++)
            for (int x = 0; x < in.getWidth(); x++) {
                if ((in.getRGB(x, y) >>> 24) != 0) { out.setRGB(x, y, in.getRGB(x, y)); continue; }
                boolean near = (x > 0 && (in.getRGB(x - 1, y) >>> 24) != 0) || (x < in.getWidth() - 1 && (in.getRGB(x + 1, y) >>> 24) != 0)
                        || (y > 0 && (in.getRGB(x, y - 1) >>> 24) != 0) || (y < in.getHeight() - 1 && (in.getRGB(x, y + 1) >>> 24) != 0);
                if (near) out.setRGB(x, y, 0xFF000000 | OUTLINE);
            }
        return out;
    }
    private static BufferedImage flip(BufferedImage in) {
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++) for (int x = 0; x < in.getWidth(); x++) out.setRGB(in.getWidth() - 1 - x, y, in.getRGB(x, y));
        return out;
    }
}
