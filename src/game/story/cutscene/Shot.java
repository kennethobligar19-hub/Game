package game.story.cutscene;

import game.entity.Actor;
import game.world.Direction;
import java.util.ArrayList;
import java.util.List;

/**
 * One moment of a cutscene, written as a chain: new Shot(2).sound("gunshot").picture(Pictures.BLACK).
 * It lasts at least `hold` seconds, and as long as its line is being read and its walkers are still walking. Whatever a shot does
 * not mention (the picture, the room, the people, the darkness, the music) stays as the shot before left it.
 * ENCAPSULATION: only the story package reads or writes it; a Cutscene plays it.
 */
public final class Shot {
    final double hold;
    final List<String> sounds = new ArrayList<>();
    final List<Double> volumes = new ArrayList<>();   // one per sound, 0..1
    String[] loops;                    // the looping sounds from now on (none = silence); null = unchanged
    String line;                       // the script ID shown as the shot starts
    boolean lineHigh;                  // ... near the top of the screen, so it hides nothing at the bottom
    String prompt;                     // waits for E, with this word on screen
    String music;                      // "" = silence, null = unchanged
    int picture = -1;                  // a Pictures id, or -1 = unchanged
    double dark = -1;                  // the darkness this shot fades to, 0..1, or -1 = unchanged
    int dream = -1, shake = 0;
    double flash = 0;                  // a white flash as it starts, 0..1
    double blur = -1;                  // how blurred the eyes are, 0..1, eased to over the shot; -1 = unchanged
    double flicker = 0;                // for this many seconds the picture keeps cutting to black, as eyes that cannot stay open
    String roomId;                     // the room shown from now on
    boolean memory;                    // ... as a memory of it (tidy, in full colour)
    Boolean house;                     // the whole house is in the Past (true) or the Present (false) from now on; null = unchanged
    List<Actor> cast;                  // the people in the room from now on
    static final class Walk {
        final Actor actor;
        final int x, y;
        final boolean running, creeping, straight;
        Walk(Actor actor, int x, int y, boolean running, boolean creeping, boolean straight) {
            this.actor = actor; this.x = x; this.y = y;
            this.running = running; this.creeping = creeping; this.straight = straight;
        }
    }
    final List<Walk> walks = new ArrayList<>();
    boolean stumbling;                 // the walkers' steps drag
    Actor turner; Direction turn;
    Actor pose; java.awt.image.BufferedImage poseImage;
    Actor fading;                      // sinks away over the shot, in a shower of light
    boolean sparkle;                   // ... with the light
    Actor rising;                      // comes up out of the floor over the shot
    Actor falling;                     // drops where they stand as the shot starts, and the blood spreads under them
    Actor humming;                     // music notes float up from them from now on (null with hums = nobody)
    boolean hums;
    Actor warping;                     // seen through a bad memory: dark, smeared, its rows sliding (null with warps = nobody)
    boolean warps;
    Actor trembling;                   // shakes on the spot from now on (null with trembles = nobody)
    boolean trembles;
    Boolean doorShadow;                // a shadow falls across the bedroom doorway over the shot (true) or is gone (false); null = unchanged
    Actor following;                   // the camera moves in on them and goes where they go (null with follows = the whole room again)
    boolean follows;
    Boolean shatter;                   // the picture is struck and breaks like a mirror (true), or is whole again (false); null = unchanged
    int reflect = -1;                  // a MirrorMemory beat filling the screen (MirrorMemory.OFF = the mirror is gone), or -1 = unchanged
    Boolean door;                      // the front door stands open (true) or is shut again (false); null = unchanged
    java.awt.Point gun;                // a gun is left lying on the floor here from now on; null = unchanged
    java.awt.Point tuckFrom, tuckTo;   // over the shot something small is taken from one place and slipped away at the other
    boolean showPlayer, hidePlayer;
    Direction playerFacing;            // the way the player turns as this shot starts, or null
    int fragment = -1;
    boolean theEnd;                    // the last shot: waits for ENTER, then the game starts again
    String[] options, replies;         // a choice: what the answers say, and the line each leads to
    int ifChose = -1;                  // played only if the last choice was this option (0 = the first); -1 = always
    double darkOver = -1;              // the darkness reaches `dark` over this many seconds (a slow fade), or -1 = the usual pace
    boolean redFlash;                  // the flash as it starts is red, not white
    Boolean voidOn;                    // the room drops away and only the cast is seen, in an endless dark (true), or it is back (false); null = unchanged
    double engulfFor = -1;             // a shadow pours out of (engulfX, engulfY) and covers the screen over this many seconds; -1 = none started
    int engulfX, engulfY;
    Actor spared; boolean spares;      // drawn over the engulfing shadow, untouched by it (null with spares = nobody)
    Actor eyesOf; Boolean eyesOpen;    // red eyes open (true) or close (false) just behind this actor; null = unchanged
    Actor showing;                     // was hidden, and is seen from this shot on
    Actor vanishing;                   // turns see-through and fades away where they stand, over the shot
    Actor dissolving;                  // comes apart pixel by pixel over the shot, in a shower of light
    Actor atPlayer;                    // stands where the player is standing as the shot starts, facing the same way
    boolean untilQuiet;                // the shot also lasts until a game message in the box (a fragment landing) is written out

    public Shot(double hold) { this.hold = hold; }

