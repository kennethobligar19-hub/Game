package game.engine;

import game.story.scenes.Ending;
import game.story.scenes.SirenIntro;
import game.ui.Input;
import game.ui.TitleScreen;

import java.util.function.Supplier;

/**
 * What the window shows, in order: the title menu, the siren scene after Play, then the game itself, and, when the game reaches an
 * ending, that ending's scene, then the title menu again. The game (Session) is only made when the siren scene ends, so its first
 * line ("Home...") is what starts it, and a new one is made every time (nothing of the old game is kept).
 *
 * At every change of stage the taps of that frame are dropped (Input.dropTaps), so the key that picked Play can never also skip
 * the first siren line, and the one that ended the scene never skips the game's first line.
 *
 * SAVE POINTS: while a game is played, every new save point (Session.savePoint, at calm moments only) is written to disk
 * (SaveGame). When there is one, the title menu offers CONTINUE, which makes a new game and plays it forward to that point
 * (Session.restore), skipping the siren scene. NEW GAME starts from the beginning; its first save point replaces the old one.
 * The save is kept after an ending, so Continue can go back to just after waking and pick the other ending.
 *
 * ENCAPSULATION: the stage only moves forward, through update(); GamePanel asks stage() and draws.
 * COMPOSITION: it HAS the title, the siren scene, (later) the Session and (at the end) the ending. No Swing here, so the tests
 * drive it directly.
 */
public final class GameFlow {
    public enum Stage { TITLE, INTRO, PLAY, ENDING }

    private final Supplier<Session> newGame;
    private TitleScreen title = new TitleScreen(SaveGame.exists());
    private SirenIntro intro;
    private Session session;
    private SaveGame saved;                                  // the last save point written for this game (null: none yet)
    private Ending ending;
    private Stage stage = Stage.TITLE;
    private boolean quit;

    public GameFlow(Supplier<Session> newGame) { this.newGame = newGame; }

    public Stage stage() { return stage; }
    public TitleScreen title() { return title; }
    /** The siren scene (null before Play). */
    public SirenIntro intro() { return intro; }
    /** The game (null until the siren scene is over, and again after an ending). */
    public Session session() { return session; }
    /** The ending scene (null unless the game has reached one). */
    public Ending ending() { return ending; }
    /** Quit was picked on the menu. */
    public boolean quit() { return quit; }

    public void update(double dt, Input in) {
        if (stage == Stage.TITLE) {
            TitleScreen.Choice c = title.update(dt, in);
            if (c == TitleScreen.Choice.QUIT) quit = true;
            else if (c == TitleScreen.Choice.PLAY) { saved = null; intro = new SirenIntro(); next(Stage.INTRO, in); }
            else if (c == TitleScreen.Choice.CONTINUE) continueGame(in);
        } else if (stage == Stage.INTRO) {
            intro.update(dt, in);
            if (intro.done()) { session = newGame.get(); next(Stage.PLAY, in); }
        } else if (stage == Stage.PLAY) {
            session.update(dt, in);
            autosave();
            Ending.Kind k = session.ending();
            if (k != null) { ending = new Ending(k); next(Stage.ENDING, in); }
        } else if (stage == Stage.ENDING) {
            ending.update(dt, in);
            if (ending.done()) { title = new TitleScreen(SaveGame.exists()); session = null; ending = null; intro = null; next(Stage.TITLE, in); }
        }
    }

    /** CONTINUE: a new game, played forward to the save point (no siren scene). A save that has gone missing starts a new game. */
    private void continueGame(Input in) {
        saved = SaveGame.load();
        session = newGame.get();
        if (saved != null) session.restore(saved);
        next(Stage.PLAY, in);
    }

    /** Writes the save point when the game has got further than the last one written. */
    private void autosave() {
        SaveGame now = session.savePoint();
        if (now != null && now.isAheadOf(saved)) { now.write(); saved = now; }
    }

    private void next(Stage s, Input in) {
        stage = s;
        in.dropTaps();
    }
}
