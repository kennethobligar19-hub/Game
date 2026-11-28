package tuktok.world;

import tuktok.gfx.Assets;
import tuktok.model.GameState;

import java.awt.Graphics2D;
import java.util.function.Predicate;

/** A prop that cycles through frames while its activation predicate holds (e.g. a television). */
public class AnimatedProp extends Prop {
    private final String[] frames;
    private final Predicate<GameState> active;
    private final double fps;
    private double t;
    private boolean on;

    public AnimatedProp(String[] frames, double x, double y, double solidH, double fps, Predicate<GameState> active) {
        super(frames[0], x, y, solidH);
        this.frames = frames; this.fps = fps; this.active = active;
    }
    @Override public void refresh(GameState s) { super.refresh(s); on = active.test(s); }
    @Override public void update(double dt, Room room) { t += dt; }
    @Override public void render(Graphics2D g) {
        int i = on ? 1 + (int) (t * fps) % (frames.length - 1) : 0;
        g.drawImage(Assets.img(frames[i]), (int) x, (int) y, null);
    }
}
