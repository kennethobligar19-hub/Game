package tuktok.core;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.File;

/**
 * Renders the adaptive score to a WAV file so it can be listened to without playing the game. It walks through the
 * moods the game uses, with the same crossfading as the real engine.   java -cp Tuktok.jar tuktok.core.MusicPreview music_preview.wav
 */
public final class MusicPreview {
    private MusicPreview() {}

    private static final Object[][] SCRIPT = {
        {Mood.TITLE, 0.3, 14}, {Mood.PRESENT, 0.15, 14}, {Mood.PAST, 0.1, 14}, {Mood.PAST, 0.8, 12}, {Mood.DREAD, 0.6, 12},
        {Mood.CHASE, 0.2, 10}, {Mood.CHASE, 1.0, 10}, {Mood.HIDING, 0.3, 8}, {Mood.BOSS1, 0.5, 10}, {Mood.BOSS3, 0.9, 12}, {Mood.HOPE, 0.5, 16}};

    /** Mono 16-bit samples for the whole script. */
    public static short[] render() {
        MusicEngine.Layer[] layers = MusicEngine.Layer.values();
        double[][] pcm = new double[layers.length][];
        for (int i = 0; i < layers.length; i++) pcm[i] = MusicEngine.generate(layers[i]);
        int n = MusicEngine.loopSamples(), sr = (int) MusicEngine.SR;
        int total = 0; for (Object[] seg : SCRIPT) total += (int) seg[2] * sr;
        short[] out = new short[total];
        double[] cur = new double[layers.length];
        int pos = 0;
        for (Object[] seg : SCRIPT) {
            double[] target = MusicEngine.targets((Mood) seg[0], (Double) seg[1]);
            double rate = seg[0] == Mood.CHASE || seg[0] == Mood.HIDING || seg[0] == Mood.BOSS1 || seg[0] == Mood.BOSS3 ? 1.6 : 0.7;
            int len = (int) seg[2] * sr;
            for (int s = 0; s < len; s++, pos++) {
                if (s % 441 == 0) for (int i = 0; i < layers.length; i++) cur[i] += (target[i] - cur[i]) * Math.min(1, 0.02 * rate);   // same easing as the engine (50 Hz)
                double v = 0;
                for (int i = 0; i < layers.length; i++) v += pcm[i][pos % n] * MusicEngine.mix(layers[i]) * cur[i];
                out[pos] = (short) (Math.tanh(v * 0.9) * 30000);
            }
        }
        return out;
    }

    public static void main(String[] args) throws Exception {
        short[] s = render();
        byte[] b = new byte[s.length * 2];
        for (int i = 0; i < s.length; i++) { b[2 * i] = (byte) s[i]; b[2 * i + 1] = (byte) (s[i] >> 8); }
        AudioFormat f = new AudioFormat(MusicEngine.SR, 16, 1, true, false);
        File out = new File(args.length > 0 ? args[0] : "music_preview.wav");
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(b), f, s.length), AudioFileFormat.Type.WAVE, out);
        System.out.println("Wrote " + out.getAbsolutePath() + " (" + s.length / (int) MusicEngine.SR + " seconds)");
    }
}
