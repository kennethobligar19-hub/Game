package game.story;

import game.ui.Input;
import game.world.Room;
import java.awt.Graphics2D;

/**
 * A piece of the story that takes over the game: a cutscene (Cutscene), the chase (ChaseScene) or the final encounter (BossScene).
 * Session runs one Scene at a time and asks it how the screen should look; when it is done, next() follows it, if there is one.
 *
 * ABSTRACTION: Session knows only this class, never which scene it is running.
 * POLYMORPHISM: each scene overrides what it needs; everything else is "nothing special".
 */
public abstract class Scene {
    /** One tick. */
    public abstract void update(double dt, Stage stage, Input in);
    public abstract boolean done();
    /** The part of the story this is: what a save made now starts again from. */
    public abstract Part part();
    /** How far into that part a save should start (the stage of the final encounter). */
    public int checkpoint() { return 0; }

    /** The scene that follows this one, or null to give the player the house back. */
    public Scene next() { return null; }

    /** True when the player walks during it (the chase, the encounter): E then does not hurry the lines along. */
    public boolean playable() { return false; }
    /** True when the controls card comes up once it is over (the introduction). */
    public boolean thenControls() { return false; }
    /** True once, at the very end of the story, when the player asks to play again. */
    public boolean restartWanted() { return false; }
    /** A memory fragment to send to the bag now (its index in puzzle/Fragments), or -1. */
    public int takeFragment() { return -1; }
    /** True once this memory fragment (its index in puzzle/Fragments) has been used up: it leaves the bag. */
    public boolean fragmentUsed(int index) { return false; }

    /** A room to show instead of the one the player is in, or null. */
    public Room room() { return null; }
    public boolean showsPlayer() { return true; }
    /** The faint ghost parents are left out (a memory has its own people). */
    public boolean showsRemnants() { return false; }
    /** How black the play area is, 0..255. */
    public int darkness() { return 0; }
    /** A white flash over the play area, 0..255. */
    public int flash() { return 0; }
    public int shakeX() { return 0; }
    public int shakeY() { return 0; }
    /** How strongly the picture warps like a bad dream: 0 (not at all) to 3. */
    public int dream() { return 0; }
    /** How blurred and unsteady the picture is: 0 (sharp) to 1 (barely a shape). */
    public double blur() { return 0; }
    /** Seconds since the picture was struck and began to break like a mirror (ui/fx/Shatter), or -1 while it is whole. */
    public double shatter() { return -1; }
    /** How close the camera is: 1 shows the whole picture, 2 half of it, twice as big. */
    public double zoom() { return 1; }
    /** The place in the room the camera is on while zoom() is more than 1. */
    public java.awt.Point focus() { return null; }
    /** The music that should play (a name in res/sound/), or null for silence. */
    public String music() { return null; }
    /** Called every tick: the looping sounds that should be heard now. */
    public void loops(Stage stage) { }
    /** How many pixels higher than usual the lines are shown, when what they are said over is at the bottom of the screen. */
    public int lineLift() { return 0; }
    /** True while the room is gone and only the scene's people are seen, in an endless dark. */
    public boolean inVoid() { return false; }
    /** The colour of a flash (white, unless a scene says otherwise). */
    public java.awt.Color flashColor() { return java.awt.Color.WHITE; }
    /** The goal line {main, sub}, or null for none. */
    public String[] goal() { return null; }
    /** What E does now ("Reach out"), or null. */
    public String prompt(Stage stage) { return null; }

    /** Drawn in room coordinates: front = false before the player, true after. */
    public void drawThings(Graphics2D g, Stage stage, int feetY, boolean front) { }
    /** Drawn in room coordinates over everything in the room. */
    public void drawOver(Graphics2D g, Stage stage) { }
    /** Drawn over the play area (320x192), above the darkness and under the lines. */
    public void drawScreen(Graphics2D g) { }
}
