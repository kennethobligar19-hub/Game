package game.story;

import game.Player;
import game.Room;
import game.ui.Pal;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * The boss: the giant shadow, in the tangled house (TangledRoom). "Bring back the memories."
 *
 *  - 3 phases. In each, one of the childhood things from the Present (bear, drawing, car) lies somewhere in the room.
 *    E picks it up (he carries it over his head); E at the glowing spot in front of the shadow gives it back.
 *    Each memory makes it reel; after the third it dissolves.
 *  - It attacks all the time, always with a warning first: HANDS (dark circles on the floor, then hands come up),
 *    THROW (a line flashes across the room, then a chair flies along it), SWEEP (phase 3: a wall of dark crosses the room,
 *    with one gap). Each phase is faster.
 *  - 3 hearts. A hit costs one and drops what he carries; after a hit he is safe for a moment.
 *    No hearts left: blackout, and the whole fight starts over.
 * Session calls start(), update() every tick, use() on E, and draws with draw() and drawHud().
 * STORY hooks: every line given to `message` is a placeholder (marked STORY).
 */
public final class BossFight {
    /** Where he lands in the boss room, and where the fight starts over. */
    public static final int START_X = 152, START_Y = 166;
    /** Where the memory of each phase lies (bear, drawing, car). */
    public static final int[][] SPOTS = {{18, 164}, {292, 112}, {20, 40}};
    /** STORY: what he says as each memory goes back (placeholders). */
    private static final String[] GIVE_LINES = {
        "The bear... I held him every night. I remember now.",
        "My drawing. Someone held my hand. I didn't make that up.",
        "The little car... it was a present. From you.",
    };
    private static final int BOSS_FEET = 98;                // the boss's feet line (it stands at the top, drifting sideways)
    private static final int HEARTS = 3;
    private static final double[] ATTACK_GAP = {2.6, 2.1, 1.7};     // seconds between attacks, per phase
    private static final double[] SPEED = {1.0, 1.25, 1.5};         // how fast thrown chairs and the sweep move, per phase
    private static final double HAND_WARN = 0.9, HAND_UP = 0.5, THROW_WARN = 0.8, SWEEP_WARN = 0.9, INVULNERABLE = 1.2;

    private static final BufferedImage BOSS = load("res/endgame/boss.png"), HAND = load("res/endgame/hand.png");
    private static final BufferedImage CHAIR = load("res/endgame/chair.png");

    private static final int OFF = 0, APPEAR = 1, FIGHT = 2, STAGGER = 3, FAIL = 4, DISSOLVE = 5, END = 6;
    private static final int HANDS = 0, THROW = 1, SWEEP = 2;
    private static final int[][] PATTERN = {{HANDS, THROW}, {HANDS, THROW, HANDS}, {HANDS, THROW, SWEEP}};

    private int step = OFF;
    private double t, clock, dark;
    private int phase, hearts = HEARTS, attackNo;
    private boolean carrying;
    private double invulnerable, nextAttack;
    // the attack going on now (only one at a time)
    private int attack = -1;
    private double attackT;
    private int[][] hands = new int[0][];          // centres of the hands
    private int laneY, sweepGap;
    private boolean fromLeft;
    private double chairX, sweepX;
    private String message;
    private final Random rnd = new Random(11);

    // ------------------------------------------------------------------ questions from the Session
    public boolean active() { return step != OFF; }
    /** The controls are taken (the boss appears, a blackout, the end). */
    public boolean playing() { return step == APPEAR || step == FAIL || step == DISSOLVE || step == END; }
    public boolean won() { return step == DISSOLVE || step == END; }
    public boolean ended() { return step == END; }
    public int phase() { return phase; }
    public int hearts() { return hearts; }
    public boolean carrying() { return carrying; }
    public int darkness() { return (int) Math.round(Math.max(0, Math.min(1, dark)) * 255); }
    public String takeMessage() { String m = message; message = null; return m; }

    /** The x of the boss (it drifts slowly from side to side). */
    public int bossX() { return 160 + (int) Math.round(Math.sin(clock * 0.5) * 70); }
    /** Where the memory is given back: the glowing spot in front of the boss. */
    public int giveX() { return bossX(); }
    public int giveY() { return BOSS_FEET + 16; }

    /** He has come into the boss room. */
    public void start(Player p) {
        reset(p);
        dark = 1;
        message = "So this is where you've been hiding.";      // STORY: the boss appears
        begin(APPEAR);
    }

