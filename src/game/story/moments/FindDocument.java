package game.story.moments;

import game.entity.Player;
import game.media.Sound;
import game.rooms.FathersOffice;
import game.story.Part;
import game.story.Scene;
import game.story.Stage;
import game.story.StoryScenes;
import game.ui.Input;
import game.ui.fx.Fx;
import game.world.Direction;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * The part of the ending the player plays: back in the Present, the MC walks round Tatay's office to the picture on the wall,
 * where he hid the document, and takes it with E. Then StoryScenes.document follows from where the MC stands.
 *
 * INHERITANCE: a FindDocument is a Scene.  POLYMORPHISM: it is a scene the player walks in (playable).
 * ENCAPSULATION: whether the MC is near the picture, and where the document was taken from, are private.
 */
public final class FindDocument extends Scene {
    private static final int DOOR_X = 24, DOOR_Y = 107;                          // just inside the office door
    private static final int PICTURE_X = 160, PICTURE_Y = 14, PICTURE_W = 32;    // the picture on the wall, below the hint panel
    /** Where someone stands to reach behind it: Tatay hiding the document in the memory, the MC finding it now. */
    public static final int UNDER_X = 171, UNDER_Y = 46;
    private static final Rectangle IN_REACH = new Rectangle(154, 32, 44, 28);    // the floor under it

    private boolean arrived, near, done;
    private double dark = 1, clock;
    private int endX, endY;

    @Override
    public void update(double dt, Stage st, Input in) {
        if (done) return;
        Player p = st.player();
        if (!arrived) {                                              // the cutscene went black: come in by the door
            arrived = true;
            st.world().setPast(false);
            st.world().enterAt(FathersOffice.ID, p, DOOR_X, DOOR_Y);
            p.face(Direction.EAST);
        }
        clock += dt;
        dark = Math.max(0, dark - dt);
        int x = p.getX(), y = p.getY();
        p.step((in.right() ? 1 : 0) - (in.left() ? 1 : 0), (in.down() ? 1 : 0) - (in.up() ? 1 : 0), st.world().getCurrent());
        if ((p.getX() != x || p.getY() != y) && p.footDown()) Sound.play("step_wood");
        near = IN_REACH.intersects(p.getBounds());
        if (near && in.tapAct()) {
            done = true;
            endX = p.getX(); endY = p.getY();
        }
    }

    @Override public Part part() { return Part.DOCUMENT; }
    @Override public boolean playable() { return true; }
    @Override public boolean done() { return done; }
    @Override public Scene next() { return StoryScenes.document(endX, endY); }
    @Override public int darkness() { return Fx.darkAlpha(dark); }
    @Override public String music() { return "music/ending"; }
    @Override public String[] goal() { return new String[]{"Find what Tatay hid", "W A S D to walk, E to take"}; }
    @Override public String prompt(Stage st) { return near ? "[E] Take the document" : null; }

    /** A glint on the picture, and a marker over it once the MC is under it. */
    @Override
    public void drawOver(Graphics2D g, Stage st) {
        Fx.glint(g, PICTURE_X, PICTURE_Y, PICTURE_W, clock);
        if (near) LookAround.marker(g, PICTURE_X + PICTURE_W / 2, PICTURE_Y, clock);
    }
}
