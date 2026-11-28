package tuktok.world;

import tuktok.gfx.Assets;

/** A standing character such as Mother. Solid, so the player walks around her. */
public class Npc extends Actor {
    public Npc(String spriteSet, int tx, int ty, int facing) {
        super(0, 0, Assets.set(spriteSet));
        placeOnTile(tx, ty); dir = facing; solid = true;
    }
}
