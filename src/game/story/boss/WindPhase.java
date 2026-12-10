package game.story.boss;

import game.Sound;
import game.entity.Player;
import game.ui.fx.Pal;
import game.world.Room;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.Random;

/**
 * INHERITANCE: phase 3 of the boss fight is a BossPhase. The clipping: torn into 4 pieces and blowing about.
 *
 * The pieces drift around their homes (PIECE_HOMES, far apart). The MC picks them up by walking over them, in order only:
 * touching any other piece makes it flutter away from the MC. With all 4 he carries the clipping back to the boss.
 * Two things take turns, EVENT_GAP s apart:
 *  - a gust: arrows at the upwind edge warn for GUST_WARN s, then the wind pushes the MC (and the pieces) for GUST_TIME s;
 *  - the paper sweep: a wall of paper crosses the room with one gap, shown before it comes.
 * A hit drops the last piece the MC picked up: it blows back to its home.
 * DSA: the pieces are an array taken in order by one index (held); a piece moves only onto free floor (a box test per step).
 * ENCAPSULATION: pieces, wind and sweep are private; tests read held(), pieceX/Y() and windX/Y().
 */
final class WindPhase extends BossPhase {
    /** Where the 4 pieces start and drift around: x, y (room px, the top left of a 10x10 box). */
    static final int[][] PIECE_HOMES = {{40, 52}, {276, 166}, {44, 150}, {282, 64}};
    static final int PIECES = 4;
    private static final int PW = 10;
    private static final double EVENT_GAP = 3.2, FIRST_EVENT = 1.5;
    private static final double GUST_WARN = 0.8, GUST_TIME = 1.5, WIND = 60;        // the wind pushes the MC WIND px a second
    private static final double DRIFT = 12, ORBIT = 10, FLEE = 28, FLEE_REST = 0.6, TAKE = 11;
    private static final double SWEEP_WARN = 0.9, SWEEP_SPEED = 150;
    private static final int SWEEP_W = 14, SWEEP_GAP = 16;

    private final double[] px = new double[PIECES], py = new double[PIECES], rest = new double[PIECES];
    private int held;
    private double wrong;                       // seconds left of having just touched the wrong piece
    private double nextEvent;
    private int events;
    private int wx, wy;                         // the gust's direction (one of them is 0)
    private double gustT = -1, windAcc;
    private double sweepT = -1, sweepX;
    private int sweepGap;
    private Random rnd;

    WindPhase(BossFight fight) { super(fight); }

    @Override
    void reset() {
        for (int i = 0; i < PIECES; i++) { px[i] = PIECE_HOMES[i][0]; py[i] = PIECE_HOMES[i][1]; rest[i] = 0; }
        held = 0; wrong = 0; nextEvent = FIRST_EVENT; events = 0;
        gustT = -1; sweepT = -1; wx = 0; wy = 0; windAcc = 0;
        rnd = new Random(31);
    }

    int held() { return held; }
    double pieceX(int i) { return px[i]; }
    double pieceY(int i) { return py[i]; }
    /** The wind blowing now (0, 0 when calm or still warning). */
    int windX() { return blowing() ? wx : 0; }
    int windY() { return blowing() ? wy : 0; }
    private boolean blowing() { return gustT >= GUST_WARN && gustT < GUST_WARN + GUST_TIME; }

    @Override
    void dropped() {
        if (held == 0) return;
        held--;
        px[held] = PIECE_HOMES[held][0]; py[held] = PIECE_HOMES[held][1];
    }

    @Override
    void update(double dt, double clock, Player p, Room room) {
        nextEvent -= dt;
        wrong = Math.max(0, wrong - dt);
        if (nextEvent <= 0) {
            if (events % 2 == 0) startGust(); else startSweep();
            events++;
            nextEvent = EVENT_GAP;
        }
        if (gustT >= 0) {
            gustT += dt;
            if (blowing()) {
                windAcc += WIND * dt;
                while (windAcc >= 2) { windAcc -= 2; push(p, room); }
            }
            if (gustT >= GUST_WARN + GUST_TIME) gustT = -1;
        }
        if (sweepT >= 0) updateSweep(dt, p);
        for (int i = held; i < PIECES; i++) movePiece(i, dt, clock, p, room);
    }

