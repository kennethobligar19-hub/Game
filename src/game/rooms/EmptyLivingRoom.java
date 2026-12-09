package game.rooms;

import game.ui.fx.Fx;
import game.ui.fx.Pal;
import game.world.Direction;
import game.world.Door;
import game.world.Hotspot;
import game.world.Room;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * INHERITANCE: the living room AFTER THAT NIGHT is a Room (320x192, res/images/endgame/empty_living.png, made by tools/MakeEndgameArt).
 * The chase ends, story/scenes/ThatNight shows the knock and the shot, and the MC is left here: everything is gone but the low table,
 * with the empty photo frame standing on it. The four doorways are locked. The 4th piece of glass lies by the front door; with
 * all four the photo is whole (puzzle/PicturePuzzle), and the front door opens: one way, to the boss room.
 * ENCAPSULATION: the front door is private; Session asks frontDoorOpen() and calls openFrontDoor().
 * POLYMORPHISM: draw() adds the light falling in through the open front door.
 */
public class EmptyLivingRoom extends Room {
    public static final String ID = "Empty_Living_Room";
    /** Where the MC wakes up after the shot: by the table. */
    public static final int ARRIVE_X = 154, ARRIVE_Y = 78;
    private static final Rectangle FRONT = new Rectangle(144, 186, 32, 6);     // the shut front door (a wall until the photo is whole)
    private static final double OPENING = 0.9;                                 // seconds for the light to come in

    private Door front;
    private double openT = -1;                                                 // seconds since the front door opened (-1: shut)

    public EmptyLivingRoom() {
        super(ID, "Living Room", "endgame/empty_living.png");
    }

    @Override
    public void setup() {
        addSolid(0, 0, 320, 32);                                               // the back wall
        addSolid(0, 32, 4, 160); addSolid(316, 32, 4, 160);                    // the side walls (the doorways are shut)
        addSolid(0, 188, 144, 4); addSolid(176, 188, 144, 4);                  // the bottom wall, but for the front door
        addTempSolid(FRONT);                                                   // the front door, shut
        addSolid(136, 108, 48, 24);                                            // the table
        for (int[] d : new int[][]{{0, 48}, {0, 112}, {312, 48}, {312, 112}}) addHotspot(new Hotspot("locked_door", "Locked door", d[0], d[1], 8, 32));
        addHotspot(new Hotspot("front_shut", "Front door", 144, 178, 32, 14));
        addHotspot(new Hotspot("photo_frame", "Photo frame", 136, 96, 48, 36));
        addHotspot(Hotspot.pickup("frag4_spot", "Piece of glass", 184, 166, 22, 20, "frag4", 190, 172));
    }

    @Override
    public String describe() {
        return "Everything is gone. Only the table is left, and the frame.";
    }

    public void tick(double dt) { if (openT >= 0) openT += dt; }

    public boolean frontDoorOpen() { return front != null; }

    /** The photo is whole: the front door opens, one way, to the boss room. (landX, landY) is where the MC lands there. */
    public void openFrontDoor(int landX, int landY) {
        if (front != null) return;
        clearTempSolids();
        front = new Door(FRONT.x, 184, FRONT.width, 8, Direction.SOUTH, TangledRoom.ID, landX, landY).oneWay();
        addDoorNow(front);
        removeHotspot("front_shut");
        openT = 0;
    }

    @Override
    public void draw(Graphics2D g) {
        super.draw(g);
        if (openT < 0) return;
        // cold light falls in through the open door: a dithered fan up into the room, brighter at the door
        double grow = Math.min(1, openT / OPENING);
        g.setColor(Pal.LIGHT);
        for (int y = 150; y < 192; y++) {
            double f = (y - 150) / 42.0, half = 16 + (1 - f) * 10;
            for (int x = (int) (160 - half); x < 160 + half; x++) {
                double level = 16 * grow * (0.15 + 0.35 * f) * (1 - Math.abs(x - 160) / half);
                if (level > Fx.BAYER[y & 3][x & 3]) g.fillRect(x, y, 1, 1);
            }
        }
    }
}
