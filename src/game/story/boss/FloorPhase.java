package game.story.boss;

import game.ui.fx.Fx;

import game.Sound;
import game.entity.Player;
import game.ui.fx.Pal;
import game.world.Room;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.Random;

/**
 * INHERITANCE: phase 2 of the boss fight is a BossPhase. The slippers: the floor falls away.
 *
 * The floor is a grid of 16x16 tiles. Every KNOCK_EVERY s the boss knocks: the tiles around the MC, and a few anywhere, crack
 * (they blink for CRACK s) and then fall, leaving holes that close again after HOLE s. A tile falling under the MC, or a step
 * into a hole, costs a heart, and the MC is put back on the nearest solid tile.
 * Glowing slipper footprints show SAFE_PATH: tiles that never crack, from where the MC lands to the slippers (BossFight.SPOTS[1])
 * and on along the row in front of the boss. Only the next few footprints glow, so the path shows itself as the MC follows it.
 * DSA: the floor is a 2D grid (arrays of crack and hole timers); the knock is a 3x3 neighbourhood walk; putting the MC back is
 * a linear scan for the nearest solid tile.
 * ENCAPSULATION: the grid is private; tests ask fallen(c, r) and onPath(c, r).
 */
final class FloorPhase extends BossPhase {
    static final int TILE = 16, COLS = 20, ROWS = 12, TOP_ROW = 2;   // rows 0 and 1 are the wall band
    /** The slipper footprints: col, row, in walking order (start, the slippers at 18,7, then the row in front of the boss). */
    static final int[][] SAFE_PATH = {
        {9, 10}, {10, 10}, {11, 10}, {12, 10}, {12, 9}, {12, 8}, {13, 8}, {14, 8}, {15, 8}, {16, 8}, {17, 8},
        {17, 9}, {17, 10}, {17, 11}, {18, 11}, {18, 10}, {18, 9}, {18, 8}, {18, 7},
        {18, 6}, {17, 6}, {16, 6}, {15, 6}, {14, 6}, {13, 6}, {12, 6}, {11, 6}, {10, 6}, {9, 6}, {8, 6}, {7, 6}, {6, 6}, {5, 6}, {4, 6},
    };
    /** One deep knock for each knock, lower each time (MakeSounds pitches them from boss_knock_1). */
    private static final String[] KNOCK_SOUNDS = {"boss_knock_1", "boss_knock_2", "boss_knock_3"};
    private static final double KNOCK_EVERY = 2.2, CRACK = 0.9, HOLE = 6.0, FIRST_KNOCK = 1.5;
    private static final int SCATTER = 5;                       // tiles cracked anywhere on each knock, besides the ones around the MC
    private static final int LOOK_AHEAD = 5;                    // footprints that glow past the furthest one the MC reached

    private static final boolean[][] SAFE = new boolean[COLS][ROWS];
    static { for (int[] s : SAFE_PATH) SAFE[s[0]][s[1]] = true; }

    private final double[][] crack = new double[COLS][ROWS], hole = new double[COLS][ROWS];
    private double nextKnock;
    private int knocks, reached;
    private Random rnd;

    FloorPhase(BossFight fight) { super(fight); }

    @Override
    void reset() {
        for (int c = 0; c < COLS; c++) for (int r = 0; r < ROWS; r++) { crack[c][r] = 0; hole[c][r] = 0; }
        nextKnock = FIRST_KNOCK; knocks = 0; reached = 0;
        rnd = new Random(23);
    }

    boolean fallen(int c, int r) { return inside(c, r) && hole[c][r] > 0; }
    static boolean onPath(int c, int r) { return inside(c, r) && SAFE[c][r]; }
    static int col(Player p) { return (int) Math.floor(p.getBounds().getCenterX() / TILE); }
    static int row(Player p) { return (int) Math.floor(p.getBounds().getCenterY() / TILE); }
    private static boolean inside(int c, int r) { return c >= 0 && c < COLS && r >= TOP_ROW && r < ROWS; }

    @Override
    void update(double dt, double clock, Player p, Room room) {
        nextKnock -= dt;
        if (nextKnock <= 0) knock(p);
        boolean fell = false;
        for (int c = 0; c < COLS; c++)
            for (int r = TOP_ROW; r < ROWS; r++) {
                if (crack[c][r] > 0) {
                    crack[c][r] -= dt;
                    if (crack[c][r] <= 0) { crack[c][r] = 0; hole[c][r] = HOLE; fell = true; }
                } else if (hole[c][r] > 0) {
                    hole[c][r] = Math.max(0, hole[c][r] - dt);
                }
            }
        if (fell) { Sound.play("boss_debris"); fight.hurt().shake(0.12, 1); }
        int c = col(p), r = row(p);
        if (fallen(c, r)) {                                    // the floor is gone under the MC
            Sound.play("boss_hit");
            fight.hit(p);
            putBack(p, room);
        }
        for (int i = reached; i < SAFE_PATH.length; i++) if (SAFE_PATH[i][0] == c && SAFE_PATH[i][1] == r) reached = i;
    }

