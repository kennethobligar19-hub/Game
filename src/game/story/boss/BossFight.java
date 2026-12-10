package game.story.boss;

import game.story.Script;

import game.Images;
import game.Sound;
import game.entity.Player;
import game.ui.fx.Fx;
import game.ui.hud.Hurt;
import game.ui.fx.Pal;
import game.world.Room;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * The final encounter: Trauma, towering in the tangled house (TangledRoom). The memories it holds are scattered; the MC brings
 * each back to it, three stages that each play differently (see BossPhase):
 *   1. CameraPhase: its gaze, a viewfinder, hunts the MC; dark patches hide the MC. Stealth.
 *   2. FloorPhase: the floor cracks and falls away around the MC; glowing footprints show the tiles that hold.
 *   3. WindPhase: a memory torn into 4 pieces that blow about; take them in order while gusts push and paper sweeps.
 * The first two lights are picked up with E; with a memory over the MC's head, E at the glowing spot in front of Trauma gives
 * it back. After the third it stops raging and slowly shrinks to the size of the MC (BossScene then plays the reveal).
 * 3 hearts (ui/hud/Hurt). A hit costs one and drops what the MC carries; no hearts left: the stage starts again.
 * All the way through, a Whisper says what to do and warns of what is coming.
 *
 * COMPOSITION: BossFight HAS a Hurt, a Whisper and its three BossPhases; POLYMORPHISM: it updates and draws the current one as a BossPhase.
 * BossScene calls start(), update() every tick, use() on E, and draws with draw() and drawHud().
 */
public final class BossFight {
    /** Where the MC lands in the boss room, and where the fight starts over. */
    public static final int START_X = 152, START_Y = 166;
    /** Where the photo (phase 1) and the slippers (phase 2) lie. The clipping (phase 3) is in pieces: WindPhase.PIECE_HOMES. */
    public static final int[][] SPOTS = {{18, 164}, {292, 112}};
    /** What is said as each memory goes back. */
    private static final String[] GIVE_LINES = {"It takes the memory back. It staggers.", "Another one. It is getting weaker.", "The last one. Trauma stops fighting."};
    /** The goal line of each stage while the MC does not carry the memory yet (stage 3 adds how many pieces the MC has). */
    private static final String[] GOALS = {"Take the memory, unseen", "Follow the glowing prints", "Gather the torn memory"};
    private static final int BOSS_FEET = 98;                // the boss's feet line (it stands at the top, drifting sideways)
    private static final int HEARTS = 3;
    /** The ending: it calms for SHRINK_WAIT s, then shrinks to the MC's size and turns into the MC's shadow over SHRINK_TIME s, then rests. */
    private static final double SHRINK_WAIT = 1.2, SHRINK_TIME = 7.0, REST = 1.5;
    // how much slower carrying makes the MC (the MC rests 1 tick in CARRY_REST); a hit is handled by Hurt
    private static final int CARRY_REST = 4;
    private static final double FIGHT_DARK = 0.15;                  // the room stays this dark during the fight
    private static final double APPEAR_FADE = 1.0, APPEAR_TIME = 2.4, STAGGER_TIME = 2.0, FAIL_FADE = 0.6, FAIL_TIME = 1.6;

    // boss.png: 4 frames of 64x96 side by side (it writhes); mc_shadow.png: the MC's own shadow, 16x32; shard.png: a memory's light
    private static final BufferedImage MEMORY = Images.loadOrBlank("res/images/endgame/shard.png", 8, 8);
    private static final BufferedImage BOSS = Images.load("res/images/endgame/boss.png"), MC_SHADOW = Images.load("res/images/endgame/mc_shadow.png");
    private static final int BW = 64, BH = 96, BOSS_FRAMES = 4;

    private static final int OFF = 0, APPEAR = 1, FIGHT = 2, STAGGER = 3, FAIL = 4, DISSOLVE = 5, END = 6;

    private int step = OFF;
    private double t, clock, dark;
    private int phase;
    private final Hurt hurt = new Hurt(HEARTS);    // the hearts, and the shake / flash / blink of a hit
    private final Whisper whisper = new Whisper();
    private final CameraPhase camera = new CameraPhase(this);
    private final FloorPhase floor = new FloorPhase(this);
    private final WindPhase wind = new WindPhase(this);
    private final BossPhase[] phases = {camera, floor, wind};
    private boolean carrying;
    private int carryTick;
    private boolean mcAtTop;                       // the MC is up where the whisper usually is
    private Script.Line message;
    private int restX = 160;                       // where it stands once it is beaten (it stops drifting)

