package tuktok.world;

import tuktok.core.Audio;
import tuktok.core.Input;
import tuktok.gfx.Assets;

import java.awt.geom.Rectangle2D;

/** The protagonist. Reads the keyboard, walks (or runs) and exposes an interaction probe in front of it. */
public class Player extends Actor {
    public static final double WALK = 52, RUN = 84;
    private double stepTimer;
    private boolean running, creaky, staminaOn, tired;
    private double stamina = 1;
    private int stepCount;

    public Player() { super(0, 0, Assets.set("player")); }
    public boolean running() { return running; }
    /** In the chase, sprinting drains breath; when it runs out you are forced to walk until it partly recovers. */
    public void setStaminaOn(boolean on) { staminaOn = on; stamina = 1; tired = false; }
    /** Stand still (used while a held task is in progress). */
    public void stand() { moving = false; running = false; animT = 0; }
    /** Resting (for example while hiding) recovers breath. */
    public void restBreath(double dt) { if (staminaOn) { stamina = Math.min(1, stamina + dt / 2.0); if (tired && stamina >= 0.25) tired = false; } }
    public void refillStamina() { stamina = 1; tired = false; }
    public double stamina() { return stamina; }
    public boolean tired() { return tired; }
    /** Present-day floorboards creak underfoot. */
    public void setCreaky(boolean c) { creaky = c; }
    /** In the remembered house the protagonist is a child. */
    public void setChild(boolean child) { setSprites(Assets.set(child ? "child" : "player")); }

    public void control(Input in, Room room, double dt, Audio audio) {
        if (concealed) { moving = false; running = false; animT = 0; restBreath(dt); return; }
        double dx = 0, dy = 0;
        if (in.left()) dx -= 1;
        if (in.right()) dx += 1;
        if (in.up()) dy -= 1;
        if (in.down()) dy += 1;
        moving = dx != 0 || dy != 0;
        running = moving && in.run() && !(staminaOn && tired);
        if (moving) {
            double len = Math.hypot(dx, dy);
            dx /= len; dy /= len;
            double sp = running ? RUN : WALK;
            if (Math.abs(dx) > Math.abs(dy)) dir = dx < 0 ? 1 : 2; else dir = dy < 0 ? 3 : 0;
            move(dx * sp * dt, dy * sp * dt, room);
            animT += dt * (running ? 1.5 : 1);
            stepTimer -= dt;
            if (stepTimer <= 0) { if (creaky && ++stepCount % 5 == 0) audio.creak(); else audio.step(); stepTimer = running ? 0.22 : 0.34; }
        } else animT = 0;
        if (staminaOn) {
            stamina = running ? Math.max(0, stamina - dt / 5.0) : Math.min(1, stamina + dt / 2.5);
            if (stamina <= 0) tired = true;
            if (tired && stamina >= 0.25) tired = false;
        }
    }

    /** A small box just in front of the player's feet, used to find things to interact with. */
    public Rectangle2D.Double probe() {
        double vx = dir == 1 ? -1 : (dir == 2 ? 1 : 0), vy = dir == 0 ? 1 : (dir == 3 ? -1 : 0);
        double cx = x + w / 2 + vx * 9, cy = y + h / 2 + vy * 9;
        return new Rectangle2D.Double(cx - 5, cy - 5, 10, 10);
    }
}
