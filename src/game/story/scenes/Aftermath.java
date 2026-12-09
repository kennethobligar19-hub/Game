package game.story.scenes;

import game.story.Script;

import game.Sound;
import game.rooms.PresentLivingRoom;
import game.ui.fx.Fx;
import game.ui.Icons;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * AFTERMATH: the Present once the MC has woken from that night (the last stretch of the story, before the choice).
 *   - a key falls in the living room (the office door of the Present now exists and takes it);
 *   - in the office the MC opens the safe (E: the MC remembers the code) and takes Papa's papers;
 *   - the phone rings: a voice warns that they are watching, and that the MC's mother will pay if the papers get out. The line goes dead;
 *   - free walk again, the goal says to leave: the front door now offers the choice (engine/Session, ui/hud/ChoiceBox, story/scenes/Ending).
 * The key drop is not a scene (the MC keeps walking); the call is (the MC stands still, E skips the lines).
 * Session asks playing(), the key's state and the goal, tells it about the pickups, and draws the falling key.
 * ENCAPSULATION: the steps and the clock are private.  DSA: a timeline (the stage and a clock, Fx.crossed for timed sounds).
 */
public final class Aftermath {
    public static final String SAFE_GOAL = "Papa's papers are in the safe in his office.", LEAVE_GOAL = "Leave the house. The front door.";
    private static final double GAP = 1.5, FALL = 0.5, RING = 3.0, CLICK_GAP = 0.6;
    private static final int FALL_FROM = 110;                          // the key starts this many pixels above where it lies

    // the stages
    private static final int WAIT = 0, GAP_STEP = 1, DROP = 2, FIND = 3, OFFICE = 4, C_DOC = 5, C_RING = 6, C_TALK = 7, C_END = 8, LEAVE = 9;
    private int step = WAIT;
    private double t;
    private boolean dropped, keyTaken;                                  // dropped: the office door has to be opened once (takeDropped)
    private List<Script.Line> lines;

    /** One tick. `awake`: the MC has woken in the Present. `lineDone`: the dialogue box has nothing left to show. */
    public void update(double dt, boolean awake, boolean lineDone) {
        t += dt;
        switch (step) {
            case WAIT:
                if (awake && lineDone) begin(GAP_STEP);
                break;
            case GAP_STEP:                                              // a short pause after the MC's last words
                if (t >= GAP) { dropped = true; begin(DROP); }
                break;
            case DROP:                                                  // the key falls; it lands and the MC notices
                if (Fx.crossed(t, dt, FALL)) { Sound.play("key_drop"); say("KEY_1"); }
                if (t >= FALL + 0.2) begin(FIND);
                break;
            case C_DOC:                                                 // the papers are read; then the phone rings
                if (lineDone && lines == null && t > 0.4) begin(C_RING);
                break;
            case C_RING:
                if (Fx.crossed(t, dt, 0.3)) Sound.play("phone_ring");
                if (t >= RING) { say("CALL_0"); begin(C_TALK); }
                break;
            case C_TALK:                                                // the MC answers; the voice speaks (CALL_0 -> CALL_4)
                if (t > 0.5 && lineDone && lines == null) { Sound.play("door_close"); begin(C_END); }
                break;
            case C_END:                                                 // the line goes dead
                if (Fx.crossed(t, dt, CLICK_GAP)) say("CALL_END");
                if (t > CLICK_GAP + 0.5 && lineDone && lines == null) begin(LEAVE);
                break;
            default:
                break;
        }
    }

    // ------------------------------------------------------------------ what Session tells it
    /** The MC picked up the key. */
    public void onKeyTaken() { keyTaken = true; if (step == FIND) begin(OFFICE); say("KEY_2"); }
    /** The MC took the papers from the safe: the call begins. */
    public void onDocument() { if (step >= FIND && step < C_DOC) { say("DOC_1"); begin(C_DOC); } }

    // ------------------------------------------------------------------ what Session asks
    /** A scene is playing (the call): the MC stands still, E skips. */
    public boolean playing() { return step >= C_DOC && step <= C_END; }
    /** The key is on the floor and can be picked up. */
    public boolean keyLanded() { return step >= FIND && !keyTaken; }
    public boolean keyTaken() { return keyTaken; }
    /** The papers have been taken (the call has begun or is over). */
    public boolean documentTaken() { return step >= C_DOC; }
    /** The call is over: the front door offers the choice. */
    public boolean frontOpen() { return step >= LEAVE; }
    /** What the goal line says in this stretch. */
    public String goal() { return step >= LEAVE ? LEAVE_GOAL : SAFE_GOAL; }
    /** True once, on the tick the key starts to fall: Session opens the office door then. */
    public boolean takeDropped() { boolean d = dropped; dropped = false; return d; }
    /** The lines to show now (once), or null. */
    public List<Script.Line> takeLines() { List<Script.Line> l = lines; lines = null; return l; }

    /** The falling key, in room coordinates (only while it falls; once it lies there the room's pickup draws it). */
    public void drawKey(Graphics2D g, double clock) {
        if (step != DROP) return;
        double f = Math.min(1, t / FALL);
        int y = PresentLivingRoom.KEY_Y - (int) Math.round(FALL_FROM * (1 - f * f));
        BufferedImage spr = Icons.img("i_key");
        g.drawImage(spr, PresentLivingRoom.KEY_X, y, null);
    }

    private void say(String id) { lines = Script.beat(id); }
    private void begin(int next) { step = next; t = 0; }
}
