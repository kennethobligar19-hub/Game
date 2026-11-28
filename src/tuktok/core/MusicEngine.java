package tuktok.core;

import javax.sound.sampled.*;
import java.util.Random;

/**
 * Adaptive procedural score. Eight looping layers share one key (A minor, with a C major "hope" layer), one tempo and one
 * length, so any combination sounds right together. The game sets a Mood plus an intensity (0..1) and the engine
 * crossfades the layers smoothly: warm music box and pad in the remembered house, ticking and strings when dread
 * rises, percussion and a driving bass in the chase, everything at once in the boss, and a major-key resolution at the end.
 */
public final class MusicEngine {
    public enum Layer { PAD, BASS, BOX, DARK, STRINGS, TICK, DRIVE, HOPE }

    static final float SR = 22050f;
    static final double BEAT = 0.75, BAR = BEAT * 4;
    static final int BARS = 8;
    public static final double LOOP_SECONDS = BAR * BARS;                    // 24 s, then it repeats seamlessly
    public static int loopSamples() { return (int) Math.round(SR * LOOP_SECONDS); }

    private static final double[] MIX = {0.75, 0.85, 0.8, 0.7, 0.6, 0.6, 0.85, 0.8};     // per-layer loudness
    private final Layer[] layers = Layer.values();
    private final Clip[] clips = new Clip[layers.length];
    private final double[] cur = new double[layers.length], target = new double[layers.length];
    private final double[] lastDb = new double[layers.length];
    private volatile boolean ready, muted, running;
    private double level = 0.56;
    private Mood mood = Mood.SILENT;
    private double silentFor;

    public MusicEngine() {
        Thread t = new Thread(this::build, "music-build");
        t.setDaemon(true);
        t.start();
    }

    private void build() {
        try {
            for (int i = 0; i < layers.length; i++) {
                double[] pcm = generate(layers[i]);
                byte[] b = new byte[pcm.length * 2];
                for (int k = 0; k < pcm.length; k++) { int v = (int) (Math.max(-1, Math.min(1, pcm[k] * MIX[i])) * 30000); b[2 * k] = (byte) v; b[2 * k + 1] = (byte) (v >> 8); }
                Clip c = AudioSystem.getClip();
                c.open(new AudioFormat(SR, 16, 1, true, false), b, 0, b.length);
                clips[i] = c;
                lastDb[i] = 999;
            }
            ready = true;
        } catch (Throwable t) { ready = false; }
    }

    // ---- control --------------------------------------------------------------------------------------------
    public synchronized void setLevel(double l) { level = l; for (int i = 0; i < layers.length; i++) lastDb[i] = 999; }
    public synchronized void setMuted(boolean m) { muted = m; if (m) stopAll(); }
    public synchronized void setMood(Mood m, double intensity) {
        mood = m;
        System.arraycopy(targets(m, intensity), 0, target, 0, target.length);
    }

    /** Target volume (0..1) of each layer, in Layer order, for a mood and an intensity. */
    public static double[] targets(Mood m, double intensity) {
        double I = Math.max(0, Math.min(1, intensity));
        double pad = 0, bass = 0, box = 0, dark = 0, str = 0, tick = 0, drive = 0, hope = 0;
        switch (m) {
            case TITLE:   pad = .5; box = .45; break;
            case PRESENT: pad = .5; dark = .35; str = .1 + .3 * I; tick = .2 + .2 * I; break;
            case PAST:    pad = .4; box = .6; bass = .3; str = .5 * I; tick = .15 * I; break;
            case DREAD:   pad = .3; dark = .55; str = .5 + .3 * I; tick = .5; bass = .4; break;
            case CHASE:   pad = .15; bass = .55; str = .3 + .4 * I; drive = .3 + .6 * I; tick = .1; break;
            case HIDING:  pad = .3; str = .3; tick = .65; bass = .3; dark = .2; break;
            case BOSS1:   bass = .65; str = .6; drive = .6 + .2 * I; dark = .3; break;
            case BOSS2:   pad = .5; box = .4; bass = .5; str = .55; drive = .35 + .2 * I; break;
            case BOSS3:   pad = .6; box = .5; bass = .65; str = .6; drive = .65 + .2 * I; dark = .2; break;
            case HOPE:    hope = .9; break;                                   // only the C major layer: the minor pad would clash with it
            default: break;
        }
        return new double[]{pad, bass, box, dark, str, tick, drive, hope};
    }
    public static double mix(Layer l) { return MIX[l.ordinal()]; }

