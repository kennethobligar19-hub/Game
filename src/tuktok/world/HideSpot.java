package tuktok.world;

import tuktok.model.GameState;

/** A closet you can hide in during the chase. Each one works once: after Trauma gives up, it is spent. */
public class HideSpot extends Prop implements Interactive {
    public boolean used;

    public HideSpot(String sprite, double x, double y, double solidH) { super(sprite, x, y, solidH); }
    @Override public String prompt() { return tuktok.core.Text.get("prompt.hide"); }
    @Override public boolean canInteract(GameState s) { return !hidden && !used; }
    @Override public void interact(Context ctx) { ctx.hideIn(this); }
}
