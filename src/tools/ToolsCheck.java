package tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The test of the art tools (no window needed). It copies res/ to a temporary folder, deletes everything the tools make there, runs the
 * tools, and checks that every picture and every _over.txt they wrote is exactly the one in res/ (colours under clear pixels are ignored).
 * So it proves that a tool still builds the shipped art. MakeLivedInArt needs the original art pack and MakeSounds the network, so they
 * are not run here (only the pitch shift of MakeSounds is checked).
 *
 *     java -Djava.awt.headless=true -cp out tools.ToolsCheck        (from the project folder; exit code 1 if anything differs)
 *
 * COMPOSITION: the check HAS the real folder and the temporary copy and the tools it runs.   POLYMORPHISM: every tool is run through the same run() call.
 * DSA: a List of the tools run in order (the endgame art cuts from the others); a sorted walk of a folder gives the files to compare.
 */
public final class ToolsCheck {
    private static final String[] MADE = {"story", "items", "ui", "endgame"};      // folders of res/ that only the tools write (npc also has the two walk sheets)

    public static void main(String[] args) throws Exception {
        Path real = Path.of("").toAbsolutePath().resolve("res");
        Path tmp = Files.createTempDirectory("arttools");
        copy(real, tmp.resolve("res"));
        for (String d : MADE) delete(tmp.resolve("res").resolve(d));
        try (Stream<Path> s = Files.list(tmp.resolve("res").resolve("npc"))) {
            for (Path p : (Iterable<Path>) s::iterator) {
                String n = p.getFileName().toString();
                if (!n.equals("father_walk.png") && !n.equals("mother_walk.png")) Files.delete(p);
            }
        }
        System.setProperty("art.root", tmp.toString());                            // before any tool class is loaded
        List<ArtTool> tools = List.of(new MakeStoryArt(), new MakePuzzleArt(), new MakeRemnantArt(), new MakeEndgameArt());
        for (ArtTool t : tools) t.run(new String[0]);

        int bad = 0, files = 0;
        for (String d : new String[]{"story", "items", "ui", "npc", "endgame"}) {
            try (Stream<Path> s = Files.list(real.resolve(d))) {
                List<Path> list = new ArrayList<>(s.sorted().toList());
                for (Path p : list) {
                    String name = p.getFileName().toString();
                    if (!name.endsWith(".png") && !name.endsWith(".txt")) continue;
                    files++;
                    Path made = tmp.resolve("res").resolve(d).resolve(name);
                    String problem = !Files.exists(made) ? "missing" : name.endsWith(".txt") ? (Files.readString(p).equals(Files.readString(made)) ? null : "text differs") : compare(Img.load(p), Img.load(made));
                    if (problem != null) { bad++; System.out.println("DIFFERENT res/" + d + "/" + name + ": " + problem); }
                }
            }
        }
        delete(tmp);
        System.out.println(files + " files checked, " + bad + " different" + (bad == 0 ? "  (OK)" : ""));
        bad += resampleCheck() + soundNameCheck() + budgetCheck();                         // the two sound checks print their own lines
        if (bad > 0) System.exit(1);
    }

    /** MakeSounds itself needs the network, but its pitch shift does not: an octave up keeps every 2nd sample, half gain halves them, loud ones clip. */
    private static int resampleCheck() {
        short[] in = {0, 100, 200, 300, -400, -500, 30000, 32000};
        byte[] pcm = new byte[in.length * 2];
        for (int i = 0; i < in.length; i++) { pcm[2 * i] = (byte) in[i]; pcm[2 * i + 1] = (byte) (in[i] >> 8); }
        byte[] up = MakeSounds.resample(pcm, 2, 0.5), loud = MakeSounds.resample(pcm, 1, 2);
        boolean ok = up.length == pcm.length / 2;
        for (int i = 0; ok && i < in.length / 2; i++) ok = sample(up, i) == in[2 * i] / 2;
        ok = ok && sample(loud, 7) == Short.MAX_VALUE && sample(loud, 5) == -1000;
        byte[] mono = MakeSounds.toMono(pcm);                                // frames (0,100) (200,300) (-400,-500) (30000,32000)
        ok = ok && mono.length == pcm.length / 2 && sample(mono, 0) == 50 && sample(mono, 1) == 250 && sample(mono, 2) == -450 && sample(mono, 3) == 31000;
        System.out.println("MakeSounds.resample: " + (ok ? "OK" : "WRONG"));
        return ok ? 0 : 1;
    }

