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
    /** What the MC's own body does during a shot. */
    static final int KEEP = 0, LIE = 1, STAND_UP = 2, UPRIGHT = 3, COLLAPSE = 4;

    final double hold;
    final List<String> sounds = new ArrayList<>();
    String line;                       // the script ID shown as the shot starts
    String prompt;                     // waits for E, with this word on screen
    String music;                      // "" = silence, null = unchanged
    int picture = -1;                  // a Pictures id, or -1 = unchanged
    double dark = -1;                  // the darkness this shot fades to, 0..1, or -1 = unchanged
    int dream = -1, shake = 0;
    double flash = 0;                  // a white flash as it starts, 0..1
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
    Boolean door;                      // the front door stands open (true) or is shut again (false); null = unchanged
    int body = KEEP;
    boolean showPlayer, hidePlayer;
    int fragment = -1;
    String[] options, replies;         // a choice: what the buttons say, and the line each leads to
    boolean theEnd;                    // the last shot: waits for ENTER, then the game starts again

    Shot(double hold) { this.hold = hold; }

    Shot sound(String s) { sounds.add(s); return this; }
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
    Shot lie() { body = LIE; return this; }
    Shot standUp() { body = STAND_UP; return this; }
    Shot upright() { body = UPRIGHT; return this; }
    Shot collapse() { body = COLLAPSE; return this; }
    Shot stumble() { stumbling = true; return this; }
    Shot showPlayer() { showPlayer = true; return this; }
    Shot hidePlayer() { hidePlayer = true; return this; }
    Shot fragment(int index) { fragment = index; return this; }
    Shot choice(String first, String firstReply, String second, String secondReply) {
        options = new String[]{first, second}; replies = new String[]{firstReply, secondReply}; return this;
    }
    Shot theEnd() { theEnd = true; return this; }
}
