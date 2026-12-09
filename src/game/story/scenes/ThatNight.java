package game.story.scenes;

import game.story.Script;

import game.Images;
import game.Sound;
import game.entity.Actor;
import game.entity.Player;
import game.rooms.LivingRoom;
import game.ui.fx.Fx;
import game.ui.hud.Hurt;
import game.ui.fx.Pal;
import game.world.Direction;
import game.world.Room;
import game.world.World;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * THAT NIGHT: the two memory scenes in the Past living room. The MC is not in them (kept out of sight by the bedroom door).
 *   - the KNOCK (after the chase): Papa on the sofa, a knock at the front door, Papa goes to open it, a shadow that is not the MC's
 *     stands in the doorway and turns one blue eye on him; a gunshot: Papa falls and his blood spreads on the floor; black. The MC
 *     comes to in the emptied living room (rooms/EmptyLivingRoom).
 *   - AFTER the shot (after the boss and the shadow's words): Papa lies by the door in his blood; the stranger puts a gun in his
 *     hand, pushes something into the sofa, and makes a call. Black, the sirens, and the MC wakes in the Present, remembering.
 * Session plays it like the Prologue: it asks playing(), darkness(), flash(), the shake and the lines, switches the world when
 * takeGoToEmpty() / takeGoToPresent() say so, and draws the actors in drawThings().
 * ENCAPSULATION: the steps, the clock and the actors are private.  COMPOSITION: HAS two Actors and a Hurt (the flash and shake).
 * DSA: a timeline (each step a clock and a few timed beats, Fx.crossed); the actors are drawn sorted by their feet (a sort with a
 * Comparator), each with the room's depth layer redrawn over it, so the sofa hides Papa's legs.
 */
public final class ThatNight {
    /** Where the MC is kept, unseen, while a scene plays (the bedroom doorway of the living room). */
    public static final int AWAY_X = 12, AWAY_Y = 59;
    /** Where the MC lies in the Present before standing up: exactly where the MC passed out at the start (in front of the old clock). */
    public static final int WAKE_X = Prologue.FALL_X, WAKE_Y = Prologue.FALL_Y;
    private static final BufferedImage PAPA_SHEET = Images.load("res/images/npc/father_walk.png"), PAPA_SOFA = Images.load("res/images/npc/father_sofa.png");
    /** The stranger: the chase's shadow with blue eyes (its red core and its glow swapped), so it is another shadow, not the MC's. */
    private static final BufferedImage STRANGER_SHEET = Actor.recoloured(Images.load("res/images/endgame/shadow.png"),
            new int[]{0xdc1824, Pal.STRANGER_EYE.getRGB() & 0xffffff}, new int[]{0x560a16, Pal.STRANGER_GLOW.getRGB() & 0xffffff});
    private static final Rectangle DOORWAY = new Rectangle(144, 182, 32, 10);         // the front door, open
    private static final int SOFA_X = 163, SOFA_Y = 136;                              // behind the sofa (on it, Papa's pose)
    private static final int DOOR_X = 155, DOOR_Y = 176;                              // in front of the front door
    private static final int ASIDE_X = 126, ASIDE_Y = 176;                            // where Papa steps to as the door opens
    private static final int STRANGER_X = 162, STRANGER_Y = 181;                      // in the doorway
    private static final double FADE = 1.2, BLACK_HOLD = 1.6, SIREN_HOLD = 2.6;
    private static final double BLEED = 1.8, AFTER_SHOT = 2.6, SHOT_FADE = 0.9;   // the blood spreads; then the picture goes black
    private static final java.awt.Color BLOOD = new java.awt.Color(0x592f2f), BLOOD_WET = new java.awt.Color(0x6b3a37);   // the palette's reds

    // the steps: the knock, then the emptied room; after the shot, then the Present
    private static final int OFF = 0, K_FADE = 1, K_KNOCK = 2, K_WALK = 3, K_OPEN = 4, K_SHOT = 5, K_BLACK = 6, K_ROOM = 7,
            A_FADE = 10, A_GUN = 11, A_WALK = 12, A_SOFA = 13, A_CALL = 14, A_CUT = 15, A_WAKE = 16, A_STAND = 17, A_LINES = 18, DONE = 20;
    private int step = OFF;
    private double t, dark, crouch, blood;                       // blood: how far the pool has spread, 0..1
    private final Actor papa = new Actor(PAPA_SHEET, SOFA_X, SOFA_Y), stranger = new Actor(STRANGER_SHEET, STRANGER_X, STRANGER_Y);
    private final Hurt hurt = new Hurt(1);                       // only for the flash and the shake of the shot
    private boolean doorOpen, gunShown, inLivingRoom, goToEmpty, goToPresent, awake;
    private List<Script.Line> lines;

    // ------------------------------------------------------------------ questions from the Session
    public boolean active() { return step != OFF && step != DONE; }
    /** A scene: the player cannot move (the whole of it). */
    public boolean playing() { return active(); }
    /** The MC is kept out of the scenes in the Past living room (Session does not draw them). */
    public boolean hidesPlayer() { return active() && inLivingRoom; }
    /** The MC has woken in the Present: the story stops here for now. */
    public boolean awake() { return awake; }
    /** Test shortcut (Session's F12): as if the MC had just woken in the Present. */
    public void skipToAwake() { awake = true; step = DONE; dark = 0; }
    public int darkness() { return Fx.darkAlpha(dark); }
    public int flash() { return hurt.flash(); }
    public int shakeX() { return hurt.shakeX(); }
    public int shakeY() { return hurt.shakeY(); }
    /** The siren is heard in the black between the shot's aftermath and the Present. */
    public boolean sirenOn() { return step == A_CUT; }
    /** Lines for the box (one beat), or null. */
    public List<Script.Line> takeLines() { List<Script.Line> l = lines; lines = null; return l; }
    /** True once, when the Session should put the MC in the emptied living room (the screen is black). */
    public boolean takeGoToEmpty() { boolean g = goToEmpty; goToEmpty = false; return g; }
    /** True once, when the Session should switch to the Present (the screen is black). */
    public boolean takeGoToPresent() { boolean g = goToPresent; goToPresent = false; return g; }

    // ------------------------------------------------------------------ starting
    /** After the chase: the knock. The MC is put in the Past living room's bedroom doorway, watching. */
    public void playKnock(World past, Player p) {
        enterLivingRoom(past, p);
        papa.place(SOFA_X, SOFA_Y); papa.sit(PAPA_SOFA); papa.face(Direction.NORTH);
        stranger.setRise(0);
        doorOpen = false; gunShown = false; blood = 0;
        dark = 1;
        say("KNOCK_1");
        begin(K_FADE);
    }

    /** After the boss and the shadow's words: what happened after the shot. */
    public void playAfter(World past, Player p) {
        enterLivingRoom(past, p);
        papa.place(ASIDE_X, ASIDE_Y); papa.lieDown();
        stranger.place(ASIDE_X + 24, ASIDE_Y); stranger.setRise(1); stranger.face(Direction.WEST);
        doorOpen = true; gunShown = false; blood = 1;
        dark = 1;
        begin(A_FADE);
    }

    private void enterLivingRoom(World past, Player p) {
        past.enterAt(LivingRoom.ID, p, AWAY_X, AWAY_Y);
        p.setPose(null);
        p.face(Direction.EAST);
        p.step(0, 0, past.getCurrent());
        inLivingRoom = true;
    }

    // ------------------------------------------------------------------ one tick
    /** `lineDone`: the dialogue box has nothing left to show (the call ends when its line has been read). */
    public void update(double dt, Player p, Room room, boolean lineDone) {
        t += dt;
        hurt.tick(dt);
        papa.update(); stranger.update();
        if (papa.footDown()) Sound.play("step_wood");
        if (stranger.footDown()) Sound.play("step_wood", 0.6f);
        switch (step) {
            case K_FADE:
                dark = Math.max(0.25, 1 - t / FADE);
                if (t >= FADE + 0.6) begin(K_KNOCK);
                break;
            case K_KNOCK:
                if (Fx.crossed(t, dt, 0.2)) Sound.play("front_knock");
                if (Fx.crossed(t, dt, 2.2)) { papa.sit(null); papa.face(Direction.SOUTH); say("KNOCK_PAPA"); }
                if (t >= 4.2) { papa.walkTo(room, DOOR_X, DOOR_Y); begin(K_WALK); }
                break;
            case K_WALK:
                if (!papa.walking()) { papa.face(Direction.SOUTH); begin(K_OPEN); }
                break;
            case K_OPEN:
                if (Fx.crossed(t, dt, 0.6)) { Sound.play("door_open"); doorOpen = true; papa.walkTo(room, ASIDE_X, ASIDE_Y); }
                if (t >= 1.0) stranger.setRise((t - 1.0) / 1.0);                             // it rises out of the dark in the doorway
                if (Fx.crossed(t, dt, 1.0)) stranger.face(Direction.SOUTH);
                if (Fx.crossed(t, dt, 2.6)) stranger.face(Direction.WEST);                    // one blue eye turns towards Papa
                if (!papa.walking() && t > 1) papa.face(Direction.EAST);
                if (t >= 4.4 && !papa.walking()) {
                    Sound.play("gunshot"); hurt.flash(0.5, 235); hurt.shake(0.6, 3);
                    papa.lieDown();                                                           // he falls where he stands
                    begin(K_SHOT);
                }
                break;
            case K_SHOT:                                                                  // the MC lies there; the blood spreads; black
                if (Fx.crossed(t, dt, 0.25)) Sound.play("collapse_thud");
                blood = Math.min(1, t / BLEED);
                if (t >= AFTER_SHOT) dark = Math.max(0.25, Math.min(1, (t - AFTER_SHOT) / SHOT_FADE));
                if (t >= AFTER_SHOT + SHOT_FADE) { dark = 1; begin(K_BLACK); }
                break;
            case K_BLACK:
                if (t >= BLACK_HOLD) { inLivingRoom = false; goToEmpty = true; begin(K_ROOM); }
                break;
            case K_ROOM:                                                                  // the emptied room lights up
                dark = Math.max(0, 1 - t / FADE);
                if (dark <= 0) { say("ROOM_EMPTY"); begin(DONE); }
                break;

            case A_FADE:
                dark = Math.max(0.3, 1 - t / FADE);
                if (t >= FADE + 0.4) begin(A_GUN);
                break;
            case A_GUN:                                                                   // it kneels by Papa and puts the gun in his hand
                crouch = t < 0.6 ? 0 : t < 2.6 ? 1 : 0;
                stranger.setRise(1 - 0.18 * crouch);
                if (Fx.crossed(t, dt, 1.4)) { Sound.play("gun_set"); gunShown = true; }
                if (t >= 3.2) { stranger.walkTo(room, SOFA_X, SOFA_Y); begin(A_WALK); }
                break;
            case A_WALK:
                if (!stranger.walking()) { stranger.face(Direction.SOUTH); begin(A_SOFA); }
                break;
            case A_SOFA:                                                                  // something pushed into the cushions, never shown
                crouch = t > 0.3 && t < 2.2 ? 1 : 0;
                stranger.setRise(1 - 0.18 * crouch);
                if (Fx.crossed(t, dt, 0.6)) Sound.play("sofa_stuff");
                if (t >= 2.8) { Sound.play("phone_dial"); begin(A_CALL); }
                break;
            case A_CALL:
                if (Fx.crossed(t, dt, 3.0)) say("NIGHT_CALL");
                if (t > 3.2 && lineDone && lines == null) { dark = 1; inLivingRoom = false; begin(A_CUT); }
                break;
            case A_CUT:                                                                   // black; only the sirens
                if (t >= SIREN_HOLD) {
                    goToPresent = true;
                    p.setPose(Prologue.frame(1, 0));                                      // lying there, eyes shut
                    begin(A_WAKE);
                }
                break;
            case A_WAKE:
                dark = Math.max(0, 1 - t / (FADE * 1.4));
                if (dark <= 0) { Sound.play("stand_up"); begin(A_STAND); }
                break;
            case A_STAND:
                p.setPose(Prologue.frame(1, Math.min(Prologue.STAND_FRAMES - 1, (int) (t / Prologue.STAND_FRAME))));
                if (t >= Prologue.STAND_FRAMES * Prologue.STAND_FRAME + 0.4) {
                    p.setPose(null); p.face(Direction.SOUTH);
                    say("WAKE_1");
                    begin(A_LINES);
                }
                break;
            case A_LINES:
                if (t > 0.2 && lineDone && lines == null) { awake = true; begin(DONE); }
                break;
            default:
                break;
        }
    }

    private void begin(int next) { step = next; t = 0; }
    private void say(String id) { lines = Script.beat(id); }

    // ------------------------------------------------------------------ drawing (room coordinates)
    /**
     * The open front door and the actors, in front of everything the room draws (Session calls it after the player and the room's
     * depth layer): each actor is drawn, then the room's depth layer again over it where an object stands in front of it.
     */
    public void draw(Graphics2D g, Room room) {
        if (!inLivingRoom) return;
        if (doorOpen) {
            g.setColor(Pal.DARK); g.fillRect(DOORWAY.x, DOORWAY.y, DOORWAY.width, DOORWAY.height);   // the night outside
        }
        if (blood > 0) drawBlood(g);
        List<Actor> actors = new ArrayList<>();                          // back to front: the one higher up first
        if (stranger.getY() < papa.getY()) { actors.add(stranger); actors.add(papa); } else { actors.add(papa); actors.add(stranger); }
        for (Actor a : actors) {
            a.draw(g);
            Rectangle b = a.getBounds();
            Graphics2D cg = (Graphics2D) g.create();
            cg.clipRect(b.x - 12, b.y - 26, b.width + 24, b.height + 28);
            room.drawFront(cg, b.y + b.height);
            cg.dispose();
        }
        if (gunShown) {                                       // the gun, in Papa's hand: a few dark pixels
            int gx = ASIDE_X + 9, gy = ASIDE_Y + 9;
            g.setColor(Pal.INK); g.fillRect(gx, gy, 6, 2); g.fillRect(gx + 4, gy + 2, 2, 2);
            g.setColor(Pal.MID); g.fillRect(gx + 1, gy, 4, 1);
        }
    }

    /** The pool of blood under Papa, spread `blood` of the way: an ellipse, its edge dithered (Fx.BAYER), a wet rim on top. */
    private void drawBlood(Graphics2D g) {
        double cx = ASIDE_X + 8, cy = ASIDE_Y + 9, rx = 5 + 21 * blood, ry = 2 + 7 * blood;
        for (int y = (int) (cy - ry) - 1; y <= cy + ry + 1; y++) {
            for (int x = (int) (cx - rx) - 1; x <= cx + rx + 1; x++) {
                double d = Math.hypot((x - cx) / rx, (y - cy) / ry);
                if (d > 1) continue;
                if (d > 0.8 && 16 * (1 - d) / 0.2 <= Fx.BAYER[y & 3][x & 3]) continue;   // a ragged edge
                g.setColor(d < 0.55 || (d > 0.8 && y < cy) ? BLOOD_WET : BLOOD);      // wet in the middle and along the top edge
                g.fillRect(x, y, 1, 1);
            }
        }
    }
}
