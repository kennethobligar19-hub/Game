package tuktok.model;

import java.io.*;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

/**
 * What the player has achieved across all games, kept in ~/.tuktok/progress.properties: whether the game has been
 * finished (which unlocks chapter select and the memory gallery), which endings have been seen, and the best time.
 */
public final class Progress {
    private Progress() {}

    public static boolean finished;
    public static final Set<Integer> endings = new TreeSet<>();
    /** Fastest full playthrough in seconds (0 = none yet). Games started from chapter select do not count. */
    public static double bestTime;

    private static File file() { return new File(System.getProperty("user.home"), ".tuktok/progress.properties"); }

    /** A game was finished with this ending. fullRun is false for games started from chapter select. */
    public static void recordEnding(int ending, double seconds, boolean fullRun) {
        record(ending, seconds, fullRun);
        save();
    }
    /** Notes a finished game without writing the file (the tests use this). */
    public static void record(int ending, double seconds, boolean fullRun) {
        finished = true;
        endings.add(ending);
        if (fullRun && (bestTime <= 0 || seconds < bestTime)) bestTime = seconds;
    }

    public static void load() {
        try (InputStream in = new FileInputStream(file())) {
            Properties p = new Properties(); p.load(in);
            fromProperties(p);
        } catch (IOException | RuntimeException e) { /* nothing finished yet */ }
    }
    public static void save() {
        try {
            File f = file(); f.getParentFile().mkdirs();
            try (OutputStream o = new FileOutputStream(f)) { toProperties().store(o, "Tuktok progress"); }
        } catch (IOException | RuntimeException e) { /* best effort */ }
    }
    public static Properties toProperties() {
        Properties p = new Properties();
        p.setProperty("finished", String.valueOf(finished));
        StringBuilder sb = new StringBuilder();
        for (int e : endings) { if (sb.length() > 0) sb.append(','); sb.append(e); }
        p.setProperty("endings", sb.toString());
        p.setProperty("bestTime", String.valueOf(bestTime));
        return p;
    }
    public static void fromProperties(Properties p) {
        finished = Boolean.parseBoolean(p.getProperty("finished", "false"));
        endings.clear();
        for (String e : p.getProperty("endings", "").split(",")) if (!e.trim().isEmpty()) endings.add(Integer.parseInt(e.trim()));
        bestTime = Double.parseDouble(p.getProperty("bestTime", "0"));
    }
}