    /**
     * A wrong sound name plays nothing and says nothing, so the names are checked here, both ways: every name the game asks for is one
     * MakeSounds makes, and every name MakeSounds makes is asked for somewhere. A name in the game is any literal in the statement of a
     * Sound.x(...), a withSound(...) or a walk(...) (Session's footsteps), the literal of a xSound() { return "..." }, a literal in an
     * array called ..._SOUNDS, or a literal that starts with "music/".
     */
    private static int soundNameCheck() throws IOException {
        Set<String> made = new TreeSet<>();
        for (MakeSounds.Sound s : MakeSounds.SOUNDS) made.add(s.name());
        for (MakeSounds.Variant v : MakeSounds.VARIANTS) made.add(v.name());
        Pattern[] holders = {Pattern.compile("(?:Sound\\.\\w+|withSound|walk)\\(([^;]*)"), Pattern.compile("[Ss]ound\\(\\)\\s*\\{\\s*return\\s*(\"[^\"]+\")"),
                Pattern.compile("_SOUNDS\\s*=\\s*\\{([^}]*)\\}"), Pattern.compile("(\"music/[^\"]+\")")};
        Pattern literal = Pattern.compile("\"([^\"]+)\"");
        Set<String> asked = new TreeSet<>();
        StringBuilder all = new StringBuilder();
        try (Stream<Path> s = Files.walk(Path.of("src", "game"))) {
            Path tests = Path.of("src", "game", "test");                // the tests ask for made-up names on purpose
            for (Path p : (Iterable<Path>) s.filter(f -> f.toString().endsWith(".java") && !f.startsWith(tests))::iterator) {
                String src = Files.readString(p);
                all.append(src);
                for (Pattern h : holders)
                    for (Matcher m = h.matcher(src); m.find(); ) for (Matcher l = literal.matcher(m.group(1)); l.find(); ) asked.add(l.group(1));
            }
        }
        Set<String> unknown = new TreeSet<>(asked), unused = new TreeSet<>();
        unknown.removeAll(made);
        for (String n : made) if (!all.toString().contains("\"" + n + "\"")) unused.add(n);
        boolean ok = unknown.isEmpty() && unused.isEmpty() && asked.size() > 50;
        System.out.println("sound names: " + asked.size() + " asked for by the game, " + made.size() + " made" + (ok ? ": OK" : "")
                + (unknown.isEmpty() ? "" : "; NOT MADE by MakeSounds: " + unknown) + (unused.isEmpty() ? "" : "; NEVER PLAYED: " + unused));
        return ok ? 0 : 1;
    }

    /**
     * MakeSounds' budget, against a pretend account whose balance shows each charge one call late (as the real one did): at the published
     * price every sound fits in 8,191 credits and nothing is counted twice; at a higher price it learns the price and stops in time.
     */
    private static int budgetCheck() {
        int[] fair = runBudget(40, 8191), dear = runBudget(60, 8191);
        boolean ok = fair[0] == MakeSounds.SOUNDS.size() && fair[1] <= 8191 && dear[0] < MakeSounds.SOUNDS.size() && dear[1] <= 8191 + 30 * 60;
        System.out.println("MakeSounds.Budget with a late balance: " + fair[0] + " made for " + fair[1] + " credits at 40/s; " + dear[0] + " made for "
                + dear[1] + " at 60/s" + (ok ? ": OK" : ": WRONG"));
        return ok ? 0 : 1;
    }

    /** {sounds made, credits really charged} for one pretend run at `price` credits a second. */
    private static int[] runBudget(double price, int left) {
        MakeSounds.Budget b = new MakeSounds.Budget(10_000, left);
        int charged = 0, shown = left, made = 0, late = 0;
        for (MakeSounds.Sound s : MakeSounds.SOUNDS) {
            if (!b.fits(s)) continue;
            int cost = (int) Math.ceil(s.seconds() * price);
            shown -= late;                       // the account shows the previous charge only now
            late = cost;
            charged += cost;
            made++;
            b.made(s, shown);
        }
        return new int[]{made, charged};
    }

    private static int sample(byte[] pcm, int i) { return (short) ((pcm[2 * i] & 0xff) | (pcm[2 * i + 1] << 8)); }

    private static String compare(Img a, Img b) {
        if (a.width() != b.width() || a.height() != b.height()) return "size " + a.width() + "x" + a.height() + " vs " + b.width() + "x" + b.height();
        int n = 0;
        for (int y = 0; y < a.height(); y++) {
            for (int x = 0; x < a.width(); x++) {
                int p = a.get(x, y), q = b.get(x, y);
                boolean same = Img.alpha(p) == 0 && Img.alpha(q) == 0 || p == q;
                if (!same) n++;
            }
        }
        return n == 0 ? null : n + " pixels differ";
    }

    private static void copy(Path from, Path to) throws IOException {
        try (Stream<Path> s = Files.walk(from)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                Path target = to.resolve(from.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(target); else Files.copy(p, target);
            }
        }
    }

    private static void delete(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (Stream<Path> s = Files.walk(dir)) {
            for (Path p : (Iterable<Path>) s.sorted(Comparator.reverseOrder())::iterator) Files.delete(p);
        }
    }
}
