package tuktok.core;

import java.io.*;
import java.util.Properties;

/** Player preferences, saved to ~/.tuktok/settings.properties. Read from anywhere; changed only by the Options screen. */
public final class Settings {
    private Settings() {}
    public static double master = 0.8, music = 0.7, effects = 0.9, ambience = 0.8;
    public static double textSpeed = 1.0;                 // 0.6 slow, 1 normal, 2 fast, 100 instant
    public static boolean shake = true, reduceFlash = false, fullscreen = false;

    private static File file() { return new File(System.getProperty("user.home"), ".tuktok/settings.properties"); }

    /** True when flashing, strobing and rapid flicker should be softened or removed. */
    public static boolean calm() { return reduceFlash; }
    /** Characters per second for typewriter text, given the normal rate. */
    public static double textCps(double base) { return textSpeed >= 50 ? 1e6 : base * textSpeed; }
    public static double db(double level) { return level <= 0.001 ? -80 : 20 * Math.log10(level); }

    public static void load() {
        try (InputStream in = new FileInputStream(file())) {
            Properties p = new Properties(); p.load(in);
            master = d(p, "master", master); music = d(p, "music", music); effects = d(p, "effects", effects); ambience = d(p, "ambience", ambience);
            textSpeed = d(p, "textSpeed", textSpeed);
            shake = Boolean.parseBoolean(p.getProperty("shake", String.valueOf(shake)));
            reduceFlash = Boolean.parseBoolean(p.getProperty("reduceFlash", String.valueOf(reduceFlash)));
            fullscreen = Boolean.parseBoolean(p.getProperty("fullscreen", String.valueOf(fullscreen)));
        } catch (IOException | RuntimeException e) { /* first run, or unreadable: keep defaults */ }
    }
    public static void save() {
        try {
            File f = file(); f.getParentFile().mkdirs();
            Properties p = new Properties();
            p.setProperty("master", String.valueOf(master)); p.setProperty("music", String.valueOf(music));
            p.setProperty("effects", String.valueOf(effects)); p.setProperty("ambience", String.valueOf(ambience));
            p.setProperty("textSpeed", String.valueOf(textSpeed)); p.setProperty("shake", String.valueOf(shake));
            p.setProperty("reduceFlash", String.valueOf(reduceFlash)); p.setProperty("fullscreen", String.valueOf(fullscreen));
            try (OutputStream o = new FileOutputStream(f)) { p.store(o, "Tuktok settings"); }
        } catch (IOException | RuntimeException e) { /* best effort */ }
    }
    private static double d(Properties p, String k, double def) { return Math.max(0, Double.parseDouble(p.getProperty(k, String.valueOf(def)))); }
}
