package tools;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/**
 * A small RGBA picture, the Java stand-in for the Pillow image the Python tools used.
 * A pixel is one int, 0xAARRGGBB. Every picture in the game uses alpha 0 or 255 only.
 *
 * ENCAPSULATION: the pixel array is private; callers use get / set / crop / paste / ...
 * ABSTRACTION: a tool says "crop", "flip", "scale"; how the pixels move is hidden here.
 * DSA: a flat int[] indexed y * width + x; nearest-neighbour scaling and the quarter turn are index maps (no blending, no new colours).
 */
final class Img {
    private final int w, h;
    private final int[] px;

    Img(int w, int h) { this.w = w; this.h = h; this.px = new int[w * h]; }   // all 0 = fully transparent

    static Img load(Path file) throws IOException {
        BufferedImage bi = ImageIO.read(file.toFile());
        if (bi == null) throw new IOException("not a picture: " + file);
        Img im = new Img(bi.getWidth(), bi.getHeight());
        for (int y = 0; y < im.h; y++) for (int x = 0; x < im.w; x++) im.px[y * im.w + x] = bi.getRGB(x, y);
        return im;
    }

    void save(Path file) throws IOException {
        BufferedImage bi = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) bi.setRGB(x, y, px[y * w + x]);
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        ImageIO.write(bi, "png", file.toFile());
    }

    /** Fills the rectangle with one colour; the part outside the picture is dropped. */
    void fillRect(int x0, int y0, int rw, int rh, int argb) {
        for (int y = Math.max(0, y0); y < Math.min(h, y0 + rh); y++) for (int x = Math.max(0, x0); x < Math.min(w, x0 + rw); x++) px[y * w + x] = argb;
    }

    int width() { return w; }
    int height() { return h; }
    boolean inside(int x, int y) { return x >= 0 && y >= 0 && x < w && y < h; }

    /** The pixel at (x, y). Asking outside the picture is a bug in the tool, so it throws. */
    int get(int x, int y) {
        if (!inside(x, y)) throw new IndexOutOfBoundsException("pixel " + x + "," + y + " outside " + w + "x" + h);
        return px[y * w + x];
    }

    void set(int x, int y, int argb) {
        if (!inside(x, y)) throw new IndexOutOfBoundsException("pixel " + x + "," + y + " outside " + w + "x" + h);
        px[y * w + x] = argb;
    }

    Img copy() {
        Img c = new Img(w, h);
        System.arraycopy(px, 0, c.px, 0, px.length);
        return c;
    }

    /** The part x0..x1-1, y0..y1-1. Whatever lies outside the picture comes out transparent. */
    Img crop(int x0, int y0, int x1, int y1) {
        Img c = new Img(x1 - x0, y1 - y0);
        for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) if (inside(x, y)) c.px[(y - y0) * c.w + (x - x0)] = px[y * w + x];
        return c;
    }

    /** Copies every pixel of `src` (transparent ones too) to (x0, y0); the part outside this picture is dropped. */
    void paste(Img src, int x0, int y0) {
        for (int j = 0; j < src.h; j++) for (int i = 0; i < src.w; i++) if (inside(x0 + i, y0 + j)) px[(y0 + j) * w + x0 + i] = src.px[j * src.w + i];
    }

    /** Lays `src` over this picture at (x0, y0): clear pixels leave what was there, solid ones replace it. */
    void alphaComposite(Img src, int x0, int y0) {
        for (int j = 0; j < src.h; j++) {
            for (int i = 0; i < src.w; i++) {
                int x = x0 + i, y = y0 + j;
                if (!inside(x, y)) continue;
                int s = src.px[j * src.w + i], sa = s >>> 24;
                if (sa == 0) continue;
                int d = px[y * w + x], da = d >>> 24;
                px[y * w + x] = (sa == 255 || da == 0) ? s : blend(s, sa, d, da);
            }
        }
    }

    private static int blend(int s, int sa, int d, int da) {   // only for half-clear pixels, which the game art never has
        double outA = sa + da * (255 - sa) / 255.0;
        int out = (int) Math.round(outA) << 24;
        for (int shift = 16; shift >= 0; shift -= 8) {
            double c = (((s >> shift) & 255) * sa + ((d >> shift) & 255) * da * (255 - sa) / 255.0) / outA;
            out |= (int) Math.round(c) << shift;
        }
        return out;
    }

    Img flipH() {
        Img c = new Img(w, h);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) c.px[y * w + x] = px[y * w + (w - 1 - x)];
        return c;
    }

    Img flipV() {
        Img c = new Img(w, h);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) c.px[y * w + x] = px[(h - 1 - y) * w + x];
        return c;
    }

    /** A quarter turn to the left (the picture becomes h wide and w tall). */
    Img rotateLeft() {
        Img c = new Img(h, w);
        for (int y = 0; y < w; y++) for (int x = 0; x < h; x++) c.px[y * h + x] = px[x * w + (w - 1 - y)];
        return c;
    }

    /** Each pixel becomes a k x k block (nearest neighbour: 1 art pixel stays one clean square). */
    Img scale(int k) {
        Img c = new Img(w * k, h * k);
        for (int y = 0; y < c.h; y++) for (int x = 0; x < c.w; x++) c.px[y * c.w + x] = px[(y / k) * w + x / k];
        return c;
    }

    // ---- colour helpers (a colour is 0xAARRGGBB; "rgb" means the same int with the alpha cut off) ----
    static int argb(int rgb) { return 0xFF000000 | rgb; }
    static int rgb(int p) { return p & 0xFFFFFF; }
    static int alpha(int p) { return p >>> 24; }

    /** Is the pixel at (x, y) inside the picture and not see-through? */
    boolean isSolid(int x, int y) { return inside(x, y) && alpha(get(x, y)) > 0; }
    static int r(int p) { return (p >> 16) & 255; }
    static int g(int p) { return (p >> 8) & 255; }
    static int b(int p) { return p & 255; }
    static int make(int r, int g, int b, int a) { return (a << 24) | (r << 16) | (g << 8) | b; }
}