    // ------------------------------------------------------------------ questions from the Session
    public boolean active() { return step != OFF; }
    /** The controls are taken (the boss appears, a blackout, the end). */
    public boolean playing() { return step == APPEAR || step == FAIL || step == DISSOLVE || step == END; }
    public boolean won() { return step == DISSOLVE || step == END; }
    public boolean ended() { return step == END; }
    public int phase() { return phase; }
    public int hearts() { return hurt.hearts(); }
    public boolean carrying() { return carrying; }
    public int darkness() { return Fx.darkAlpha(dark); }
    public Script.Line takeMessage() { Script.Line m = message; message = null; return m; }
    /** The x of the boss (it drifts slowly from side to side). */
    public int bossX() { return won() ? restX : 160 + (int) Math.round(Math.sin(clock * 0.5) * 70); }
    /** Where the memory is given back: the glowing spot in front of the boss. */
    public int giveX() { return bossX(); }
    public int giveY() { return BOSS_FEET + 16; }

    // test hooks (read only): the state of each phase
    /** The ID of the tip being whispered, or null. */
    public String whisper() { return whisper.id(); }
    /** Phase 1: how full the camera's flash is, 0 - 1. */
    public double cameraCharge() { return camera.charge(); }
    /** Phase 1: is the MC hidden in a dark patch? */
    public static boolean hidden(Player p) { return CameraPhase.hidden(p); }
    public static int[][] darkPatches() { return CameraPhase.DARK_PATCHES; }
    /** Phase 2: has the floor tile (col, row) fallen? Is it on the slipper path? */
    public boolean tileFallen(int c, int r) { return floor.fallen(c, r); }
    public static boolean onSafePath(int c, int r) { return FloorPhase.onPath(c, r); }
    public static int[][] safePath() { return FloorPhase.SAFE_PATH; }
    public static int tileSize() { return FloorPhase.TILE; }
    /** Phase 3: how many pieces of the clipping the MC holds, where piece i is, and the wind blowing now. */
    public int piecesHeld() { return wind.held(); }
    public double pieceX(int i) { return wind.pieceX(i); }
    public double pieceY(int i) { return wind.pieceY(i); }
    public static int[][] pieceHomes() { return WindPhase.PIECE_HOMES; }
    public int windX() { return wind.windX(); }
    public int windY() { return wind.windY(); }
    /** What the MC has to do now, one short line for the corner of the screen (Session draws it with ui/hud/GoalLine), or null. */
    public String goal() {
        if ((step != FIGHT && step != STAGGER) || phase >= GOALS.length) return null;
        if (carrying) return "Give it back to Trauma";
        return phase == 2 ? GOALS[phase] + " " + wind.held() + "/" + WindPhase.PIECES : GOALS[phase];
    }

    /** The MC has come into the boss room. */
    public void start(Player p) { start(p, 0); }

    /** The same, at stage `from` (0 first): the memories before it have already been given back. */
    public void start(Player p, int from) {
        phase = Math.max(0, Math.min(from, phases.length - 1));
        restartPhase(p);
        dark = 1;
        message = Script.Line.plain("Trauma towers over you. Bring its memories back to it.");
        Sound.play("shadow_appear");
        begin(APPEAR);
    }

    // ------------------------------------------------------------------ one tick
    public void update(double dt, Player p, Room room) {
        if (!active()) return;
        t += dt;
        clock += dt;
        hurt.tick(dt);
        switch (step) {
            case APPEAR:
                dark = Math.max(FIGHT_DARK, 1 - t / APPEAR_FADE);
                if (t >= APPEAR_TIME) begin(FIGHT);
                break;
            case FIGHT:
                dark = FIGHT_DARK;
                phases[phase].update(dt, clock, p, room);
                if (step == FIGHT && touchesBoss(p)) hit(p);
                break;
            case STAGGER:                                       // it reels; the next phase is laid out, nothing attacks yet
                dark = FIGHT_DARK;
                if (t >= STAGGER_TIME) begin(FIGHT);
                break;
            case FAIL:
                dark = Math.min(1, t / FAIL_FADE);
                if (t >= FAIL_TIME) {
                    restartPhase(p);                                    // the memories already given back stay given back
                    message = Script.Line.plain("Not yet. Again.");   // lost: this stage starts over
                    Sound.play("shadow_appear");
                    begin(APPEAR);
                }
                break;
            case DISSOLVE:                                      // it shrinks and turns into the MC's shadow
                dark = Math.max(0, FIGHT_DARK - t * 0.05);
                if (t >= SHRINK_WAIT + SHRINK_TIME + REST) begin(END);
                break;
            case END:                                           // small and still, where the boss stood
                dark = 0.25;
                break;
            default:
                break;
        }
        mcAtTop = p.getBounds().y < 70;
        if (guiding()) whisper.tick(dt, phases[phase].tip(p, carrying));
    }

    /** Is the whisper helping: while a stage is being laid out or played? */
    private boolean guiding() { return (step == APPEAR || step == FIGHT || step == STAGGER) && phase < phases.length; }

