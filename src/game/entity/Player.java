package game.entity;

import game.Images;
import game.world.Direction;
import game.world.Room;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * INHERITANCE: Player is an Entity.
 * POLYMORPHISM: draw() is overridden with the player's own look: the MC sprite sheet (res/images/player/mc.png), always drawn at 1:1;
 * step() is overloaded: a walk (SPEED) or, in the chase, a sprint (SPRINT).
 * DSA: an accumulator per axis (like entity/Shadow's bank) keeps the fraction of a pixel left over each tick, so the speed need
 * not be a whole number of px; a diagonal scales each axis by 1/sqrt(2), so the MC covers the same distance in every direction.
 *
 * The sheet is 4 columns x 4 rows of 16x32 frames. Rows: 0 facing down (south), 1 facing left (west), 2 facing right (east), 3 facing up
 * (north). The 4 columns are the walk cycle; standing still shows IDLE[row]. The 10x10 collision box is unchanged: the sprite is
 * drawn so its feet are on the bottom of that box, centred on it.
 *
 * STORY: the prologue can swap the walk for res/images/story/mc_headache.png (the MC holding the MC's head, same layout), or show one
 * 32x32 frame of the collapse / stand-up instead of the walk (setPose). Both are drawn the same way: feet on the box, centred.
 */
public class Player extends Entity {
    public static final double SPEED = 1.75, SPRINT = 3;    // px a tick walking / sprinting (the chase), in any direction
    private static final double DIAGONAL = 1 / Math.sqrt(2);
    private Direction facing = Direction.SOUTH;
    private double bankX, bankY;                             // the fraction of a pixel not yet moved on each axis
    private static final int FW = 16, FH = 32, FRAMES_PER_POSE = 7;
    private static final int[] IDLE = {0, 1, 0, 0};          // the standing frame of each row (legs together)
    private static final BufferedImage SHEET = Images.load("res/images/player/mc.png");
    private static final BufferedImage HEADACHE = Images.load("res/images/story/mc_headache.png");
    private int walkFrames;                                  // counts frames spent walking; picks the pose in the walk cycle
    private BufferedImage sheet = SHEET;                     // the walk being drawn: the normal one or the headache one
    private BufferedImage pose;                              // when set, this single frame is drawn instead of the walk

    public Player(int x, int y) {
        super(x, y, 10, 10);
    }

    public void moveTo(int x, int y) {
        setPosition(x, y);
        bankX = 0; bankY = 0;
    }

    public void face(Direction d) { facing = d; walkFrames = 0; }
    public Direction facing() { return facing; }

    /** True on the tick a foot comes down in the walk cycle (twice per cycle of 4 poses): the moment for a footstep sound. */
    public boolean footDown() { return walkFrames % (FRAMES_PER_POSE * 2) == 1; }

    /** The MC walks holding the MC's head (true) or normally (false). */
    public void setHeadache(boolean on) { sheet = on && HEADACHE != null ? HEADACHE : SHEET; }

    /** Show this one frame (any size, feet on the bottom row) instead of the walk; null goes back to the walk. */
    public void setPose(BufferedImage frame) { pose = frame; }

    /** Move one axis at a time so the player slides along walls. */
    public void step(int dx, int dy, Room room) { step(dx, dy, room, SPEED); }

    /**
     * The same, `speed` px a tick (the chase's sprint is SPRINT), the same along a diagonal as straight on. A blocked step tries a
     * shorter one, so the MC can still hug a wall and fit through a narrow gap.
     */
    public void step(int dx, int dy, Room room, double speed) {
        if (dx != 0 || dy != 0) walkFrames++; else walkFrames = 0;
        if (dx != 0) facing = dx > 0 ? Direction.EAST : Direction.WEST;
        if (dy != 0) facing = dy > 0 ? Direction.SOUTH : Direction.NORTH;
        double perAxis = dx != 0 && dy != 0 ? speed * DIAGONAL : speed;
        bankX = dx == 0 ? 0 : bankX + perAxis;               // a released key drops its fraction: no drift on the next press
        bankY = dy == 0 ? 0 : bankY + perAxis;
        int px = (int) bankX, py = (int) bankY;
        bankX -= px; bankY -= py;
        if (!slide(dx, 0, px, room)) bankX = 0;              // against a wall: nothing banked to spend later
        if (!slide(0, dy, py, room)) bankY = 0;
    }

    /** Moves up to `px` px along (dx, dy), the longest step that is free; false if it was cut short by a wall. */
    private boolean slide(int dx, int dy, int px, Room room) {
        for (int s = px; s > 0; s--) {
            Rectangle next = getBounds();
            next.translate(dx * s, dy * s);
            if (!room.isBlocked(next)) { setPosition(next.x, next.y); return s == px; }
        }
        return px == 0;
    }

    @Override
    public void draw(Graphics2D g) {
        Rectangle b = getBounds();
        if (pose != null) {                                   // a frame of the collapse / stand-up, centred on the box, feet on its bottom
            g.drawImage(pose, b.x + b.width / 2 - pose.getWidth() / 2, b.y + b.height - pose.getHeight() + 1, null);
            return;
        }
        if (sheet == null) {                                  // no sheet found: the old placeholder square
            g.setColor(new Color(0x14, 0x0e, 0x0c)); g.fillRect(b.x - 1, b.y - 1, b.width + 2, b.height + 2);
            g.setColor(new Color(0xe6, 0xdc, 0xcb)); g.fillRect(b.x, b.y, b.width, b.height);
            return;
        }
        int row = facing.row();
        int col = walkFrames == 0 ? IDLE[row] : (walkFrames / FRAMES_PER_POSE) % 4;
        int dx = b.x + b.width / 2 - FW / 2, dy = b.y + b.height - FH + 1;
        g.drawImage(sheet, dx, dy, dx + FW, dy + FH, col * FW, row * FH, col * FW + FW, row * FH + FH, null);
    }
}
