package tuktok.model;

import java.io.*;
import java.util.Properties;

/** Reads and writes the save file in the user's home directory. All failures are non-fatal. */
public final class SaveManager {
    private SaveManager() {}
    private static File file() { return new File(System.getProperty("user.home"), ".tuktok/save.properties"); }

    public static boolean exists() { return file().isFile(); }
    public static void save(GameState s) {
        try {
            File f = file(); f.getParentFile().mkdirs();
            try (OutputStream o = new FileOutputStream(f)) { s.toProperties().store(o, "Tuktok save"); }
        } catch (IOException | RuntimeException e) { /* saving is best-effort */ }
    }
    public static GameState load() {
        try (InputStream in = new FileInputStream(file())) {
            Properties p = new Properties(); p.load(in);
            return GameState.fromProperties(p);
        } catch (IOException | RuntimeException e) { return null; }
    }
    public static void delete() { file().delete(); }
}
