package tools;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/**
 * Makes the sounds of docs/ART_AND_SOUND.md with the ElevenLabs sound-effects API, as .wav files in res/sound/ (the loops in res/sound/music/).
 * It needs the network and a key, so ToolsCheck does not run it (like MakeLivedInArt). From the project folder:
 *     java -cp out tools.MakeSounds --dry          list every sound and what it would cost; calls nothing, needs no key
 *     java -cp out tools.MakeSounds [budget]       make the missing ones, never spending more than `budget` credits (default 10000)
 * The key is read from the ELEVENLABS_API_KEY environment variable. A file that is already there is skipped, so running it again never
 * pays twice: delete a file to make it again.
 *
 * INHERITANCE / POLYMORPHISM: extends ArtTool; run() is the one call, like every Make*Art tool.
 * COMPOSITION: the tool HAS an ElevenLabs client and the tables of Sounds and Variants.
 * DSA: an ordered List table, most important first (the "Start here" sounds), so a budget that runs out still leaves the ones that matter;
 * a greedy budget check before every call, with the cost per second measured from the account after each call; linear-interpolation
 * resampling makes the pitch variants (a higher landing per fragment, a lower knock, a calmer boss loop) without paying for them.
 */
final class MakeSounds extends ArtTool {
    private static final int DEFAULT_BUDGET = 10_000;
    private static final double CREDITS_PER_SECOND = 40;               // the published price with a set length; measured again as it goes

    /** One sound to ask for. `name` is the file name without .wav ("music/past" goes in the music folder). */
    static final class Sound {
        private final String name;
        private final double seconds;
        private final boolean loop;
        private final String prompt;
        Sound(String name, double seconds, boolean loop, String prompt) { this.name = name; this.seconds = seconds; this.loop = loop; this.prompt = prompt; }
        String name() { return name; }
        double seconds() { return seconds; }
        boolean loop() { return loop; }
        String prompt() { return prompt; }
        int cost(double rate) { return (int) Math.ceil(seconds * rate); }
    }

    /** A copy of another sound, `semitones` higher (or lower) and `gain` as loud. It costs nothing. */
    static final class Variant {
        private final String name;
        private final String from;
        private final double semitones;
        private final double gain;
        Variant(String name, String from, double semitones, double gain) { this.name = name; this.from = from; this.semitones = semitones; this.gain = gain; }
        String name() { return name; }
        String from() { return from; }
        double semitones() { return semitones; }
        double gain() { return gain; }
    }

    private static Sound sfx(String name, double seconds, String prompt) { return new Sound(name, seconds, false, prompt); }
    private static Sound loop(String name, double seconds, String prompt) { return new Sound(name, seconds, true, prompt); }

