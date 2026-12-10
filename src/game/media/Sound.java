package game.media;

import java.awt.GraphicsEnvironment;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineListener;

/**
 * The one place that plays a sound (like Images for pictures). A sound is res/sound/NAME.wav, made by tools/MakeSounds; the names are
 * listed in docs/ART_AND_SOUND.md. A missing file plays nothing, so the game runs while the folder is still being filled. Without a screen
 * (the tests) no audio line is ever opened: the requests are only written in the log. One-shots are opened on a background thread.
 *   play(name)      a one-shot effect
 *   loop(name)      keep this loop going: call it every frame while it should sound; endFrame() stops the loops nobody asked for
 *   music(name)     the one music loop (null = silence); asking for the one that is playing changes nothing
 * Nothing starts or stops with a jump: the music crossfades (the old piece fades out while the new one fades in), loops fade in
 * and out, and every one-shot has a few milliseconds of fade at its ends, so no sound clicks on or off.
 *
 * ENCAPSULATION: the cache and the running loops are private; callers only name sounds.
 * DSA: a HashMap cache of the decoded files (a missing one is remembered as missing, so the disk is read once per name); the loops asked
 * for this frame (a Set) are compared with the ones running (a Map): start what is new, stop what is gone;
 * a Map from a sound to its takes, picked at random but never the same one twice running (a step forward of 1 to n-1, modulo n).
 */
public final class Sound {
    private static final String DIR = System.getProperty("sound.root", "res/sound/");
    private static final boolean QUIET = GraphicsEnvironment.isHeadless() || Boolean.getBoolean("sound.off");
    private static final int SAME_SOUND_MS = 60;

    /**
     * The mix: how many dB each file is turned up or down when it is loaded, so the music beds sit at a similar level and the radio's
     * crackle no longer drowns its static (measured: the beds ranged from -14 to -55 dB RMS, the crackle was 30 dB over the static).
     * Applied to the samples, so it can also turn up (the line's own gain control only goes about +6 dB). A file not listed stays as it is.
     */
    private static final Map<String, Double> MIX = Map.ofEntries(
        Map.entry("music/past", 5.0), Map.entry("music/ending", 6.0),
        Map.entry("music/boss", -6.0), Map.entry("music/boss_2", -6.0), Map.entry("music/boss_3", -6.0),
        Map.entry("gunshot", 14.0), Map.entry("front_knock", 6.0), Map.entry("knock", 6.0), Map.entry("lullaby_hum", -12.0),
        Map.entry("radio_static", 12.0), Map.entry("radio_crackle", -11.0), Map.entry("radio_dial", 6.0), Map.entry("radio_music", 6.0));
    /** Sounds heard over and over have a few takes (tools/MakeSounds makes the extra ones by changing the pitch). */
    private static final String[] WALK_SOUNDS = {"step_wood", "step_wood_2", "step_wood_3"};
    private static final String[] RUN_SOUNDS = {"step_run", "step_run_2", "step_run_3"};
    private static final String[] TRAUMA_VOICE = {"trauma_voice", "trauma_voice_2", "trauma_voice_3"};
    private static final Map<String, String[]> TAKES = Map.of(WALK_SOUNDS[0], WALK_SOUNDS, RUN_SOUNDS[0], RUN_SOUNDS, TRAUMA_VOICE[0], TRAUMA_VOICE);
    private static final Map<String, Integer> LAST_TAKE = new HashMap<>();   // which take each one played last
    private static final Random RANDOM = new Random();
    /** Loops are blended over this many seconds where they wrap, so the jump from the last sample to the first never clicks. */
    private static final double SEAM = 0.015;
    /** No sound is turned up past this peak (about -1 dB). */
    private static final double CEILING = 0.89;
    /** Seconds the music takes to fade in and out (they overlap, so a change of music is a crossfade). */
    private static final double MUSIC_IN = 2.0, MUSIC_OUT = 1.6;
    /** Seconds a loop takes to fade in when it is first asked for, and out when it no longer is. */
    private static final double LOOP_IN = 0.6, LOOP_OUT = 0.9;
    /** Seconds of fade at the start and the end of every one-shot, so it never clicks on or off. */
    private static final double EDGE_IN = 0.003, EDGE_OUT = 0.012;
    /** How often the fades are moved on (ms). */
    private static final int FADE_TICK_MS = 15;

