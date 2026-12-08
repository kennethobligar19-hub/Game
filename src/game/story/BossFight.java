package game.story;

import game.Images;
import game.entity.Player;
import game.ui.Fx;
import game.ui.Pal;
import game.world.Room;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * The boss: the giant shadow, in the tangled house (TangledRoom). "Bring back the memories."
 *
 *  - 3 phases. In each, one of the things from the Present that remind him of his father's death (photo, slippers, clipping) lies somewhere in the room.
 *    E picks it up (he carries it over his head); E at the glowing spot in front of the shadow gives it back.
 *    Each memory makes it reel; after the third it stops raging and slowly shrinks
 *    to the size of the MC while it turns into his own shadow (the flat dark silhouette of his sprite): the thing that chased him was his.
 *  - It attacks all the time, always with a warning first: HANDS (dark circles on the floor, then hands come up),
 *    THROW (a line flashes across the room, then a chair flies along it). Each memory has an attack of its own:
 *    FLASH (the photo: a camera flash, stand in the marked square), KNOCK (the slippers: three waves roll down like knocks, each with a gap),
 *    SWEEP (the clipping: a wall of paper crosses the room, with one gap). Each phase is faster.
 *  - 3 hearts. A hit costs one, shakes the screen, flashes white and drops what he carries; after a hit he is safe for a moment (he blinks).
 *    Carrying a memory makes him a little slower. No hearts left: blackout, and the phase he was in starts again
 *    (the memories already given back stay given back).
 * Session calls start(), update() every tick, use() on E, and draws with draw() and drawHud().
 * STORY hooks: every line given to `message` is a placeholder (marked STORY).
 */
public final class BossFight {
    /** Where he lands in the boss room, and where the fight starts over. */
    public static final int START_X = 152, START_Y = 166;
    /** Where the memory of each phase lies (photo, slippers, clipping). */
    public static final int[][] SPOTS = {{18, 164}, {292, 112}, {20, 40}};
    /** STORY: what he says as each memory goes back (placeholders). */
    private static final String[] GIVE_LINES = {
        "Papa's face... I remember it now. Before the knock.",
        "You went to the door in your slippers. Someone knocked. I remember.",
        "The paper never said who knocked. I do. I was there.",
    };
    private static final int BOSS_FEET = 98;                // the boss's feet line (it stands at the top, drifting sideways)
    private static final int HEARTS = 3;
    private static final double[] ATTACK_GAP = {2.6, 2.1, 1.7};     // seconds between attacks, per phase
    private static final double[] SPEED = {1.0, 1.25, 1.5};         // how fast thrown chairs and the sweep move, per phase
    /** The ending: it calms for SHRINK_WAIT s, then shrinks to the MC's size and turns into his shadow over SHRINK_TIME s, then rests. */
    private static final double SHRINK_WAIT = 1.2, SHRINK_TIME = 7.0, REST = 1.5;
    private static final double HAND_WARN = 0.9, HAND_UP = 0.5, THROW_WARN = 0.8, SWEEP_WARN = 0.9, INVULNERABLE = 1.2;
    // FLASH: a safe square is marked for FLASH_WARN s, then the room flashes white and anyone outside the square is hit
    private static final double FLASH_WARN = 1.2, FLASH_SHOW = 0.35;
    private static final int FLASH_SAFE = 44, FLASH_PEAK = 170;
    // KNOCK: three waves roll down from the boss, KNOCK_GAP s apart, each with a safe gap (KNOCK_GAP_W px either side of its x)
    private static final double KNOCK_WARN = 1.0, KNOCK_GAP = 0.8, KNOCK_SHOW = 1.2, KNOCK_SPEED = 110;
    private static final int KNOCK_THICK = 8, KNOCK_GAP_W = 20, KNOCK_END_Y = 200, KNOCKS = 3;
    // hits and impacts: how the screen reacts (shake in px, white flash 0 - 255), and how much slower carrying makes him (he rests 1 tick in CARRY_REST)
    private static final double SHAKE_TIME = 0.35, SHAKE_PX = 3, HIT_FLASH_TIME = 0.25;
    private static final int HIT_FLASH = 110, CARRY_REST = 4;
    private static final double FIGHT_DARK = 0.15;                  // the room stays this dark during the fight
    private static final double APPEAR_FADE = 1.0, APPEAR_TIME = 2.4, STAGGER_TIME = 2.0, FAIL_FADE = 0.6, FAIL_TIME = 1.6;

