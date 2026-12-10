package game.story.chase;

import game.entity.Player;
import game.media.Images;
import game.media.Sound;
import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.ui.fx.Pal;
import game.world.Room;
import game.world.World;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;

/**
 * The furniture that falls in the chase: a spot starts to fall when the MC comes near it, blinks a shadow on the floor, and lands
 * DROP_WARN s later, wherever the MC is by then. On the shadow it stuns it, on the MC it costs a heart (it breaks either way); on bare
 * floor it stays and blocks the way.
 * ENCAPSULATION: the state and timer of every spot are private. ABSTRACTION: the chase hears about the two hits through Impact.
 * POLYMORPHISM: Chase passes its own Impact (a stun, a heart); this class never knows how either is handled.
 * DSA: two parallel arrays indexed by the DROPS table (a small state machine per spot: READY, FALLING, LANDED, BROKEN, and a timer).
 */
final class FallingFurniture {
    /** What a landing thing hit. */
    interface Impact { void onShadow(); void onPlayer(); boolean roundRuns(); }

    /** Where furniture can fall: room, x, y, kind (0 = crate 16x16, 1 = chair 16x32). Each falls once a round, when the MC comes near. */
    static final Object[][] DROPS = {
        {LivingRoom.ID, 118, 62, 0}, {LivingRoom.ID, 230, 66, 0}, {LivingRoom.ID, 268, 126, 0},
        {Bathroom.ID, 56, 70, 0},
        {Kitchen.ID, 40, 100, 0}, {Kitchen.ID, 176, 100, 0},
        {FathersOffice.ID, 120, 96, 0}, {FathersOffice.ID, 60, 56, 1},
        {MCBedroom.ID, 120, 96, 0}, {MCBedroom.ID, 60, 88, 0},
    };
    private static final double DROP_NEAR = 40, DROP_WARN = 1.0, DROP_FALL = 0.25;
    private static final BufferedImage CRATE = Images.load("res/images/endgame/crate.png"), CHAIR = Images.load("res/images/endgame/chair.png");
    private static final int READY = 0, FALLING = 1, LANDED = 2, BROKEN = 3;   // a drop spot

    private final int[] state = new int[DROPS.length];
    private final double[] timer = new double[DROPS.length];

    /** The space a fallen thing takes on the floor: its bottom 10 px. */
    static Rectangle foot(Object[] d) {
        int h = (int) d[3] == 0 ? 16 : 32;
        return new Rectangle((int) d[1] + 1, (int) d[2] + h - 10, 14, 10);
    }

    /** A new round: nothing has fallen. */
    void reset() { Arrays.fill(state, READY); }

    /**
     * One tick. `shadowRoom` / `shadowBox` say where the shadow is (room null while it is coming through a door); the impact says the
     * round is still going (`impact.roundRuns()`: a hit that catches the MC ends it, and no more things land in that tick).
     */
    void update(double dt, Player p, World w, String shadowRoom, Rectangle shadowBox, Impact impact) {
        Room here = w.getCurrent();
        Rectangle pb = p.getBounds();
        for (int i = 0; i < DROPS.length; i++) {
            Rectangle f = foot(DROPS[i]);
            if (state[i] == READY && here.getId().equals(DROPS[i][0])
                    && Math.hypot(f.getCenterX() - pb.getCenterX(), f.getCenterY() - pb.getCenterY()) < DROP_NEAR) {
                state[i] = FALLING;
                timer[i] = 0;
            }
            if (state[i] != FALLING) continue;
            timer[i] += dt;
            if (timer[i] >= DROP_WARN) land(i, p, w, shadowRoom, shadowBox, impact);
            if (!impact.roundRuns()) return;
        }
    }

    private void land(int i, Player p, World w, String shadowRoom, Rectangle shadowBox, Impact impact) {
        String roomId = (String) DROPS[i][0];
        Room r = w.getRoom(roomId);
        Rectangle f = foot(DROPS[i]);
        boolean hereNow = w.getCurrent() == r;
        boolean onHim = hereNow && f.intersects(p.getBounds());
        boolean onShadow = roomId.equals(shadowRoom) && f.intersects(shadowBox);
        Sound.play("furniture_crash", hereNow ? 1 : 0.4);       // heard from the next room too, softer
        state[i] = onHim || onShadow ? BROKEN : LANDED;
        if (state[i] == LANDED) r.addTempSolid(f);
        if (onShadow) impact.onShadow();
        if (onHim) impact.onPlayer();
    }

    void draw(Graphics2D g, String roomId, int playerFeet, boolean front, double clock) {
        for (int i = 0; i < DROPS.length; i++) {
            Object[] d = DROPS[i];
            if (!roomId.equals(d[0]) || state[i] == READY || state[i] == BROKEN) continue;
            BufferedImage img = (int) d[3] == 0 ? CRATE : CHAIR;
            if (img == null) continue;
            int x = (int) d[1], y = (int) d[2];
            Rectangle f = foot(d);
            if (state[i] == LANDED) {
                if ((f.y + f.height > playerFeet) == front) g.drawImage(img, x, y, null);
                continue;
            }
            if (front) continue;
            if (((int) (clock * 8)) % 2 == 0) {                 // a blinking shadow where it will land (a checker, no transparency)
                g.setColor(Pal.DARK);
                for (int yy = f.y; yy < f.y + f.height; yy++)
                    for (int xx = f.x - 1; xx < f.x + f.width + 1; xx++) if ((xx + yy) % 2 == 0) g.fillRect(xx, yy, 1, 1);
            }
            double left = DROP_WARN - timer[i];                 // the last moment: it falls from above
            if (left < DROP_FALL) g.drawImage(img, x, y - (int) (left / DROP_FALL * 60), null);
        }
    }
}