    private static final class Data {
        private final AudioFormat format;
        private final byte[] bytes;
        Data(AudioFormat format, byte[] bytes) { this.format = format; this.bytes = bytes; }
        AudioFormat format() { return format; }
        byte[] bytes() { return bytes; }
    }
    private static final Data MISSING = new Data(null, null);
    private static final Map<String, Data> CACHE = new HashMap<>();     // by name only: no sound is both a loop and a one-shot, so a file is mixed one way
    private static final Map<String, Fade> LOOPS = new HashMap<>();     // running loops, fading in, steady or fading out
    private static final Set<String> WANTED = new HashSet<>();          // the loops asked for since the last endFrame()
    private static final Map<String, Long> LAST = new HashMap<>();      // when each one-shot last really played (ms)
    private static final ExecutorService PLAYER = Executors.newSingleThreadExecutor(new DaemonThread());   // one daemon thread opens the one-shots
    /** The volumes of the settings: MAIN is over everything; MUSIC is the music, EFFECTS the one-shots, BACKGROUND the loops. */
    public static final int MAIN = 0, MUSIC = 1, EFFECTS = 2, BACKGROUND = 3;
    private static final double[] VOLUME = {1, 1, 1, 1};
    private static Fade music;                                          // the music now wanted, or null
    private static final List<Fade> LEAVING = new ArrayList<>();        // music that was changed, still fading out
    private static ScheduledExecutorService fader;                      // moves the fades on (started with the first loop or music)

    private Sound() { }

