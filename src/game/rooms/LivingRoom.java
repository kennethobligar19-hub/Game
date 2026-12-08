package game.rooms;

import game.entity.Remnant;
import game.puzzle.Fragments;
import game.world.Direction;
import game.world.Door;
import game.world.Hotspot;
import game.world.Room;
import game.world.ShadowDoor;

/**
 * INHERITANCE: LivingRoom is a Room (320x192, the hub). This is the PAST living room (the memory).
 * Collision rectangles come from Living_Room_layout_320x192.json.
 * PresentLivingRoom extends this class: same walls and furniture, different art, doors and things to use.
 */
public class LivingRoom extends Room {
    public static final String ID = "Living_Room";
    /** The kitchen puzzle's key unlocks the Father's Office. Set to false to leave the office open from the start. */
    public static final boolean LOCK_OFFICE = true;
    /** The item that drives the shadow off the kitchen and bathroom doors: the memory fragment from the bedroom's radio. */
    private static final String SHADOW_KEY = Fragments.ITEMS[Fragments.RADIO].id;
    private static final String SHADOW_HINT = "Shadow smothers the door. Something from the bedroom might drive it back.";

    public LivingRoom() {
        super(ID, "Living Room", "past/living_room.png");
    }

    /** For PresentLivingRoom: the same room with another id and picture. */
    protected LivingRoom(String id, String name, String imageFile) {
        super(id, name, imageFile);
    }

    /** The walls (gaps left where the doorways are) and the furniture. The same in the Present and the Past. */
    protected void addWallsAndFurniture() {
        // walls
        addSolid(0, 0, 320, 32);
        addSolid(0, 32, 4, 16);  addSolid(0, 80, 4, 32);  addSolid(0, 144, 4, 48);
        addSolid(316, 32, 4, 16); addSolid(316, 80, 4, 32); addSolid(316, 144, 4, 48);
        addSolid(0, 188, 144, 4); addSolid(176, 188, 144, 4);
        // furniture
        addSolid(8, 32, 32, 16);   addSolid(92, 32, 48, 16);  addSolid(148, 32, 16, 16);
        addSolid(172, 32, 32, 16); addSolid(284, 32, 32, 16); addSolid(262, 36, 16, 16);
        addSolid(28, 88, 32, 24);  addSolid(70, 108, 16, 16); addSolid(92, 100, 32, 24);
        addSolid(196, 100, 32, 24); addSolid(234, 108, 16, 16); addSolid(136, 108, 48, 24);
        addSolid(16, 148, 16, 8);  addSolid(32, 144, 32, 12); addSolid(64, 148, 16, 8);
        addSolid(136, 148, 48, 24); addSolid(268, 156, 32, 16); addSolid(64, 164, 16, 8);
        addSolid(296, 166, 16, 16);
        // the south exit (the front door) has no room behind it, so it stays shut
        addSolid(144, 188, 32, 4);
    }

    @Override
    public void setup() {
        addWallsAndFurniture();

        // four doors, one per room. The number pair is where the player appears when coming BACK here.
        // West wall -> rooms to the west (their doors are on THEIR east wall).
        addDoor(new Door(0, 48, 8, 32, Direction.WEST, MCBedroom.ID, 12, 59));
        // The kitchen and bathroom doors are smothered by a shadow (ShadowDoor). Both lift when the player uses the bedroom's memory
        // fragment (the radio's) on them. The bedroom door stays open.
        addDoor(new ShadowDoor(0, 112, 8, 32, Direction.WEST, Kitchen.ID, 12, 123, SHADOW_KEY, SHADOW_HINT));
        // East wall -> rooms to the east (their doors are on THEIR west wall).
        Door office = new Door(312, 48, 8, 32, Direction.EAST, FathersOffice.ID, 295, 59);
        if (LOCK_OFFICE) office.lockedWith("officekey", "Locked. It needs a key.");   // the kitchen puzzle's key opens it
        addDoor(office);
        addDoor(new ShadowDoor(312, 112, 8, 32, Direction.EAST, Bathroom.ID, 295, 123, SHADOW_KEY, SHADOW_HINT));
        // PUZZLE SPOTS
        addHotspot(new Hotspot("frontdoor", "Front door", 144, 178, 32, 14));
        // appears once the bathroom mirror has been used: the ID, left on the sofa
        addHotspot(Hotspot.pickup("id_spot", "ID", 136, 140, 48, 28, "w_id", 154, 149));

        // REMNANTS (the Past only: PresentLivingRoom has its own setup): the parents side by side on the sofa, facing the TV (the sofa hides the rest)
        addRemnant(new Remnant("mother_sofa", 144, 127, 150));
        addRemnant(new Remnant("father_sofa", 160, 127, 150));
    }

    @Override
    public String describe() {
        return "Lamps on, a newspaper left open. Someone was just here.";
    }
}
