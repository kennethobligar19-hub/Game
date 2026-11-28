package tuktok.world;

import tuktok.gfx.Assets;
import tuktok.model.GameState;
import tuktok.model.Item;
import tuktok.model.Items;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.function.Predicate;

/** An item lying in the open, with a gentle bob and glow so the player notices it. */
public class Pickup extends Entity implements Interactive {
    private final Item item;
    private final String line;
    private double t;
    private Predicate<GameState> showIf;
    private double holdSecs;
    private String holdLabel;

    public Pickup(String itemId, double cx, double cy, String line) {
        super(cx - 6, cy - 6, 12, 12);
        this.item = Items.get(itemId); this.line = line;
    }
    public Pickup showIf(Predicate<GameState> p) { showIf = p; return this; }
    /** The item is stuck fast: it must be worked loose by holding E. */
    public Pickup hold(double seconds, String label) { holdSecs = seconds; holdLabel = label; return this; }
    @Override public void refresh(GameState s) { if (showIf != null) hidden = !showIf.test(s); }
    @Override public void update(double dt, Room room) { t += dt; }
    @Override public String prompt() { return holdSecs > 0 ? tuktok.core.Text.get("prompt.pry") : tuktok.core.Text.get("prompt.take"); }
    @Override public boolean canInteract(GameState s) { return !hidden; }
    @Override public void interact(Context ctx) {
        if (holdSecs > 0) { ctx.hold(holdLabel, holdSecs, () -> collect(ctx)); return; }
        collect(ctx);
    }
    private void collect(Context ctx) {
        removed = true;
        ctx.state().set("got_" + item.id());
        if (line != null) ctx.say(line);
        ctx.give(item);
    }
    @Override public void render(Graphics2D g) {
        double bob = Math.sin(t * 3) * 1.5;
        g.setColor(new Color(255, 230, 160, 40 + (int) (20 * Math.sin(t * 4))));
        g.fillOval((int) x - 4, (int) y - 4, 20, 20);
        g.setColor(new Color(0, 0, 0, 80)); g.fillOval((int) x + 1, (int) y + 10, 10, 3);
        g.drawImage(Assets.img(item.icon()), (int) x, (int) (y + bob), null);
        if ((int) (t * 3) % 4 == 0) { g.setColor(Color.WHITE); g.fillRect((int) x + 9, (int) (y - 2 + bob), 1, 1); }
    }
}