    // boss.png: 4 frames of 64x96 side by side (it writhes); mc_shadow.png: the MC's own shadow, 16x32
    private static final BufferedImage BOSS = Images.load("res/endgame/boss.png"), HAND = Images.load("res/endgame/hand.png"), MC_SHADOW = Images.load("res/endgame/mc_shadow.png");
    private static final int BW = 64, BH = 96, BOSS_FRAMES = 4;
    private static final BufferedImage CHAIR = Images.load("res/endgame/chair.png");

    private static final int OFF = 0, APPEAR = 1, FIGHT = 2, STAGGER = 3, FAIL = 4, DISSOLVE = 5, END = 6;
    private static final int HANDS = 0, THROW = 1, SWEEP = 2, KNOCK = 3, FLASH = 4;
    /** The attacks of each phase, in order (then they start again). Phase 1 = photo, 2 = slippers, 3 = clipping. */
    private static final int[][] PATTERN = {{HANDS, THROW, FLASH}, {HANDS, KNOCK, THROW, HANDS}, {HANDS, THROW, SWEEP}};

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
    private final double[] knockGap = new double[KNOCKS];   // the x of each knock wave's safe gap
    private boolean flashDone;
    private int safeX, safeY;                  // the middle of the flash's safe square
    private double shakeT, shakeLen = 1, shakePx, flashT, flashLen = 1;
    private int flashPeak, carryTick;
    private double chairX, sweepX;
    private String message;
    private final Random rnd = new Random(11);
    private int restX = 160;                       // where it stands once it is beaten (it stops drifting)
    private int endLines;                          // how many of the ending lines were said

    // ------------------------------------------------------------------ questions from the Session
    public boolean active() { return step != OFF; }
    /** The controls are taken (the boss appears, a blackout, the end). */
    public boolean playing() { return step == APPEAR || step == FAIL || step == DISSOLVE || step == END; }
    public boolean won() { return step == DISSOLVE || step == END; }
    public boolean ended() { return step == END; }
    public int phase() { return phase; }
    public int hearts() { return hearts; }
    public boolean carrying() { return carrying; }
    public int darkness() { return Fx.darkAlpha(dark); }
    public String takeMessage() { String m = message; message = null; return m; }

