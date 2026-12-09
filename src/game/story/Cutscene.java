package game.story;

import game.Sound;
import game.entity.Actor;
import game.ui.Input;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
import game.ui.hud.ChoiceBox;
import game.world.Room;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * A scene the player watches: a list of Shots played one after another. E or a click hurries the lines along.
 *
 * INHERITANCE: a Cutscene is a Scene.  COMPOSITION: HAS its Shots, the Actors on stage and, for a moment, a ChoiceBox.
 * DSA: the shots are a FIFO ArrayDeque; the people are drawn sorted by their feet (an insertion sort), each followed by the
 * furniture in front of it, so a table hides their legs.
 */
public class Cutscene extends Scene {
    private static final double FADE_PER_S = 1.2;                    // how fast the darkness moves to a shot's value
    private static final double STAND_FRAME = 0.45;
    private static final double TAP = 0.17;                         // seconds between two taps on the phone
    // res/images/story/mc_fall.png, 32x32 frames: row 0 = collapsing (4 frames, then lying), row 1 = standing up (6 frames);
    // row 1's first frame is the MC lying down (WakeArt draws that frame and the next one)
    private static final BufferedImage FALL = WakeArt.fallSheet();
    private static final int COLLAPSE_ROW = 0, STAND_ROW = 1, COLLAPSE_FRAMES = 4, STAND_FRAMES = 6;
    private static final double FALL_FRAME = 0.35;
    private static final double BLEED = 1.8;                        // seconds for the blood to spread

    private final ArrayDeque<Shot> shots = new ArrayDeque<>();
    private Shot shot;
    private double t, clock, dark, flash;
    private int picture = Pictures.NONE, dream, shake, fragment = -1;
    private double pictureTime;
    private Room room, current;                                      // room: the one the scene shows (null: the player's own)
    private final List<Room> remembered = new ArrayList<>();     // rooms showing the past, to put back at the end
    private List<Actor> cast = new ArrayList<>();
    private String music;
    private ChoiceBox choice;
    private LookAround things;                                       // drawn in the room until the screen is black, or null
    private Actor fallen;                                            // lying in their blood, or null
    private double bled;                                             // seconds since they fell
    private boolean showPlayer = true, done, restart, thenControls, doorOpen;
    private Scene next;

    Cutscene add(Shot s) { shots.add(s); return this; }
    /** About `seconds` of the soft taps of someone typing. */
    Cutscene tapping(double seconds) {
        for (double at = 0; at < seconds; at += TAP) add(new Shot(TAP).sound("prompt_tick"));
        return this;
    }
    Cutscene then(Scene s) { next = s; return this; }
    Cutscene withControlsAfter() { thenControls = true; return this; }
    /** Starts in the dark, with this picture up. */
    Cutscene startingDark(int pic) { dark = 1; picture = pic; return this; }
    /**
     * Carries straight on from the looking around: the room as dark as it had got, the things still there until it goes black,
     * and `mc` standing where the player stood.
     */
    Cutscene takingOver(LookAround look, double darkness, Actor mc) {
        things = look;
        dark = darkness;
        cast = new ArrayList<>(List.of(mc));
        showPlayer = false;
        return this;
    }

    @Override
    public void update(double dt, Stage st, Input in) {
        if (done) return;
        clock += dt;
        if (shot == null && !advance(st)) return;
        t += dt;
        pictureTime += dt;
        flash = Math.max(0, flash - dt * 2);
        if (fallen != null) bled += dt;
        if (shot.dark >= 0) {
            double step = FADE_PER_S * dt;
            dark = dark < shot.dark ? Math.min(shot.dark, dark + step) : Math.max(shot.dark, dark - step);
        }
        if (dark >= 1) things = null;
        for (Actor a : cast) {
            a.update();
            if (a.footDown()) Sound.play(shot.stumbling ? "step_stumble" : "step_wood", 0.5);
        }
        if (shot.fading != null) shot.fading.setRise(1 - t / Math.max(0.1, shot.hold));
        if (shot.rising != null) shot.rising.setRise(t / Math.max(0.1, shot.hold));
        if (shot.body == Shot.STAND_UP) st.player().setPose(frame(STAND_ROW, Math.min(STAND_FRAMES - 1, (int) (t / STAND_FRAME))));
        if (shot.body == Shot.COLLAPSE) st.player().setPose(frame(COLLAPSE_ROW, Math.min(COLLAPSE_FRAMES - 1, (int) (t / FALL_FRAME))));
        if (choice != null) {                                        // waiting for the player to pick
            int picked = choice.update(dt, in);
            if (picked >= 0) { st.say(shot.replies[picked]); shot.line = shot.replies[picked]; choice = null; }
            return;
        }
        if (shot.theEnd) {
            if (t >= 1 && in.tappedKey(KeyEvent.VK_ENTER)) restart = true;
            return;
        }
        if (shot.prompt != null) {
            if (t >= shot.hold && (in.tapAct() || in.clicked())) advance(st);
            return;
        }
        if (shot.line != null && (in.tapAct() || in.clicked())) st.box().skip();
        boolean walking = shot.walker != null && shot.walker.walking();
        boolean reading = shot.line != null && !st.box().idle();
        if (t >= shot.hold && !walking && !reading) advance(st);
    }