    /** In the order of docs/ART_AND_SOUND.md, "Start here" first. */
    static final List<Sound> SOUNDS = List.of(
            // ---- start here ----
            sfx("step_wood", 0.5, "a single soft footstep on an old wooden floorboard indoors, close, dry"),
            sfx("door_open", 1.5, "an old wooden interior door opening slowly with a short creak and a latch click"),
            sfx("door_locked", 0.8, "a locked wooden door handle rattled briefly, then a dull thunk, the door does not open"),
            sfx("item_pickup", 0.5, "a small object picked up, a short soft pop with a light cloth rustle"),
            sfx("bag_click", 0.5, "a soft quiet click of a small leather bag clasp"),
            sfx("page_flip", 0.8, "a single notebook page turning, dry paper rustle, close"),
            sfx("frag_burst", 1.2, "a bright magical glass shing, a burst of light, crystalline shimmer ringing out"),
            sfx("frag_fly", 1.0, "a rising airy whoosh with a trail of tiny tinkling glass sparkles"),
            sfx("frag_land_1", 0.6, "one clean delicate glass tink, a single small crystal note, short decay"),
            loop("radio_static", 3.0, "old radio static hiss between stations, steady soft white noise with faint crackles"),
            loop("siren", 8, "a police siren wailing at night, heard from inside a house down the street, slow rising and falling wail, distant, light echo, no voices"),
            sfx("radio_music", 3.5, "clean warm soft piano music from a small old radio speaker, starting at once with no click or static before it"),
            sfx("safe_beep", 0.5, "a single short electronic keypad beep of a small safe"),
            loop("music/past", 15, "warm faded dreamy music box melody with soft piano and a gentle hum, a nostalgic childhood memory, slow"),
            loop("music/chase", 10, "fast heavy low pulse with a deep breathing growl, rising horror tension, dark chase ambience"),
            loop("music/boss", 12, "a huge low distorted drone, deep rumbling sub bass, menacing horror boss ambience"),
            // ---- music and ambience ----
            loop("music/present_room", 10, "near silence, quiet empty room tone, a distant slow clock ticking, faint wind outside, cold and lonely"),
            loop("music/darkening", 8, "a heartbeat getting louder and faster with a low muffled ringing in the ears, unsettling"),
            loop("music/hidden_room", 10, "a cold hollow drone with a faint glass shimmer, an empty dark room, eerie ambience"),
            loop("music/ending", 12, "slow warm gentle resolution, soft piano chords and strings, peaceful, a low drone fading away"),
            // ---- player and house ----
            sfx("step_run", 0.5, "a single quick running footstep on a wooden floor, close"),
            sfx("step_present", 0.6, "a single heavy slow footstep on an old wooden floor in a silent empty house"),
            sfx("door_close", 1.0, "a wooden interior door closing with a soft thud and a latch click"),
            loop("shadow_whisper", 3.0, "faint eerie overlapping whispers, breathy and unintelligible, a dark presence"),
            sfx("shadow_lifted", 2.0, "a dark shadow crumbling away into dust with a soft rush, ending with a gentle glass chime"),
            sfx("remnant_fade", 2.0, "a soft breathy sigh with a quiet warm chord that drifts away and fades out"),
            sfx("prompt_tick", 0.5, "a tiny quiet soft interface tick, very short and subtle"),
            // ---- bag, notebook and messages ----
            sfx("bag_putaway", 0.5, "a soft low click of a small bag clasp closing, quiet"),
            sfx("bag_drag", 0.5, "a short soft cloth slide, an item pulled out of a small bag"),
            sfx("bag_drop", 0.5, "a small object set down on glass, a soft light tap"),
            sfx("objective_chime", 1.2, "a low soft warm chime, a single calm gentle bell tone"),
            sfx("text_tick", 0.5, "one faint single typewriter key tick, very quiet and short, only one click"),
            // ---- puzzles ----
            sfx("radio_dial", 0.5, "a single small plastic radio dial click, one notch"),
            sfx("radio_crackle", 0.7, "a short harsh radio crackle, a burst of static"),
            sfx("mirror_wipe", 1.0, "a cloth wiping a glass mirror, a short squeak on glass"),
            sfx("mirror_place", 0.5, "a small item placed against a glass mirror, a light tap"),
            sfx("mirror_done", 1.5, "a bright magical shimmer, a mirror becoming whole, a sparkling glass chime"),
            sfx("water_pour", 1.5, "water pouring from a jug into a glass container"),
            sfx("water_slosh", 0.8, "water sloshing in a jug"),
            sfx("vessel_set", 0.5, "a ceramic jug set down on a wooden table, a soft clunk"),
            sfx("key_pickup", 0.6, "a small metal key picked up, a short light jingle"),
            sfx("safe_wrong", 0.6, "a short low electronic error buzz of a safe keypad"),
            sfx("safe_unlock", 1.2, "a heavy metal safe lock unlocking, a mechanical clunk and the door unlatching"),
            sfx("peg_click", 0.5, "a small wooden peg sliding into a hole, a short wooden click"),
            sfx("peg_reset", 0.8, "several small wooden pegs rattling back into place, a quick wooden clatter"),
            sfx("painting_open", 2.0, "a hidden mechanism clicks, then a heavy framed painting swings open on old creaking hinges"),
            sfx("paper_read", 0.8, "a sheet of paper picked up and unfolded, paper rustle"),
            sfx("frame_place", 0.5, "a small piece of glass placed into a photo frame, a light glass click"),
            sfx("frame_whole", 3.0, "a clear bright glass chime, then a deep low rumble growing underneath"),
            // ---- fragments ----
            sfx("frag_crack", 1.5, "a soft glass crack slowly spreading, quiet creaking glass under pressure, tense"),
            loop("frag_shimmer", 2.0, "a quiet airy magical shimmer with tiny twinkling sparkles, soft"),
            sfx("frag3_drone", 4.0, "a dark low ominous drone swelling up, horror, a threat arriving"),
            // ---- prologue ----
            sfx("keepsake_photo", 1.5, "a short cold low tone, sad and quiet, a faint sustained note"),
            sfx("keepsake_slippers", 1.5, "a short cold hollow tone, sad and quiet, a soft sustained low note"),
            sfx("keepsake_clipping", 1.0, "old newspaper rustle, dry and brittle, with a faint cold low tone"),
            sfx("headache", 1.7, "a high thin ringing in the ears that swells and then fades, a dull throbbing pressure, no voice"),
            sfx("step_stumble", 0.8, "a slow uneven heavy footstep stumbling on a wooden floor, a foot dragging"),
            sfx("collapse_thud", 1.0, "a body collapsing onto a wooden floor, a heavy dull thud, then silence"),
            sfx("blackout_swell", 4.0, "a long low deep swell rising then fading into silence, dark and dreamlike"),
            sfx("stand_up", 1.5, "clothes rustling as someone slowly stands up from the floor, a quiet breath"),
            // ---- endgame ----
            sfx("shadow_appear", 3.0, "a slow deep monstrous growl with a heavy sub bass hit, a dark creature appears, horror"),
            sfx("shadow_steps", 0.7, "a single heavy dragging monstrous footstep on wood, low and menacing"),
            sfx("furniture_crash", 1.5, "a heavy wooden piece of furniture falling over and crashing onto a wooden floor"),
            sfx("door_wrong", 1.2, "a short dissonant horror sting, a sudden eerie stab of strings"),
            sfx("door_slam", 1.5, "a very loud heavy wooden door slamming shut with a deep boom"),
            sfx("boss_windup", 1.2, "a deep low rising rumble charging up, monstrous, building tension"),
            sfx("boss_hit", 0.8, "a heavy powerful impact, a deep thump hitting the floor"),
            sfx("boss_debris", 1.2, "wood and plaster debris scattering across a floor, small pieces clattering"),
            sfx("boss_flash_charge", 1.5, "a rising electronic whine of an old camera flash charging up"),
            sfx("boss_flash", 0.8, "a loud old camera shutter click with a flash pop"),
            sfx("boss_knock_1", 1.0, "a single very deep loud knock on a heavy wooden door, booming"),
            sfx("boss_paper", 2.0, "a rushing wave of many paper sheets flapping and sweeping past, a papery whoosh"),
            sfx("player_hurt", 0.7, "a dull body thump with a short high ringing, getting hit"),
            loop("chase_heartbeat", 1.5, "a single deep loud heartbeat, lub dub, low and close"),
            sfx("door_extra", 1.5, "a heavy old door creaking open slowly, deep and groaning"),
            sfx("memory_pickup", 1.2, "a warm soft magical chime, a precious memory found"),
            sfx("memory_give", 2.0, "a warm gentle rising swell, soft and emotional"),
            sfx("boss_stagger", 1.5, "a huge monstrous creature staggering, a pained deep groan and a heavy stumble"),
            sfx("boss_shrink", 4.0, "a monstrous roar fading down into a soft gentle exhale"),
            sfx("shadow_friend", 2.5, "a calm soft warm tone, peaceful, a gentle sustained pad"),
            // ---- the harder chase ----
            sfx("shadow_lunge", 0.8, "a fast dark whoosh with a short monstrous snarl, a creature lunging forward"),
            sfx("winded", 1.5, "ragged heavy breathing after a sprint, soft and breathy, no voice or vocal sound, gender neutral"),
            // that night (story/scenes/ThatNight): the knock, the shot, and what came after
            sfx("front_knock", 2.0, "three firm knocks on a wooden front door at night, heard from inside a quiet house, short pause between knocks"),
            sfx("gunshot", 2.0, "a single gunshot at a front door at night, sharp loud crack with a short echo in a small house, no voices"),
            sfx("gun_set", 0.8, "a small metal gun set down on a wooden floor, a quiet heavy clack"),
            sfx("sofa_stuff", 1.5, "hands pushing something deep into old sofa cushions, fabric rustle and springs creaking"),
            sfx("phone_dial", 3.0, "an old rotary phone being dialed in a quiet room at night, the dial clicking back after each number"),
            sfx("phone_ring", 2.5, "an old landline telephone ringing twice in a quiet empty house, a harsh bell ring with a short pause"),
            sfx("key_drop", 1.0, "a small brass key falling onto a wooden floor, a bright metal clink and one small bounce"));

