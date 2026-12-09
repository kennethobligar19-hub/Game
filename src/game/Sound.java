package game;

import java.awt.GraphicsEnvironment;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;

/**
 * The one place that plays a sound (like Images for pictures). A sound is res/sound/NAME.wav, made by tools/MakeSounds; the names are
 * listed in docs/SOUNDS.md. A missing file plays nothing, so the game runs while the folder is still being filled. Without a screen
 * (the tests) no audio line is ever opened: the requests are only written in the log. One-shots are opened on a background thread.
 *   play(name)      a one-shot effect
 *   loop(name)      keep this loop going: call it every frame while it should sound; endFrame() stops the loops nobody asked for
 *   music(name)     the one music loop (null = silence); asking for the one that is playing changes nothing
 *
 * ENCAPSULATION: the cache, the running loops and the log are private; callers only name sounds, and recent() hands out a copy.
 * DSA: a HashMap cache of the decoded files (a missing one is remembered as missing, so the disk is read once per name); the loops asked
 * for this frame (a Set) are compared with the ones running (a Map): start what is new, stop what is gone; a bounded ArrayDeque log.
 */
public final class Sound {
    private static final String DIR = System.getProperty("sound.root", "res/sound/");
    private static final boolean QUIET = GraphicsEnvironment.isHeadless() || Boolean.getBoolean("sound.off");
    private static final int LOG_SIZE = 64, SAME_SOUND_MS = 60;

    private record Data(AudioFormat format, byte[] bytes) {}
    private static final Data MISSING = new Data(null, null);
    private static final Map<String, Data> CACHE = new HashMap<>();
    private static final Map<String, Clip> LOOPS = new HashMap<>();     // running loops (the Clip is null when the file is missing)
    private static final Set<String> WANTED = new HashSet<>();          // the loops asked for since the last endFrame()
    private static final Map<String, Long> LAST = new HashMap<>();      // when each one-shot last really played (ms)
    private static final ArrayDeque<String> LOG = new ArrayDeque<>();
    private static final ExecutorService PLAYER = Executors.newSingleThreadExecutor(r -> {   // one daemon thread opens the one-shots
        Thread t = new Thread(r, "sound");
        t.setDaemon(true);
        return t;
    });
    private static String musicName;
    private static Clip music;

    private Sound() { }

    public static void play(String name) { play(name, 1); }

    /** A one-shot at `volume` (0..1). The same sound asked for twice within a moment plays once (it is still logged twice). */
    public static synchronized void play(String name, double volume) {
        if (name == null) return;
        log(name);
        long now = System.currentTimeMillis();
        Long last = LAST.put(name, now);
        if (QUIET || last != null && now - last < SAME_SOUND_MS) return;
        PLAYER.execute(() -> {                                              // opening a line takes ms: not on the game's thread
            Clip c = open(name, volume);
            if (c == null) return;
            c.addLineListener(e -> { if (e.getType() == LineEvent.Type.STOP) c.close(); });   // frees the line (Windows has few)
            c.start();
        });
    }

    /** Keeps the loop `name` going. Call it every frame while it should sound. */
    public static synchronized void loop(String name) {
        WANTED.add(name);
        if (LOOPS.containsKey(name)) return;
        log(name);
        LOOPS.put(name, looping(name));
    }

    /** Stops every loop that was not asked for since the last call. */
    public static synchronized void endFrame() {
        for (Iterator<Map.Entry<String, Clip>> it = LOOPS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, Clip> e = it.next();
            if (!WANTED.contains(e.getKey())) { stop(e.getValue()); it.remove(); }
        }
        WANTED.clear();
    }

    /** The music: one loop at a time; null is silence. */
    public static synchronized void music(String name) {
        if (Objects.equals(name, musicName)) return;
        stop(music);
        musicName = name;
        music = null;
        if (name != null) { log(name); music = looping(name); }
    }

    // ---- questions for the tests ----
    public static synchronized String musicNow() { return musicName; }
    public static synchronized Set<String> loopsNow() { return new HashSet<>(LOOPS.keySet()); }
    /** The last requests, oldest first (one-shots, loops as they start, music as it changes). */
    public static synchronized List<String> recent() { return new ArrayList<>(LOG); }
    public static synchronized void clearLog() { LOG.clear(); }

    // ---- the inside ----
    private static void log(String name) {
        LOG.addLast(name);
        if (LOG.size() > LOG_SIZE) LOG.removeFirst();
    }

    private static Clip looping(String name) {
        Clip c = open(name, 1);
        if (c != null) c.loop(Clip.LOOP_CONTINUOUSLY);
        return c;
    }

    /** A Clip ready to start, or null (no screen, no file, or no free audio line). */
    private static Clip open(String name, double volume) {
        if (QUIET) return null;
        Data d = data(name);
        if (d == MISSING) return null;
        try {
            Clip c = AudioSystem.getClip();
            c.open(d.format(), d.bytes(), 0, d.bytes().length);
            if (volume < 1 && c.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
                gain.setValue((float) Math.max(gain.getMinimum(), 20 * Math.log10(Math.max(volume, 0.0001))));
            }
            return c;
        } catch (Exception | LinkageError e) {
            return null;
        }
    }

    private static synchronized Data data(String name) {               // synchronized: the sound thread reads the cache too
        return CACHE.computeIfAbsent(name, n -> {
            File f = new File(DIR + n + ".wav");
            if (!f.isFile()) return MISSING;
            try (AudioInputStream in = AudioSystem.getAudioInputStream(f)) { return new Data(in.getFormat(), in.readAllBytes()); }
            catch (Exception e) { return MISSING; }
        });
    }

    private static void stop(Clip c) {
        if (c == null) return;
        c.stop();
        c.close();
    }
}
