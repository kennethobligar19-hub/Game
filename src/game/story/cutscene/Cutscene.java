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
    /** How much slower than written every shot plays: its hold, its fades and the cuts between rooms (1 = as written). */
    private static final double PACE = 1.2;
    private static final double FADE_PER_S = 1.2 / PACE;             // how fast the darkness moves to a shot's value
    private static final double FOCUS_PER_S = 0.6 / PACE;            // how fast the eyes blur or clear to a shot's value
    private static final double TAP = 0.17;                         // seconds between two taps on the phone
    private static final double BLEED = 1.8;                        // seconds for the blood to spread
    private static final int LIFT = 112;                            // how far up a line goes when it is shown high
    private static final double CUT = 0.26;                         // seconds a cut between rooms takes to go dark, and again to come back
    private static final double QUIET = 1.2;                        // seconds a game message stays up before an untilQuiet shot moves on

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
    private ChoiceBox choice;                                        // the answers now on screen, or null
    private int lastChoice = -1;                                     // the answer the player last picked (0 = the first), or -1
    private boolean cutting;                                         // going dark before the next shot shows another room
    private double cutT = -1;                                        // seconds into a cut between rooms, or -1
    private double quiet;                                            // seconds since the box was last still typing
    private double fadeRate = FADE_PER_S;                            // how fast the darkness moves now (per second)
    private boolean flashRed;                                        // the flash now fading is red
    private boolean voidOn;                                          // the room is gone: only the cast, in an endless dark
    private double engulfT = -1, engulfFor;                          // seconds the shadow has been pouring out (-1: none), and over how long
    private int engulfX, engulfY;                                    // where it pours out of (ROOM coordinates)
    private Actor spared;                                            // drawn over the shadow, untouched by it
    private Actor eyesOf;                                            // the red eyes are just behind this one
    private boolean eyesOpen;
    private double lids;                                             // 0 = the eyes shut .. 1 = wide open

    public Cutscene add(Shot s) { shots.add(s); return this; }
    /** How long the shot now playing lasts at the least, at the scene's pace. */
    private double hold() { return shot.hold * PACE; }
    /** About `seconds` of the soft taps of someone typing. */
    public Cutscene tapping(double seconds) { return tapping(seconds, -1); }
    /** The same, only if the last choice was `option` (-1 = whatever was chosen). */
    public Cutscene tapping(double seconds, int option) {
        for (double at = 0; at < seconds; at += TAP) add(new Shot(TAP).sound("prompt_tick").ifChose(option));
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
        if (cutT >= 0) {                                             // a cut between rooms: dark, the room changes, light again
            cutT += dt;
            if (cutting && cutT >= CUT) { cutting = false; if (!step(st)) return; }
            if (!cutting && cutT >= 2 * CUT) cutT = -1;
        }
        t += dt;
        quiet = st.box().typing() ? 0 : quiet + dt;
        reflectionTime += dt;
        pictureTime += dt;
        flash = Math.max(0, flash - dt * 2);
        if (fallen != null) bled += dt;
        if (shot.dark >= 0) {
            double step = fadeRate * dt;
            dark = dark < shot.dark ? Math.min(shot.dark, dark + step) : Math.max(shot.dark, dark - step);
        }
        if (shot.blur >= 0) {
            double step = FOCUS_PER_S * dt;
            blur = blur < shot.blur ? Math.min(shot.blur, blur + step) : Math.max(shot.blur, blur - step);
        }
        flickerLeft = Math.max(0, flickerLeft - dt);
        if (shadow >= 0) shadow += dt;
        if (broken >= 0) broken += dt;
        if (engulfT >= 0) engulfT += dt;
        lids = eyesOpen ? Math.min(1, lids + dt / EYES_OPEN) : Math.max(0, lids - dt / EYES_SHUT);
        zoom = followed == null ? 1 : Math.min(CLOSE, zoom + ZOOM_PER_S * dt);
        if (dark >= 1) things = null;
        for (Actor a : cast) {
            a.update();
            if (a.footDown()) Sound.play(shot.stumbling ? "step_stumble" : a.running() ? "step_run" : "step_wood", 0.5);
        }
        if (shot.fading != null) shot.fading.setRise(1 - t / Math.max(0.1, hold()));
        if (shot.rising != null) shot.rising.setRise(t / Math.max(0.1, hold()));
        if (shot.vanishing != null) shot.vanishing.setVanish(t / Math.max(0.1, hold()));
        if (shot.dissolving != null) shot.dissolving.setDissolve(t / Math.max(0.1, hold()));
        if (choice != null) {                                        // waiting for the player to pick
            int picked = choice.update(dt, in);
            if (picked >= 0) { lastChoice = picked; shot.line = shot.replies[picked]; st.say(shot.line); choice = null; }
            return;
        }
        if (shot.theEnd) {
            if (t >= 1 && in.tappedKey(KeyEvent.VK_ENTER)) restart = true;
            return;
        }
        if (shot.prompt != null) {
            if (t >= hold() && (in.tapAct() || in.clicked())) advance(st);
            return;
        }
        if (shot.line != null && (in.tapAct() || in.clicked())) st.box().skip();
        boolean walking = false;
        for (Shot.Walk w : shot.walks) walking |= w.actor.walking();
        boolean reading = shot.line != null && !st.box().idle() || shot.untilQuiet && quiet < QUIET;
        if (t >= hold() && !walking && !reading) advance(st);
    }

    /**
     * Goes to the next shot; false when there is none left (the scene is over). When the next shot shows another room, the screen
     * first dips to black for a moment and the room changes there, so the change is not a hard cut.
     */
    private boolean advance(Stage st) {
        if (cutting) return true;                                    // already going dark for the next room
        if (shot != null && dipsTo(shots.peek(), st)) { cutting = true; cutT = 0; return true; }
        return step(st);
    }

    /** True when `next` changes to another room while the room is in view (no full screen up, not already near black, no flash). */
    private boolean dipsTo(Shot next, Stage st) {
        if (next == null || next.roomId == null || next.flash > 0 || next.picture > Pictures.NONE) return false;
        if (picture != Pictures.NONE || reflection != MirrorMemory.OFF || dark >= 0.85) return false;
        Room now = room != null ? room : st.world().getCurrent();
        return st.world().getRoom(next.roomId) != now;
    }

    /** How far a cut between rooms has gone dark: 0 .. 1 at the change .. 0. */
    private double dip() {
        if (cutT < 0) return 0;
        double k = Math.max(0, Math.min(1, cutting ? cutT / CUT : 2 - cutT / CUT));
        return k * k * (3 - 2 * k);                                  // eased in and out
    }

    /** The real move to the next shot. */
    private boolean step(Stage st) {
        shot = shots.poll();
        while (shot != null && shot.ifChose >= 0 && shot.ifChose != lastChoice) shot = shots.poll();   // beats for the other answer
        t = 0;
        quiet = 0;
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
        if (shot.flash > 0) { flash = shot.flash; flashRed = shot.redFlash; }
        fadeRate = shot.darkOver > 0 && shot.dark >= 0 ? Math.max(0.01, Math.abs(shot.dark - dark) / (shot.darkOver * PACE)) : FADE_PER_S;
        if (shot.showPlayer) showPlayer = true;
        if (shot.hidePlayer) showPlayer = false;
        if (shot.playerFacing != null) st.player().face(shot.playerFacing);
        if (shot.turner != null) shot.turner.face(shot.turn);
        if (shot.pose != null) shot.pose.sit(shot.poseImage);
        for (Shot.Walk w : shot.walks) {
            if (w.straight) w.actor.stepTo(w.x, w.y);
            else if (w.creeping) w.actor.creepTo(current, w.x, w.y);
            else if (w.running) w.actor.runTo(current, w.x, w.y);
            else w.actor.walkTo(current, w.x, w.y);
        }
        if (shot.falling != null) { shot.falling.lieDown(); fallen = shot.falling; bled = 0; }
        if (shot.door != null) doorOpen = shot.door;
        if (shot.gun != null) gun = shot.gun;
        for (int i = 0; i < shot.sounds.size(); i++) Sound.play(shot.sounds.get(i), shot.volumes.get(i));
        if (shot.loops != null) loops = shot.loops;
        if (shot.flicker > 0) flickerLeft = shot.flicker;
        if (shot.hums) humming = shot.humming;
        if (shot.trembles) trembling = shot.trembling;
        if (shot.warps) warping = shot.warping;
        if (shot.doorShadow != null) { shadow = shot.doorShadow ? 0 : -1; shadowFor = Math.max(0.1, hold()); }
        if (shot.shatter != null) broken = shot.shatter ? 0 : -1;
        if (shot.follows) followed = shot.following;
        if (shot.reflect >= 0 && shot.reflect != reflection) { reflection = shot.reflect; reflectionTime = 0; }
        if (shot.line != null) st.say(shot.line);
        if (shot.fragment >= 0) fragment = shot.fragment;
        if (shot.options != null) choice = new ChoiceBox(shot.options);
        if (shot.engulfFor > 0) { engulfT = 0; engulfFor = shot.engulfFor * PACE; engulfX = shot.engulfX; engulfY = shot.engulfY; }
        if (shot.spares) spared = shot.spared;
        if (shot.voidOn != null) { voidOn = shot.voidOn; if (voidOn) { engulfT = -1; spared = null; } }   // the shadow has become the dark
        if (shot.showing != null) shot.showing.hide(false);
        if (shot.atPlayer != null) { shot.atPlayer.place(st.player().getX(), st.player().getY()); shot.atPlayer.face(st.player().facing()); }
        if (shot.eyesOpen != null) { eyesOf = shot.eyesOf; eyesOpen = shot.eyesOpen; }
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
    @Override public int darkness() { return blinkedOut() ? 255 : Fx.darkAlpha(Math.max(dark, dip())); }
    @Override public boolean inVoid() { return voidOn; }
    @Override public java.awt.Color flashColor() { return flashRed ? Pal.SHOT_FLASH : java.awt.Color.WHITE; }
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
    @Override public String prompt(Stage st) { return shot != null && shot.prompt != null && t >= hold() ? "[E] " + shot.prompt : null; }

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
            if (voidOn) drawVoid(g);
            drawEyes(g);                                             // behind everyone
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
            if (front && !voidOn) shown.drawFront(g, feet(a));
        }
        if (things != null && front) things.drawThings(g, st, mcFeet, true);                 // the ones in front of the MC
    }

    private static int feet(Actor a) { Rectangle b = a.getBounds(); return b.y + b.height; }

    @Override
    public void drawOver(Graphics2D g, Stage st) {
        if (engulfT >= 0) {                                          // the shadow pouring out, over everything but the one it spares
            drawEngulf(g);
            if (spared != null && cast.contains(spared)) spared.draw(g);
        }
        if (humming != null && cast.contains(humming)) drawNotes(g, humming);
        if (shot != null && shot.tuckFrom != null) drawTuck(g);
        Actor sparkling = shot == null ? null : shot.dissolving != null ? shot.dissolving : shot.sparkle ? shot.fading : null;
        if (sparkling == null) return;
        Rectangle b = sparkling.getBounds();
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
        double u = t / Math.max(0.1, hold());
        double move = Math.min(1, u / 0.5), shown = Math.min(1, Math.max(0, (1 - u) / 0.25));
        int x = (int) Math.round(shot.tuckFrom.x + (shot.tuckTo.x - shot.tuckFrom.x) * move);
        int y = (int) Math.round(shot.tuckFrom.y + (shot.tuckTo.y - shot.tuckFrom.y) * move);
        NightArt.bundle(g, x, y, shown);
    }

    private static final double EYES_OPEN = 0.9, EYES_SHUT = 0.55;  // seconds the eyes take to open, and to shut
    // the engulfing shadow is drawn over this much (ROOM coordinates), more than any room shows, so it reaches every edge
    private static final int MASS_X = -64, MASS_Y = -48, MASS_W = 448, MASS_H = 288;
    private BufferedImage massBuf;                                  // made the first time the shadow pours out
    private int[] massPx;

    /**
     * The shadow pouring out of (engulfX, engulfY): a ragged, writhing edge that spreads slowly at first, then faster, until it
     * covers everything. Like every shadow in the game it has no soft edge: each pixel is drawn or not (ordered dithering).
     * DSA: one pass over an int array (the coverage of each pixel from its distance and angle), then one drawImage.
     */
    private void drawEngulf(Graphics2D g) {
        if (massBuf == null) {
            massBuf = new BufferedImage(MASS_W, MASS_H, BufferedImage.TYPE_INT_ARGB);
            massPx = new int[MASS_W * MASS_H];
        }
        double p = Math.min(1, engulfT / Math.max(0.1, engulfFor));
        double reach = 380 * Math.pow(p, 1.7) + 3;                   // px from where it pours out
        int core = Pal.MASS.getRGB(), edge = Pal.MASS_EDGE.getRGB();
        for (int y = 0; y < MASS_H; y++) {
            int ry = y + MASS_Y;
            double dy = ry - engulfY;
            for (int x = 0; x < MASS_W; x++) {
                int rx = x + MASS_X;
                double dx = rx - engulfX, d = Math.sqrt(dx * dx + dy * dy), a = Math.atan2(dy, dx);
                double wobble = 1 + 0.2 * Math.sin(a * 5 + clock * 1.7) + 0.12 * Math.sin(a * 13 - clock * 2.6)
                        + 0.08 * Math.sin(d * 0.35 - clock * 3.1);           // tendrils reaching ahead of the mass
                double c = (reach * wobble - d) / 12;
                int v = 0;
                if (c * 16 > Fx.BAYER[ry & 3][rx & 3] + 0.5) v = c > 0.75 ? core : edge;
                massPx[y * MASS_W + x] = v;
            }
        }
        massBuf.setRGB(0, 0, MASS_W, MASS_H, massPx, 0, MASS_W);
        g.drawImage(massBuf, MASS_X, MASS_Y, null);
    }

    /** The endless dark around the MC: nothing but a few dim motes drifting slowly up, so it is not a flat black screen. */
    private void drawVoid(Graphics2D g) {
        if (!cast.isEmpty()) {                                       // a faint pool of dark light under the MC, so they stand out
            Rectangle b = cast.get(0).getBounds();
            int cx = b.x + b.width / 2, cy = b.y + b.height - 6;
            g.setColor(Pal.MOTE);
            for (int dy = -26; dy <= 10; dy++) {
                for (int dx = -26; dx <= 26; dx++) {
                    double e = Math.sqrt(dx * dx / 676.0 + dy * dy / (dy < 0 ? 676.0 : 100.0));
                    int px = cx + dx, py = cy + dy;
                    if ((1 - e) * 0.75 * 16 > Fx.BAYER[py & 3][px & 3] + 0.5) g.fillRect(px, py, 1, 1);
                }
            }
        }
        for (int i = 0; i < 44; i++) {
            int x = MASS_X + Math.floorMod(i * 7919 + i * i * 31, MASS_W);
            double rise = (clock * (3 + i % 4) + i * 37) % MASS_H;
            int y = MASS_Y + MASS_H - 1 - (int) rise;
            x += (int) Math.round(Math.sin(clock * 0.8 + i) * 2);
            boolean lit = i % 5 == 0 && Math.sin(clock * 2.3 + i) > 0.3;
            g.setColor(lit ? Pal.MOTE_LIT : Pal.MOTE);
            g.fillRect(x, y, 1, 1);
        }
    }

    /**
     * Blood red eyes just behind (above) `eyesOf`, too far apart for anything its size: mismatched slits that open and shut with
     * `lids`, a hot point in each when wide, and a dithered red haze around them that breathes.
     */
    private void drawEyes(Graphics2D g) {
        if (eyesOf == null || lids <= 0 || !cast.contains(eyesOf)) return;
        Rectangle b = eyesOf.getBounds();
        int cx = b.x + b.width / 2, ey = b.y + b.height - 42;       // a little above the MC's head
        double glow = lids * (0.7 + 0.3 * Math.sin(clock * 3.3));
        g.setColor(Pal.EYE_HAZE);
        for (int dy = -9; dy <= 9; dy++) {
            for (int dx = -24; dx <= 24; dx++) {
                double c = (1 - Math.sqrt(dx * dx / 576.0 + dy * dy / 81.0)) * 0.6 * glow;
                int px = cx + dx, py = ey + dy;
                if (c * 16 > Fx.BAYER[py & 3][px & 3] + 0.5) g.fillRect(px, py, 1, 1);
            }
        }
        eye(g, cx - 13, ey, 7, lids);                                // the left one wider ...
        eye(g, cx + 7, ey - 1, 5, lids);                             // ... the right one higher and narrower
    }

    private static void eye(Graphics2D g, int x, int y, int w, double open) {
        int h = (int) Math.round(3 * open);
        if (h <= 0) { g.setColor(Pal.EYE_DIM); g.fillRect(x + 1, y + 1, w - 2, 1); return; }   // a thin line as it shuts
        int top = y + 2 - h;
        g.setColor(Pal.EYE_DIM); g.fillRect(x, top, w, h);
        g.setColor(Pal.EYE); g.fillRect(x + 1, top, w - 2, Math.max(1, h - 1));
        if (h >= 3) { g.setColor(Pal.EYE_HOT); g.fillRect(x + w / 2, top + 1, 1, 1); }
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

    private static final double CROSS = 0.45;                        // seconds a full-screen image or mirror takes to fade in or out
    private int shownPicture = Pictures.NONE, shownReflection = MirrorMemory.OFF;
    private int oldPicture, oldReflection;
    private double shownPictureTime, shownReflectionTime, oldPictureTime, oldReflectionTime, crossFrom = -CROSS;

    /** Full-screen pictures and the mirror fade in and out instead of cutting abruptly. */
    @Override
    public void drawScreen(Graphics2D g) {
        boolean mirror = reflection != MirrorMemory.OFF, wasMirror = shownReflection != MirrorMemory.OFF;
        if (picture != shownPicture || mirror != wasMirror) {        // beats within the mirror are blended by MirrorMemory
            oldPicture = shownPicture;
            oldPictureTime = shownPictureTime;
            oldReflection = shownReflection;
            oldReflectionTime = shownReflectionTime;
            crossFrom = flash > 0 ? clock - CROSS : clock;            // a flash already hides the transition
        }
        shownPicture = picture;
        shownPictureTime = pictureTime;
        shownReflection = reflection;
        shownReflectionTime = reflectionTime;
        double k = (clock - crossFrom) / CROSS;
        if (k >= 1) {
            Pictures.draw(g, picture, pictureTime);
            MirrorMemory.draw(g, reflection, reflectionTime);
        } else {
            boolean toRoom = picture == Pictures.NONE && !mirror;
            layer(g, oldPicture, oldPictureTime, oldReflection, oldReflectionTime, toRoom ? 1 - k : 1);
            if (!toRoom) layer(g, picture, pictureTime, reflection, reflectionTime, k);
        }
        if (choice != null) choice.draw(g);
    }

    /** A full-screen layer, see-through by `alpha`; drawn at the window's resolution so text stays sharp. */
    private static void layer(Graphics2D g, int pic, double picTime, int beat, double beatTime, double alpha) {
        if (pic == Pictures.NONE && beat == MirrorMemory.OFF) return;
        double s = Math.max(1, g.getTransform().getScaleX());
        BufferedImage img = new BufferedImage((int) Math.ceil(Screen.VIEW_W * s), (int) Math.ceil(Screen.VIEW_H * s), BufferedImage.TYPE_INT_ARGB);
        Graphics2D b = img.createGraphics();
        b.setRenderingHints(g.getRenderingHints());
        b.scale(s, s);
        Pictures.draw(b, pic, picTime);
        MirrorMemory.draw(b, beat, beatTime);
        b.dispose();
        Graphics2D c = (Graphics2D) g.create();
        c.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) Math.max(0, Math.min(1, alpha))));
        c.drawImage(img, 0, 0, Screen.VIEW_W, Screen.VIEW_H, null);
        c.dispose();
    }
}
