package tuktok.world;

import tuktok.model.GameState;

import java.util.function.Predicate;

/** A door that moves the player to another room; can be locked by any predicate over the game state. */
public class DoorWay extends Prop implements Interactive {
    private final String target;
    private final int tx, ty;
    private final Predicate<GameState> locked;
    private final String lockedMsg;

    public DoorWay(double x, double y, String target, int tx, int ty, Predicate<GameState> locked, String lockedMsg) {
        super("door", x, y, 0);
        this.target = target; this.tx = tx; this.ty = ty; this.locked = locked; this.lockedMsg = lockedMsg;
        sprite(s -> locked != null && locked.test(s) ? "door_locked" : "door");
    }
    /** The weathered, present-day door. */
    public DoorWay old() { sprite(s -> locked != null && locked.test(s) ? "door_locked" : "old_door"); return this; }
    @Override public String prompt() { return "Open door"; }
    @Override public boolean canInteract(GameState s) { return !hidden; }
    @Override public void interact(Context ctx) {
        if (locked != null && locked.test(ctx.state())) { ctx.say(lockedMsg); return; }
        ctx.audio().door();
        ctx.goTo(target, tx, ty);
    }
}
