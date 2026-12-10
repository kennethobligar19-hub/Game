package game.engine;

import game.Main;
import game.Sound;
import game.ui.Input;
import game.ui.PauseMenu;
import game.ui.SlotMenu;
import game.ui.TitleScreen;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.Properties;

/**
 * What the window is showing: the main menu, or a game, and over either one the pause menu or the list of save slots.
 * When the story ends it goes back to the main menu.
 *
 * At every change the taps of that frame are dropped (Input.dropTaps), so the key that picked something never does more.
 *
 * COMPOSITION: it HAS the title screen, the Session, the pause menu and the slot list; no Swing here, so the tests drive it directly.
 * ENCAPSULATION: which of them is up only changes through update().
 */
public final class GameFlow {
    private TitleScreen title;                 // up while on the main menu
    private Session session;                   // the game being played
    private PauseMenu pause;                   // up while paused
    private SlotMenu slots;                    // the save slots, over the main menu or the pause menu
    private boolean quit;

    /** Starts on the main menu. */
    public GameFlow() { title = new TitleScreen(); }
    /** Starts straight in this game. */
    public GameFlow(Session session) { this.session = session; }

    public TitleScreen title() { return title; }
    public Session session() { return session; }
    public PauseMenu pause() { return pause; }
    public SlotMenu slots() { return slots; }
    public boolean quit() { return quit; }

    public void update(double dt, Input in) {
        in.origin(0, 0);
        if (slots != null) updateSlots(in);
        else if (title != null) updateTitle(dt, in);
        else if (pause != null) updatePause(in);
        else updateGame(dt, in);
    }

    private void updateGame(double dt, Input in) {
        if (session.canPause() && (in.tappedKey(KeyEvent.VK_P) || in.tapBack() && !session.usesEsc())) {
            pause = new PauseMenu();
            Sound.play("prompt_tick");
            in.dropTaps();
            return;
        }
        session.update(dt, in);
        if (session.restartWanted()) toMainMenu(in);                  // THE END, and ENTER
    }

    private void updateTitle(double dt, Input in) {
        TitleScreen.Choice c = title.update(dt, in);
        if (c == TitleScreen.Choice.NEW_GAME) play(Main.newGame(), in);
        else if (c == TitleScreen.Choice.LOAD) openSlots(false, in);
        else if (c == TitleScreen.Choice.QUIT) quit = true;
    }

    private void updatePause(Input in) {
        Sound.endFrame();                                             // the game stands still: its looping sounds stop
        PauseMenu.Choice c = pause.update(in);
        if (c == PauseMenu.Choice.RESUME) { pause = null; in.dropTaps(); }
        else if (c == PauseMenu.Choice.SAVE) openSlots(true, in);
        else if (c == PauseMenu.Choice.LOAD) openSlots(false, in);
        else if (c == PauseMenu.Choice.MAIN_MENU) toMainMenu(in);
        else if (c == PauseMenu.Choice.QUIT) quit = true;
    }

    private void openSlots(boolean saving, Input in) {
        String[] where = new String[SaveSlots.COUNT], detail = new String[SaveSlots.COUNT];
        for (int i = 0; i < SaveSlots.COUNT; i++) {
            Properties p = SaveSlots.read(i);
            if (p == null) continue;
            where[i] = SaveSlots.where(p);
            detail[i] = SaveSlots.detail(p);
        }
        slots = new SlotMenu(saving, where, detail);
        in.dropTaps();
    }

    private void updateSlots(Input in) {
        Sound.endFrame();
        int picked = slots.update(in);
        if (picked == SlotMenu.NOTHING) return;
        if (picked == SlotMenu.BACK) { slots = null; in.dropTaps(); return; }
        if (slots.saving()) {
            boolean saved = SaveSlots.write(picked, session.savePoint());
            pause.note(saved ? "Saved to slot " + (picked + 1) + "." : "Could not save.");
            if (saved) Sound.play("item_pickup");
            slots = null;
            in.dropTaps();
        } else load(picked, in);
    }

    private void load(int slot, Input in) {
        Properties p = SaveSlots.read(slot);
        Session loaded = Main.newGame();
        try {
            loaded.restore(p);
        } catch (RuntimeException e) {                                // a save file that was changed by hand, or half written
            slots.note("That save can't be read.");
            return;
        }
        play(loaded, in);
    }

    private void play(Session s, Input in) {
        session = s;
        title = null;
        pause = null;
        slots = null;
        in.dropTaps();
    }

    private void toMainMenu(Input in) {
        title = new TitleScreen();
        session = null;
        pause = null;
        slots = null;
        in.dropTaps();
    }

    /** The pause menu or the save slots, over whatever is behind them (SCREEN coordinates). */
    public void drawMenus(Graphics2D g) {
        if (slots != null) slots.draw(g);
        else if (pause != null) pause.draw(g);
    }
}