    /** Called every frame: eases each layer towards its target volume (about a two-second crossfade). */
    public synchronized void update(double dt) {
        if (!ready) return;
        boolean any = false;
        double rate = (mood == Mood.CHASE || mood == Mood.HIDING || mood == Mood.BOSS1 || mood == Mood.BOSS2 || mood == Mood.BOSS3) ? 1.6 : 0.7;
        for (int i = 0; i < layers.length; i++) {
            cur[i] += (target[i] - cur[i]) * Math.min(1, dt * rate);
            if (cur[i] > 0.004) any = true;
        }
        if (muted || level <= 0.001) { stopAll(); return; }
        silentFor = any ? 0 : silentFor + dt;
        if (!any && silentFor > 3) { stopAll(); return; }                     // nothing audible: free the mixer
        if (!running && any) startAll();
        if (!running) return;
        for (int i = 0; i < layers.length; i++) {
            double db = Settings.db(Math.max(0, cur[i]) * level);
            if (Math.abs(db - lastDb[i]) < 0.4) continue;
            lastDb[i] = db;
            try {
                FloatControl fc = (FloatControl) clips[i].getControl(FloatControl.Type.MASTER_GAIN);
                fc.setValue((float) Math.max(fc.getMinimum(), Math.min(fc.getMaximum(), db)));
            } catch (Throwable t) { /* no gain control on this line */ }
        }
    }
    private void startAll() {
        for (int i = 0; i < layers.length; i++) { lastDb[i] = 999; clips[i].setFramePosition(0); }
        for (Clip c : clips) c.loop(Clip.LOOP_CONTINUOUSLY);
        running = true;
    }
    private void stopAll() { if (!running) return; for (Clip c : clips) if (c != null) c.stop(); running = false; }

    // ---- synthesis (also used by the self-test) -------------------------------------------------------------
    private static double hz(int midi) { return 440.0 * Math.pow(2, (midi - 69) / 12.0); }
    // A minor progression: Am, G, F, E (then again with a turn)
    private static final int[][] MINOR = {{57, 60, 64}, {55, 59, 62}, {53, 57, 60}, {52, 56, 59}, {57, 60, 64}, {55, 59, 62}, {53, 57, 60}, {52, 56, 59}};
    private static final int[][] MAJOR = {{60, 64, 67}, {55, 59, 62}, {57, 60, 64}, {53, 57, 60}, {60, 64, 67}, {55, 59, 62}, {53, 57, 60}, {60, 64, 67}};

    /** One full loop of one layer (mono, -1..1). */
    public static double[] generate(Layer l) {
        int n = loopSamples();
        double[] b = new double[n];
        Random rnd = new Random(l.ordinal() * 977L + 13);
        switch (l) {
            case PAD: for (int bar = 0; bar < BARS; bar++) for (int note : MINOR[bar]) { pad(b, bar * BAR, BAR + 0.5, hz(note), 0.10); pad(b, bar * BAR, BAR + 0.5, hz(note) * 1.004, 0.06); } for (int bar = 0; bar < BARS; bar++) pad(b, bar * BAR, BAR + 0.5, hz(MINOR[bar][0] - 12), 0.09); break;
            case BASS: for (int bar = 0; bar < BARS; bar++) { double f = hz(MINOR[bar][0] - 12); double t = bar * BAR; pluck(b, t, f, 0.5, 2.6, 0.35); pluck(b, t + 2 * BEAT, f, 0.38, 2.8, 0.3); pluck(b, t + 3.5 * BEAT, bar % 2 == 0 ? f * 1.5 : f, 0.28, 3.4, 0.2); } break;
            case BOX: melody(b, MINOR, 0.30, 0, true); echo(b, 0.45, 0.33); break;
            case DARK: for (int bar = 0; bar < BARS; bar++) for (int q = 0; q < 4; q++) { int[] ch = MINOR[bar]; double f = hz(ch[(q + bar) % 3] - 12) * 0.9985; swell(b, bar * BAR + q * BEAT, 0.9, f, 0.13); } echo(b, 0.6, 0.3); break;
            case STRINGS: strings(b); break;
            case TICK: tick(b, rnd); break;
            case DRIVE: drive(b, rnd); break;
            default: melody(b, MAJOR, 0.26, 0, false); for (int bar = 0; bar < BARS; bar++) for (int note : MAJOR[bar]) pad(b, bar * BAR, BAR + 0.5, hz(note), 0.11); echo(b, 0.45, 0.35); break;
        }
        double peak = 1e-9; for (double v : b) peak = Math.max(peak, Math.abs(v));
        for (int i = 0; i < n; i++) b[i] = b[i] / peak * 0.9;
        return b;
    }

