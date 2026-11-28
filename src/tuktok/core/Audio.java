package tuktok.core;

import javax.sound.sampled.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Procedural sound: every effect is synthesised in code, so the game ships with no audio files.
 * Effects can come from a direction (pan -1 = left .. 1 = right), and each meaningful one shows a caption
 * when sound captions are on. duck() makes a moment of near silence (used just before a knock).
 */
public final class Audio {
    private static final float SR = 22050f;
    private final Map<String, byte[]> cache = new HashMap<>();
    private final Random rnd = new Random(7);
    private boolean enabled = true, muted;
    private Clip rain, drone;
    private boolean wantRain;
    private final MusicEngine engine = new MusicEngine();
    // ducking: music and loops fall almost silent for a moment, then come back
    private double duckT, duck = 1, appliedDuck = 1;

    public Audio() {
        try {
            rain = loop(noise(2.0, 0.22, 0, 0.3), 0.8);
            drone = loop(droneWave(4.0), 0.9);
        } catch (Throwable t) { enabled = false; }
    }

    public boolean isMuted() { return muted; }
    public void toggleMute() {
        muted = !muted;
        engine.setMuted(muted);
        if (muted) { stopLoop(rain); stopLoop(drone); } else if (rain != null) { if (loopsOn) startLoops(); }
    }
    private boolean loopsOn;
    /** Tells the adaptive score what the game feels like right now (see MusicEngine). */
    public void setMood(Mood m, double intensity) { engine.setMood(m, intensity); }
    /** Call every frame so layers can crossfade and a duck can fade in and out. */
    public void update(double dt) {
        engine.update(dt);
        duckT = Math.max(0, duckT - dt);
        double target = duckT > 0 ? 0.06 : 1;
        duck += (target - duck) * Math.min(1, dt * (target < duck ? 6 : 1.5));
        if (Math.abs(duck - appliedDuck) > 0.01) { appliedDuck = duck; applyLoopLevels(); }
    }
    /** Near silence for a moment: the music, rain and drone fall away (just before a knock). */
    public void duck(double seconds) { duckT = Math.max(duckT, seconds); }
    /** Rain is only for the present-day house, the title and the opening. Everywhere else it would be out of place. */
    public void setRain(boolean on) {
        wantRain = on;
        if (rain == null || muted) return;
        if (on) start(rain); else rain.stop();
    }
    public void startLoops() { loopsOn = true; applySettings(); if (muted) return; start(drone); if (wantRain) start(rain); }
    public void stopLoops() { loopsOn = false; stopLoop(rain); stopLoop(drone); }
    private void start(Clip c) { if (c != null && !c.isRunning()) { c.setFramePosition(0); c.loop(Clip.LOOP_CONTINUOUSLY); } }
    private void stopLoop(Clip c) { if (c != null) c.stop(); }
    private double dread = 0.3;
    /** Dread level 0..1 changes the drone volume. */
    public void setDread(double d) { dread = d; gain(drone, -40 + 34 * d + Settings.db(Settings.master * Settings.ambience * duck)); }
    private void gain(Clip c, double db) {
        if (c == null) return;
        try {
            FloatControl fc = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
            fc.setValue((float) Math.max(fc.getMinimum(), Math.min(fc.getMaximum(), db)));
        } catch (Throwable t) { /* gain unsupported on this line */ }
    }
    /** Re-applies the volume sliders to the running loops and forgets cached (already scaled) effects. */
    public void applySettings() {
        cache.clear();
        applyLoopLevels();
    }
    /** The volume of the music and the looping rain and drone (the sliders, times any duck in progress). */
    private void applyLoopLevels() {
        gain(rain, Settings.db(Settings.master * Settings.ambience * duck));
        engine.setLevel(Settings.master * Settings.music * duck);
        setDread(dread);
    }