    /** The x of the boss (it drifts slowly from side to side). */
    public int bossX() { return won() ? restX : 160 + (int) Math.round(Math.sin(clock * 0.5) * 70); }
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
        if (shakeT > 0) shakeT -= dt;
        if (flashT > 0) flashT -= dt;
        switch (step) {
            case APPEAR:
                dark = Math.max(FIGHT_DARK, 1 - t / APPEAR_FADE);
                if (t >= APPEAR_TIME) begin(FIGHT);
                break;
            case FIGHT:
                dark = FIGHT_DARK;
                attacks(dt, p, room);
                if (touchesBoss(p)) hurt(p);
                break;
            case STAGGER:                                       // it reels; no attacks, he can move
                dark = FIGHT_DARK;
                if (t >= STAGGER_TIME) { attack = -1; nextAttack = 1.2; begin(FIGHT); }
                break;
            case FAIL:
                dark = Math.min(1, t / FAIL_FADE);
                if (t >= FAIL_TIME) {
                    restartPhase(p);                                    // the memories already given back stay given back
                    message = "Not yet. Again.";                // STORY: he lost, this phase starts over
                    begin(APPEAR);
                }
                break;
            case DISSOLVE:                                      // it shrinks and turns into his shadow
                dark = Math.max(0, FIGHT_DARK - t * 0.05);
                if (endLines == 0 && t >= SHRINK_WAIT) { message = "It's... getting smaller."; endLines++; }          // STORY
                if (endLines == 1 && t >= SHRINK_WAIT + SHRINK_TIME * 0.6) { message = "That shape... it's me."; endLines++; }   // STORY
                if (t >= SHRINK_WAIT + SHRINK_TIME + REST) { message = "To be continued..."; begin(END); }   // STORY: the ending goes here
                break;
            case END:
                dark = Math.min(0.55, t / 3.0);                 // the shadow of the MC stays, standing where the boss stood
                break;
            default:
                break;
        }
    }

    /** Back to the start of the whole fight. */
    private void reset(Player p) {
        phase = 0;
        restartPhase(p);
    }

    /** After the hearts ran out: the same phase again, with all the hearts. */
    private void restartPhase(Player p) {
        hearts = HEARTS; attackNo = 0; carrying = false;
        attack = -1; nextAttack = 1.5; invulnerable = 0; endLines = 0;
        p.moveTo(START_X, START_Y);
        p.face(game.world.Direction.NORTH);
    }

    // ------------------------------------------------------------------ how the screen reacts (Session hands these to GamePanel)
    /** False on the ticks he rests: carrying a memory makes him slower. */
    public boolean mayStep() { return !carrying || ++carryTick % CARRY_REST != 0; }
    public int shakeX() { return shakeT > 0 ? (int) Math.round(Math.sin(clock * 90) * shakePx * shakeT / shakeLen) : 0; }
    public int shakeY() { return shakeT > 0 ? (int) Math.round(Math.cos(clock * 70) * shakePx * shakeT / shakeLen) : 0; }
    /** A white flash over the room, 0 - 255, fading out. */
    public int flash() { return flashT > 0 ? (int) (flashPeak * flashT / flashLen) : 0; }
    /** He blinks while he is safe after a hit. */
    public boolean blinkedOut() { return active() && invulnerable > 0 && ((int) (clock * 14)) % 2 == 0; }
    private void shake(double secs, double px) { shakeT = shakeLen = secs; shakePx = px; }
    private void flash(double secs, int peak) { flashT = flashLen = secs; flashPeak = peak; }

    // ------------------------------------------------------------------ E
    /** E pressed during the fight. Returns a line, or null. */
    public String use(Player p) {
        if (step != FIGHT && step != STAGGER) return null;
        if (canPickUp(p)) {
            carrying = true;
            return "Got it.";
        }
        if (carrying && near(p, giveX(), giveY(), 18)) {
            carrying = false;
            String line = GIVE_LINES[phase];                    // STORY: a memory goes back
            phase++;
            attack = -1;
            if (phase >= 3) { restX = bossX(); begin(DISSOLVE); } else begin(STAGGER);
            return line;
        }
        return null;
    }

    /** The prompt for E, or null. */
    public String prompt(Player p) {
        if (step != FIGHT && step != STAGGER) return null;
        if (canPickUp(p)) return "Pick it up";
        if (carrying && near(p, giveX(), giveY(), 18)) return "Give it back";
        return null;
    }

    /** Is the memory for this phase lying within reach of the player? */
    private boolean canPickUp(Player p) { return !carrying && phase < 3 && near(p, SPOTS[phase][0] + 6, SPOTS[phase][1] + 6, 16); }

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
                if (attackT >= HAND_WARN && attackT - dt < HAND_WARN) shake(0.15, 1.5);      // the hands come up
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
            case KNOCK:
                for (int i = 0; i < KNOCKS; i++) {
                    boolean inBand = knockLive(i) && pb.y + pb.height > knockY(i) && pb.y < knockY(i) + KNOCK_THICK;
                    if (inBand && Math.abs(pb.getCenterX() - knockGap[i]) > KNOCK_GAP_W) hurt(p);
                }
                if (attackT >= KNOCK_WARN + (KNOCKS - 1) * KNOCK_GAP && knockY(KNOCKS - 1) >= KNOCK_END_Y) endAttack();
                break;
            case FLASH:
                if (!flashDone && attackT >= FLASH_WARN) {
                    flashDone = true;
                    if (!safeBox().intersects(pb)) hurt(p);
                    flash(FLASH_SHOW, FLASH_PEAK);                 // (after the hit, so the big flash is the one you see)
                    shake(0.25, 2);
                }
                if (attackT >= FLASH_WARN + FLASH_SHOW) endAttack();
                break;
            default:
                break;
        }
    }

    /** Where the wave `i` of a KNOCK is now (its top edge). */
    private double knockY(int i) { return BOSS_FEET + (attackT - KNOCK_WARN - i * KNOCK_GAP) * KNOCK_SPEED * SPEED[phase]; }
    private boolean knockLive(int i) { return attackT >= KNOCK_WARN + i * KNOCK_GAP && knockY(i) < KNOCK_END_Y; }
    private Rectangle safeBox() { return new Rectangle(safeX - FLASH_SAFE / 2, safeY - FLASH_SAFE / 2, FLASH_SAFE, FLASH_SAFE); }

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
        } else if (attack == KNOCK) {
            for (int i = 0; i < KNOCKS; i++) knockGap[i] = 40 + rnd.nextInt(241);
        } else if (attack == FLASH) {
            flashDone = false;
            safeX = Math.max(40, Math.min(280, px + rnd.nextInt(101) - 50));
            safeY = Math.max(62, Math.min(168, py + rnd.nextInt(61) - 30));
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
        return new Rectangle(bossX() - 18, BOSS_FEET - 12, 36, 12).intersects(p.getBounds());
    }

    private void hurt(Player p) {
        if (invulnerable > 0 || step != FIGHT) return;
        hearts--;
        invulnerable = INVULNERABLE;
        shake(SHAKE_TIME, SHAKE_PX);
        flash(HIT_FLASH_TIME, HIT_FLASH);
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
        if (attack == KNOCK) drawKnockMarks(g);
        if (attack == FLASH && attackT < FLASH_WARN + FLASH_SHOW && (flashDone || ((int) (clock * 10)) % 2 == 0)) drawSafeBox(g);
        if (attack == SWEEP && attackT < SWEEP_WARN) {          // the safe gap is shown before the wall comes
            g.setColor(Pal.LIGHT);
            for (int x = 4; x < 316; x += 3) { g.fillRect(x, sweepGap - 16, 1, 1); g.fillRect(x, sweepGap + 16, 1, 1); }
        }
    }

    private void drawBoss(Graphics2D g) {
        if (BOSS == null) return;
        BufferedImage frame = BOSS.getSubimage(((int) (clock * 4) % BOSS_FRAMES) * BW, 0, BW, BH);   // it writhes, 4 frames a second
        if (won()) { drawShrink(g, frame); return; }
        int x = bossX() - BW / 2, y = BOSS_FEET - BH;
        double shown = step == APPEAR ? Math.min(1, t / 1.6) : 1;                      // share of its pixels drawn (it appears in a dither)
        boolean flash = step == STAGGER && ((int) (t * 10)) % 2 == 0;
        if (shown >= 1 && !flash) { g.drawImage(frame, x, y, null); return; }
        for (int py = 0; py < BH; py++) {
            for (int px = 0; px < BW; px++) {
                int argb = frame.getRGB(px, py);
                if ((argb >>> 24) == 0) continue;
                int order = ((px * 73 + py * 151) ^ (px * py * 31)) & 63;
                if (order >= shown * 64) continue;
                g.setColor(flash && (px + py) % 2 == 0 ? Pal.LIGHT : new Color(argb));
                g.fillRect(x + px, y + py, 1, 1);
            }
        }
    }

    /**
     * The ending: the beaten boss shrinks (feet fixed) from its size to the MC's 16x32 and, pixel by pixel in an ordered dither,
     * turns from the shapeless mass into the flat dark silhouette of the MC's own sprite. At the end it is exactly mc_shadow.png at 1:1.
     * DSA: nearest-neighbour sampling of two pictures at the current size; the 4x4 Bayer matrix (ui/Fx.BAYER) decides per pixel which one shows.
     */
    private void drawShrink(Graphics2D g, BufferedImage frame) {
        if (MC_SHADOW == null) return;
        int mw = MC_SHADOW.getWidth(), mh = MC_SHADOW.getHeight();
        double p = Math.max(0, Math.min(1, (t - SHRINK_WAIT) / SHRINK_TIME));
        if (step == END) p = 1;
        double e = p * p * (3 - 2 * p);                                                 // slow at the start and at the end
        double m = Math.max(0, Math.min(1, (p - 0.25) / 0.7));                          // the turning into the MC's shadow starts a little later
        int dw = (int) Math.round(BW + (mw - BW) * e), dh = (int) Math.round(BH + (mh - BH) * e);
        int x0 = bossX() - dw / 2, y0 = BOSS_FEET - dh;
        for (int y = 0; y < dh; y++) {
            for (int x = 0; x < dw; x++) {
                boolean mc = m * 16 > Fx.BAYER[y % 4][x % 4];
                int argb = mc ? MC_SHADOW.getRGB(x * mw / dw, y * mh / dh) : frame.getRGB(x * BW / dw, y * BH / dh);
                if ((argb >>> 24) == 0) continue;
                g.setColor(new Color(argb));
                g.fillRect(x0 + x, y0 + y, 1, 1);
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
        if (attack == KNOCK) for (int i = 0; i < KNOCKS; i++) if (knockLive(i)) drawKnockWave(g, i);
        if (attack == SWEEP && attackT >= SWEEP_WARN) {
            int x = (int) sweepX;
            for (int y = 32; y < 188; y++) {
                if (y > sweepGap - 16 && y < sweepGap + 16) continue;
                if (phase == 2) {                               // the clipping's phase: a wall of paper, with lines of text
                    g.setColor(Pal.LIGHT); g.fillRect(x, y, 14, 1);
                    if (y % 3 == 0) { g.setColor(Pal.DARK); g.fillRect(x + 2, y, 4 + (y * 5) % 8, 1); }
                    continue;
                }
                g.setColor(Pal.DARK); g.fillRect(x + 2, y, 10, 1);
                g.setColor(Pal.INK);
                if (y % 2 == 0) { g.fillRect(x, y, 1, 1); g.fillRect(x + 13, y, 1, 1); }
            }
        }
    }

    /** The gaps of the waves that are coming or rolling: a dotted line at each side of the gap, blinking. */
    private void drawKnockMarks(Graphics2D g) {
        if (((int) (clock * 10)) % 2 != 0) return;
        g.setColor(Pal.LIGHT);
        for (int i = 0; i < KNOCKS; i++) {
            if (attackT < KNOCK_WARN + i * KNOCK_GAP - KNOCK_SHOW || knockY(i) >= KNOCK_END_Y) continue;
            for (int y = BOSS_FEET + 4; y < 188; y += 4) { g.fillRect((int) knockGap[i] - KNOCK_GAP_W, y, 1, 1); g.fillRect((int) knockGap[i] + KNOCK_GAP_W, y, 1, 1); }
        }
    }

    /** One rolling wave: dark, with ink edges, except the gap. */
    private void drawKnockWave(Graphics2D g, int i) {
        int y = (int) knockY(i), gx = (int) knockGap[i];
        int[][] parts = {{4, gx - KNOCK_GAP_W}, {gx + KNOCK_GAP_W, 316}};
        for (int[] part : parts) {
            if (part[1] <= part[0]) continue;
            g.setColor(Pal.DARK); g.fillRect(part[0], y + 1, part[1] - part[0], KNOCK_THICK - 2);
            g.setColor(Pal.INK);
            for (int x = part[0]; x < part[1]; x += 2) { g.fillRect(x, y, 1, 1); g.fillRect(x, y + KNOCK_THICK - 1, 1, 1); }
        }
    }

    /** The dotted square where the flash cannot hurt. */
    private void drawSafeBox(Graphics2D g) {
        Rectangle r = safeBox();
        g.setColor(Pal.LIGHT);
        for (int k = 0; k < r.width; k += 3) { g.fillRect(r.x + k, r.y, 1, 1); g.fillRect(r.x + k, r.y + r.height - 1, 1, 1); }
        for (int k = 0; k < r.height; k += 3) { g.fillRect(r.x, r.y + k, 1, 1); g.fillRect(r.x + r.width - 1, r.y + k, 1, 1); }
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
}