    @Override
    String tip(Player p, boolean carrying) {
        int c = col(p), r = row(p);
        if (inside(c, r) && crack[c][r] > 0) return "TIP_NOW_CRACK";
        return carrying ? "TIP_PRINTS_BACK" : "TIP_PRINTS";
    }

    /** A knock: the 3x3 tiles around the MC crack, and SCATTER more anywhere. The path never cracks. */
    private void knock(Player p) {
        Sound.play(KNOCK_SOUNDS[knocks % KNOCK_SOUNDS.length]);
        knocks++;
        nextKnock = KNOCK_EVERY;
        int c = col(p), r = row(p);
        for (int dc = -1; dc <= 1; dc++) for (int dr = -1; dr <= 1; dr++) crackAt(c + dc, r + dr);
        for (int i = 0; i < SCATTER; i++) crackAt(rnd.nextInt(COLS), TOP_ROW + rnd.nextInt(ROWS - TOP_ROW));
    }

    private void crackAt(int c, int r) {
        if (!inside(c, r) || SAFE[c][r] || crack[c][r] > 0 || hole[c][r] > 0) return;
        crack[c][r] = CRACK;
    }

    /** Onto the nearest tile that is whole, not cracking, and free floor for the MC's box. */
    private void putBack(Player p, Room room) {
        Rectangle b = p.getBounds();
        int bestX = BossFight.START_X, bestY = BossFight.START_Y;
        double best = Double.MAX_VALUE;
        for (int c = 0; c < COLS; c++)
            for (int r = TOP_ROW; r < ROWS; r++) {
                if (crack[c][r] > 0 || hole[c][r] > 0) continue;
                int x = c * TILE + 4, y = r * TILE + 4;            // even (the MC's steps are 1 or 2 px), with the MC's middle in the tile
                if (room.isBlocked(new Rectangle(x, y, b.width, b.height))) continue;
                double d = Math.hypot(x - b.x, y - b.y);
                if (d < best) { best = d; bestX = x; bestY = y; }
            }
        p.moveTo(bestX, bestY);
    }

    @Override
    void drawUnder(Graphics2D g, double clock) {
        for (int c = 0; c < COLS; c++)
            for (int r = TOP_ROW; r < ROWS; r++) {
                int x = c * TILE, y = r * TILE;
                if (hole[c][r] > 0) drawHole(g, x, y, hole[c][r]);
                else if (crack[c][r] > 0) drawCrack(g, x, y, crack[c][r], clock);
            }
        boolean bright = ((int) (clock * 3)) % 2 == 0;
        for (int i = 0; i < SAFE_PATH.length && i <= reached + LOOK_AHEAD; i++) {
            int x = SAFE_PATH[i][0] * TILE, y = SAFE_PATH[i][1] * TILE;
            g.setColor(i > reached && bright ? Pal.LIGHT : Pal.GOLD);
            slipper(g, x + 4, y + 3 + (i % 2) * 2);            // a left and a right print, a little apart
            slipper(g, x + 9, y + 6 - (i % 2) * 2);
        }
    }

    /** A hole: the darkest colour with an ink rim; in its last second it fills in again, in a dither. */
    private static void drawHole(Graphics2D g, int x, int y, double left) {
        double shown = Math.min(1, left);
        for (int py = 0; py < TILE; py++)
            for (int px = 0; px < TILE; px++) {
                if (shown < 1 && game.ui.fx.Fx.BAYER[py % 4][px % 4] >= shown * 16) continue;
                boolean rim = px == 0 || py == 0 || px == TILE - 1 || py == TILE - 1;
                g.setColor(rim ? Pal.INK : Pal.DARK);
                g.fillRect(x + px, y + py, 1, 1);
            }
    }

    /** A crack: a zigzag line over the tile, blinking faster as it is about to fall. */
    private static void drawCrack(Graphics2D g, int x, int y, double left, double clock) {
        if (((int) (clock * (left < 0.35 ? 16 : 8))) % 2 != 0) return;
        g.setColor(Pal.DARK);
        for (int i = 0; i < TILE; i++) {
            int zig = (i / 3) % 2 == 0 ? i % 3 : 2 - i % 3;
            g.fillRect(x + i, y + 6 + zig, 1, 1);
            if (i % 4 == 1) g.fillRect(x + i, y + 9 + zig, 1, 1);
        }
        g.setColor(Pal.INK);
        g.drawRect(x, y, TILE - 1, TILE - 1);
    }

    /** One slipper print: a 3x5 sole. */
    private static void slipper(Graphics2D g, int x, int y) {
        g.fillRect(x, y, 3, 3);
        g.fillRect(x + 1, y + 3, 1, 2);
    }
}
