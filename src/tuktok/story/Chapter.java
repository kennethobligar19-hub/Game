package tuktok.story;

import tuktok.model.GameState;
import tuktok.world.Context;

/** Abstract chapter. Each subclass decides its objective text and what happens as story flags change. */
public abstract class Chapter {
    public abstract int number();
    public abstract String title();
    public abstract String objective(GameState s);
    /**
     * The hint ladder for the current goal (key H): where to go, then what to look at, then what to do.
     * Each press of H shows the next one; it starts again when the goal changes.
     */
    public String[] hints(GameState s) { return new String[]{objective(s)}; }
    /** The first, gentlest hint. */
    public String hint(GameState s) { return hints(s)[0]; }
    /** Room id the HUD route hint should lead to (null = none). */
    public String targetRoom(GameState s) { return null; }
    /** Called when the play scene starts (e.g. after loading a save). */
    public void onEnter(Context ctx) {}
    /** Called after every item, flag or puzzle change. Must be idempotent: guard each step with a flag. */
    public abstract void evaluate(Context ctx);
    public void onRespawn(Context ctx) {}
}
