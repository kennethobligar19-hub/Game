package tuktok.world;

import tuktok.core.Audio;
import tuktok.core.Game;
import tuktok.model.GameState;
import tuktok.model.Item;
import tuktok.puzzle.Puzzle;

import java.awt.Color;
import java.util.function.IntConsumer;

/** What interactables and chapters are allowed to ask of the running game (abstraction layer over PlayScene). */
public interface Context {
    Game game();
    GameState state();
    Audio audio();
    Player player();
    Room room();
    Room room(String id);

    void say(String... lines);                       // "Name|text" or plain narration
    void sayThen(Runnable done, String... lines);
    void toast(String msg);
    void choose(String prompt, String a, String b, IntConsumer callback);
    void openPuzzle(Puzzle p, Runnable onSolved);

    void give(Item item);
    void flag(String f);                              // sets a flag and re-evaluates the story
    void evaluate();
    void gainFragment(int id, Runnable then);
    void goTo(String roomId, int tx, int ty);
    void shake(double mag, double dur);
    void flash(Color c, double dur);
    void save();

    // story-level actions
    /** A task that must be held down (E) for some seconds. Releasing early loses progress; the player cannot move meanwhile. */
    void hold(String label, double seconds, Runnable done);
    void startMemory();
    void hideIn(Entity spot);
    void startChase();
    void endChase();
    void checkpoint(String room, int tx, int ty, int traumaTx, int traumaTy);
    void startReconstruction();
    void startBoss();
    void finish(int choice);
}