    @Override
    String tip(Player p, boolean carrying) {
        if (sweepT >= 0 && sweepT < SWEEP_WARN) return "TIP_NOW_PAPER";
        if (gustT >= 0 && gustT < GUST_WARN) return "TIP_NOW_GUST";
        if (wrong > 0) return "TIP_NOW_ORDER";
        return carrying ? "TIP_PIECES_BACK" : "TIP_PIECES";
    }

    /** The arrows of a wind from above, or a paper wall whose gap is high up. */
    @Override
    boolean busyAtTop() { return gustT >= 0 && gustT < GUST_WARN && wy > 0 || sweepT >= 0 && sweepGap < 80; }

    private void startGust() {
        int d = rnd.nextInt(4);
        wx = d == 0 ? 1 : d == 1 ? -1 : 0;
        wy = d == 2 ? 1 : d == 3 ? -1 : 0;
        gustT = 0; windAcc = 0;
        Sound.play("boss_windup");
    }

    private void startSweep() {
        sweepGap = 52 + rnd.nextInt(120);
        sweepX = -SWEEP_W;
        sweepT = 0;
        Sound.play("boss_paper");
    }

    private void updateSweep(double dt, Player p) {
        sweepT += dt;
        if (sweepT < SWEEP_WARN) return;
        sweepX += SWEEP_SPEED * dt;
        Rectangle pb = p.getBounds();
        boolean inWall = pb.x + pb.width > sweepX && pb.x < sweepX + SWEEP_W;
        boolean inGap = pb.y >= sweepGap - SWEEP_GAP && pb.y + pb.height <= sweepGap + SWEEP_GAP;
        if (inWall && !inGap) fight.hit(p);
        if (sweepX > 330) sweepT = -1;
    }

    /** The wind moves the MC 2 px (the MC's walking grid, so the MC can still reach everything a walk reaches), unless a wall is in the way. */
    private void push(Player p, Room room) {
        Rectangle next = p.getBounds();
        next.translate(wx * 2, wy * 2);
        if (!room.isBlocked(next)) p.moveTo(next.x, next.y);
    }

    /**
     * One piece: blown with the wind, else drifting back to a small circle around its home. Walking over it takes it if it is
     * the next one; any other piece flutters away from the MC and rests a moment.
     */
    private void movePiece(int i, double dt, double clock, Player p, Room room) {
        rest[i] = Math.max(0, rest[i] - dt);
        double tx, ty, speed;
        if (blowing()) {
            tx = px[i] + wx * 100; ty = py[i] + wy * 100; speed = WIND * 0.8;
        } else {
            tx = PIECE_HOMES[i][0] + Math.cos(clock * 0.8 + i * 1.7) * ORBIT;
            ty = PIECE_HOMES[i][1] + Math.sin(clock * 0.8 + i * 1.7) * ORBIT * 0.6;
            speed = DRIFT;
        }
        double dx = tx - px[i], dy = ty - py[i], d = Math.hypot(dx, dy);
        if (d > 0.5) moveTo(i, px[i] + dx / d * Math.min(d, speed * dt), py[i] + dy / d * Math.min(d, speed * dt), room);
        if (!near(p, px[i] + PW / 2.0, py[i] + PW / 2.0, TAKE)) return;
        if (i == held) {
            held++;
            Sound.play("memory_pickup");
            if (held == PIECES) fight.carryAll();
        } else if (rest[i] == 0) {                              // not this one yet: it flutters away
            Rectangle b = p.getBounds();
            double ax = px[i] + PW / 2.0 - b.getCenterX(), ay = py[i] + PW / 2.0 - b.getCenterY(), a = Math.max(1, Math.hypot(ax, ay));
            for (int k = (int) FLEE; k > 0; k -= 4) if (moveTo(i, px[i] + ax / a * k, py[i] + ay / a * k, room)) break;
            rest[i] = FLEE_REST;
            wrong = 1;
            Sound.play("boss_paper");
        }
    }

    /** Moves piece i there if its box is free floor inside the room. */
    private boolean moveTo(int i, double x, double y, Room room) {
        x = Math.max(6, Math.min(320 - 6 - PW, x));
        y = Math.max(36, Math.min(188 - PW, y));
        if (room.isBlocked(new Rectangle((int) Math.round(x), (int) Math.round(y), PW, PW))) return false;
        px[i] = x; py[i] = y;
        return true;
    }

