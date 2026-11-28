package tuktok.world;

import tuktok.model.GameState;

import java.awt.Graphics2D;
import java.util.function.Consumer;

/** Invisible area that fires once when the player walks in. */
public class TriggerZone extends Entity {
    private final String onceFlag;
    private final Consumer<Context> action;

    public TriggerZone(double x, double y, double w, double h, String onceFlag, Consumer<Context> action) {
        super(x, y, w, h);
        this.onceFlag = onceFlag; this.action = action;
    }
    public boolean ready(GameState s) { return !s.has(onceFlag); }
    public void fire(Context ctx) { ctx.state().set(onceFlag); action.accept(ctx); }
    @Override public void render(Graphics2D g) {}
}
