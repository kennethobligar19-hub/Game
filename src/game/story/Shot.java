package game.story;

import game.entity.Actor;
import game.world.Direction;
import java.util.ArrayList;
import java.util.List;

/**
 * One moment of a cutscene, written as a chain: new Shot(2).sound("gunshot").picture(Pictures.BLACK).
 * It lasts at least `hold` seconds, and as long as its line is being read and its walker is still walking. Whatever a shot does
 * not mention (the picture, the room, the people, the darkness, the music) stays as the shot before left it.
 * ENCAPSULATION: only the story package reads or writes it; a Cutscene plays it.
 */
final class Shot {
    final double hold;
    final List<String> sounds = new ArrayList<>();
    final List<Double> volumes = new ArrayList<>();   // one per sound, 0..1
    String[] loops;                    // the looping sounds from now on (none = silence); null = unchanged
    String line;                       // the script ID shown as the shot starts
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
    Actor walker; int walkX, walkY;
    boolean stumbling;                 // the walker's steps drag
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
    boolean showPlayer, hidePlayer;
    Direction playerFacing;            // the way the player turns as this shot starts, or null
    int fragment = -1;
    boolean theEnd;                    // the last shot: waits for ENTER, then the game starts again

    Shot(double hold) { this.hold = hold; }

    Shot sound(String s) { return sound(s, 1); }
    Shot sound(String s, double volume) { sounds.add(s); volumes.add(volume); return this; }
    Shot loop(String... names) { loops = names; return this; }
    Shot blur(double b) { blur = b; return this; }
    Shot flicker(double seconds) { flicker = seconds; return this; }
    Shot hum(Actor a) { humming = a; hums = true; return this; }
    Shot warp(Actor a) { warping = a; warps = true; return this; }
    Shot tremble(Actor a) { trembling = a; trembles = true; return this; }
    Shot doorShadow(boolean on) { doorShadow = on; return this; }
    Shot shatter(boolean on) { shatter = on; return this; }
    Shot follow(Actor a) { following = a; follows = true; return this; }
    Shot reflect(int beat) { reflect = beat; return this; }
    Shot line(String id) { line = id; return this; }
    Shot prompt(String p) { prompt = p; return this; }
    Shot music(String m) { music = m; return this; }
    Shot picture(int p) { picture = p; return this; }
    Shot dark(double d) { dark = d; return this; }
    Shot dream(int d) { dream = d; return this; }
    Shot shake(int px) { shake = px; return this; }
    Shot flash(double f) { flash = f; return this; }
    Shot in(String id, boolean asMemory) { roomId = id; memory = asMemory; return this; }
    Shot toPast() { house = true; return this; }
    Shot toPresent() { house = false; return this; }
    Shot cast(Actor... people) { cast = new ArrayList<>(); for (Actor a : people) cast.add(a); return this; }
    Shot walk(Actor a, int x, int y) { walker = a; walkX = x; walkY = y; return this; }
    Shot face(Actor a, Direction d) { turner = a; turn = d; return this; }
    Shot pose(Actor a, java.awt.image.BufferedImage still) { pose = a; poseImage = still; return this; }
    Shot fade(Actor a, boolean withLight) { fading = a; sparkle = withLight; return this; }
    Shot rise(Actor a) { rising = a; return this; }
    Shot fall(Actor a) { falling = a; return this; }
    Shot openDoor() { door = true; return this; }
    Shot shutDoor() { door = false; return this; }
    Shot stumble() { stumbling = true; return this; }
    Shot showPlayer() { showPlayer = true; return this; }
    Shot facePlayer(Direction d) { playerFacing = d; return this; }
    Shot hidePlayer() { hidePlayer = true; return this; }
    Shot fragment(int index) { fragment = index; return this; }
    Shot theEnd() { theEnd = true; return this; }
}