    /** Goes to the next shot; false when there is none left (the scene is over). */
    private boolean advance(Stage st) {
        if (shot != null && shot.body == Shot.STAND_UP) st.player().setPose(null);
        shot = shots.poll();
        t = 0;
        if (shot == null) {
            for (Room r : remembered) r.setMemory(false);
            st.player().setPose(null);
            done = true;
            return false;
        }
        if (shot.house != null) st.world().setPast(shot.house);
        if (shot.roomId != null) {
            room = st.world().getRoom(shot.roomId);
            room.setMemory(shot.memory);
            if (shot.memory) remembered.add(room);
        }
        current = room != null ? room : st.world().getCurrent();
        if (shot.picture >= 0 && shot.picture != picture) { picture = shot.picture; pictureTime = 0; }
        if (shot.cast != null) cast = shot.cast;
        if (shot.music != null) music = shot.music.isEmpty() ? null : shot.music;
        if (shot.dream >= 0) dream = shot.dream;
        shake = shot.shake;
        if (shot.flash > 0) flash = shot.flash;
        if (shot.showPlayer) showPlayer = true;
        if (shot.hidePlayer) showPlayer = false;
        if (shot.body == Shot.LIE) st.player().setPose(frame(STAND_ROW, 0));
        if (shot.body == Shot.COLLAPSE) st.player().setPose(frame(COLLAPSE_ROW, 0));
        if (shot.body == Shot.UPRIGHT) st.player().setPose(null);
        if (shot.turner != null) shot.turner.face(shot.turn);
        if (shot.pose != null) shot.pose.sit(shot.poseImage);
        if (shot.walker != null) shot.walker.walkTo(current, shot.walkX, shot.walkY);
        if (shot.falling != null) { shot.falling.lieDown(); fallen = shot.falling; bled = 0; }
        if (shot.door != null) doorOpen = shot.door;
        for (String s : shot.sounds) Sound.play(s);
        if (shot.line != null) st.say(shot.line);
        if (shot.options != null) choice = new ChoiceBox("", shot.options);
        if (shot.fragment >= 0) fragment = shot.fragment;
        return true;
    }

    private static BufferedImage frame(int row, int col) {
        if (FALL == null) return null;
        return FALL.getSubimage(col * 32, row * 32, 32, 32);
    }

    @Override public boolean done() { return done; }
    @Override public Scene next() { return next; }
    @Override public boolean thenControls() { return thenControls; }
    @Override public boolean restartWanted() { return restart; }
    @Override public int takeFragment() { int f = fragment; fragment = -1; return f; }
    @Override public Room room() { return room; }
    @Override public boolean showsPlayer() { return showPlayer; }
    @Override public int darkness() { return Fx.darkAlpha(dark); }
    @Override public int flash() { return (int) (Math.min(1, flash) * 255); }
    @Override public int shakeX() { return shake == 0 ? 0 : (((int) (clock * 30)) % 2 == 0 ? shake : -shake); }
    @Override public int shakeY() { return shake == 0 ? 0 : (((int) (clock * 23)) % 2 == 0 ? shake : -shake) / 2; }
    @Override public int dream() { return dream; }
    @Override public String music() { return music; }
    @Override public String prompt(Stage st) { return shot != null && shot.prompt != null && t >= shot.hold ? "[E] " + shot.prompt : null; }

    @Override
    public void drawThings(Graphics2D g, Stage st, int feetY, boolean front) {
        List<Actor> sorted = new ArrayList<>(cast);
        for (int i = 1; i < sorted.size(); i++) {                    // back to front
            Actor a = sorted.get(i);
            int at = i;
            while (at > 0 && feet(sorted.get(at - 1)) > feet(a)) { sorted.set(at, sorted.get(at - 1)); at--; }
            sorted.set(at, a);
        }
        Room shown = room != null ? room : st.world().getCurrent();
        if (!front) {                                                // on the floor, under everyone
            if (doorOpen) NightArt.doorway(g);
            if (fallen != null) NightArt.blood(g, fallen.getX(), fallen.getY(), Math.min(1, bled / BLEED));
        }
        // the things are sorted against whoever is the MC now: the player, or the figure walking in the player's place
        boolean standIn = !showPlayer && !cast.isEmpty();
        int mcFeet = standIn ? feet(cast.get(0)) : feetY;
        if (things != null && front == standIn) things.drawThings(g, st, mcFeet, false);     // the ones behind the MC
        for (Actor a : sorted) {
            boolean ahead = !showPlayer || feet(a) > feetY;
            if (ahead != front) continue;
            a.draw(g);
            if (front) shown.drawFront(g, feet(a));
        }
        if (things != null && front) things.drawThings(g, st, mcFeet, true);                 // the ones in front of the MC
    }

    private static int feet(Actor a) { Rectangle b = a.getBounds(); return b.y + b.height; }

    @Override
    public void drawOver(Graphics2D g, Stage st) {
        if (shot == null || !shot.sparkle || shot.fading == null) return;
        Rectangle b = shot.fading.getBounds();
        int cx = b.x + b.width / 2, base = b.y + b.height;
        for (int i = 0; i < 40; i++) {                               // points of light rising, each on its own clock
            double age = (clock * 0.7 + i * 0.137) % 1.0;
            if (t < i * 0.04) continue;
            int x = cx + (int) Math.round(Math.sin(i * 2.4 + clock * 2) * (4 + i % 7)), y = base - (int) (age * 48) - i % 9;
            g.setColor(i % 3 == 0 ? Pal.GOLD : Pal.LIGHT);
            g.fillRect(x, y, age < 0.5 ? 2 : 1, age < 0.5 ? 2 : 1);
        }
    }

    @Override
    public void drawScreen(Graphics2D g) {
        Pictures.draw(g, picture, pictureTime);
        if (choice != null) choice.draw(g);
    }
}