    // ------------------------------------------------------------------ one tick
    public void update(double dt, Player p, Room room) {
        if (!active()) return;
        t += dt;
        clock += dt;
        if (invulnerable > 0) invulnerable -= dt;
        switch (step) {
            case APPEAR:
                dark = Math.max(0.15, 1 - t / 1.0);
                if (t >= 2.4) begin(FIGHT);
                break;
            case FIGHT:
                dark = 0.15;
                attacks(dt, p, room);
                if (touchesBoss(p)) hurt(p);
                break;
            case STAGGER:                                       // it reels; no attacks, he can move
                dark = 0.15;
                if (t >= 2.0) { attack = -1; nextAttack = 1.2; begin(FIGHT); }
                break;
            case FAIL:
                dark = Math.min(1, t / 0.6);
                if (t >= 1.6) {
                    reset(p);
                    message = "Not yet. Again.";                // STORY: he lost, the fight starts over
                    begin(APPEAR);
                }
                break;
            case DISSOLVE:
                dark = Math.max(0, 0.15 - t * 0.05);
                if (t >= 3.0) { message = "To be continued..."; begin(END); }   // STORY: the ending goes here
                break;
            case END:
                dark = Math.min(0.85, t / 2.0);
                break;
            default:
                break;
        }
    }

    /** Back to the start of the whole fight. */
    private void reset(Player p) {
        phase = 0; hearts = HEARTS; attackNo = 0; carrying = false;
        attack = -1; nextAttack = 1.5; invulnerable = 0;
        p.moveTo(START_X, START_Y);
        p.face(game.Direction.NORTH);
    }

    // ------------------------------------------------------------------ E
    /** E pressed during the fight. Returns a line, or null. */
    public String use(Player p) {
        if (step != FIGHT && step != STAGGER) return null;
        if (!carrying && phase < 3 && near(p, SPOTS[phase][0] + 6, SPOTS[phase][1] + 6, 16)) {
            carrying = true;
            return "Got it.";
        }
        if (carrying && near(p, giveX(), giveY(), 18)) {
            carrying = false;
            String line = GIVE_LINES[phase];                    // STORY: a memory goes back
            phase++;
            attack = -1;
            if (phase >= 3) begin(DISSOLVE); else begin(STAGGER);
            return line;
        }
        return null;
    }

    /** The prompt for E, or null. */
    public String prompt(Player p) {
        if (step != FIGHT && step != STAGGER) return null;
        if (!carrying && phase < 3 && near(p, SPOTS[phase][0] + 6, SPOTS[phase][1] + 6, 16)) return "Pick it up";
        if (carrying && near(p, giveX(), giveY(), 18)) return "Give it back";
        return null;
    }

    private static boolean near(Player p, int x, int y, int r) {
        Rectangle b = p.getBounds();
        return Math.hypot(b.getCenterX() - x, b.getCenterY() - y) <= r;
    }

    // ------------------------------------------------------------------ attacks
    private void attacks(double dt, Player p, Room room) {
        if (attack < 0) {
            nextAttack -= dt;
            if (nextAttack <= 0) beginAttack(p);
            return;
        }
        attackT += dt;
        Rectangle pb = p.getBounds();
        switch (attack) {
            case HANDS:
                if (attackT >= HAND_WARN && attackT < HAND_WARN + HAND_UP) {
                    for (int[] h : hands) if (new Rectangle(h[0] - 5, h[1] - 6, 10, 10).intersects(pb)) hurt(p);
                }
                if (attackT >= HAND_WARN + HAND_UP) endAttack();
                break;
            case THROW:
                if (attackT >= THROW_WARN) {
                    double v = 240 * SPEED[phase] * dt;
                    chairX += fromLeft ? v : -v;
                    if (new Rectangle((int) chairX, laneY - 6, 16, 12).intersects(pb)) hurt(p);
                    if (chairX < -20 || chairX > 340) endAttack();
                }
                break;
            case SWEEP:
                if (attackT >= SWEEP_WARN) {
                    sweepX += 130 * SPEED[phase] * dt;
                    boolean inWall = pb.x + pb.width > sweepX && pb.x < sweepX + 14;
                    boolean inGap = pb.y >= sweepGap - 16 && pb.y + pb.height <= sweepGap + 16;
                    if (inWall && !inGap) hurt(p);
                    if (sweepX > 330) endAttack();
                }
                break;
            default:
                break;
        }
    }

