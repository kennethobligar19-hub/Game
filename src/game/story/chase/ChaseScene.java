package game.story.chase;

import game.entity.Player;
import game.media.Sound;
import game.story.Part;
import game.story.Scene;
import game.story.Script;
import game.story.Stage;
import game.story.boss.BossScene;
import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import game.world.Door;
import game.world.Room;
import java.awt.Graphics2D;

/**
 * The chase as a Scene: the player runs (Shift sprints) through the scrambled house; every door goes where Chase says.
 * INHERITANCE: a ChaseScene is a Scene.  COMPOSITION: it HAS the Chase, which has all the rules.
 */
public final class ChaseScene extends Scene {
    private static final double RUN_SHOWN = 4;                      // seconds the "RUN!" notice stays up
    private final Chase chase = new Chase();
    private boolean started, escaped;
    private double running;

    @Override
    public void update(double dt, Stage st, Input in) {
        Player p = st.player();
        if (!started) { started = true; p.setPose(null); chase.start(); }
        int dx = (in.right() ? 1 : 0) - (in.left() ? 1 : 0), dy = (in.down() ? 1 : 0) - (in.up() ? 1 : 0);
        chase.steer(in.run(), dx != 0 || dy != 0);
        chase.update(dt, p, st.world());
        say(st);
        if (!chase.running()) { p.step(0, 0, st.world().getCurrent()); return; }
        running += dt;
        Room room = st.world().getCurrent();
        int x = p.getX(), y = p.getY();
        p.step(dx, dy, room, chase.playerSpeed());
        if ((p.getX() != x || p.getY() != y) && p.footDown()) Sound.play(chase.sprinting() ? "step_run" : "step_wood");
        Door door = room.doorTouching(p.getBounds());
        if (door != null && !door.isLocked() && (dx != 0 || dy != 0)) {
            chase.travel(door, p, st.world());
            say(st);
            if (chase.takeEscaped()) escaped = true;
        }
    }

    /** Shows what the chase has to say, with the lines that follow it. */
    private void say(Stage st) {
        Script.Line m = chase.takeMessage();
        if (m != null) st.say(m.id());
    }

    @Override public boolean done() { return escaped; }
    @Override public Scene next() { return new BossScene(); }
    @Override public Part part() { return Part.CHASE; }
    @Override public boolean playable() { return true; }
    @Override public boolean showsPlayer() { return !chase.blinkedOut(); }
    @Override public int darkness() { return chase.darkness(); }
    @Override public int flash() { return chase.flash(); }
    @Override public int shakeX() { return chase.shakeX(); }
    @Override public int shakeY() { return chase.shakeY(); }
    @Override public int dream() { return Math.min(chase.round(), 3); }
    @Override public String music() { return "music/chase"; }

    @Override
    public void loops(Stage st) {
        if (chase.shadowNear(st.player(), st.world().getCurrent())) Sound.loop("chase_heartbeat");
    }

    @Override
    public String[] goal() {
        String g = chase.goal();
        return g == null ? null : new String[]{g, null};
    }

    @Override
    public void drawThings(Graphics2D g, Stage st, int feetY, boolean front) { chase.draw(g, st.world().getCurrent(), feetY, front); }

    @Override
    public void drawOver(Graphics2D g, Stage st) { chase.drawLantern(g, st.world().getCurrent(), st.player()); }

    @Override
    public void drawScreen(Graphics2D g) {
        chase.drawHud(g);
        if (chase.running() && running < RUN_SHOWN) {
            g.setFont(Fx.SMALL);
            Fx.textC(g, "RUN!   (hold Shift to sprint)", Screen.VIEW_W / 2.0, 40, ((int) (running * 4)) % 2 == 0 ? Pal.LIGHT : Pal.GOLD);
        }
    }
}
