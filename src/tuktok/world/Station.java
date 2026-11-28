package tuktok.world;

import tuktok.model.GameState;
import tuktok.puzzle.Puzzle;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** A puzzle terminal: needs some items collected first, then opens a Puzzle overlay. */
public class Station extends Prop implements Interactive {
    private final String prompt, doneFlag, missingText, doneText;
    private final String[] requires;
    private final Supplier<Puzzle> factory;
    private final Consumer<Context> onSolved;

    public Station(String sprite, double x, double y, double solidH, String prompt, String doneFlag, String[] requires,
                   String missingText, String doneText, Supplier<Puzzle> factory, Consumer<Context> onSolved) {
        super(sprite, x, y, solidH);
        this.prompt = prompt; this.doneFlag = doneFlag; this.requires = requires; this.missingText = missingText;
        this.doneText = doneText; this.factory = factory; this.onSolved = onSolved;
    }
    @Override public String prompt() { return prompt; }
    /** A puzzle that is not solved yet still matters. */
    @Override public boolean isGoal(GameState s) { return !s.has(doneFlag); }
    @Override public boolean canInteract(GameState s) { return !hidden; }
    @Override public void interact(Context ctx) {
        GameState s = ctx.state();
        if (s.has(doneFlag)) { ctx.say(doneText); return; }
        int have = s.countItems(requires);
        if (have < requires.length) { ctx.say(missingText + " (" + have + "/" + requires.length + ")"); return; }
        ctx.openPuzzle(factory.get(), () -> { s.set(doneFlag); if (onSolved != null) onSolved.accept(ctx); });
    }
}