    private void beginAttack(Player p) {
        int[] pattern = PATTERN[Math.min(phase, 2)];
        attack = pattern[attackNo % pattern.length];
        attackNo++;
        attackT = 0;
        Rectangle pb = p.getBounds();
        int px = (int) pb.getCenterX(), py = (int) pb.getCenterY();
        if (attack == HANDS) {
            hands = new int[3 + phase][];
            hands[0] = new int[]{px, py};                       // one right where he stands, the others around him
            for (int i = 1; i < hands.length; i++) {
                int x = Math.max(10, Math.min(310, px + rnd.nextInt(61) - 30));
                int y = Math.max(42, Math.min(182, py + rnd.nextInt(49) - 24));
                hands[i] = new int[]{x, y};
            }
        } else if (attack == THROW) {
            laneY = py;
            fromLeft = px > 160;
            chairX = fromLeft ? -16 : 320;
        } else {
            sweepGap = 52 + rnd.nextInt(120);
            sweepX = -14;
        }
    }

    private void endAttack() {
        attack = -1;
        nextAttack = ATTACK_GAP[Math.min(phase, 2)];
    }

    /** Touching the boss's feet hurts too. */
    private boolean touchesBoss(Player p) {
        return new Rectangle(bossX() - 14, BOSS_FEET - 12, 28, 12).intersects(p.getBounds());
    }

    private void hurt(Player p) {
        if (invulnerable > 0 || step != FIGHT) return;
        hearts--;
        invulnerable = INVULNERABLE;
        carrying = false;                                       // what he carried falls back to its place
        if (hearts <= 0) { attack = -1; message = "..."; begin(FAIL); }
    }

    // ------------------------------------------------------------------ drawing (ROOM coordinates)
    /** front = false: before the player; front = true: after. */
    public void draw(Graphics2D g, int playerFeet, boolean front, Player p) {
        if (!active()) return;
        boolean bossInFront = BOSS_FEET > playerFeet;
        if (!front) drawFloor(g);
        if (bossInFront == front) drawBoss(g);
        // the memory lying in the room
        if (phase < 3 && !carrying && (step == FIGHT || step == STAGGER)) {
            BufferedImage img = Prologue.THINGS[phase].img;
            int base = SPOTS[phase][1] + img.getHeight();
            if ((base > playerFeet) == front) g.drawImage(img, SPOTS[phase][0], SPOTS[phase][1], null);
        }
        if (front) {
            if (carrying && phase < 3) {                        // carried over his head
                BufferedImage img = Prologue.THINGS[phase].img;
                Rectangle b = p.getBounds();
                g.drawImage(img, b.x + b.width / 2 - img.getWidth() / 2, b.y - 26 - img.getHeight(), null);
            }
            drawRisenHands(g);
            drawThrowAndSweep(g);
        }
    }

    /** Things on the floor, under everyone: the give spot, the warnings. */
    private void drawFloor(Graphics2D g) {
        if (carrying) ring(g, giveX(), giveY(), 10, Pal.LIGHT, ((int) (clock * 6)) % 2);
        if (attack == HANDS && attackT < HAND_WARN && ((int) (clock * 10)) % 2 == 0) {
            for (int[] h : hands) disc(g, h[0], h[1], 7, 4, Pal.DARK);
        }
        if (attack == THROW && attackT < THROW_WARN && ((int) (clock * 10)) % 2 == 0) {
            g.setColor(Pal.LIGHT);
            for (int x = 4; x < 316; x += 3) { g.fillRect(x, laneY - 6, 1, 1); g.fillRect(x, laneY + 6, 1, 1); }
        }
        if (attack == SWEEP && attackT < SWEEP_WARN) {          // the safe gap is shown before the wall comes
            g.setColor(Pal.LIGHT);
            for (int x = 4; x < 316; x += 3) { g.fillRect(x, sweepGap - 16, 1, 1); g.fillRect(x, sweepGap + 16, 1, 1); }
        }
    }

