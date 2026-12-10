package game.rooms;

import game.entity.Remnant;
import game.world.Direction;
import game.world.Door;
import game.world.Hotspot;
import game.world.Room;

/**
 * INHERITANCE: Kitchen is a Room (244x144, one east door).
 * Furniture collision is the lower part of each sprite in Kitchen_layout.json.
 */
public class Kitchen extends Room {
    public static final String ID = "Kitchen";
    /**
     * The four chairs round the table (north, south, west, east): x, y, w, h of each chair, then where the key lies on its seat.
     * After the argument the key falls onto the one nearest the MC (Session.dropKey); its pickup spot is "key_chair_" + index.
     */
    public static final int[][] CHAIRS = {
        {113, 62, 14, 18, 116, 75},
        {113, 104, 14, 30, 116, 116},
        {82, 86, 14, 32, 85, 98},
        {144, 86, 14, 32, 147, 98},
    };
    public static final String KEY_SPOT = "key_chair_";

    public Kitchen() {
        super(ID, "Kitchen", "present/kitchen.png");
    }

    @Override
    public void setup() {
        // walls (gap left where the door is)
        addSolids(new int[][]{
            {0, 0, 244, 32},
            {0, 32, 4, 112},
            {240, 32, 4, 64},
            {240, 128, 4, 16},
            {0, 140, 244, 4},
        });
        // furniture
        addSolids(new int[][]{
            {16, 32, 16, 16},
            {32, 32, 32, 16},
            {64, 32, 16, 16},
            {80, 32, 32, 16},
            {112, 32, 16, 16},
            {128, 32, 16, 16},
            {144, 32, 16, 16},
            {208, 32, 16, 16},
            {224, 32, 16, 16},
            {96, 88, 48, 24},
            {112, 78, 16, 16},
            {112, 120, 16, 16},
            {82, 102, 16, 16},
            {144, 102, 16, 16},
            {190, 58, 16, 10},
            {176, 76, 16, 10},
        });

        // east door -> Living Room. Arrive here at (220,107).
        addDoor(new Door(236, 96, 8, 32, Direction.EAST, LivingRoom.ID, 220, 107));
        // PUZZLE SPOTS (on objects already in the art): x, y, w, h of the object
        addHotspot(new Hotspot("dishes", "Dish drawer", 128, 34, 16, 14));
        addHotspot(new Hotspot("sink", "Sink", 32, 24, 32, 24));
        addHotspot(new Hotspot("vessels", "Kitchen table", 106, 80, 38, 14, 6, true).withShadow(95, 80, 52, 33));   // the shadow covers the whole table, legs and all
        // the three vessels of the water puzzle, standing on the table
        addProp("w_pitcher", 103, 81); addProp("w_mug", 121, 86); addProp("w_pot", 128, 84);

        // the office key, once it has fallen after the argument: one spot per chair, only the one it fell on is offered
        for (int i = 0; i < CHAIRS.length; i++) {
            int[] c = CHAIRS[i];
            addHotspot(Hotspot.pickup(KEY_SPOT + i, "Key", c[0], c[1], c[2], c[3], "w_key", c[4], c[5]));
        }

        // appears once the bathroom mirror has been used: the shoes, kicked off by the chair
        addHotspot(Hotspot.pickup("shoes_spot", "Shoes", 144, 100, 16, 18, "w_shoes", 146, 106));

        // REMNANTS: the mother standing at the stove, still, the father sitting at the table (the table hides his lap)
        addRemnant(new Remnant("mother_cook_0", 88, 25, 56));
        addRemnant(new Remnant("father_table", 112, 59, 95));
    }

    @Override
    public String describe() {
        return "Dishes by the sink, a kettle still warm. The house is lived in.";
    }
}
