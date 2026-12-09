package game.entity;

import game.Images;
import game.ui.fx.Pal;
import game.world.Direction;
import game.world.Room;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * INHERITANCE: the Shadow is an Entity, like the Player (the same 10x10 box, the same kind of sprite sheet).
 * It is an unnameable, wobbling mass with mismatched red eyes (res/images/endgame/shadow.png: not a copy of the MC), and it chases the MC (story/Chase).
 * DSA: it finds its way with Room.findPath (breadth-first search over the floor), searched again every REPLAN ticks, and every
 * SOON ticks once the path is nearly used up (a fast shadow would otherwise reach the old spot and stand waiting).
 * Its speed is in px a tick (the player walks 1.75 and sprints 3); the path is in 2 px steps, so it banks what is left over
 * and takes a second step in the ticks where the bank is full. Chase makes it faster each round, and moves it in a straight
 * line for its lunge (dash).
 */
public class Shadow extends Entity {
    private static final BufferedImage SHEET = Images.load("res/images/endgame/shadow.png");   // same layout as res/images/player/mc.png
    private static final int FW = 16, FH = 32, FRAMES_PER_POSE = 8;
    private static final int REPLAN = 24, SOON = 4, LOW = 4;  // ticks between two path searches (0.4 s); sooner when fewer than LOW steps are left
    private static final int STEP = 2;                       // px per step of a path (Room.findPath)
    public static final double DEFAULT_SPEED = 1.5;
    private Direction facing = Direction.SOUTH;
    private List<int[]> path = new ArrayList<>();
    private int ticks, walkFrames;
    private double speed = DEFAULT_SPEED, bank;              // px a tick; what is left over from the last ticks
    private double rise = 1;                                 // 0 = still under the floor .. 1 = standing
    private boolean warning;                                 // about to lunge: drawn with a dotted frame

    public Shadow() {
        super(0, 0, 10, 10);
    }

    /** Puts the shadow at (x, y), standing still, facing down. */
    public void place(int x, int y) {
        setPosition(x, y);
        path = new ArrayList<>();
        ticks = 0; walkFrames = 0; bank = 0;
        facing = Direction.SOUTH;
        warning = false;
    }

    /** How fast it hunts, in px a tick. */
    public void setSpeed(double pxPerTick) { speed = Math.max(0.5, pxPerTick); }

    /** How far it has risen out of the floor: 0 = not at all, 1 = standing. */
    public void setRise(double r) { rise = Math.max(0, Math.min(1, r)); }

    /** It is about to lunge: a dotted frame is drawn around it (Chase turns it on and off to blink it). */
    public void setWarning(boolean on) { warning = on; }

    public int feetY() { return getY() + 10; }

    /** One tick of chasing the player through this room. */
    public void chase(Player target, Room room) {
        ticks++;
        if (ticks % REPLAN == 1 || (path.size() < LOW && ticks % SOON == 1)) path = room.findPath(getX(), getY(), target.getX(), target.getY());
        bank = Math.min(bank + speed, 2 * STEP);
        while (bank >= STEP && !path.isEmpty()) {
            int[] next = path.remove(0);
            if (room.isBlocked(new Rectangle(next[0], next[1], 10, 10))) { path.clear(); break; }   // something fell in the way: wait for the next search
            turn(next[0] - getX(), next[1] - getY());
            setPosition(next[0], next[1]);
            walkFrames++;
            bank -= STEP;
        }
    }

    /** Straight at (x, y), through anything, `speed` px a tick (the lunge at the start of the chase). */
    public void lunge(int x, int y, int speed) {
        int dx = Math.max(-speed, Math.min(speed, x - getX()));
        int dy = Math.max(-speed, Math.min(speed, y - getY()));
        turn(dx, dy);
        setPosition(getX() + dx, getY() + dy);
        walkFrames++;
    }

    /** One tick of a dash in direction (dx, dy) (each -1, 0 or 1), `speed` px; false when a wall or furniture stops it. */
    public boolean dash(int dx, int dy, int speed, Room room) {
        turn(dx, dy);
        Rectangle next = getBounds();
        next.translate(dx * speed, dy * speed);
        if (room.isBlocked(next)) return false;
        setPosition(next.x, next.y);
        walkFrames++;
        return true;
    }

    /** It stops (dazed, stunned): its next hunt starts with a fresh path search. */
    public void halt() { path = new ArrayList<>(); ticks = 0; bank = 0; }

    /** True when it has the player (the boxes overlap, with a little mercy at the edges). */
    public boolean touches(Player p) {
        Rectangle a = getBounds();
        a.grow(-2, -2);
        return a.intersects(p.getBounds());
    }

    private void turn(int dx, int dy) {
        if (Math.abs(dx) >= Math.abs(dy) && dx != 0) facing = dx > 0 ? Direction.EAST : Direction.WEST;
        else if (dy != 0) facing = dy > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    @Override
    public void draw(Graphics2D g) {
        if (SHEET == null || rise <= 0) return;
        Rectangle b = getBounds();
        int row = facing.row();
        int col = walkFrames == 0 ? 0 : (walkFrames / FRAMES_PER_POSE) % 4;
        int dx = b.x + b.width / 2 - FW / 2, feet = b.y + b.height + 1;
        int shown = (int) Math.round(FH * rise);            // rising: the top of the sprite comes up out of the floor first
        g.drawImage(SHEET, dx, feet - shown, dx + FW, feet, col * FW, row * FH, col * FW + FW, row * FH + shown, null);
        if (warning) {                                        // about to lunge: a dotted light frame (Chase blinks it)
            g.setColor(Pal.LIGHT);
            for (int i = 0; i < FW + 4; i += 2) { g.fillRect(dx - 2 + i, feet - FH - 2, 1, 1); g.fillRect(dx - 2 + i, feet + 1, 1, 1); }
            for (int j = 0; j < FH + 4; j += 2) { g.fillRect(dx - 2, feet - FH - 2 + j, 1, 1); g.fillRect(dx + FW + 1, feet - FH - 2 + j, 1, 1); }
        }
    }
}
