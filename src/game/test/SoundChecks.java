package game.test;

import game.story.boss.BossFight;
import game.ui.Input;
import game.Sound;
import game.puzzle.*;
import game.puzzle.dots.*;
import game.rooms.LivingRoom;
import game.rooms.PresentLivingRoom;
import game.rooms.TangledRoom;
import game.world.Door;
import game.world.World;
import game.engine.Session;
import java.awt.event.KeyEvent;
import java.util.*;
import static game.test.PuzzleTest.*;
import static game.test.EndgameChecks.*;
import static game.test.NightChecks.*;

/** The mix of the sounds and what the game plays. Run through game.test.PuzzleTest. */
@SuppressWarnings("unchecked")
final class SoundChecks {
    private SoundChecks() { }

    /**
     * Without a screen game.Sound opens no audio line, but it logs every request: so the hooks can be checked even before the files exist.
     * (That every name is one tools/MakeSounds makes is checked by tools.ToolsCheck.)
     */
    @SuppressWarnings("unchecked")
    /* The mix: a level change in dB, a ceiling when turning up, and a loop whose wrap no longer jumps. */
    static void mixChecks() {
        javax.sound.sampled.AudioFormat f = new javax.sound.sampled.AudioFormat(22050, 16, 1, true, false);
        int n = 2205;
        short[] ramp = new short[n];                          // a quiet ramp from 0 up to 0.05: its wrap jumps by 0.05
        for (int i = 0; i < n; i++) ramp[i] = (short) (1638.0 * i / (n - 1));
        double[] up = samples(Sound.mix(pcm(ramp), f, 20, false));
        check(up.length == n && Math.abs(up[n - 1] / (1638 / 32768.0) - 10) < 0.05, "+20 dB makes a sound 10 times louder");
        double[] loud = samples(Sound.mix(pcm(new short[] {16000, -16000, 16000, -16000}), f, 12, false));
        check(Math.abs(peak(loud) - 0.89) < 0.01, "turning up never goes past the ceiling (about -1 dB)");
        double[] down = samples(Sound.mix(pcm(new short[] {16000}), f, -6, false));
        check(Math.abs(down[0] - 16000 / 32768.0 * 0.501) < 0.001, "-6 dB halves it");
        double[] loop = samples(Sound.mix(pcm(ramp), f, 0, true));
        double jump = Math.abs(loop[0] - loop[loop.length - 1]), step = 0.05 / (n - 1);
        check(loop.length < n && jump < 20 * step, "a loop is blended where it wraps: the jump is gone (" + jump + ")");
        check(Sound.mix(pcm(ramp), f, 0, false).length == 2 * n, "a one-shot with no level change is untouched");
    }
    static byte[] pcm(short[] s) {
        byte[] b = new byte[2 * s.length];
        for (int i = 0; i < s.length; i++) { b[2 * i] = (byte) s[i]; b[2 * i + 1] = (byte) (s[i] >> 8); }
        return b;
    }
    static double[] samples(byte[] b) {
        double[] s = new double[b.length / 2];
        for (int i = 0; i < s.length; i++) s[i] = ((b[2 * i + 1] << 8) | (b[2 * i] & 255)) / 32768.0;
        return s;
    }

    static void soundChecks() throws Exception {
        System.out.println("11) sounds: a missing file plays nothing, loops end with their reason, and the game asks for its sounds");
        Sound.clearLog();
        Sound.play("no_such_sound");
        check(Sound.recent().contains("no_such_sound"), "a sound with no file is asked for, and nothing breaks");
        Sound.loop("radio_static"); Sound.endFrame();
        boolean on = Sound.loopsNow().contains("radio_static");
        Sound.endFrame();
        check(on && Sound.loopsNow().isEmpty(), "a loop runs while it is asked for every frame, and stops the frame it is not");
        Sound.clearLog(); Sound.music("music/past"); Sound.music("music/past");
        check(Sound.recent().size() == 1 && "music/past".equals(Sound.musicNow()), "asking for the music that plays changes nothing");
        mixChecks();

        World present = new World(); present.addRoom(new PresentLivingRoom()); present.start(PresentLivingRoom.ID);
        World past = new World(); past.addRoom(new LivingRoom()); past.start(LivingRoom.ID);
        Session s = new Session(present, past);
        game.ui.Input in = new game.ui.Input();
        skipOpening(s, in);
        s.update(0.016, in);
        check("music/present_room".equals(Sound.musicNow()), "the Present starts near silent (its room tone)");
        fragQueue(s).add(Fragments.RADIO);
        Sound.clearLog();
        boolean shimmered = false;
        for (int i = 0; i < 400; i++) { s.update(0.016, in); shimmered |= Sound.loopsNow().contains("frag_shimmer"); }
        List<String> heard = Sound.recent();
        check(heard.containsAll(List.of("frag_crack", "frag_burst", "frag_fly", "frag_land_1")) && heard.indexOf("frag_burst") < heard.indexOf("frag_land_1"),
                "a fragment: crack, burst, flight, then the landing tink " + heard);
        check(shimmered && !Sound.loopsNow().contains("frag_shimmer"), "its shimmer loops while it hangs and stops once it is gone");
        in.keyPressed(key(true, KeyEvent.VK_LEFT));
        Sound.clearLog();
        for (int i = 0; i < 40; i++) s.update(0.016, in);
        check(Collections.frequency(Sound.recent(), "step_present") >= 2, "walking in the Present: a heavy footstep every few ticks");

        Inventory bag = new Inventory();
        Interactions r = new Interactions(bag, new WaterPuzzle());
        Door locked = new Door(0, 0, 8, 32, game.world.Direction.WEST, "x", 0, 0).lockedWith("officekey", "Locked.");
        check("door_locked".equals(r.door(locked, null).sound) && "door_open".equals(r.door(locked, Items.OFFICE_KEY).sound), "a locked door rattles; the key opens it with a creak");
        Door shadowed = new game.world.ShadowDoor(0, 0, 8, 32, game.world.Direction.WEST, "x", 0, 0, radioPiece.id, "A shadow.");
        check("shadow_lifted".equals(r.door(shadowed, radioPiece).sound), "a shadowed door crumbles away with its own sound (Door.unlockSound is overridden)");
        check("item_pickup".equals(r.use("dishes", null).sound), "taking the glass from the drawer makes a pickup sound");

        game.story.boss.BossFight boss = new game.story.boss.BossFight();
        World ew = endgameWorld();
        ew.enterAt(TangledRoom.ID, s.player(), game.story.boss.BossFight.START_X, game.story.boss.BossFight.START_Y);
        Set<String> fight = new HashSet<>();
        boss.start(s.player());
        for (int i = 0; i < 1500; i++) { Sound.clearLog(); boss.update(0.016, s.player(), ew.getCurrent()); fight.addAll(Sound.recent()); }
        check(fight.containsAll(List.of("shadow_appear", "boss_flash_charge", "boss_flash", "player_hurt")),
                "the boss (he stands still): it appears with a growl, the camera charges and flashes, and he is hurt " + fight);
    }


    /** The largest absolute sample value. */
    static double peak(double[] samples) {
        double best = 0;
        for (double v : samples) best = Math.max(best, Math.abs(v));
        return best;
    }
}