    /** Made from the sounds above by resampling: free, and always in tune with each other. */
    static final List<Variant> VARIANTS = List.of(
            new Variant("frag_land_2", "frag_land_1", 2, 1), new Variant("frag_land_3", "frag_land_1", 4, 1),
            new Variant("frag_land_4", "frag_land_1", 7, 1),
            new Variant("boss_knock_2", "boss_knock_1", -3, 1), new Variant("boss_knock_3", "boss_knock_1", -6, 1),
            new Variant("music/boss_2", "music/boss", -1, 0.85), new Variant("music/boss_3", "music/boss", -2, 0.7));

    public static void main(String[] args) throws Exception { new MakeSounds().run(args); }

    @Override
    void run(String[] args) throws Exception {
        boolean dry = args.length > 0 && args[0].equals("--dry");
        int budget = !dry && args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_BUDGET;
        if (dry) { dryRun(budget); return; }
        tidyOld();
        String key = System.getenv("ELEVENLABS_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("set ELEVENLABS_API_KEY first (see the class comment)");
        generate(new ElevenLabs(key), budget);
        makeVariants();
    }

    private static void dryRun(int budget) {
        int total = 0;
        double seconds = 0;
        for (Sound s : SOUNDS) {
            boolean there = Files.exists(file(s.name()));
            if (!there) { total += s.cost(CREDITS_PER_SECOND); seconds += s.seconds(); }
            System.out.printf(Locale.ROOT, "%-22s %5.1f s %5d credits%s%n", s.name(), s.seconds(), s.cost(CREDITS_PER_SECOND), there ? "  (already made)" : "");
        }
        for (Variant v : VARIANTS) System.out.printf("%-22s from %s (free)%n", v.name(), v.from());
        System.out.printf(Locale.ROOT, "%d sounds + %d variants; still to make: %.1f s = %d credits at %.0f a second (budget %d)%n",
                SOUNDS.size(), VARIANTS.size(), seconds, total, CREDITS_PER_SECOND, budget);
    }

    /**
     * The credits of one run. The account's balance can lag a call or more behind (it did on the first test), but it never runs ahead,
     * so the running totals are compared, never one call's change: spent = the larger of the estimate and what the account shows.
     */
    static final class Budget {
        private final int limit, startLeft;
        private int estimated, spent;
        private double seconds, rate = CREDITS_PER_SECOND;

        Budget(int limit, int startLeft) { this.limit = Math.min(limit, startLeft); this.startLeft = startLeft; }
        int limit() { return limit; }
        int spent() { return spent; }
        double rate() { return rate; }
        boolean fits(Sound s) { return spent + s.cost(rate) <= limit; }

        /** `s` was made, and the account now says `accountLeft`. */
        void made(Sound s, int accountLeft) {
            estimated += s.cost(CREDITS_PER_SECOND);
            seconds += s.seconds();
            int real = startLeft - accountLeft;
            spent = Math.max(estimated, real);
            rate = Math.max(CREDITS_PER_SECOND, real / seconds);       // a higher real price is learned; a late count only reads low
        }
    }

    /** Greedy: make each missing sound in order while its cost still fits the budget. */
    private static void generate(ElevenLabs api, int limit) throws Exception {
        int left = api.creditsLeft();
        Budget budget = new Budget(limit, left);
        System.out.println(left + " credits left on the account; this run may spend " + budget.limit());
        for (Sound s : SOUNDS) {
            Path out = file(s.name());
            if (Files.exists(out)) continue;
            if (!budget.fits(s)) { System.out.println("SKIPPED " + s.name() + ": would pass the budget"); continue; }
            AudioFormat f = save(out, api.sound(s.prompt(), s.seconds(), s.loop()));
            left = api.creditsLeft();
            budget.made(s, left);
            System.out.printf(Locale.ROOT, "made %-22s %.2f s at %.0f Hz, %d-bit, %d channel(s) (spent about %d of %d)%n", s.name(),
                    Files.size(out) / (double) f.getFrameSize() / f.getSampleRate(), f.getSampleRate(), f.getSampleSizeInBits(), f.getChannels(), budget.spent(), budget.limit());
        }
        System.out.printf(Locale.ROOT, "spent about %d credits (%.0f a second); the account says %d left (it may update late)%n", budget.spent(), budget.rate(), left);
    }

    /** A sound made before save() mixed to mono (the first test) is mixed down now, for free. */
    private static void tidyOld() throws Exception {
        for (Sound s : SOUNDS) {
            Path p = file(s.name());
            if (!Files.exists(p)) continue;
            int channels;
            try (AudioInputStream in = AudioSystem.getAudioInputStream(p.toFile())) { channels = in.getFormat().getChannels(); }
            if (channels == 2) { save(p, Files.readAllBytes(p)); System.out.println("mixed " + s.name() + " down to mono"); }
        }
    }

    private static void makeVariants() throws Exception {
        for (Variant v : VARIANTS) {
            Path from = file(v.from()), out = file(v.name());
            if (Files.exists(out) || !Files.exists(from)) continue;
            try (AudioInputStream in = AudioSystem.getAudioInputStream(from.toFile())) {
                AudioFormat f = in.getFormat();
                if (f.getSampleSizeInBits() != 16 || f.getChannels() != 1 || f.isBigEndian()) { System.out.println("SKIPPED " + v.name() + ": not 16-bit mono " + f); continue; }
                byte[] pcm = resample(in.readAllBytes(), Math.pow(2, v.semitones() / 12), v.gain());
                try (AudioInputStream made = new AudioInputStream(new ByteArrayInputStream(pcm), f, pcm.length / 2)) {
                    AudioSystem.write(made, AudioFileFormat.Type.WAVE, out.toFile());
                }
            }
            System.out.println("made " + v.name() + " from " + v.from());
        }
    }

    /**
     * Plays the samples `ratio` times faster (higher and shorter above 1), reading between two samples by linear interpolation, and
     * scales them by `gain`. 16-bit little-endian mono in and out.
     */
    static byte[] resample(byte[] pcm, double ratio, double gain) {
        int n = pcm.length / 2, m = (int) (n / ratio);
        byte[] out = new byte[m * 2];
        for (int i = 0; i < m; i++) {
            double at = i * ratio;
            int a = (int) at, b = Math.min(a + 1, n - 1);
            double v = (sample(pcm, a) * (1 - (at - a)) + sample(pcm, b) * (at - a)) * gain;
            int s = (int) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(v)));
            out[2 * i] = (byte) s;
            out[2 * i + 1] = (byte) (s >> 8);
        }
        return out;
    }

    private static int sample(byte[] pcm, int i) { return (short) ((pcm[2 * i] & 0xff) | (pcm[2 * i + 1] << 8)); }

    private static Path file(String name) { return res("res", "sound", name + ".wav"); }

    /**
     * Saves a .wav as 16-bit mono at the rate it came in (ElevenLabs sends stereo; the game's sounds come from one spot, and the pitch
     * variants need mono). Java reads the header first, so a file the game cannot play is never saved. Returns the saved format.
     */
    private static AudioFormat save(Path out, byte[] wav) throws Exception {
        try (AudioInputStream in = AudioSystem.getAudioInputStream(new ByteArrayInputStream(wav))) {
            AudioFormat f = in.getFormat();
            if (f.getSampleSizeInBits() != 16 || f.isBigEndian() || f.getChannels() > 2) throw new IllegalStateException("unexpected format " + f);
            byte[] pcm = in.readAllBytes();
            if (f.getChannels() == 2) pcm = toMono(pcm);
            AudioFormat mono = new AudioFormat(f.getSampleRate(), 16, 1, true, false);
            Files.createDirectories(out.getParent());
            try (AudioInputStream made = new AudioInputStream(new ByteArrayInputStream(pcm), mono, pcm.length / 2)) {
                AudioSystem.write(made, AudioFileFormat.Type.WAVE, out.toFile());
            }
            return mono;
        }
    }

    /** 16-bit little-endian stereo to mono: each frame becomes the average of its left and right sample. */
    static byte[] toMono(byte[] stereo) {
        byte[] out = new byte[stereo.length / 2];
        for (int i = 0; i < out.length / 2; i++) {
            int s = (sample(stereo, 2 * i) + sample(stereo, 2 * i + 1)) / 2;
            out[2 * i] = (byte) s;
            out[2 * i + 1] = (byte) (s >> 8);
        }
        return out;
    }
}