    /** Makes the sound thread: a daemon, so it never keeps the game open. */
    private static final class DaemonThread implements ThreadFactory {
        @Override public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "sound");
            t.setDaemon(true);
            return t;
        }
    }

    /**
     * A looping clip and how loud it is now: `level` (0..1) moves toward `target` at `rate` a second, on top of the settings' volume
     * `base`. One that has faded all the way out is closed.
     */
    private static final class Fade {
        final String name;
        final Clip clip;
        double base, level, target = 1, rate;
        Fade(String name, Clip clip, double base, double fadeIn) { this.name = name; this.clip = clip; this.base = base; rate = 1 / fadeIn; }
        void to(double t, double seconds) { target = t; rate = 1 / Math.max(0.01, seconds); }
        /** One step of the fade; true when it has gone silent for good (closed). */
        boolean step(double dt) {
            level = level < target ? Math.min(target, level + rate * dt) : Math.max(target, level - rate * dt);
            if (level <= 0 && target <= 0) { stop(clip); return true; }
            gain(clip, base * curve(level));
            return false;
        }
    }

    /** Equal-power curve, so a crossfade has no dip in the middle and a fade sounds even to the ear. */
    private static double curve(double level) { return Math.sin(level * Math.PI / 2); }

    /** Opens and starts one sound on the sound thread; the line is closed when it stops (Windows has few lines). */
    private static final class OneShot implements Runnable, LineListener {
        private final String name;
        private final double volume;
        private Clip clip;
        OneShot(String name, double volume) { this.name = name; this.volume = volume; }

        @Override public void run() {
            clip = open(name, volume, false);
            if (clip == null) return;
            clip.addLineListener(this);
            clip.start();
        }

        @Override public void update(LineEvent e) { if (e.getType() == LineEvent.Type.STOP) clip.close(); }
    }

    public static synchronized double volume(int channel) { return VOLUME[channel]; }

    /** Sets a channel (0..1); the music and the loops already sounding change at once. */
    public static synchronized void setVolume(int channel, double v) {
        VOLUME[channel] = Math.max(0, Math.min(1, v));
        if (music != null) music.base = VOLUME[MAIN] * VOLUME[MUSIC];
        for (Fade f : LEAVING) f.base = VOLUME[MAIN] * VOLUME[MUSIC];
        for (Fade f : LOOPS.values()) f.base = VOLUME[MAIN] * VOLUME[BACKGROUND];
    }

    public static void play(String name) { play(name, 1); }

    /**
     * Which file to play for `name`: for a sound with several takes one at random, never the same twice running; otherwise the name
     * itself. Public for the test.
     */
    public static synchronized String take(String name) {
        String[] takes = TAKES.get(name);
        if (takes == null) return name;
        Integer last = LAST_TAKE.get(name);
        int next = last == null ? RANDOM.nextInt(takes.length) : (last + 1 + RANDOM.nextInt(takes.length - 1)) % takes.length;
        LAST_TAKE.put(name, next);
        return takes[next];
    }

    /** A one-shot at `volume` (0..1). The same sound asked for twice within a moment plays once (it is still logged twice). */
    public static synchronized void play(String name, double volume) {
        if (name == null) return;
        long now = System.currentTimeMillis();
        Long last = LAST.put(name, now);
        if (QUIET || last != null && now - last < SAME_SOUND_MS) return;
        double heard = volume * VOLUME[MAIN] * VOLUME[EFFECTS];
        PLAYER.execute(new OneShot(take(name), heard));                     // opening a line takes ms: not on the game's thread
    }

    /** Keeps the loop `name` going. Call it every frame while it should sound. */
    public static synchronized void loop(String name) {
        WANTED.add(name);
        Fade f = LOOPS.get(name);
        if (f != null) { if (f.target < 1) f.to(1, LOOP_IN); return; }   // fading out: it comes back up from where it is
        f = looping(name, VOLUME[MAIN] * VOLUME[BACKGROUND], LOOP_IN);
        if (f != null) LOOPS.put(name, f);
    }

    /** Fades out every loop that was not asked for since the last call. */
    public static synchronized void endFrame() {
        for (Fade f : LOOPS.values()) if (!WANTED.contains(f.name) && f.target > 0) f.to(0, LOOP_OUT);
        WANTED.clear();
    }

    /** The music: one loop at a time; null is silence. A change crossfades: the old piece fades out as the new one fades in. */
    public static synchronized void music(String name) {
        if (Objects.equals(name, music == null ? null : music.name)) return;
        if (music != null) { music.to(0, MUSIC_OUT); LEAVING.add(music); }
        music = null;
        if (name == null) return;
        for (Iterator<Fade> it = LEAVING.iterator(); it.hasNext(); ) {    // changed back before it had gone: it comes up again
            Fade f = it.next();
            if (f.name.equals(name)) { it.remove(); f.to(1, MUSIC_IN); music = f; return; }
        }
        music = looping(name, VOLUME[MAIN] * VOLUME[MUSIC], MUSIC_IN);
    }

    // ---- the inside ----
    /** A loop started silent, to fade in over `fadeIn` s; null when it can't play. */
    private static Fade looping(String name, double volume, double fadeIn) {
        Clip c = open(name, 0, true);
        if (c == null) return null;
        Fade f = new Fade(name, c, volume, fadeIn);
        c.loop(Clip.LOOP_CONTINUOUSLY);
        startFader();
        return f;
    }

    private static void startFader() {
        if (fader != null) return;
        fader = Executors.newSingleThreadScheduledExecutor(new DaemonThread());
        fader.scheduleAtFixedRate(Sound::fadeStep, FADE_TICK_MS, FADE_TICK_MS, TimeUnit.MILLISECONDS);
    }

    /** Moves every fade on by one tick, and lets go of what has gone silent. */
    private static synchronized void fadeStep() {
        double dt = FADE_TICK_MS / 1000.0;
        if (music != null && music.step(dt)) music = null;
        LEAVING.removeIf(f -> f.step(dt));
        LOOPS.values().removeIf(f -> f.step(dt));
    }

    /** A Clip ready to start, or null (no screen, no file, or no free audio line). */
    private static Clip open(String name, double volume, boolean loop) {
        if (QUIET) return null;
        Data d = data(name, loop);
        if (d == MISSING) return null;
        try {
            Clip c = AudioSystem.getClip();
            c.open(d.format(), d.bytes(), 0, d.bytes().length);
            gain(c, volume);
            return c;
        } catch (Exception | LinkageError e) {
            return null;
        }
    }

    /** Turns a clip down to `volume` (0..1); nothing for a missing one, or a line with no volume control. */
    private static void gain(Clip c, double volume) {
        if (c == null || !c.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
        gain.setValue((float) Math.max(gain.getMinimum(), 20 * Math.log10(Math.max(volume, 0.0001))));
    }

    private static synchronized Data data(String name, boolean loop) {   // synchronized: the sound thread reads the cache too
        Data cached = CACHE.get(name);
        if (cached != null) return cached;
        Data made = MISSING;
        File f = new File(DIR + name + ".wav");
        if (f.isFile()) {
            try (AudioInputStream in = AudioSystem.getAudioInputStream(f)) {
                AudioFormat fm = in.getFormat();
                made = new Data(fm, mix(in.readAllBytes(), fm, MIX.getOrDefault(name, 0.0), loop));
                if (!loop) edges(made.bytes(), fm);
            }
            catch (Exception e) { made = MISSING; }
        }
        CACHE.put(name, made);
        return made;
    }

    /**
     * The mix for one file (16-bit PCM; anything else is returned as it is): turned up or down by `db` (never past CEILING), and for a
     * loop the end blended into the start over SEAM s, so it wraps without a click. Public for the test; it changes nothing on disk.
     * DSA: one pass over the interleaved samples; the seam is a linear crossfade of the first and last frames.
     */
    public static byte[] mix(byte[] pcm, AudioFormat f, double db, boolean loop) {
        if (f.getEncoding() != AudioFormat.Encoding.PCM_SIGNED || f.getSampleSizeInBits() != 16 || (db == 0 && !loop)) return pcm;
        int ch = f.getChannels(), n = pcm.length / (2 * ch);
        double[] s = new double[n * ch];
        double peak = 0, gain = Math.pow(10, db / 20);
        for (int i = 0; i < s.length; i++) { s[i] = sample(pcm, 2 * i, f.isBigEndian()) * gain; peak = Math.max(peak, Math.abs(s[i])); }
        if (db > 0 && peak > CEILING) for (int i = 0; i < s.length; i++) s[i] *= CEILING / peak;   // turned up: stop just short of clipping
        int seam = loop ? Math.min(n / 4, (int) (SEAM * f.getSampleRate())) : 0;
        for (int i = 0; i < seam; i++) {                  // the first frames fade in from the frames just before the end
            double w = (i + 1) / (double) (seam + 1);
            for (int c = 0; c < ch; c++) {
                int a = i * ch + c, z = (n - seam + i) * ch + c;
                s[a] = s[a] * w + s[z] * (1 - w);
            }
        }
        double[] cut = seam == 0 ? s : Arrays.copyOf(s, (n - seam) * ch);   // ...and those end frames are dropped
        byte[] out = new byte[cut.length * 2];
        for (int i = 0; i < cut.length; i++) {
            int v = (int) Math.round(Math.max(-1, Math.min(1, cut[i])) * 32767);
            if (f.isBigEndian()) { out[2 * i] = (byte) (v >> 8); out[2 * i + 1] = (byte) v; } else { out[2 * i] = (byte) v; out[2 * i + 1] = (byte) (v >> 8); }
        }
        return out;
    }
    /** A one-shot's first and last few milliseconds faded (16-bit PCM only), so it starts and ends at silence: no click. */
    private static void edges(byte[] pcm, AudioFormat f) {
        if (pcm == null || f.getEncoding() != AudioFormat.Encoding.PCM_SIGNED || f.getSampleSizeInBits() != 16) return;
        int ch = f.getChannels(), n = pcm.length / (2 * ch);
        int in = Math.min(n / 4, (int) (EDGE_IN * f.getSampleRate())), out = Math.min(n / 4, (int) (EDGE_OUT * f.getSampleRate()));
        for (int i = 0; i < n; i++) {
            double w = i < in ? i / (double) in : i >= n - out ? (n - 1 - i) / (double) out : 1;
            if (w >= 1) { if (i >= in && i < n - out) i = n - out - 1; continue; }   // skip the untouched middle
            for (int c = 0; c < ch; c++) {
                int o = 2 * (i * ch + c);
                int v = (int) Math.round(sample(pcm, o, f.isBigEndian()) * w * 32768);
                v = Math.max(-32768, Math.min(32767, v));
                if (f.isBigEndian()) { pcm[o] = (byte) (v >> 8); pcm[o + 1] = (byte) v; } else { pcm[o] = (byte) v; pcm[o + 1] = (byte) (v >> 8); }
            }
        }
    }

    private static double sample(byte[] b, int o, boolean bigEndian) {
        return (bigEndian ? (b[o] << 8) | (b[o + 1] & 255) : (b[o + 1] << 8) | (b[o] & 255)) / 32768.0;
    }

    private static void stop(Clip c) {
        if (c == null) return;
        c.stop();
        c.close();
    }
}