    private static void add(double[] b, int idx, double v) { b[((idx % b.length) + b.length) % b.length] += v; }     // wraps, so tails loop seamlessly
    private static void pluck(double[] b, double t0, double f, double amp, double decay, double bright) {
        int s = (int) (t0 * SR), len = (int) (SR * Math.min(3.0, 6.0 / decay));
        for (int i = 0; i < len; i++) {
            double t = i / (double) SR, env = Math.exp(-t * decay) * Math.min(1, t * 400);
            add(b, s + i, amp * env * (Math.sin(6.2832 * f * t) + bright * Math.sin(6.2832 * 2 * f * t) + bright * 0.4 * Math.sin(6.2832 * 3.01 * f * t)));
        }
    }
    private static void swell(double[] b, double t0, double dur, double f, double amp) {
        int s = (int) (t0 * SR), len = (int) (SR * dur * 1.6);
        for (int i = 0; i < len; i++) {
            double t = i / (double) SR, x = t / dur;
            double env = x < 1 ? x * x : Math.exp(-(x - 1) * 4);                 // grows into the note, then fades
            add(b, s + i, amp * env * (Math.sin(6.2832 * f * t) + 0.3 * Math.sin(6.2832 * 2 * f * t)));
        }
    }
    private static void pad(double[] b, double t0, double dur, double f, double amp) {
        int s = (int) (t0 * SR), len = (int) (SR * dur);
        double att = 0.9, rel = 0.9;
        for (int i = 0; i < len; i++) {
            double t = i / (double) SR;
            double env = Math.min(1, t / att) * Math.min(1, (dur - t) / rel);
            double w = 1 + 0.004 * Math.sin(t * 0.9);
            add(b, s + i, amp * env * (Math.sin(6.2832 * f * t * w) + 0.35 * Math.sin(6.2832 * 2 * f * t) * (0.6 + 0.4 * Math.sin(t * 0.5))));
        }
    }
    /** The lullaby: eighth-note arpeggios over each chord, with a few notes left out and a few slightly flat. */
    private static void melody(double[] b, int[][] prog, double amp, int octaveShift, boolean uncanny) {
        int[][] pattern = {{0, 1, 2, 1, 0, 1, 2, 3}, {2, 1, 0, 1, 3, 2, 1, 0}};
        for (int bar = 0; bar < BARS; bar++) {
            int[] ch = prog[bar];
            int[] tones = {ch[0] + 12 + octaveShift, ch[1] + 12 + octaveShift, ch[2] + 12 + octaveShift, ch[0] + 24 + octaveShift};
            int[] p = pattern[bar < 4 ? 0 : 1];
            for (int k = 0; k < 8; k++) {
                if (bar % 4 == 3 && k >= 6) continue;                            // breathe at the end of each phrase
                double f = hz(tones[p[k]]);
                if (uncanny && (bar * 8 + k) % 11 == 4) f *= 0.9931;            // a note a little flat: wrong in a way you cannot place
                pluck(b, bar * BAR + k * BEAT / 2, f, amp * (k % 2 == 0 ? 1 : 0.75), 3.6, 0.35);
            }
        }
    }
    private static void echo(double[] b, double delay, double fb) {
        int d = (int) (delay * SR), n = b.length;
        double[] src = b.clone();
        for (int i = 0; i < n; i++) b[i] += fb * src[((i - d) % n + n) % n] + fb * fb * src[((i - 2 * d) % n + n) % n];
    }
    private static void strings(double[] b) {
        int n = b.length;
        for (int i = 0; i < n; i++) {
            double t = i / (double) SR;
            int pair = (int) (t / (2 * BAR)), bar = Math.min(BARS - 1, pair * 2);
            double within = (t % (2 * BAR)) / (2 * BAR);
            double swell = Math.pow(Math.sin(Math.PI * within), 2);
            double r = hz(MINOR[bar][0]);                                        // root, a minor second above, a tritone above: unease
            double trem = 1 + 0.3 * Math.sin(6.2832 * 5.5 * t), vib = 1 + 0.003 * Math.sin(6.2832 * 5 * t);
            double v = Math.sin(6.2832 * r * vib * t) + 0.9 * Math.sin(6.2832 * r * 1.0595 * vib * t) + 0.7 * Math.sin(6.2832 * r * 1.4142 * vib * t) + 0.4 * Math.sin(6.2832 * r * 2 * vib * t);
            b[i] = 0.14 * swell * trem * v;
        }
    }
    private static void tick(double[] b, Random rnd) {
        for (int step = 0; step < BARS * 8; step++) {
            double t = step * BEAT / 2;
            boolean tock = step % 2 == 1;
            pluck(b, t, tock ? 1150 : 1550, 0.22, 85, 0.1);
            for (int i = 0; i < (int) (0.01 * SR); i++) add(b, (int) (t * SR) + i, (rnd.nextDouble() - 0.5) * 0.18 * (1 - i / (0.01 * SR)));
            if (step % 8 == 0) pluck(b, t, 88, 0.45, 22, 0.1);                   // a hollow knock on every bar line
        }
    }
    private static void drive(double[] b, Random rnd) {
        int[] ostinato = {0, 3, 4, 7, 8, 10, 12, 14};
        for (int bar = 0; bar < BARS; bar++) {
            double t0 = bar * BAR, f = hz(MINOR[bar][0] - 12);
            for (int beat = 0; beat < 4; beat++) {
                double t = t0 + beat * BEAT;
                if (beat % 2 == 0) pluck(b, t, 55, 0.8, 18, 0.2);                // kick
                else for (int i = 0; i < (int) (0.12 * SR); i++) add(b, (int) (t * SR) + i, (rnd.nextDouble() - 0.5) * 0.35 * Math.exp(-i / (0.03 * SR)));   // snare
                for (int h = 0; h < 2; h++) { double th = t + h * BEAT / 2; for (int i = 0; i < (int) (0.03 * SR); i++) add(b, (int) (th * SR) + i, (rnd.nextDouble() - 0.5) * (h == 1 ? 0.22 : 0.1) * Math.exp(-i / (0.008 * SR))); }
            }
            for (int s : ostinato) pluck(b, t0 + s * BEAT / 4, f, 0.32, 9, 0.7);
        }
    }
}
