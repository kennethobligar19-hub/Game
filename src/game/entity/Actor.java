package game.entity;

import game.ui.fx.Fx;
import game.world.Direction;
import game.world.Room;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Someone in a scene who is not the player (a scene is added by the story). The player never controls an
 * Actor; the scene tells it where to walk, how to face, to sit (a still pose), to lie down, or to rise out of the dark.
 * The sheet has the layout of res/images/player/mc.png: 4 rows (down, left, right, up) x 4 frames of 16x32.
 * INHERITANCE: an Actor is an Entity (a 10x10 box at the feet, like the Player, so Room.findPath works for it too).
 * ENCAPSULATION: its path, pose and frame count are private; a scene only gives orders.
 * DSA: walkTo() asks the room for a breadth-first path (Room.findPath) and keeps it as a list of positions, taken every other
 * tick when walking, every tick when running, and every third tick when creeping; lying down is the standing frame turned a quarter.
 */
public class Actor extends Entity {
    private static final int FW = 16, FH = 32, FRAMES_PER_POSE = 7;
    private final BufferedImage sheet;
    private Direction facing = Direction.SOUTH;
    private BufferedImage pose;                               // a still pose (sitting), or null for the walk sheet
    private List<int[]> path = new ArrayList<>();
    private int walkFrames;
    private double gait;                                      // steps owed: a step is taken each time it passes 1
    /** Steps a tick: walking, creeping (slow, cautious) and running. Walking and creeping are a little slower than the player. */
    private static final double WALK = 0.42, CREEP = 0.28, RUN = 1;
    private boolean lying, hidden, creeping, running, ghost;
    private double rise = 1;                                  // 0 = not there yet .. 1 = all of it (it rises out of the dark)
    private double vanish;                                    // 0 = solid .. 0.5 = seen through .. 1 = gone
    private double dissolve;                                  // 0 = whole .. 1 = gone, pixel by pixel (an ordered dither)
    private BufferedImage dissolveBuf;

    public Actor(BufferedImage sheet, int x, int y) {
        super(x, y, 10, 10);
        this.sheet = sheet;
    }