    /** The current phase from its beginning, with all the hearts. */
    private void restartPhase(Player p) {
        hurt.refill(); carrying = false;
        phases[phase].reset();
        whisper.hush();
        p.moveTo(START_X, START_Y);
        p.face(game.world.Direction.NORTH);
    }

    // ------------------------------------------------------------------ how the screen reacts (Session hands these to GamePanel)
    /** False on the ticks the MC rests: carrying a memory makes the MC slower. */
    public boolean mayStep() { return !carrying || ++carryTick % CARRY_REST != 0; }
    public int shakeX() { return hurt.shakeX(); }
    public int shakeY() { return hurt.shakeY(); }
    /** A white flash over the room, 0 - 255, fading out. */
    public int flash() { return hurt.flash(); }
    /** The MC blinks while the MC is safe after a hit. */
    public boolean blinkedOut() { return active() && hurt.blinkedOut(); }

    // ------------------------------------------------------------------ what the phases may do
    Hurt hurt() { return hurt; }

    /** The clipping is whole again: the MC carries it (WindPhase, after the 4th piece). */
    void carryAll() { carrying = true; }

    /** The MC is hit (by the camera, the floor, the sweep, or the boss's feet). */
    void hit(Player p) {
        if (step != FIGHT || !hurt.hit()) return;
        carrying = false;                                       // what the MC carried falls back to its place
        phases[phase].dropped();
        if (hurt.out()) begin(FAIL);
    }

    // ------------------------------------------------------------------ E
    /** E pressed during the fight. Returns a line, or null. */
    public Script.Line use(Player p) {
        if (step != FIGHT && step != STAGGER) return null;
        if (canPickUp(p)) {
            carrying = true;
            Sound.play("memory_pickup");
            return Script.Line.plain("Got it.");
        }
        if (carrying && BossPhase.near(p, giveX(), giveY(), 18)) {
            carrying = false;
            Script.Line line = Script.Line.plain(GIVE_LINES[phase]);   // a memory goes back
            phase++;
            Sound.play("memory_give");
            if (phase >= 3) { restX = bossX(); Sound.play("boss_shrink"); begin(DISSOLVE); }
            else { phases[phase].reset(); whisper.hush(); Sound.play("boss_stagger"); begin(STAGGER); }
            return line;
        }
        return null;
    }

    /** The prompt for E, or null. */
    public String prompt(Player p) {
        if (step != FIGHT && step != STAGGER) return null;
        if (canPickUp(p)) return "Pick it up";
        if (carrying && BossPhase.near(p, giveX(), giveY(), 18)) return "Give it back";
        return null;
    }

    /** Is the memory of this stage lying within reach of the player? */
    private boolean canPickUp(Player p) { return !carrying && phase < SPOTS.length && BossPhase.near(p, SPOTS[phase][0] + 6, SPOTS[phase][1] + 6, 16); }

    /** Touching the boss's feet hurts. */
    private boolean touchesBoss(Player p) {
        return new Rectangle(bossX() - 18, BOSS_FEET - 12, 36, 12).intersects(p.getBounds());
    }

    // ------------------------------------------------------------------ drawing (ROOM coordinates)
    /** front = false: before the player; front = true: after. */
    public void draw(Graphics2D g, int playerFeet, boolean front, Player p) {
        if (!active()) return;
        boolean inPlay = (step == FIGHT || step == STAGGER) && phase < 3;
        boolean bossInFront = BOSS_FEET > playerFeet;
        if (!front && inPlay) {
            phases[phase].drawUnder(g, clock);
            if (carrying) ring(g, giveX(), giveY(), 10, Pal.LIGHT, ((int) (clock * 6)) % 2);
        }
        if (bossInFront == front) drawBoss(g);
        if (inPlay && phase < SPOTS.length && !carrying) {        // the memory lying in the room
            BufferedImage img = MEMORY;
            int base = SPOTS[phase][1] + img.getHeight();
            if ((base > playerFeet) == front) g.drawImage(img, SPOTS[phase][0], SPOTS[phase][1], null);
        }
        if (front && inPlay) {
            if (carrying) {                                     // carried over the MC's head
                BufferedImage img = MEMORY;
                Rectangle b = p.getBounds();
                g.drawImage(img, b.x + b.width / 2 - img.getWidth() / 2, b.y - 26 - img.getHeight(), null);
            }
            phases[phase].drawOver(g, clock, p);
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
     * DSA: nearest-neighbour sampling of two pictures at the current size; the 4x4 Bayer matrix (ui/fx/Fx.BAYER) decides per pixel which one shows.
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

    /** The hearts (top left, under the room line) and the whisper, in SCREEN coordinates. */
    public void drawHud(Graphics2D g) {
        if (!active() || step == END) return;
        hurt.drawHearts(g, 6, 14);
        if (guiding()) whisper.draw(g, mcAtTop || phases[phase].busyAtTop());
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
    private void begin(int next) {
        step = next; t = 0;
    }
}
