package tuktok.world;

import tuktok.gfx.Assets;
import tuktok.model.GameState;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.function.Predicate;

/**
 * A half-remembered person in the past house: translucent, flickering, ignoring walls and furniture.
 * Optionally patrols a route; speaks a cycle of lines (some of which are hints) when approached.
 */
public class Echo extends Actor implements Interactive {
    private static final double SPEED = 22;
    private final String name;
    private final String[] lines;
    private final double[][] route;          // tile waypoints, or null to stand still
    private Predicate<GameState> showIf;
    private String tag;
    private int wp, lineIdx;
    private double wait, t;

    public Echo(String spriteSet, int tx, int ty, int facing, String name, String[] lines, double[][] route) {
        super(0, 0, Assets.set(spriteSet));
        this.name = name; this.lines = lines; this.route = route;
        placeOnTile(tx, ty); dir = facing;
        if (route != null) t = Math.random() * 6;
    }
    public Echo showWhen(Predicate<GameState> p) { showIf = p; return this; }
    /** Listening to this Echo sets the flag "echo_" + tag (the ending remembers who you listened to). */
    public Echo tag(String t) { tag = t; return this; }

    @Override public void refresh(GameState s) { if (showIf != null) hidden = !showIf.test(s); }
    @Override public Rectangle2D.Double touchBox() { return new Rectangle2D.Double(x - 8, y - 18, w + 16, h + 26); }

    @Override public void update(double dt, Room room) {
        t += dt; moving = false;
        if (route == null || route.length < 2) return;
        if (wait > 0) { wait -= dt; return; }
        double tx = route[wp][0] * Room.T + 4, ty = route[wp][1] * Room.T + 8;
        double dx = tx - x, dy = ty - y, d = Math.hypot(dx, dy), st = SPEED * dt;
        if (d <= st) { x = tx; y = ty; wp = (wp + 1) % route.length; wait = 1.5 + Math.random() * 2; }
        else {
            x += dx / d * st; y += dy / d * st; moving = true; animT += dt;
            dir = Math.abs(dx) > Math.abs(dy) ? (dx < 0 ? 1 : 2) : (dy < 0 ? 3 : 0);
        }
    }

    @Override public String prompt() { return tuktok.core.Text.get("prompt.listen"); }
    @Override public boolean canInteract(GameState s) { return !hidden; }
    @Override public void interact(Context ctx) {
        ctx.say(name + "|" + lines[lineIdx]);
        lineIdx = (lineIdx + 1) % lines.length;
        if (tag != null && !ctx.state().has("echo_" + tag)) ctx.flag("echo_" + tag);
    }

    @Override public void render(Graphics2D g) {
        double dropout = !tuktok.core.Settings.calm() && Math.sin(t * 2.3) * Math.sin(t * 5.1) > 0.82 ? 0.15 : 1;       // brief flickers out of existence
        float a = (float) ((0.55 + 0.08 * Math.sin(t * 3)) * dropout);
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive(a * 0.5f));
        g.setColor(new Color(255, 90, 168, 70)); g.fillOval((int) x - 4, (int) y - 17, 16, 22);
        g.setComposite(AlphaComposite.SrcOver.derive(a));
        super.render(g);
        g.setComposite(old);
    }
}
