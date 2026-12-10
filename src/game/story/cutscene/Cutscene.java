package game.story.cutscene;

import game.entity.Actor;
import game.media.Sound;
import game.story.Part;
import game.story.Scene;
import game.story.Stage;
import game.story.art.Figures;
import game.story.art.NightArt;
import game.story.moments.LookAround;
import game.ui.Input;
import game.ui.Screen;
import game.ui.fx.Fx;
import game.ui.fx.Pal;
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
 * INHERITANCE: a Cutscene is a Scene.  COMPOSITION: HAS its Shots and the Actors on stage.
 * DSA: the shots are a FIFO ArrayDeque; the people are drawn sorted by their feet (an insertion sort), each followed by the
 * furniture in front of it, so a table hides their legs.
 */
public class Cutscene extends Scene {
    private static final double FADE_PER_S = 1.2;                    // how fast the darkness moves to a shot's value
    private static final double FOCUS_PER_S = 0.6;                   // how fast the eyes blur or clear to a shot's value
    private static final double TAP = 0.17;                         // seconds between two taps on the phone
    private static final double BLEED = 1.8;                        // seconds for the blood to spread
    private static final int LIFT = 112;                            // how far up a line goes when it is shown high

    private final ArrayDeque<Shot> shots = new ArrayDeque<>();
    private Shot shot;
    private double t, clock, dark, flash;
    private int picture = Pictures.NONE, dream, shake, fragment = -1;
    private double pictureTime;
    private Room room, current;                                      // room: the one the scene shows (null: the player's own)
    private final List<Room> remembered = new ArrayList<>();     // rooms showing the past, to put back at the end
    private List<Actor> cast = new ArrayList<>();
    private String music;
    private LookAround things;                                       // drawn in the room until the screen is black, or null
    private Actor fallen;                                            // lying in their blood, or null
    private double bled;                                             // seconds since they fell
    private java.awt.Point gun;                                      // a gun lying on the floor, or null
    private boolean showPlayer = true, done, restart, thenControls, doorOpen;
    private double blur, flickerLeft;                                // the eyes: how blurred (0..1), and how long they keep blinking out
    private String[] loops = {};                                     // the looping sounds asked for by the shots
    private Actor humming, trembling, warping;                                // notes float up from one; the other shakes where they are
    private double shadow = -1, shadowFor;                           // seconds the doorway's shadow has been falling (-1: none), and over how long
    private double broken = -1;                                      // seconds since the picture was struck (-1: it is whole)
    private Actor followed;                                          // who the camera is on, or null
    private double zoom = 1;
    private static final double CLOSE = 2, ZOOM_PER_S = 1.4;         // how near the camera gets, and how fast
    private int reflection = MirrorMemory.OFF;                       // what the bathroom mirror shows, filling the screen
    private double reflectionTime;
    private Scene next;
    private Part part = Part.HOUSE;                                  // a memory in the house, unless StoryScenes says

