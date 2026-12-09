package game.story;

import game.entity.Player;
import game.ui.hud.DialogueBox;
import game.world.World;

/**
 * What a scene may act on: the house, the player and the box the lines are shown in.
 * COMPOSITION: a Stage HAS the World, the Player and the DialogueBox of the running game.  ENCAPSULATION: a scene only asks for them.
 */
public final class Stage {
    private final World world;
    private final Player player;
    private final DialogueBox box;

    public Stage(World world, Player player, DialogueBox box) {
        this.world = world; this.player = player; this.box = box;
    }

    public World world() { return world; }
    public Player player() { return player; }
    public DialogueBox box() { return box; }

    /** Shows a line of the script and every line that follows it. */
    public void say(String id) { box.show(Script.beat(id)); }
}
