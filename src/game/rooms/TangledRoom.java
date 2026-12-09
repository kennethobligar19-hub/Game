package game.rooms;

import game.world.Room;

/**
 * INHERITANCE: the BOSS ROOM is a Room (320x192): every room of the house at once, torn up and mixed together
 * (res/images/endgame/tangled.png, made by src/tools/MakeEndgameArt.java). The boss fight itself is story/boss/BossFight.
 * The furniture in it gets its collision from its depth layer (tangled_over.txt): a solid at the foot of every piece.
 */
public class TangledRoom extends Room {
    public static final String ID = "Tangled_House";

    public TangledRoom() {
        super(ID, "???", "endgame/tangled.png");
    }

    @Override
    public void setup() {
        addSolid(0, 0, 320, 32);       // the wall band
        addSolid(0, 32, 4, 160);
        addSolid(316, 32, 4, 160);
        addSolid(0, 188, 320, 4);
        addSolidsFromOccluders(14);    // the bed, the sofa, the fallen bookshelf ...
    }

    @Override
    public String describe() {
        return "Every room at once, and none of them right.";
    }
}
