package tuktok.puzzle;

import tuktok.core.Audio;
import tuktok.core.Fx;
import tuktok.core.Game;
import tuktok.core.Input;

import java.awt.Color;
import java.awt.Graphics2D;

/** Template-method base for overlay puzzles: subclasses supply step() and body(); the base draws the frame. */
public abstract class Puzzle {
    private final String title, help;
    private boolean solved, cancelled;
    private double winTimer = -1, msgTimer;
    private String message = "";
    protected Audio audio;
    protected double time;

    protected Puzzle(String title, String help) { this.title = title; this.help = help; }

    public final void bind(Audio a) { audio = a; }
    public final boolean isSolved() { return solved; }
    public final boolean isCancelled() { return cancelled; }

    public final void update(double dt, Input in) {
        time += dt;
        msgTimer = Math.max(0, msgTimer - dt);
        if (winTimer >= 0) { winTimer += dt; if (winTimer > 0.9) solved = true; return; }
        if (in.tapBack()) { cancelled = true; return; }
        step(dt, in);
    }
    protected abstract void step(double dt, Input in);
    protected abstract void body(Graphics2D g);

    protected final void win() { if (winTimer < 0) { winTimer = 0; message = tuktok.core.Text.get("puz.correct"); msgTimer = 5; if (audio != null) audio.solve(); } }
    protected final void fail(String msg) { message = msg; msgTimer = 2.2; if (audio != null) audio.glitch(); }
    protected final boolean won() { return winTimer >= 0; }

    public final void render(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 170)); g.fillRect(0, 0, Game.W, Game.H);
        Fx.panel(g, 14, 10, 292, 160);
        g.setFont(Fx.MID);
        Fx.textC(g, title, 160, 26, Fx.GOLD);
        g.setFont(Fx.SMALL);
        body(g);
        if (msgTimer > 0) Fx.textC(g, message, 160, 150, won() ? new Color(0x80ff9a) : Fx.PINK);
        Fx.textC(g, help, 160, 164, new Color(0xa89cc0));
    }
}