    // ---- effects ----------------------------------------------------------------------------
    public void knock()   { knockAt(0); }
    /** Three knocks from a direction. */
    public void knockAt(double pan) { play("knock", () -> { double[] s = new double[(int) (SR * .7)]; for (int k = 0; k < 3; k++) thump(s, k * .2, 80, 26, .9); return s; }, .8, pan); Captions.add("cap.knock", pan); }
    /** One knock (the rhythm puzzle). */
    public void tap()     { play("tap", () -> { double[] s = new double[(int) (SR * .3)]; thump(s, 0, 80, 26, .9); return s; }, .8, 0); }
    public void step()    { play("step", () -> noise(.06, .5, 35, .3), .25, 0); }
    public void pickup()  { play("pickup", () -> tones(new double[]{660, 990}, .09, .5), .5, 0); }
    public void solve()   { play("solve", () -> tones(new double[]{392, 494, 587, 784}, .13, .5), .6, 0); }
    public void door()    { play("door", () -> { double[] s = new double[(int) (SR * .5)]; thump(s, 0, 60, 14, .9); for (int i = 0; i < s.length; i++) s[i] += Math.sin(i / SR * 6.28 * (140 - 60 * i / (double) s.length)) * .15 * (1 - i / (double) s.length); return s; }, .6, 0); Captions.add("cap.door", 0); }
    public void thunder() { play("thunder", () -> noise(2.0, .8, 2.2, .08), .7, 0); Captions.add("cap.thunder", 0); }
    public void heart()   { play("heart", () -> { double[] s = new double[(int) (SR * .5)]; thump(s, 0, 52, 22, 1); thump(s, .17, 46, 26, .7); return s; }, .7, 0); Captions.add("cap.heart", 0); }
    public void hit()     { play("hit", () -> { double[] s = new double[(int) (SR * .35)]; for (int i = 0; i < s.length; i++) { double t = i / SR; s[i] = (Math.sin(6.28 * (300 - 500 * t) * t) + Math.sin(6.28 * 211 * t) * .6) * Math.exp(-t * 9) * .6; } return s; }, .6, 0); }
    public void bang()    { play("bang", () -> noise(.5, .9, 12, .6), .9, 0); Captions.add("cap.bang", 0); }
    public void glitch()  { play("glitch", () -> { double[] s = new double[(int) (SR * .25)]; for (int i = 0; i < s.length; i++) s[i] = (((i / 90) % 2 == 0) ? 1 : -1) * rnd.nextDouble() * .3 * (1 - i / (double) s.length); return s; }, .4, 0); Captions.add("cap.glitch", 0); }
    public void creak()   { play("creak", () -> { double[] s = new double[(int) (SR * .7)]; for (int i = 0; i < s.length; i++) { double t = i / SR, f = 120 - 45 * t / .7 + Math.sin(t * 40) * 3; double env = Math.pow(Math.sin(Math.PI * t / .7), 2); s[i] = (Math.sin(6.2832 * f * t) + .5 * Math.sin(6.2832 * 2.01 * f * t) + (rnd.nextDouble() - .5) * .4) * env * .45; } return s; }, .5, 0); Captions.add("cap.creak", 0); }
    public void whisper() { whisperAt(0); }
    public void whisperAt(double pan) { play("whisper", () -> { double[] s = new double[(int) (SR * 1.5)]; double y = 0; for (int i = 0; i < s.length; i++) { double t = i / SR; y += (rnd.nextDouble() * 2 - 1 - y) * .5; s[i] = y * Math.sin(Math.PI * t / 1.5) * (0.5 + 0.5 * Math.sin(t * 26)) * .8; } return s; }, .45, pan); Captions.add("cap.whisper", pan); }
    public void farKnock() { farKnockAt(0); }
    public void farKnockAt(double pan) { play("farknock", () -> { double[] s = new double[(int) (SR * .8)]; for (int k = 0; k < 3; k++) thump(s, k * .22, 120, 34, .6); return s; }, .35, pan); Captions.add("cap.farknock", pan); }
    public void tick()    { play("tick", () -> tones(new double[]{1200}, .03, .3), .25, 0); }
    /** A tricycle putters past in the street, from one side to the other (dir -1 = going left, 1 = going right). */
    public void tricycle(int dir) {
        play("tricycle" + dir, () -> tricycleWave(), .45, dir < 0 ? 2 : -2);
        Captions.add("cap.tricycle", 0);
    }
    /** Neighbours talking over the fence, muffled by the walls. */
    public void murmur(double pan) { play("murmur", () -> murmurWave(), .5, pan); Captions.add("cap.murmur", pan); }
    /** A taho vendor's call, far down the street in the morning. */
    public void taho(double pan) { play("taho", () -> tahoWave(), .35, pan); Captions.add("cap.taho", pan); }