    /** Like walk, but slow and cautious: a step every third tick. */
    public Shot creep(Actor a, int x, int y) { walks.add(new Walk(a, x, y, false, true, false)); return this; }
    /** Like creep, but in a straight line (for a few steps the path finder can't manage). */
    public Shot step(Actor a, int x, int y) { walks.add(new Walk(a, x, y, false, true, true)); return this; }
    /** Like walk, but at a run: a step every tick. */
    public Shot run(Actor a, int x, int y) { walks.add(new Walk(a, x, y, true, false, false)); return this; }
    /** Asks the player; the line of the answer they pick is shown. */
    public Shot choice(String first, String firstReply, String second, String secondReply) {
        options = new String[]{first, second};
        replies = new String[]{firstReply, secondReply};
        return this;
    }
    /** This shot is played only if the player's last choice was `option` (0 = the first), and skipped otherwise. */
    public Shot ifChose(int option) { ifChose = option; return this; }
    /** The darkness reaches `d` slowly, over `seconds`. */
    public Shot dark(double d, double seconds) { dark = d; darkOver = seconds; return this; }
    /** A red flash as the shot starts (0..1). */
    public Shot flashRed(double f) { flash = f; redFlash = true; return this; }
    /** The room drops away (true): only the people of the scene are seen, alone in the dark. false brings the room back. */
    public Shot inVoid(boolean on) { voidOn = on; return this; }
    /** From (x, y) a shadow spills out and swallows the whole screen, slowly at first, over `seconds`. */
    public Shot engulf(int x, int y, double seconds) { engulfX = x; engulfY = y; engulfFor = seconds; return this; }
    /** This one stays drawn over the engulfing shadow. */
    public Shot spare(Actor a) { spared = a; spares = true; return this; }
    /** Blood red eyes open (true) or close (false) just behind `a`. */
    public Shot eyes(Actor a, boolean open) { eyesOf = a; eyesOpen = open; return this; }
    /** `a`, hidden until now, is seen from this shot on. */
    public Shot show(Actor a) { showing = a; return this; }
    /** `a` turns see-through and fades away, over the shot. Unlike fade(), they do not sink. */
    public Shot vanish(Actor a) { vanishing = a; return this; }
    /** `a` comes apart pixel by pixel over the shot, with points of light rising from it. */
    public Shot dissolve(Actor a) { dissolving = a; return this; }
    /** `a` stands exactly where the player is, facing the same way. */
    public Shot atPlayer(Actor a) { atPlayer = a; return this; }
    /** The shot lasts until whatever is in the dialogue box has been written out, as well as its hold. */
    public Shot untilQuiet() { untilQuiet = true; return this; }

    public Shot sound(String s) { return sound(s, 1); }
    public Shot sound(String s, double volume) { sounds.add(s); volumes.add(volume); return this; }
    public Shot loop(String... names) { loops = names; return this; }
    public Shot blur(double b) { blur = b; return this; }
    public Shot flicker(double seconds) { flicker = seconds; return this; }
    public Shot hum(Actor a) { humming = a; hums = true; return this; }
    public Shot warp(Actor a) { warping = a; warps = true; return this; }
    public Shot tremble(Actor a) { trembling = a; trembles = true; return this; }
    public Shot doorShadow(boolean on) { doorShadow = on; return this; }
    public Shot shatter(boolean on) { shatter = on; return this; }
    public Shot follow(Actor a) { following = a; follows = true; return this; }
    public Shot reflect(int beat) { reflect = beat; return this; }
    public Shot line(String id) { line = id; return this; }
    public Shot lineAbove(String id) { lineHigh = true; return line(id); }
    public Shot prompt(String p) { prompt = p; return this; }
    public Shot music(String m) { music = m; return this; }
    public Shot picture(int p) { picture = p; return this; }
    public Shot dark(double d) { dark = d; return this; }
    public Shot dream(int d) { dream = d; return this; }
    public Shot shake(int px) { shake = px; return this; }
    public Shot flash(double f) { flash = f; return this; }
    public Shot in(String id, boolean asMemory) { roomId = id; memory = asMemory; return this; }
    public Shot toPast() { house = true; return this; }
    public Shot toPresent() { house = false; return this; }
    public Shot cast(Actor... people) { cast = new ArrayList<>(); for (Actor a : people) cast.add(a); return this; }
    public Shot walk(Actor a, int x, int y) { walks.add(new Walk(a, x, y, false, false, false)); return this; }
    public Shot face(Actor a, Direction d) { turner = a; turn = d; return this; }
    public Shot pose(Actor a, java.awt.image.BufferedImage still) { pose = a; poseImage = still; return this; }
    public Shot fade(Actor a, boolean withLight) { fading = a; sparkle = withLight; return this; }
    public Shot rise(Actor a) { rising = a; return this; }
    public Shot fall(Actor a) { falling = a; return this; }
    public Shot openDoor() { door = true; return this; }
    public Shot shutDoor() { door = false; return this; }
    public Shot tuck(int x, int y, int toX, int toY) { tuckFrom = new java.awt.Point(x, y); tuckTo = new java.awt.Point(toX, toY); return this; }
    public Shot gun(int x, int y) { gun = new java.awt.Point(x, y); return this; }
    public Shot stumble(){ stumbling = true; return this; }
    public Shot showPlayer() { showPlayer = true; return this; }
    public Shot facePlayer(Direction d) { playerFacing = d; return this; }
    public Shot hidePlayer() { hidePlayer = true; return this; }
    public Shot fragment(int index) { fragment = index; return this; }
    public Shot theEnd() { theEnd = true; return this; }
}
