package tuktok.world;

import tuktok.model.GameState;

import java.util.function.Consumer;
import java.util.function.Predicate;

/** A prop that runs arbitrary behaviour when examined (the behaviour is supplied by the level builder). */
public class Inspectable extends Prop implements Interactive {
    private final String prompt;
    private final Consumer<Context> action;
    private Predicate<GameState> enabled = s -> true;

    public Inspectable(String sprite, double x, double y, double solidH, String prompt, Consumer<Context> action) {
        super(sprite, x, y, solidH);
        this.prompt = prompt; this.action = action;
    }
    public Inspectable enabledWhen(Predicate<GameState> p) { enabled = p; return this; }
    @Override public String prompt() { return prompt; }
    @Override public boolean canInteract(GameState s) { return !hidden && enabled.test(s); }
    @Override public void interact(Context ctx) { action.accept(ctx); }
}