    // ---- synthesis --------------------------------------------------------------------------
    private interface Gen { double[] make(); }

    /**
     * Plays a sound. pan: -1 left .. 1 right. A pan beyond +-1 (+-2) means "sweep across": the sound moves from that
     * side to the other while it plays (a passing tricycle).
     */
    private void play(String key, Gen gen, double vol, double pan) {
        if (!enabled || muted) return;
        try {
            double lvl = Settings.master * Settings.effects;
            if (lvl < 0.01) return;
            long panStep = Math.round(pan * 4);                      // nine directions are plenty, and keep the cache small
            byte[] b = cache.computeIfAbsent(key + "@" + panStep, k -> stereo(gen.make(), vol * lvl, panStep / 4.0));
            Clip c = AudioSystem.getClip();
            c.open(new AudioFormat(SR, 16, 2, true, false), b, 0, b.length);
            c.addLineListener(e -> { if (e.getType() == LineEvent.Type.STOP) c.close(); });
            c.start();
        } catch (Throwable t) { /* no audio device: ignore */ }
    }
    private Clip loop(double[] s, double vol) throws Exception {
        byte[] b = pcm(s, vol);
        Clip c = AudioSystem.getClip();
        c.open(new AudioFormat(SR, 16, 1, true, false), b, 0, b.length);
        return c;
    }
    private static byte[] pcm(double[] s, double vol) {
        byte[] b = new byte[s.length * 2];
        for (int i = 0; i < s.length; i++) {
            int v = (int) (Math.max(-1, Math.min(1, s[i] * vol)) * 32000);
            b[2 * i] = (byte) v; b[2 * i + 1] = (byte) (v >> 8);
        }
        return b;
    }
    /** Left and right channels with an equal-power pan. A pan of +-2 sweeps from that side to the other. */
    static byte[] stereo(double[] s, double vol, double pan) {
        byte[] b = new byte[s.length * 4];
        for (int i = 0; i < s.length; i++) {
            double p = pan;
            if (pan > 1.5) p = 1 - 2.0 * i / s.length;               // right to left
            else if (pan < -1.5) p = -1 + 2.0 * i / s.length;        // left to right
            double angle = (p + 1) * Math.PI / 4;
            double l = Math.cos(angle) * 1.414, r = Math.sin(angle) * 1.414;
            int vl = (int) (Math.max(-1, Math.min(1, s[i] * vol * Math.min(1, l))) * 32000);
            int vr = (int) (Math.max(-1, Math.min(1, s[i] * vol * Math.min(1, r))) * 32000);
            b[4 * i] = (byte) vl; b[4 * i + 1] = (byte) (vl >> 8);
            b[4 * i + 2] = (byte) vr; b[4 * i + 3] = (byte) (vr >> 8);
        }
        return b;
    }
    /** Low-passed noise. rate = exponential decay per second (0 = constant, so it can loop); lp = filter coefficient. */
    private double[] noise(double sec, double amp, double rate, double lp) {
        double[] s = new double[(int) (SR * sec)];
        double y = 0;
        for (int i = 0; i < s.length; i++) {
            y += (rnd.nextDouble() * 2 - 1 - y) * lp;
            s[i] = y * amp * Math.exp(-i / SR * rate) * 3;
        }
        return s;
    }
    private double[] droneWave(double sec) {
        double[] s = new double[(int) (SR * sec)];
        for (int i = 0; i < s.length; i++) {
            double t = i / SR;
            s[i] = (Math.sin(6.2832 * 55 * t) + Math.sin(6.2832 * 55.25 * t) * .8 + Math.sin(6.2832 * 82.5 * t) * .4 + Math.sin(6.2832 * 116.5 * t) * .15) * .3;
        }
        return s;
    }
    private void thump(double[] s, double at, double hz, double decay, double amp) {
        int st = (int) (at * SR);
        for (int i = st; i < s.length; i++) {
            double t = (i - st) / SR;
            s[i] += (Math.sin(6.2832 * hz * t) * Math.exp(-t * decay) + (rnd.nextDouble() - .5) * Math.exp(-t * 70) * .6) * amp;
            if (t > .25) break;
        }
    }
    private double[] tones(double[] hz, double each, double amp) {
        int n = (int) (SR * each);
        double[] s = new double[n * hz.length];
        for (int k = 0; k < hz.length; k++)
            for (int i = 0; i < n; i++) s[k * n + i] = Math.sin(6.2832 * hz[k] * i / SR) * Math.exp(-i / (double) n * 3) * amp;
        return s;
    }
    /** A small two-stroke engine passing by: a buzzing putter that swells, drops in pitch as it passes, and fades. */
    private double[] tricycleWave() {
        double sec = 3.6;
        double[] s = new double[(int) (SR * sec)];
        double phase = 0, y = 0;
        for (int i = 0; i < s.length; i++) {
            double t = i / SR;
            double f = 42 * (1 + 0.07 * Math.tanh((sec / 2 - t) * 2.5)) + Math.sin(t * 9) * 1.5;    // pitch drops as it passes
            phase += f / SR;
            double cyc = phase - Math.floor(phase);
            double pulse = cyc < 0.18 ? 1 - cyc / 0.18 : 0;                                         // one "putt" per engine turn
            y += (rnd.nextDouble() * 2 - 1 - y) * 0.3;
            double env = Math.exp(-Math.pow((t - sec / 2) / (sec / 3.6), 2));
            s[i] = (pulse * 0.8 + y * 0.25 + Math.sin(6.2832 * f * 2 * t) * 0.15) * env * 0.7;
        }
        return s;
    }
    /** Several people talking behind a wall: buzzing voices that rise and fall in syllables, heavily muffled. */
    private double[] murmurWave() {
        double sec = 3.0;
        double[] s = new double[(int) (SR * sec)];
        double[] f0 = {120, 175, 210}, rate = {3.7, 4.4, 3.1}, ph = {0.3, 1.9, 4.2};
        for (int v = 0; v < 3; v++) {
            double y = 0;
            for (int i = 0; i < s.length; i++) {
                double t = i / SR;
                double syll = Math.max(0, Math.sin(6.2832 * rate[v] * t + ph[v])) * (0.6 + 0.4 * Math.sin(t * 1.3 + v));
                double f = f0[v] * (1 + 0.08 * Math.sin(t * 2.1 + v));
                double voice = Math.sin(6.2832 * f * t) + 0.5 * Math.sin(6.2832 * 2 * f * t) + 0.25 * Math.sin(6.2832 * 3 * f * t);
                y += (voice - y) * 0.08;                                                              // through the wall
                s[i] += y * syll * 0.35 * Math.sin(Math.PI * t / sec);
            }
        }
        return s;
    }
    /** "Ta-hooo": two long sung notes from far away. */
    private double[] tahoWave() {
        double sec = 2.2;
        double[] s = new double[(int) (SR * sec)];
        double y = 0;
        for (int i = 0; i < s.length; i++) {
            double t = i / SR;
            double f = t < 0.45 ? 330 : 262;
            double env = t < 0.45 ? Math.sin(Math.PI * t / 0.45) * 0.8 : Math.sin(Math.PI * Math.min(1, (t - 0.45) / 1.6)) * Math.exp(-(t - 0.45) * 0.6);
            double vib = 1 + 0.012 * Math.sin(6.2832 * 5.5 * t);
            double voice = Math.sin(6.2832 * f * vib * t) + 0.6 * Math.sin(6.2832 * 2 * f * vib * t) + 0.3 * Math.sin(6.2832 * 3 * f * vib * t);
            y += (voice - y) * 0.2;
            s[i] = y * env * 0.4;
        }
        return s;
    }
}
