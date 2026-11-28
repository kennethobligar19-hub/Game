package tuktok.story;

import tuktok.model.GameState;
import tuktok.world.Context;

/** Abstract chapter. Each subclass decides its objective text and what happens as story flags change. */
public abstract class Chapter {
    public abstract int number();
    public abstract String title();
    public abstract String objective(GameState s);
    /** A gentle nudge for when the player is stuck (key H). Defaults to the objective. */
    public String hint(GameState s) { return objective(s); }
    /** Room id the HUD route hint should lead to (null = none). */
    public String targetRoom(GameState s) { return null; }
    /** Called when the play scene starts (e.g. after loading a save). */
    public void onEnter(Context ctx) {}
    /** Called after every item, flag or puzzle change. Must be idempotent: guard each step with a flag. */
    public abstract void evaluate(Context ctx);
    public void onRespawn(Context ctx) {}
}
