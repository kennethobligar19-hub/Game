package tuktok.core;

import java.io.*;
import java.util.Properties;

/** Player preferences, saved to ~/.tuktok/settings.properties. Read from anywhere; changed only by the Options screens. */
public final class Settings {
    private Settings() {}
    public static double master = 0.8, music = 0.7, effects = 0.9, ambience = 0.8;
    public static double textSpeed = 1.0;                 // 0.6 slow, 1 normal, 2 fast, 100 instant
    public static boolean shake = true, reduceFlash = false, fullscreen = false;
    /** "en" or "tl" (see Text.LANGS). */
    public static String language = "en";
    // ---- assists (1.0 = the game as designed) ----
    /** Speed of the boss's attacks and of Trauma in the fight: 1.0 normal, lower is slower. */
    public static double bossSpeed = 1.0;
    /** How long the chase's hold-E tasks take: 1.0 normal (2.4 s for the key, 1.8 s for the door), lower is quicker. */
    public static double holdScale = 1.0;
    // ---- accessibility ----
    /** Show a short caption for every sound effect ("[three knocks, far left]"). */
    public static boolean captions = false;
    /** Draw hatching and symbols on boss attacks so they never rely on colour alone. */
    public static boolean attackCues = false;
    // ---- replay ----
    /** Show the play time in the corner (speedrun timer). */
    public static boolean showTimer = false;

    private static File file() { return new File(System.getProperty("user.home"), ".tuktok/settings.properties"); }

    /** True when flashing, strobing and rapid flicker should be softened or removed. */
    public static boolean calm() { return reduceFlash; }
    /** Characters per second for typewriter text, given the normal rate. */
    public static double textCps(double base) { return textSpeed >= 50 ? 1e6 : base * textSpeed; }
    public static double db(double level) { return level <= 0.001 ? -80 : 20 * Math.log10(level); }

    public static void load() {
        try (InputStream in = new FileInputStream(file())) {
            Properties p = new Properties(); p.load(in);
            fromProperties(p);
        } catch (IOException | RuntimeException e) { /* first run, or unreadable: keep defaults */ }
    }
    /** Reads every setting from p (missing ones keep their current value). */
    public static void fromProperties(Properties p) {
        try {
            master = d(p, "master", master); music = d(p, "music", music); effects = d(p, "effects", effects); ambience = d(p, "ambience", ambience);
            textSpeed = d(p, "textSpeed", textSpeed);
            shake = b(p, "shake", shake);
            reduceFlash = b(p, "reduceFlash", reduceFlash);
            fullscreen = b(p, "fullscreen", fullscreen);
            language = p.getProperty("language", language).equals("tl") ? "tl" : "en";
            bossSpeed = Math.max(0.3, Math.min(1.0, d(p, "bossSpeed", bossSpeed)));
            holdScale = Math.max(0.1, Math.min(1.0, d(p, "holdScale", holdScale)));
            captions = b(p, "captions", captions);
            attackCues = b(p, "attackCues", attackCues);
            showTimer = b(p, "showTimer", showTimer);
            Keys.load(p);
        } catch (RuntimeException e) { /* a damaged value: the settings after it keep their defaults */ }
    }
    public static void save() {
        try {
            File f = file(); f.getParentFile().mkdirs();
            Properties p = toProperties();
            try (OutputStream o = new FileOutputStream(f)) { p.store(o, "Tuktok settings"); }
        } catch (IOException | RuntimeException e) { /* best effort */ }
    }
    /** Every setting, as saved in settings.properties. */
    public static Properties toProperties() {
        Properties p = new Properties();
        p.setProperty("master", String.valueOf(master)); p.setProperty("music", String.valueOf(music));
        p.setProperty("effects", String.valueOf(effects)); p.setProperty("ambience", String.valueOf(ambience));
        p.setProperty("textSpeed", String.valueOf(textSpeed)); p.setProperty("shake", String.valueOf(shake));
        p.setProperty("reduceFlash", String.valueOf(reduceFlash)); p.setProperty("fullscreen", String.valueOf(fullscreen));
        p.setProperty("language", language);
        p.setProperty("bossSpeed", String.valueOf(bossSpeed)); p.setProperty("holdScale", String.valueOf(holdScale));
        p.setProperty("captions", String.valueOf(captions)); p.setProperty("attackCues", String.valueOf(attackCues));
        p.setProperty("showTimer", String.valueOf(showTimer));
        Keys.save(p);
        return p;
    }
    private static double d(Properties p, String k, double def) { return Math.max(0, Double.parseDouble(p.getProperty(k, String.valueOf(def)))); }
    private static boolean b(Properties p, String k, boolean def) { return Boolean.parseBoolean(p.getProperty(k, String.valueOf(def))); }
}
