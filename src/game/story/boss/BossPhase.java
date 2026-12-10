package game.story.boss;

import game.entity.Player;
import game.world.Room;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * ABSTRACTION: one phase of the boss fight, the part that is different in each: what threatens the MC and how the memory is won.
 * BossFight keeps everything the phases share (the steps, the hearts, the hand-in, the boss itself) and only asks the phase
 * of the moment to update and draw.
 * INHERITANCE / POLYMORPHISM: CameraPhase (the photo), FloorPhase (the slippers) and WindPhase (the clipping) each override
 * reset(), update() and the drawing; BossFight holds them as BossPhase and never asks which one it has.
 */
abstract class BossPhase {
    protected final BossFight fight;

    BossPhase(BossFight fight) { this.fight = fight; }

    /** The phase starts (or starts over after the hearts ran out): everything back to how it begins. */
    abstract void reset();

    /** One tick of the fight (FIGHT only). `clock` is the fight's running time, for wandering and blinking. */
    abstract void update(double dt, double clock, Player p, Room room);

    /** What the whisper should say right now (a script ID): a warning if something is about to hurt, else what to do next. */
    abstract String tip(Player p, boolean carrying);

    /** Is something near the top of the screen that has to be seen now? The whisper then moves lower. */
    boolean busyAtTop() { return false; }

    /** Drawn on the floor, under everyone (ROOM coordinates). */
    void drawUnder(Graphics2D g, double clock) { }

    /** Drawn over everyone (ROOM coordinates). */
    void drawOver(Graphics2D g, double clock, Player p) { }

    /** The MC was hit: the MC drops what the MC carries. By default the whole memory goes back to where it lay (BossFight clears carrying). */
    void dropped() { }

    /** Is the middle of the MC's box within r px of (x, y)? */
    static boolean near(Player p, double x, double y, double r) {
        Rectangle b = p.getBounds();
        return Math.hypot(b.getCenterX() - x, b.getCenterY() - y) <= r;
    }
}
