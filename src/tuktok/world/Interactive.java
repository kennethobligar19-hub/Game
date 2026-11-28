package tuktok.world;

import tuktok.model.GameState;

/** Anything the player can use with the action key. Implemented by several unrelated Entity subclasses. */
public interface Interactive {
    String prompt();
    boolean canInteract(GameState s);
    void interact(Context ctx);
}