    /** A copy of a sheet with some colours swapped: pairs of {from RGB, to RGB} (the stranger's eyes, red to blue). */
    public static BufferedImage recoloured(BufferedImage src, int[]... swaps) {
        if (src == null) return null;
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++) for (int x = 0; x < src.getWidth(); x++) {
            int argb = src.getRGB(x, y);
            for (int[] s : swaps) if ((argb & 0xffffff) == s[0]) argb = (argb & 0xff000000) | s[1];
            out.setRGB(x, y, argb);
        }
        return out;
    }

    public void face(Direction d) { facing = d; }
    public void sit(BufferedImage still) { pose = still; }
    public void lieDown() { lying = true; pose = null; path.clear(); }
    public void setRise(double r) { rise = Math.max(0, Math.min(1, r)); }
    public void hide(boolean h) { hidden = h; }
    /** An incorporeal figure: seen through, and slowly breathing in and out of sight. */
    public void setGhost(boolean on) { ghost = on; }
    /** Puts them at (x, y) at once. */
    public void place(int x, int y) { setPosition(x, y); }
    /** Fades away where they stand: 0 solid, to 0.5 seen through (breathing in and out of sight), to 1 gone. */
    public void setVanish(double v) { vanish = Math.max(0, Math.min(1, v)); }
    /** Comes apart pixel by pixel where they stand: 0 whole, to 1 gone. */
    public void setDissolve(double d) { dissolve = Math.max(0, Math.min(1, d)); }
    public boolean walking() { return !path.isEmpty(); }
    public boolean running() { return running; }
    /** A foot touches the floor on this tick (for the footstep sound). */
    public boolean footDown() { return walking() && walkFrames % (FRAMES_PER_POSE * 2) == 1; }

    /** Walks to (x, y) around the furniture, from wherever it is (it stands up first). */
    public void walkTo(Room room, int x, int y) {
        pose = null;
        creeping = false;
        running = false;
        path = new ArrayList<>(room.findPath(getX(), getY(), x, y));
    }

    /** Runs to (x, y), taking a step every tick instead of every other tick. */
    public void runTo(Room room, int x, int y) {
        walkTo(room, x, y);
        running = true;
    }

    /** Creeps to (x, y): the same path, a step every third tick (slow, cautious steps). */
    public void creepTo(Room room, int x, int y) { walkTo(room, x, y); creeping = true; }

    /** Walks slowly to (x, y) in a straight line, for a few steps where the path finder can't help. */
    public void stepTo(int x, int y) {
        pose = null;
        creeping = true;
        running = false;
        path = new ArrayList<>();
        int cx = getX(), cy = getY();
        while (cx != x || cy != y) {
            cx += Integer.signum(x - cx);
            cy += Integer.signum(y - cy);
            path.add(new int[] { cx, cy });
        }
    }

    /** One tick along the path: a step every 2.4 ticks when walking, every tick when running, or every 3.6 ticks when creeping. */
    public void update() {
        if (path.isEmpty()) { walkFrames = 0; gait = 0; return; }
        gait += creeping ? CREEP : running ? RUN : WALK;
        if (gait < 1) return;
        gait -= 1;
        int[] next = path.remove(0);
        int dx = next[0] - getX(), dy = next[1] - getY();
        if (dx != 0 || dy != 0) facing = Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dy > 0 ? Direction.SOUTH : Direction.NORTH);
        setPosition(next[0], next[1]);
        walkFrames++;
    }

    @Override
    public void draw(Graphics2D g) {
        if (dissolve > 0) { drawDissolving(g); return; }
        if (!ghost && vanish <= 0) { drawBody(g); return; }
        if (vanish >= 1) return;
        double breath = 0.52 + 0.12 * Math.sin(System.nanoTime() / 4.0e8);          // about 0.40 .. 0.64
        double alpha = ghost ? breath : 1;
        if (vanish > 0) {
            double thin = Math.min(1, vanish * 2), gone = Math.max(0, vanish * 2 - 1);
            alpha = (1 - thin + thin * breath) * (1 - gone);
        }
        Graphics2D gg = (Graphics2D) g.create();
        gg.setComposite(AlphaComposite.SrcOver.derive((float) alpha));
        drawBody(gg);
        gg.dispose();
    }

    /** Drawn into a small picture first, then put on screen leaving out more and more pixels (an ordered dither) as it dissolves. */
    private void drawDissolving(Graphics2D g) {
        if (dissolve >= 1) return;
        Rectangle b = getBounds();
        int box = 48, left = b.x + b.width / 2 - box / 2, top = b.y + b.height + 2 - box;
        if (dissolveBuf == null) dissolveBuf = new BufferedImage(box, box, BufferedImage.TYPE_INT_ARGB);
        Graphics2D dg = dissolveBuf.createGraphics();
        dg.setComposite(AlphaComposite.Clear);
        dg.fillRect(0, 0, box, box);
        dg.setComposite(AlphaComposite.SrcOver);
        dg.translate(-left, -top);
        drawBody(dg);
        dg.dispose();
        double cut = dissolve * 16;
        for (int y = 0; y < box; y++) {
            for (int x = 0; x < box; x++) {
                int argb = dissolveBuf.getRGB(x, y);
                if ((argb >>> 24) == 0 || Fx.BAYER[(top + y) & 3][(left + x) & 3] + 0.5 < cut) continue;
                g.setColor(new Color(argb, true));
                g.fillRect(left + x, top + y, 1, 1);
            }
        }
    }

    private void drawBody(Graphics2D g) {
        if (hidden || sheet == null || rise <= 0) return;
        Rectangle b = getBounds();
        int cx = b.x + b.width / 2, feet = b.y + b.height + 1;
        if (pose != null) {
            int w = pose.getWidth(), up = (int) Math.round(pose.getHeight() * rise), left = cx - w / 2;
            if (up > 0) g.drawImage(pose, left, feet - up, left + w, feet, 0, 0, w, up, null);
            return;
        }
        if (lying) {                                          // the front frame on its side, head to the left, on the floor
            BufferedImage f = sheet.getSubimage(0, 0, FW, FH);
            Graphics2D lg = (Graphics2D) g.create();
            lg.translate(cx - FH / 2, feet - FW);
            lg.transform(new AffineTransform(0, -1, 1, 0, 0, FW));   // a quarter turn: exact, every pixel lands on a pixel
            lg.drawImage(f, 0, 0, null);
            lg.dispose();
            return;
        }
        int row = facing.row(), col = path.isEmpty() ? 0 : running ? walkFrames % 4 : (walkFrames / 2) % 4;
        int dx = cx - FW / 2, shown = (int) Math.round(FH * rise);
        g.drawImage(sheet, dx, feet - shown, dx + FW, feet, col * FW, row * FH, col * FW + FW, row * FH + shown, null);
    }
}
