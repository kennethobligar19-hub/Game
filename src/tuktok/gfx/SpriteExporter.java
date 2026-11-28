package tuktok.gfx;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Map;

/** Writes every sprite to PNG files plus a labelled contact sheet. Run: java -cp Tuktok.jar tuktok.gfx.SpriteExporter [dir] */
public final class SpriteExporter {
    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        File dir = new File(args.length > 0 ? args[0] : "sprites");
        new File(dir, "tiles").mkdirs(); new File(dir, "props").mkdirs(); new File(dir, "items").mkdirs(); new File(dir, "characters").mkdirs();
        final int S = 4;
        for (Map.Entry<String, BufferedImage> e : Assets.all().entrySet()) {
            String k = e.getKey();
            String sub = k.startsWith("floor_") || k.startsWith("wall_") || k.equals("hole") ? "tiles" : (k.startsWith("i_") ? "items" : "props");
            ImageIO.write(scale(e.getValue(), S), "png", new File(dir, sub + "/" + k + ".png"));
        }
        String[] dn = {"down", "left", "right", "up"};
        for (Map.Entry<String, SpriteSet> e : Assets.sets().entrySet())
            for (int d = 0; d < 4; d++) for (int f = 0; f < SpriteSet.FRAMES; f++)
                ImageIO.write(scale(e.getValue().get(d, f), S), "png", new File(dir, "characters/" + e.getKey() + "_" + dn[d] + "_" + f + ".png"));
        for (int i = 0; i < Assets.trauma().length; i++) ImageIO.write(scale(Assets.trauma()[i], S), "png", new File(dir, "characters/trauma_" + i + ".png"));
        sheet(new File(dir, "sprite_sheet.png"));
        System.out.println("Sprites written to " + dir.getAbsolutePath());
    }
    private static BufferedImage scale(BufferedImage in, int s) {
        BufferedImage o = new BufferedImage(in.getWidth() * s, in.getHeight() * s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(in, 0, 0, o.getWidth(), o.getHeight(), null); g.dispose();
        return o;
    }
    private static void sheet(File f) throws Exception {
        BufferedImage sh = new BufferedImage(1200, 1000, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sh.createGraphics();
        g.setColor(new Color(0x2a2236)); g.fillRect(0, 0, 1200, 1000);
        g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int x = 8, y = 8, rowH = 0;
        // characters
        for (Map.Entry<String, SpriteSet> e : Assets.sets().entrySet())
            for (int d = 0; d < 4; d++) for (int fr = 0; fr < SpriteSet.FRAMES; fr++) {
                BufferedImage im = e.getValue().get(d, fr);
                g.drawImage(im, x, y, im.getWidth() * 3, im.getHeight() * 3, null); x += im.getWidth() * 3 + 4;
                rowH = Math.max(rowH, im.getHeight() * 3);
                if (x > 1100) { x = 8; y += rowH + 8; rowH = 0; }
            }
        x = 8; y += rowH + 8; rowH = 0;
        for (BufferedImage t : Assets.trauma()) { g.drawImage(t, x, y, t.getWidth() * 3, t.getHeight() * 3, null); x += t.getWidth() * 3 + 6; rowH = Math.max(rowH, t.getHeight() * 3); }
        x += 20;
        for (Map.Entry<String, BufferedImage> e : Assets.all().entrySet()) {
            BufferedImage im = e.getValue();
            int sc = im.getWidth() <= 16 ? 3 : 2;
            int w = im.getWidth() * sc, h = im.getHeight() * sc;
            if (x + w > 1190) { x = 8; y += rowH + 16; rowH = 0; }
            g.drawImage(im, x, y, w, h, null);
            g.setColor(new Color(0xb0a8c0)); g.drawString(e.getKey(), x, y + h + 10);
            x += Math.max(w, 50) + 8; rowH = Math.max(rowH, h + 10);
        }
        g.dispose();
        ImageIO.write(sh, "png", f);
    }
}
