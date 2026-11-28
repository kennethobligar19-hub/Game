package tuktok.world;

import tuktok.gfx.Assets;
import tuktok.model.GameState;

import java.awt.Graphics2D;
import java.util.function.Consumer;

/** A locked door that blocks the player (not Trauma) until the right key is used. */
public class Barrier extends Prop implements Interactive {
    private final int tiles;
    private final String keyId;
    private final Consumer<Context> onOpen;

    public Barrier(String sprite, double x, double y, int tiles, String keyId, Consumer<Context> onOpen) {
        super(sprite, x, y, 16);
        this.tiles = tiles; this.keyId = keyId; this.onOpen = onOpen;
        this.w = 16 * tiles;
    }
    @Override public boolean ghostPass() { return true; }
    @Override public String prompt() { return "Unlock (hold E)"; }
    @Override public boolean canInteract(GameState s) { return true; }
    @Override public void interact(Context ctx) {
        if (!ctx.state().hasItem(keyId)) { ctx.say("It is locked tight. I need a key."); return; }
        ctx.hold("Forcing the rusted lock...", 1.8, () -> {
            ctx.state().removeItem(keyId);
            ctx.state().set("chase_door_open");
            removed = true;
            ctx.audio().door();
            ctx.say("The rusted lock breaks. Something behind me is getting closer.");
            if (onOpen != null) onOpen.accept(ctx);
        });
    }
    @Override public void render(Graphics2D g) {
        for (int i = 0; i < tiles; i++) g.drawImage(Assets.img("door_locked"), (int) x + i * 16, (int) y, null);
    }
}
