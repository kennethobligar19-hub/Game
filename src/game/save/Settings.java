package game.save;

import game.engine.Display;
import game.media.Sound;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * The volumes and full screen, kept in settings.txt beside the save slots, so they stay as the player left them. A missing or broken file means
 * full volume, never a crash.
 * ABSTRACTION: the rest of the game only says load or save and never sees the file.
 */
public final class Settings {
    private Settings() { }

    private static final String[] KEYS = {"volume.main", "volume.music", "volume.effects", "volume.background"};   // in Sound's order
    private static final String FULL_SCREEN = "screen.full";

    private static Path file() { return Path.of(System.getProperty("save.dir", "save"), "settings.txt"); }

    public static void load() {
        if (!Files.isRegularFile(file())) return;
        try (Reader r = Files.newBufferedReader(file())) {
            Properties p = new Properties();
            p.load(r);
            for (int i = 0; i < KEYS.length; i++) Sound.setVolume(i, Double.parseDouble(p.getProperty(KEYS[i], "1")));
            Display.setFullScreen(Boolean.parseBoolean(p.getProperty(FULL_SCREEN, "false")));
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Could not read the settings: " + e.getMessage());
        }
    }

    public static void save() {
        Properties p = new Properties();
        for (int i = 0; i < KEYS.length; i++) p.setProperty(KEYS[i], String.valueOf(Sound.volume(i)));
        p.setProperty(FULL_SCREEN, String.valueOf(Display.isFullScreen()));
        try {
            Files.createDirectories(file().getParent());
            try (Writer w = Files.newBufferedWriter(file())) {
                p.store(w, "TUKTOK settings");
            }
        } catch (IOException e) {
            System.err.println("Could not save the settings: " + e.getMessage());
        }
    }
}
