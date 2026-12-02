package game;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * INHERITANCE: the HIDDEN ROOM is a Room (160x112, res/endgame/memory_room.png). It is not on the house's map: the chase ends
 * at a door that was never there, and that door crumbles away once the MC is inside. The 4th fragment lies on the floor, and
 * the photo frame on the table is where the four pieces go back together (puzzle/PicturePuzzle). Then a door appears in the
 * east wall: a one-way door to the boss room.
 * POLYMORPHISM: draw() adds the door crumbling behind him and the new door appearing.
 */
public class MemoryRoom extends Room {
    public static final String ID = "Hidden_Room";
    /** Where the player lands coming out of the chase. */
    public static final int ARRIVE_X = 14, ARRIVE_Y = 60;
    private static final BufferedImage DOOR_WEST = load("res/endgame/door_west.png");
    private static final BufferedImage DOOR_EAST = load("res/endgame/door_east.png");
    private static final double CRUMBLE = 0.9;              // seconds for a door to crumble away (or to appear)

    private double entryT = -99;                            // seconds since the player came in (-99: not yet)
    private double bossDoorT = -1;                          // seconds since the boss door appeared (-1: not yet)
    private Door bossDoor;

    public MemoryRoom() {
        super(ID, "???", "endgame/memory_room.png");
    }

    @Override
    public void setup() {
        addSolid(0, 0, 160, 32);                            // back wall
        addSolid(0, 32, 4, 80);                             // west wall (the door he came through is gone)
        addSolid(156, 32, 4, 80);                           // east wall
        addSolid(0, 108, 160, 4);                           // bottom
        addSolid(58, 58, 44, 14);                           // the table
        addHotspot(new Hotspot("photo_frame", "Photo frame", 58, 34, 44, 38));
        addHotspot(Hotspot.pickup("frag4_spot", "Piece of glass", 28, 78, 26, 24, "frag4", 32, 82));
    }

    @Override
    public String describe() {
        return "A room that was never in the house.";
    }

    /** The player has just come in: the door behind him starts to crumble a moment later. */
    public void enter() { entryT = -0.8; }

    public void tick(double dt) {
        if (entryT > -99) entryT += dt;
        if (bossDoorT >= 0) bossDoorT += dt;
    }

    public boolean bossDoorOpen() { return bossDoor != null; }

    /** The door to the boss room appears in the east wall. (landX, landY) is where the player lands in the boss room. */
    public void openBossDoor(int landX, int landY) {
        if (bossDoor != null) return;
        bossDoor = new Door(152, 48, 8, 32, Direction.EAST, TangledRoom.ID, landX, landY).oneWay();
        addDoorNow(bossDoor);
        bossDoorT = 0;
    }

    @Override
    public void draw(Graphics2D g) {
        super.draw(g);
        double gone = entryT <= 0 ? 0 : entryT / CRUMBLE;
        if (gone < 1) drawCrumbling(g, DOOR_WEST, 0, 48, gone);
        if (bossDoorT >= 0) drawCrumbling(g, DOOR_EAST, 152, 48, 1 - Math.min(1, bossDoorT / CRUMBLE));
    }

    /** A door drawn pixel by pixel, with the share `gone` (0..1) of its pixels missing in a scattered pattern. */
    private static void drawCrumbling(Graphics2D g, BufferedImage img, int x, int y, double gone) {
        if (img == null) return;
        for (int py = 0; py < img.getHeight(); py++) {
            for (int px = 0; px < img.getWidth(); px++) {
                int argb = img.getRGB(px, py);
                if ((argb >>> 24) == 0) continue;
                int order = ((px * 73 + py * 151) ^ (px * py * 31)) & 63;    // the order the pixels go in
                if (order < gone * 64) continue;
                g.setColor(new Color(argb));
                g.fillRect(x + px, y + py, 1, 1);
            }
        }
    }

    private static BufferedImage load(String file) {
        try { return ImageIO.read(new File(file)); } catch (Exception e) { return null; }
    }
}
