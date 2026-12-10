package game.engine;

import game.Main;
import game.media.Sound;
import game.save.SaveSlots;
import game.save.Settings;
import game.ui.Input;
import game.ui.hud.MenuButton;
import game.ui.menu.ContentWarning;
import game.ui.menu.PauseMenu;
import game.ui.menu.SlotMenu;
import game.ui.menu.TitleScreen;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.Properties;

/**
 * What the window is showing: the content warning (once, at the start), the main menu, or a game, and over either of the last
 * two the pause menu or the list of save slots.
 * When the story ends it goes back to the main menu.
 *
 * At every change the taps of that frame are dropped (Input.dropTaps), so the key that picked something never does more.
 *
 * COMPOSITION: it HAS the content warning, the title screen, the Session, the pause menu and the slot list; no Swing in here.
 * ENCAPSULATION: which of them is up only changes through update().
 */
public final class GameFlow {
    private ContentWarning warning;            // up until the player has read it
    private TitleScreen title;                 // up while on the main menu
    private Session session;                   // the game being played
    private PauseMenu pause;                   // up while paused
    private SlotMenu slots;                    // the save slots, over the main menu or the pause menu
    private boolean overButton;                // the mouse is on the menu button
    private boolean quit;

    /** Starts on the content warning, then the main menu, with the volumes as they were left. */
    public GameFlow() {
        Settings.load();
        warning = new ContentWarning();
    }
    /** Starts straight in this game. */
    public GameFlow(Session session) { this.session = session; }

    public Session session() { return session; }
    public boolean quit() { return quit; }

    public void update(double dt, Input in) {
        in.origin(0, 0);
        if (warning != null) updateWarning(dt, in);
        else if (slots != null) updateSlots(in);
        else if (title != null) updateTitle(dt, in);
        else if (pause != null) updatePause(in);
        else updateGame(dt, in);
    }

    private void updateGame(double dt, Input in) {
        overButton = MenuButton.contains(in.mx(), in.my());
        boolean asked = in.tappedKey(KeyEvent.VK_P) || in.tapBack() && !session.usesEsc() || in.clicked() && overButton;
        if (session.canPause() && asked) {
            pause = new PauseMenu();
            Sound.play("prompt_tick");
            in.dropTaps();
            return;
        }
        session.update(dt, in);
        if (session.restartWanted()) toMainMenu(in);                  // THE END, and ENTER
    }

    private void updateWarning(double dt, Input in) {
        if (!warning.update(dt, in)) return;
        warning = null;
        title = new TitleScreen();
        in.dropTaps();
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

    /** What is shown when no game is on: the content warning or the main menu. */
    public void drawFrontScreen(Graphics2D g) {
        if (warning != null) warning.draw(g);
        else title.draw(g);
    }

    /** The pause menu or the save slots, over whatever is behind them (SCREEN coordinates). */
    public void drawMenus(Graphics2D g) {
        if (slots != null) slots.draw(g);
        else if (pause != null) pause.draw(g);
        else if (session != null && title == null && session.canPause()) MenuButton.draw(g, overButton);
    }
}