    /** The pieces on the floor (the next one blinks), and the sweep's gap before the wall comes. */
    @Override
    void drawUnder(Graphics2D g, double clock) {
        for (int i = held; i < PIECES; i++) drawPiece(g, (int) Math.round(px[i]), (int) Math.round(py[i]), i, i == held && ((int) (clock * 4)) % 2 == 0);
        if (sweepT >= 0 && sweepT < SWEEP_WARN) {
            g.setColor(Pal.LIGHT);
            for (int x = 4; x < 316; x += 3) { g.fillRect(x, sweepGap - SWEEP_GAP, 1, 1); g.fillRect(x, sweepGap + SWEEP_GAP, 1, 1); }
        }
    }

    /** The gust (arrows, then streaks), the paper wall, and the pieces the MC holds over the MC's head. */
    @Override
    void drawOver(Graphics2D g, double clock, Player p) {
        if (gustT >= 0 && !blowing() && ((int) (clock * 8)) % 2 == 0) {        // the warning: arrows at the edge the wind comes from
            g.setColor(Pal.LIGHT);
            for (int k = 0; k < 5; k++) {
                int x = wx > 0 ? 8 : wx < 0 ? 312 : 40 + k * 60;
                int y = wy > 0 ? 40 : wy < 0 ? 182 : 50 + k * 30;
                arrow(g, x, y);
            }
        }
        if (blowing()) {                                                         // streaks of wind
            g.setColor(Pal.MID);
            for (int k = 0; k < 14; k++) {
                int run = (int) (clock * 220 + k * 97) % 360 - 20;
                int across = 38 + (k * 53) % 150, acrossX = 10 + (k * 71) % 300;
                int x = wx != 0 ? (wx > 0 ? run : 320 - run) : acrossX;
                int y = wy != 0 ? (wy > 0 ? 32 + run % 160 : 192 - run % 160) : across;
                g.fillRect(x, y, wx != 0 ? 8 : 1, wy != 0 ? 8 : 1);
            }
        }
        if (sweepT >= SWEEP_WARN) {                                              // a wall of paper, with lines of text
            int x = (int) sweepX;
            for (int y = 32; y < 188; y++) {
                if (y > sweepGap - SWEEP_GAP && y < sweepGap + SWEEP_GAP) continue;
                g.setColor(Pal.LIGHT); g.fillRect(x, y, SWEEP_W, 1);
                if (y % 3 == 0) { g.setColor(Pal.DARK); g.fillRect(x + 2, y, 4 + (y * 5) % 8, 1); }
            }
        }
        if (held > 0 && held < PIECES) {                                         // the pieces so far, held over the MC's head
            Rectangle b = p.getBounds();
            for (int i = 0; i < held; i++) drawPiece(g, b.x + b.width / 2 - 6 * held / 2 + i * 6 - 2, b.y - 30, i, false);
        }
    }

    /** An arrow pointing the way the wind will blow. */
    private void arrow(Graphics2D g, int x, int y) {
        for (int k = 0; k < 6; k++) g.fillRect(x + wx * k, y + wy * k, 1, 1);
        int hx = x + wx * 5, hy = y + wy * 5;
        g.fillRect(hx - wx * 2 + wy * 2, hy - wy * 2 + wx * 2, 1, 1);
        g.fillRect(hx - wx * 2 - wy * 2, hy - wy * 2 - wx * 2, 1, 1);
        g.fillRect(hx - wx + wy, hy - wy + wx, 1, 1);
        g.fillRect(hx - wx - wy, hy - wy - wx, 1, 1);
    }

    /** One torn piece: a scrap of paper with lines of print, and i + 1 dots for its number; the next one has a gold edge. */
    private static void drawPiece(Graphics2D g, int x, int y, int i, boolean glow) {
        g.setColor(glow ? Pal.GOLD : Pal.INK);
        g.fillRect(x, y + 1, PW, PW - 3);
        g.setColor(Pal.LIGHT);
        g.fillRect(x + 1, y + 2, PW - 2, PW - 5);
        g.fillRect(x + 2 + i, y + 1, 3, 1);                                     // a torn corner, different on each
        g.setColor(Pal.MID);
        g.fillRect(x + 2, y + 5, PW - 5, 1);
        g.fillRect(x + 2, y + 7, PW - 4, 1);
        g.setColor(Pal.DARK);
        for (int k = 0; k <= i; k++) g.fillRect(x + 2 + k * 2, y + 3, 1, 1);
    }
}
