package tuktok.world;

import tuktok.model.GameState;
import tuktok.model.Items;

/** Furniture that hides an item. Optionally needs another item (a key) to open. */
public class Searchable extends Prop implements Interactive {
    private final String itemId, requires, foundText, emptyText, lockedText;

    public Searchable(String sprite, double x, double y, double solidH, String itemId, String requires,
                      String foundText, String emptyText, String lockedText) {
        super(sprite, x, y, solidH);
        this.itemId = itemId; this.requires = requires; this.foundText = foundText; this.emptyText = emptyText; this.lockedText = lockedText;
    }
    @Override public String prompt() { return tuktok.core.Text.get("prompt.search"); }
    /** A hiding place still matters while it holds something you have not found. */
    @Override public boolean isGoal(GameState s) { return itemId != null && !s.hasItem(itemId) && !s.has("used_" + itemId) && (requires == null || s.hasItem(requires)); }
    @Override public boolean canInteract(GameState s) { return !hidden; }
    @Override public void interact(Context ctx) {
        GameState s = ctx.state();
        if (itemId == null) { ctx.say(emptyText); return; }
        if (requires != null && !s.hasItem(requires)) { ctx.say(lockedText); return; }
        if (s.hasItem(itemId) || s.has("used_" + itemId)) { ctx.say(emptyText); return; }
        ctx.say(foundText);
        ctx.give(Items.get(itemId));
    }
}
