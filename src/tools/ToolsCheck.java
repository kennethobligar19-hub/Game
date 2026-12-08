package tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * The test of the art tools (no window needed). It copies res/ to a temporary folder, deletes everything the tools make there, runs the
 * tools, and checks that every picture and every _over.txt they wrote is exactly the one in res/ (colours under clear pixels are ignored).
 * So it proves that a tool still builds the shipped art. MakeLivedInArt needs the original art pack, so it is not run here.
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
        if (bad > 0) System.exit(1);
    }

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
