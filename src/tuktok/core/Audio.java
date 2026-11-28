package tuktok.core;

import javax.sound.sampled.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** Procedural sound: every effect is synthesised in code, so the game ships with no audio files. */
public final class Audio {
    private static final float SR = 22050f;
    private final Map<String, byte[]> cache = new HashMap<>();
    private final Random rnd = new Random(7);
    private boolean enabled = true, muted;
    private Clip rain, drone;
    private boolean wantRain;
    private final MusicEngine engine = new MusicEngine();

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
    /** Call every frame so layers can crossfade. */
    public void update(double dt) { engine.update(dt); }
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
    public void setDread(double d) { dread = d; gain(drone, -40 + 34 * d + Settings.db(Settings.master * Settings.ambience)); }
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
        gain(rain, Settings.db(Settings.master * Settings.ambience));
        engine.setLevel(Settings.master * Settings.music);
        setDread(dread);
    }

    // ---- effects ----------------------------------------------------------------------------
    public void knock()   { play("knock", () -> { double[] s = new double[(int) (SR * .7)]; for (int k = 0; k < 3; k++) thump(s, k * .2, 80, 26, .9); return s; }, .8); }
    public void step()    { play("step", () -> noise(.06, .5, 35, .3), .25); }
    public void pickup()  { play("pickup", () -> tones(new double[]{660, 990}, .09, .5), .5); }
    public void solve()   { play("solve", () -> tones(new double[]{392, 494, 587, 784}, .13, .5), .6); }
    public void door()    { play("door", () -> { double[] s = new double[(int) (SR * .5)]; thump(s, 0, 60, 14, .9); for (int i = 0; i < s.length; i++) s[i] += Math.sin(i / SR * 6.28 * (140 - 60 * i / (double) s.length)) * .15 * (1 - i / (double) s.length); return s; }, .6); }
    public void thunder() { play("thunder", () -> noise(2.0, .8, 2.2, .08), .7); }
    public void heart()   { play("heart", () -> { double[] s = new double[(int) (SR * .5)]; thump(s, 0, 52, 22, 1); thump(s, .17, 46, 26, .7); return s; }, .7); }
    public void hit()     { play("hit", () -> { double[] s = new double[(int) (SR * .35)]; for (int i = 0; i < s.length; i++) { double t = i / SR; s[i] = (Math.sin(6.28 * (300 - 500 * t) * t) + Math.sin(6.28 * 211 * t) * .6) * Math.exp(-t * 9) * .6; } return s; }, .6); }
    public void bang()    { play("bang", () -> noise(.5, .9, 12, .6), .9); }
    public void glitch()  { play("glitch", () -> { double[] s = new double[(int) (SR * .25)]; for (int i = 0; i < s.length; i++) s[i] = (((i / 90) % 2 == 0) ? 1 : -1) * rnd.nextDouble() * .3 * (1 - i / (double) s.length); return s; }, .4); }
    public void creak()   { play("creak", () -> { double[] s = new double[(int) (SR * .7)]; for (int i = 0; i < s.length; i++) { double t = i / SR, f = 120 - 45 * t / .7 + Math.sin(t * 40) * 3; double env = Math.pow(Math.sin(Math.PI * t / .7), 2); s[i] = (Math.sin(6.2832 * f * t) + .5 * Math.sin(6.2832 * 2.01 * f * t) + (rnd.nextDouble() - .5) * .4) * env * .45; } return s; }, .5); }
    public void whisper() { play("whisper", () -> { double[] s = new double[(int) (SR * 1.5)]; double y = 0; for (int i = 0; i < s.length; i++) { double t = i / SR; y += (rnd.nextDouble() * 2 - 1 - y) * .5; s[i] = y * Math.sin(Math.PI * t / 1.5) * (0.5 + 0.5 * Math.sin(t * 26)) * .8; } return s; }, .45); }
    public void farKnock() { play("farknock", () -> { double[] s = new double[(int) (SR * .8)]; for (int k = 0; k < 3; k++) thump(s, k * .22, 120, 34, .6); return s; }, .35); }
    public void tick()    { play("tick", () -> tones(new double[]{1200}, .03, .3), .25); }

    // ---- synthesis --------------------------------------------------------------------------
    private interface Gen { double[] make(); }

    private void play(String key, Gen gen, double vol) {
        if (!enabled || muted) return;
        try {
            double lvl = Settings.master * Settings.effects;
            if (lvl < 0.01) return;
            byte[] b = cache.computeIfAbsent(key, k -> pcm(gen.make(), vol * lvl));
            Clip c = AudioSystem.getClip();
            c.open(new AudioFormat(SR, 16, 1, true, false), b, 0, b.length);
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
}