    public Cutscene add(Shot s) { shots.add(s); return this; }
    /** About `seconds` of the soft taps of someone typing. */
    public Cutscene tapping(double seconds) {
        for (double at = 0; at < seconds; at += TAP) add(new Shot(TAP).sound("prompt_tick"));
        return this;
    }
    public Cutscene part(Part p) { part = p; return this; }
    public Cutscene then(Scene s) { next = s; return this; }
    public Cutscene withControlsAfter() { thenControls = true; return this; }
    /** Starts in the dark, with this picture up. */
    public Cutscene startingDark(int pic) { dark = 1; picture = pic; return this; }
    /**
     * Carries straight on from the looking around: the room as dark as it had got, the things still there until it goes black,
     * and `mc` standing where the player stood.
     */
    public Cutscene takingOver(LookAround look, double darkness, Actor mc) {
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
        reflectionTime += dt;
        pictureTime += dt;
        flash = Math.max(0, flash - dt * 2);
        if (fallen != null) bled += dt;
        if (shot.dark >= 0) {
            double step = FADE_PER_S * dt;
            dark = dark < shot.dark ? Math.min(shot.dark, dark + step) : Math.max(shot.dark, dark - step);
        }
        if (shot.blur >= 0) {
            double step = FOCUS_PER_S * dt;
            blur = blur < shot.blur ? Math.min(shot.blur, blur + step) : Math.max(shot.blur, blur - step);
        }
        flickerLeft = Math.max(0, flickerLeft - dt);
        if (shadow >= 0) shadow += dt;
        if (broken >= 0) broken += dt;
        zoom = followed == null ? 1 : Math.min(CLOSE, zoom + ZOOM_PER_S * dt);
        if (dark >= 1) things = null;
        for (Actor a : cast) {
            a.update();
            if (a.footDown()) Sound.play(shot.stumbling ? "step_stumble" : "step_wood", 0.5);
        }
        if (shot.fading != null) shot.fading.setRise(1 - t / Math.max(0.1, shot.hold));
        if (shot.rising != null) shot.rising.setRise(t / Math.max(0.1, shot.hold));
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
        shot = shots.poll();
        t = 0;
        if (shot == null) {
            for (Room r : remembered) r.setMemory(false);
            loops = new String[0];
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
        if (shot.playerFacing != null) st.player().face(shot.playerFacing);
        if (shot.turner != null) shot.turner.face(shot.turn);
        if (shot.pose != null) shot.pose.sit(shot.poseImage);
        if (shot.walker != null) shot.walker.walkTo(current, shot.walkX, shot.walkY);
        if (shot.falling != null) { shot.falling.lieDown(); fallen = shot.falling; bled = 0; }
        if (shot.door != null) doorOpen = shot.door;
        if (shot.gun != null) gun = shot.gun;
        for (int i = 0; i < shot.sounds.size(); i++) Sound.play(shot.sounds.get(i), shot.volumes.get(i));
        if (shot.loops != null) loops = shot.loops;
        if (shot.flicker > 0) flickerLeft = shot.flicker;
        if (shot.hums) humming = shot.humming;
        if (shot.trembles) trembling = shot.trembling;
        if (shot.warps) warping = shot.warping;
        if (shot.doorShadow != null) { shadow = shot.doorShadow ? 0 : -1; shadowFor = Math.max(0.1, shot.hold); }
        if (shot.shatter != null) broken = shot.shatter ? 0 : -1;
        if (shot.follows) followed = shot.following;
        if (shot.reflect >= 0 && shot.reflect != reflection) { reflection = shot.reflect; reflectionTime = 0; }
        if (shot.line != null) st.say(shot.line);
        if (shot.fragment >= 0) fragment = shot.fragment;
        return true;
    }

    @Override public boolean done() { return done; }
    @Override public Part part() { return part; }
    @Override public Scene next() { return next; }
    @Override public boolean thenControls() { return thenControls; }
    @Override public boolean restartWanted() { return restart; }
    @Override public int takeFragment() { int f = fragment; fragment = -1; return f; }
    @Override public Room room() { return room; }
    @Override public boolean showsPlayer() { return showPlayer; }
    @Override public int darkness() { return blinkedOut() ? 255 : Fx.darkAlpha(dark); }
    @Override public double blur() { return blur; }
    @Override public double shatter() { return broken; }
    @Override public double zoom() { return zoom; }
    /** The middle of whoever is followed: their bounds are at the feet, so a little above those. */
    @Override public java.awt.Point focus() {
        if (followed == null) return null;
        Rectangle b = followed.getBounds();
        return new java.awt.Point(b.x + b.width / 2, b.y - 6);
    }
    @Override public void loops(Stage st) { for (String l : loops) Sound.loop(l); }

    /**
     * While the eyes flicker the picture cuts to black now and then, in short uneven bursts, more often at first.
     * DSA: a fixed 20-per-second clock hashed to a number 0..9 (a cheap repeatable "random"), compared with how much flicker is left.
     */
    private boolean blinkedOut() {
        if (flickerLeft <= 0) return false;
        int tick = (int) (clock * 20);
        int roll = Math.floorMod(tick * 7919 + (tick >> 2) * 104729, 10);
        return roll < 2 + (int) Math.round(3 * Math.min(1, flickerLeft));
    }
    @Override public int flash() { return (int) (Math.min(1, flash) * 255); }
    @Override public int shakeX() { return shake == 0 ? 0 : (((int) (clock * 30)) % 2 == 0 ? shake : -shake); }
    @Override public int shakeY() { return shake == 0 ? 0 : (((int) (clock * 23)) % 2 == 0 ? shake : -shake) / 2; }
    @Override public int dream() { return dream; }
    @Override public String music() { return music; }
    @Override public int lineLift() { return shot != null && shot.lineHigh ? LIFT : 0; }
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
            if (shadow >= 0) NightArt.doorShadow(g, Math.min(1, shadow / shadowFor));
            if (fallen != null) NightArt.blood(g, fallen.getX(), fallen.getY(), Math.min(1, bled / BLEED));
            if (gun != null) NightArt.gun(g, gun.x, gun.y);
        }
        // the things are sorted against whoever is the MC now: the player, or the figure walking in the player's place
        boolean standIn = !showPlayer && !cast.isEmpty();
        int mcFeet = standIn ? feet(cast.get(0)) : feetY;
        if (things != null && front == standIn) things.drawThings(g, st, mcFeet, false);     // the ones behind the MC
        for (Actor a : sorted) {
            boolean ahead = !showPlayer || feet(a) > feetY;
            if (ahead != front) continue;
            int jitter = a == trembling ? (((int) (clock * 14)) % 3 == 0 ? 1 : 0) - (((int) (clock * 9)) % 4 == 0 ? 1 : 0) : 0;
            g.translate(jitter, 0);
            if (a == warping) drawWarped(g, a); else a.draw(g);
            g.translate(-jitter, 0);
            if (front) shown.drawFront(g, feet(a));
        }
        if (things != null && front) things.drawThings(g, st, mcFeet, true);                 // the ones in front of the MC
    }

    private static int feet(Actor a) { Rectangle b = a.getBounds(); return b.y + b.height; }

    @Override
    public void drawOver(Graphics2D g, Stage st) {
        if (humming != null && cast.contains(humming)) drawNotes(g, humming);
        if (shot != null && shot.tuckFrom != null) drawTuck(g);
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

    /** The thing being slipped into a pocket: it travels for the first half of the shot, rests, then slides out of sight. */
    private void drawTuck(Graphics2D g) {
        double u = t / Math.max(0.1, shot.hold);
        double move = Math.min(1, u / 0.5), shown = Math.min(1, Math.max(0, (1 - u) / 0.25));
        int x = (int) Math.round(shot.tuckFrom.x + (shot.tuckTo.x - shot.tuckFrom.x) * move);
        int y = (int) Math.round(shot.tuckFrom.y + (shot.tuckTo.y - shot.tuckFrom.y) * move);
        NightArt.bundle(g, x, y, shown);
    }

    private static final int WARP_BOX = 48;                         // room around a figure for its rows to slide
    private final BufferedImage warpBuf = new BufferedImage(WARP_BOX, WARP_BOX, BufferedImage.TYPE_INT_ARGB);

    /**
     * Someone only half remembered: drawn into a small picture first, sunk toward the dark (the face is lost), then put on screen
     * row by row, each row slid sideways on a slow wave, with now and then a band torn further, and the whole figure wavering in and out.
     * DSA: one pass over the pixels to tint, then one draw per row with a sine offset.
     */
    private void drawWarped(Graphics2D g, Actor a) {
        Rectangle b = a.getBounds();
        int left = b.x + b.width / 2 - WARP_BOX / 2, top = b.y + b.height + 2 - WARP_BOX;
        Graphics2D wg = warpBuf.createGraphics();
        wg.setComposite(java.awt.AlphaComposite.Clear);
        wg.fillRect(0, 0, WARP_BOX, WARP_BOX);
        wg.setComposite(java.awt.AlphaComposite.SrcOver);
        wg.translate(-left, -top);
        a.draw(wg);
        wg.dispose();
        int dr = Figures.DARK.getRed(), dg = Figures.DARK.getGreen(), db = Figures.DARK.getBlue();
        double fade = 0.72 + 0.18 * Math.sin(clock * 3.1) + 0.1 * Math.sin(clock * 7.3);
        for (int y = 0; y < WARP_BOX; y++) {
            for (int x = 0; x < WARP_BOX; x++) {
                int argb = warpBuf.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                int r = (argb >> 16) & 255, gr = (argb >> 8) & 255, bl = argb & 255;
                int grey = (r + gr + bl) / 3;                                  // the colour drains out, then sinks toward the dark
                r = (int) (dr + (grey * 0.55 + r * 0.45 - dr) * 0.45);
                gr = (int) (dg + (grey * 0.55 + gr * 0.45 - dg) * 0.45);
                bl = (int) (db + (grey * 0.55 + bl * 0.45 - db) * 0.45 + 10);
                warpBuf.setRGB(x, y, (int) (255 * fade) << 24 | r << 16 | gr << 8 | bl);
            }
        }
        int tear = ((int) (clock * 1.3)) % 3 == 0 ? (int) (clock * 37) % 24 + 14 : -1;   // a band torn sideways, now and then
        for (int y = 0; y < WARP_BOX; y++) {
            int dx = (int) Math.round(Math.sin(clock * 4.0 + y * 0.45) * 1.6);
            if (tear >= 0 && y >= tear && y < tear + 4) dx += 3;
            g.drawImage(warpBuf, left + dx, top + y, left + dx + WARP_BOX, top + y + 1, 0, y, WARP_BOX, y + 1, null);
        }
    }

    /** A small note (a head and a stem), 3 wide and 5 high. */
    private static final String[] NOTE = {"..#", "..#", "..#", "###", "##."};

    /** Notes drift up from the head of someone humming, one every half second, fading as they go. */
    private void drawNotes(Graphics2D g, Actor who) {
        Rectangle b = who.getBounds();
        int cx = b.x + b.width / 2, top = b.y + b.height - 30;
        for (int i = 0; i < 4; i++) {
            double age = (clock * 0.5 + i * 0.25) % 1.0;             // 0 just sung .. 1 gone
            int x = cx - 6 - (int) Math.round(age * 10 + Math.sin(clock * 2 + i) * 2), y = top - (int) Math.round(age * 16);
            int alpha = (int) (200 * (1 - age));
            g.setColor(new java.awt.Color(Pal.LIGHT.getRed(), Pal.LIGHT.getGreen(), Pal.LIGHT.getBlue(), alpha));
            for (int r = 0; r < NOTE.length; r++) for (int c = 0; c < 3; c++) if (NOTE[r].charAt(c) == '#') g.fillRect(x + c, y + r, 1, 1);
        }
    }

    private static final double CROSS = 0.45;                        // seconds the mirror takes to fade in or out
    private int shownReflection = MirrorMemory.OFF, oldReflection;   // the beat last drawn, and the one being left
    private double shownReflectionTime, oldReflectionTime, crossFrom = -CROSS;

    /** The mirror does not cut in or out: it is cross-faded with the room. */
    @Override
    public void drawScreen(Graphics2D g) {
        Pictures.draw(g, picture, pictureTime);
        boolean mirror = reflection != MirrorMemory.OFF;
        if (mirror != (shownReflection != MirrorMemory.OFF)) {       // beats within the mirror are blended by MirrorMemory
            oldReflection = shownReflection;
            oldReflectionTime = shownReflectionTime;
            crossFrom = clock;
        }
        shownReflection = reflection;
        shownReflectionTime = reflectionTime;
        double k = (clock - crossFrom) / CROSS;
        if (k >= 1) MirrorMemory.draw(g, reflection, reflectionTime);
        else if (mirror) layer(g, reflection, reflectionTime, k);
        else layer(g, oldReflection, oldReflectionTime, 1 - k);
    }

    /** The mirror, see-through by `alpha`; drawn at the window's own resolution so the writing stays sharp. */
    private static void layer(Graphics2D g, int beat, double beatTime, double alpha) {
        double s = Math.max(1, g.getTransform().getScaleX());
        BufferedImage img = new BufferedImage((int) Math.ceil(Screen.VIEW_W * s), (int) Math.ceil(Screen.VIEW_H * s), BufferedImage.TYPE_INT_ARGB);
        Graphics2D b = img.createGraphics();
        b.setRenderingHints(g.getRenderingHints());
        b.scale(s, s);
        MirrorMemory.draw(b, beat, beatTime);
        b.dispose();
        Graphics2D c = (Graphics2D) g.create();
        c.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) Math.max(0, Math.min(1, alpha))));
        c.drawImage(img, 0, 0, Screen.VIEW_W, Screen.VIEW_H, null);
        c.dispose();
    }
}