    private void drawBoss(Graphics2D g) {
        if (BOSS == null) return;
        int x = bossX() - BOSS.getWidth() / 2, y = BOSS_FEET - BOSS.getHeight();
        double shown = 1;                                       // share of its pixels drawn (it appears / dissolves in a dither)
        if (step == APPEAR) shown = Math.min(1, t / 1.6);
        if (step == DISSOLVE) shown = Math.max(0, 1 - t / 2.5);
        if (step == END) return;
        boolean flash = step == STAGGER && ((int) (t * 10)) % 2 == 0;
        if (shown >= 1 && !flash) { g.drawImage(BOSS, x, y, null); return; }
        for (int py = 0; py < BOSS.getHeight(); py++) {
            for (int px = 0; px < BOSS.getWidth(); px++) {
                int argb = BOSS.getRGB(px, py);
                if ((argb >>> 24) == 0) continue;
                int order = ((px * 73 + py * 151) ^ (px * py * 31)) & 63;
                if (order >= shown * 64) continue;
                g.setColor(flash && (px + py) % 2 == 0 ? Pal.LIGHT : new Color(argb));
                g.fillRect(x + px, y + py, 1, 1);
            }
        }
    }

    private void drawRisenHands(Graphics2D g) {
        if (attack != HANDS || attackT < HAND_WARN || HAND == null) return;
        double up = Math.min(1, (attackT - HAND_WARN) / 0.12);  // they shoot up out of the floor
        int shown = (int) Math.round(HAND.getHeight() * up);
        for (int[] h : hands) {
            int x = h[0] - HAND.getWidth() / 2, feet = h[1] + 4;
            g.drawImage(HAND, x, feet - shown, x + HAND.getWidth(), feet, 0, 0, HAND.getWidth(), shown, null);
        }
    }

    private void drawThrowAndSweep(Graphics2D g) {
        if (attack == THROW && attackT >= THROW_WARN && CHAIR != null)
            g.drawImage(CHAIR, (int) chairX, laneY - CHAIR.getHeight() + 6, null);
        if (attack == SWEEP && attackT >= SWEEP_WARN) {
            int x = (int) sweepX;
            for (int y = 32; y < 188; y++) {
                if (y > sweepGap - 16 && y < sweepGap + 16) continue;
                g.setColor(Pal.DARK); g.fillRect(x + 2, y, 10, 1);
                g.setColor(Pal.INK);
                if (y % 2 == 0) { g.fillRect(x, y, 1, 1); g.fillRect(x + 13, y, 1, 1); }
            }
        }
    }

    /** The hearts, in SCREEN coordinates (top left, under the room line). */
    public void drawHud(Graphics2D g) {
        if (!active() || step == END) return;
        for (int i = 0; i < HEARTS; i++) {
            boolean full = i < hearts && !(invulnerable > 0 && i == hearts && ((int) (clock * 10)) % 2 == 0);
            heart(g, 6 + i * 10, 14, full ? Pal.LIGHT : Pal.INK);
        }
    }

    private static void heart(Graphics2D g, int x, int y, Color c) {
        String[] rows = {".OO.OO.", "OxxOxxO", "OxxxxxO", ".OxxxO.", "..OxO..", "...O..."};
        for (int j = 0; j < rows.length; j++) {
            for (int i = 0; i < rows[j].length(); i++) {
                char ch = rows[j].charAt(i);
                if (ch == '.') continue;
                g.setColor(ch == 'O' ? Pal.DARK : c);
                g.fillRect(x + i, y + j, 1, 1);
            }
        }
    }

    /** A flat dithered disc on the floor (a warning). */
    private static void disc(Graphics2D g, int cx, int cy, int rx, int ry, Color c) {
        g.setColor(c);
        for (int y = -ry; y <= ry; y++)
            for (int x = -rx; x <= rx; x++)
                if ((x * x) / (double) (rx * rx) + (y * y) / (double) (ry * ry) <= 1 && (x + y) % 2 == 0) g.fillRect(cx + x, cy + y, 1, 1);
    }

    /** A dotted ring on the floor (the give spot). */
    private static void ring(Graphics2D g, int cx, int cy, int r, Color c, int phase) {
        g.setColor(c);
        for (int k = 0; k < 20; k++) {
            if ((k + phase) % 2 != 0) continue;
            g.fillRect(cx + (int) Math.round(Math.cos(k * Math.PI / 10) * r), cy + (int) Math.round(Math.sin(k * Math.PI / 10) * r / 2), 1, 1);
        }
    }

    // ------------------------------------------------------------------ helpers
    private void begin(int next) { step = next; t = 0; }

    private static BufferedImage load(String file) {
        try { return ImageIO.read(new File(file)); } catch (Exception e) { return null; }
    }
}
