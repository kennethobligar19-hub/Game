package tuktok;

import tuktok.core.Audio;
import tuktok.core.Game;
import tuktok.ds.*;
import tuktok.model.*;
import tuktok.puzzle.Puzzle;
import tuktok.story.PuzzleKit;
import tuktok.story.Story;
import tuktok.story.WorldBuilder;
import tuktok.world.*;

import java.awt.Color;
import java.util.*;
import java.util.function.IntConsumer;

/**
 * Headless verification: data structures, level geometry, and a scripted walkthrough of all seven chapters.
 * Run with:  java -cp Tuktok.jar tuktok.SelfTest
 */
public final class SelfTest {
    private static int pass, fail;
    private static void check(String name, boolean ok) { if (ok) pass++; else { fail++; System.out.println("  FAIL: " + name); } }

    public static void main(String[] a) {
        System.setProperty("java.awt.headless", "true");
        dataStructures();
        for (long seed : new long[]{1, 2, 3}) levels(seed);
        plans();
        jigsaw();
        for (long seed = 1; seed <= 12; seed++) walkthrough(seed);
        features();
        worldChanges();
        endings();
        assists();
        replay();
        extras();
        itemReachability();
        uiFixes();
        music();
        boss();
        textFiles();
        System.out.println("SelfTest: " + pass + " passed, " + fail + " failed");
        System.exit(fail == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------------ DSA
    private static void dataStructures() {
        LinkedStack<Integer> st = new LinkedStack<>();
        for (int i = 0; i < 5; i++) st.push(i);
        check("stack LIFO", st.pop() == 4 && st.peek() == 3 && st.size() == 4);
        CircularQueue<Integer> q = new CircularQueue<>();
        for (int i = 0; i < 100; i++) q.enqueue(i);
        boolean fifo = true;
        for (int i = 0; i < 50; i++) fifo &= q.dequeue() == i;
        for (int i = 100; i < 120; i++) q.enqueue(i);
        for (int i = 50; i < 120; i++) fifo &= q.dequeue() == i;
        check("circular queue FIFO across growth/wrap", fifo && q.isEmpty());
        MinHeap<Integer> h = new MinHeap<>(Comparator.naturalOrder());
        Random r = new Random(1); List<Integer> ref = new ArrayList<>();
        for (int i = 0; i < 500; i++) { int v = r.nextInt(1000); h.add(v); ref.add(v); }
        Collections.sort(ref);
        boolean ok = true;
        for (int v : ref) ok &= h.poll() == v;
        check("min-heap pops in sorted order", ok);
        List<Integer> data = new ArrayList<>();
        for (int i = 0; i < 300; i++) data.add(r.nextInt(100));
        List<Integer> sorted = MergeSort.sort(data), expect = new ArrayList<>(data);
        Collections.sort(expect);
        check("merge sort matches Collections.sort", sorted.equals(expect));
        List<Integer> uniq = Arrays.asList(1, 3, 5, 7, 9, 11);
        check("binary search", BinarySearch.indexOf(uniq, 7) == 3 && BinarySearch.indexOf(uniq, 4) == -1 && BinarySearch.indexOf(uniq, 1) == 0 && BinarySearch.indexOf(uniq, 11) == 5);
        MemoryFragment[] f = Fragments.ALL;
        List<MemoryFragment> order = MergeSort.sort(Arrays.asList(f));
        check("fragments sort chronologically (3 and 4 swap)", order.get(2).id() == 4 && order.get(3).id() == 3);
        RoomGraph g = new RoomGraph();
        g.connect("a", "b"); g.connect("b", "c"); g.connect("a", "d"); g.connect("d", "c"); g.connect("c", "e");
        check("graph BFS shortest route", g.route("a", "e").size() == 4 && g.route("a", "zzz").isEmpty());
        boolean[][] w = new boolean[5][5];
        for (boolean[] row : w) Arrays.fill(row, true);
        for (int y = 0; y < 4; y++) w[y][2] = false;           // a wall with a gap at the bottom
        List<int[]> p = Pathfinder.aStar(w, 0, 0, 4, 0);
        check("A* routes around a wall (path length 12)", p.size() == 12 && p.get(p.size() - 1)[0] == 4);
        w[4][2] = false;
        check("A* returns empty when sealed", Pathfinder.aStar(w, 0, 0, 4, 0).isEmpty());
    }

    // ------------------------------------------------------------------ level geometry
    private static GameState everything() {
        GameState s = new GameState();
        return s;
    }
    private static boolean[][] walk(Room r) { return r.walkGrid(false); }

    private static void levels(long seed) {
        GameState s = everything();
        s.setSeed(seed);
        WorldBuilder wb = new WorldBuilder(s);
        Map<String, Room> rooms = wb.rooms();
        // every door lands on walkable floor and every interactable can be reached
        String[][] spawns = {{"p_entry", "3", "2"}, {"p_hall", "2", "1"}, {"p_bedroom", "12", "1"}, {"office_final", "7", "1"}, {"bedroom", "4", "5"}, {"hallway", "2", "1"}, {"living", "10", "1"}, {"office", "7", "1"}, {"office_final", "7", "4"}, {"loop_hall", "2", "2"}, {"hiding", "5", "7"}, {"storeroom", "2", "1"}};
        for (String[] sp : spawns) {
            Room r = rooms.get(sp[0]);
            int sx = Integer.parseInt(sp[1]), sy = Integer.parseInt(sp[2]);
            boolean[][] wg = walk(r);
            check(sp[0] + ": spawn tile walkable", wg[sy][sx]);
            boolean[][] reach = Pathfinder.reachable(wg, sx, sy);
            for (Entity e : r.entities()) {
                if (!(e instanceof Interactive) && !(e instanceof Pickup)) continue;
                java.awt.geom.Rectangle2D.Double t = e.touchBox();
                boolean any = false;
                for (int ty = (int) (t.y / 16); ty <= (int) ((t.y + t.height) / 16) && !any; ty++)
                    for (int tx = (int) (t.x / 16); tx <= (int) ((t.x + t.width) / 16) && !any; tx++)
                        if (tx >= 0 && ty >= 0 && tx < r.w && ty < r.h && reach[ty][tx]) any = true;
                check(sp[0] + ": interactable at (" + (int) e.x() + "," + (int) e.y() + ") reachable", any);
            }
        }
        // door targets
        for (Room r : rooms.values()) for (Entity e : r.entities()) if (e instanceof DoorWay) {
            check("door in " + r.id + " has a prompt", ((DoorWay) e).prompt() != null);
        }
        // chase map: blocked until the key door opens; solvable afterwards
        Room c = rooms.get("chase");
        boolean[][] wg = walk(c);
        boolean[][] reach = Pathfinder.reachable(wg, 6, 10);
        check("chase: key pantry reachable before the door", reach[6][23]);
        check("chase: office NOT reachable while the door is locked / decoy is blocked", !reach[17][33]);
        check("chase: the decoy corridor really is blocked", !reach[10][24]);
        int closets = 0;
        for (Entity e : c.entities()) if (e instanceof HideSpot) {
            closets++;
            java.awt.geom.Rectangle2D.Double tb = e.touchBox();
            boolean any = false;
            for (int ty = (int) (tb.y / 16); ty <= (int) ((tb.y + tb.height) / 16); ty++) for (int tx = (int) (tb.x / 16); tx <= (int) ((tb.x + tb.width) / 16); tx++) if (reach[ty][tx]) any = true;
            check("chase: closet at (" + (int) e.x() + "," + (int) e.y() + ") can be reached", any);
        }
        check("chase: three closets to hide in", closets == 3);
        for (Entity e : new ArrayList<>(c.entities())) if (e instanceof Barrier) e.removed = true;
        c.update(0.01, s);
        reach = Pathfinder.reachable(walk(c), 6, 10);
        check("chase: office reachable once the door is open", reach[17][32] && reach[16][32]);
        List<int[]> route = Pathfinder.aStar(c.walkGrid(true), 1, 12, 6, 10);
        check("chase: Trauma has a ghost path to the player", !route.isEmpty());
        // crumble corridor: collapses behind a runner
        c.startCollapse(30, 10, 31, 15, 0.3);
        for (int i = 0; i < 40; i++) c.update(0.1, s);
        check("chase: crumbling corridor turns into holes", c.tile(30, 12) == 'H' && c.tile(31, 15) == 'H');
        c.resetCollapse(30, 10, 31, 15);
        check("chase: collapse resets on respawn", c.tile(30, 12) == 'C');
    }

    // ------------------------------------------------------------------ boss geometry and layout
    private static void boss() {
        java.awt.geom.Rectangle2D.Double player = null;
        // ring: the gap is safe, the rest of the ring hurts, and nothing hurts during the warning
        tuktok.boss.RingHazard ring = new tuktok.boss.RingHazard(100, 100, 60, 10, 0, 1.2, 0.5);
        java.awt.geom.Rectangle2D.Double inGap = new java.awt.geom.Rectangle2D.Double(146, 96, 8, 8);      // 50px to the right (angle 0)
        java.awt.geom.Rectangle2D.Double onRing = new java.awt.geom.Rectangle2D.Double(96, 146, 8, 8);     // 50px below (angle 90 degrees)
        boolean warnSafe = !ring.hits(onRing);
        ring.update(0.5 + 50.0 / 60.0);
        check("ring: harmless during its warning", warnSafe);
        check("ring: hurts outside the gap", ring.hits(onRing));
        check("ring: the gap is safe", !ring.hits(inGap));
        java.awt.geom.Rectangle2D.Double wrongRadius = new java.awt.geom.Rectangle2D.Double(96, 196, 8, 8);
        check("ring: only the expanding edge hurts (not inside or beyond it)", !ring.hits(wrongRadius) && !ring.hits(new java.awt.geom.Rectangle2D.Double(96, 106, 8, 8)));
        // aimed beam: a line the player can sidestep
        tuktok.boss.AimedBeamHazard beam = new tuktok.boss.AimedBeamHazard(0, 0, 0, 100, 14, 0.5);
        java.awt.geom.Rectangle2D.Double onLine = new java.awt.geom.Rectangle2D.Double(46, -4, 8, 8), aside = new java.awt.geom.Rectangle2D.Double(46, 24, 8, 8), behind = new java.awt.geom.Rectangle2D.Double(-40, -4, 8, 8);
        boolean beamWarnSafe = !beam.hits(onLine);
        beam.update(0.6);
        check("aimed beam: harmless during its warning, then hurts on the line", beamWarnSafe && beam.hits(onLine));
        check("aimed beam: sidestepping (or standing behind the shooter) is safe", !beam.hits(aside) && !beam.hits(behind));
        // scatter: always spread over the whole arena, never bunched along one edge
        boolean bounds = true, rowsOk = true, spread = true, apart = true, clear = true;
        for (long seed = 1; seed <= 300; seed++) {
            java.util.Random r = new java.util.Random(seed);
            double[][] pts = tuktok.scene.BossScene.scatter(r, 8, new double[][]{{148, 136}}, 34);
            int[] rowCount = new int[3]; double minY = 1e9, maxY = -1e9;
            for (double[] pt : pts) {
                bounds &= pt[0] >= tuktok.scene.BossScene.AX0 && pt[0] <= tuktok.scene.BossScene.AX0 + tuktok.scene.BossScene.AW && pt[1] >= tuktok.scene.BossScene.AY0 && pt[1] <= tuktok.scene.BossScene.AY0 + tuktok.scene.BossScene.AH;
                int row = (int) ((pt[1] - tuktok.scene.BossScene.AY0) / (tuktok.scene.BossScene.AH / 3)); rowCount[Math.max(0, Math.min(2, row))]++;
                minY = Math.min(minY, pt[1]); maxY = Math.max(maxY, pt[1]);
            }
            rowsOk &= Math.max(rowCount[0], Math.max(rowCount[1], rowCount[2])) - Math.min(rowCount[0], Math.min(rowCount[1], rowCount[2])) <= 1;
            spread &= minY < tuktok.scene.BossScene.AY0 + tuktok.scene.BossScene.AH / 3 && maxY > tuktok.scene.BossScene.AY0 + 2 * tuktok.scene.BossScene.AH / 3;
            for (int i = 0; i < pts.length; i++) for (int j = i + 1; j < pts.length; j++) apart &= Math.hypot(pts[i][0] - pts[j][0], pts[i][1] - pts[j][1]) > 6;
            double[][] three = tuktok.scene.BossScene.scatter(r, 3, new double[][]{{160, 92}, {148, 136}}, 50);
            for (double[] pt : three) clear &= Math.hypot(pt[0] - 160, pt[1] - 92) > 25 && Math.hypot(pt[0] - 148, pt[1] - 136) > 20;
        }
        check("boss scatter: 300 layouts all inside the arena", bounds);
        check("boss scatter: balanced top/middle/bottom (rows differ by at most one)", rowsOk);
        check("boss scatter: always covers both the top and the bottom of the arena", spread);
        check("boss scatter: no two objects on top of each other", apart);
        check("boss scatter: pieces never spawn on the slot or the player's start", clear);
    }

    // ------------------------------------------------------------------ adaptive music
    private static void music() {
        boolean lengths = true, finite = true, audible = true, seams = true, loud = true;
        for (tuktok.core.MusicEngine.Layer l : tuktok.core.MusicEngine.Layer.values()) {
            double[] b = tuktok.core.MusicEngine.generate(l);
            lengths &= b.length == tuktok.core.MusicEngine.loopSamples();
            double peak = 0, sum = 0;
            for (double v : b) { finite &= !Double.isNaN(v) && !Double.isInfinite(v); peak = Math.max(peak, Math.abs(v)); sum += v * v; }
            audible &= Math.sqrt(sum / b.length) > 0.01;
            loud &= peak <= 0.91;
            // the loop point must be as smooth as the rest of the layer: the jump from the last sample to the first
            // may not exceed the largest ordinary step between neighbouring samples around the seam
            double natural = 0;
            for (int i = b.length - 3000; i < b.length - 1; i++) natural = Math.max(natural, Math.abs(b[i + 1] - b[i]));
            for (int i = 0; i < 3000; i++) natural = Math.max(natural, Math.abs(b[i + 1] - b[i]));
            double jump = Math.abs(b[0] - b[b.length - 1]);
            boolean fine = jump <= natural * 1.25 + 0.005;
            if (!fine) System.out.println("   seam: " + l + " jump " + jump + " vs natural " + natural);
            seams &= fine;
        }
        check("music: all 8 layers have the same loop length (they stay in sync)", lengths);
        check("music: every layer is finite, audible and never clips", finite && audible && loud);
        check("music: every layer loops without a click at the seam", seams);
        double[] pad = tuktok.core.MusicEngine.generate(tuktok.core.MusicEngine.Layer.PAD), box = tuktok.core.MusicEngine.generate(tuktok.core.MusicEngine.Layer.BOX);
        double d = 0; for (int i = 0; i < pad.length; i++) d += Math.abs(pad[i] - box[i]);
        check("music: layers are genuinely different material", d > 100);
        // the mood table: every target is a valid volume, and moods behave as designed
        boolean valid = true;
        for (tuktok.core.Mood m : tuktok.core.Mood.values()) for (double i : new double[]{0, 0.5, 1}) for (double v : tuktok.core.MusicEngine.targets(m, i)) valid &= v >= 0 && v <= 1;
        double[] chaseCalm = tuktok.core.MusicEngine.targets(tuktok.core.Mood.CHASE, 0), chaseNear = tuktok.core.MusicEngine.targets(tuktok.core.Mood.CHASE, 1);
        double[] pastCalm = tuktok.core.MusicEngine.targets(tuktok.core.Mood.PAST, 0), pastAfraid = tuktok.core.MusicEngine.targets(tuktok.core.Mood.PAST, 1);
        double[] silent = tuktok.core.MusicEngine.targets(tuktok.core.Mood.SILENT, 1), hope = tuktok.core.MusicEngine.targets(tuktok.core.Mood.HOPE, 1);
        int DRIVE = tuktok.core.MusicEngine.Layer.DRIVE.ordinal(), STR = tuktok.core.MusicEngine.Layer.STRINGS.ordinal(), BOX = tuktok.core.MusicEngine.Layer.BOX.ordinal(), HOPE = tuktok.core.MusicEngine.Layer.HOPE.ordinal();
        boolean allZero = true; for (double v : silent) allZero &= v == 0;
        check("music: all mood/intensity targets are valid volumes", valid);
        check("music: the chase drives harder as Trauma gets closer (percussion and strings rise)", chaseNear[DRIVE] > chaseCalm[DRIVE] + 0.3 && chaseNear[STR] > chaseCalm[STR]);
        check("music: the remembered house starts warm (music box, no strings) and gets tense with intensity", pastCalm[BOX] > 0.4 && pastCalm[STR] == 0 && pastAfraid[STR] > 0.3);
        check("music: silence is silent, and the ending is the hopeful major layer", allZero && hope[HOPE] > 0.5);
        // the full preview renders, is audible, never clips, and has real dynamics (quiet and loud sections differ)
        short[] wav = tuktok.core.MusicPreview.render();
        double peak = 0; for (short v : wav) peak = Math.max(peak, Math.abs(v));
        int seg = 22050 * 4; double minRms = 1e9, maxRms = 0;
        for (int i = 0; i + seg <= wav.length; i += seg) { double sum = 0; for (int k = 0; k < seg; k++) sum += (double) wav[i + k] * wav[i + k]; double rms = Math.sqrt(sum / seg); minRms = Math.min(minRms, rms); maxRms = Math.max(maxRms, rms); }
        check("music preview: renders about 2 minutes, audible, within range", wav.length > 22050 * 100 && peak > 3000 && peak <= 30000);
        check("music preview: has real dynamics (the loudest section is at least 1.5x the quietest)", maxRms > 1.5 * minRms);
    }

    // ------------------------------------------------------------------ UI / robustness fixes
    private static void uiFixes() {
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(320, 180, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = img.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(java.awt.RenderingHints.KEY_FRACTIONALMETRICS, java.awt.RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setFont(tuktok.core.Fx.SMALL);
        javax.swing.JPanel src = new javax.swing.JPanel();

        // newlines start a new line instead of printing a stray character
        List<String> w = tuktok.core.Fx.wrap(g, "TITLE\nA second paragraph that is long enough to need wrapping across more than one line of the screen.", 120);
        boolean noNl = true; for (String l : w) noNl &= l.indexOf('\n') < 0;
        check("wrap: newline splits paragraphs, none left inside a line", w.size() >= 4 && noNl && w.get(0).equals("TITLE"));

        // long dialogue is split into pages of at most three lines and can be paged through
        StringBuilder sb = new StringBuilder(); for (int i = 0; i < 80; i++) sb.append("word").append(i).append(' ');
        tuktok.scene.DialogueBox d = new tuktok.scene.DialogueBox();
        final boolean[] done = {false};
        d.add(() -> done[0] = true, sb.toString().trim());
        check("dialogue: long text paginates (>=2 pages, never more than 3 lines each)", d.pageCount() >= 2 && d.longestPage() <= 3);
        tuktok.core.Input in = new tuktok.core.Input();
        int taps = 0;
        while (d.active() && taps < 40) { d.update(10, in); tap(in, src, java.awt.event.KeyEvent.VK_E); d.update(0.01, in); taps++; }
        check("dialogue: every page can be dismissed and the callback then fires", !d.active() && done[0] && taps >= 2);

        // the journal scrolls instead of overlapping
        GameState s = new GameState();
        for (int i = 1; i <= 6; i++) s.addFragment(Fragments.get(i));
        for (String id : new String[]{"photo1", "photo2", "photo3", "tape1", "tape2", "tape3", "handh", "handm", "key", "note", "cabkey", "doc1", "doc2", "doc3", "toy", "jacket", "letter"}) s.addItem(Items.get(id));
        for (int i = 0; i < 8; i++) s.addClue("Clue number " + i + ": a rather long document line that needs several lines of wrapped text to display in the journal window without clipping.");
        tuktok.scene.JournalScene js = new tuktok.scene.JournalScene(s, "A long goal. " + sb, "A long hint. " + sb);
        boolean allScroll = true, bounded = true, back = true;
        for (int tabIdx = 0; tabIdx < 4; tabIdx++) {
            js.showTab(tabIdx);
            js.render(g, 320, 180);
            int lines = js.lineCount(g), max = Math.max(0, lines - js.visibleLines());
            allScroll &= lines > js.visibleLines();
            for (int i = 0; i < 300; i++) { tap(in, src, java.awt.event.KeyEvent.VK_DOWN); js.update(0.02, in); }
            js.render(g, 320, 180);
            bounded &= js.scrollOf(tabIdx) == max;
            for (int i = 0; i < 300; i++) { tap(in, src, java.awt.event.KeyEvent.VK_UP); js.update(0.02, in); }
            js.render(g, 320, 180);
            back &= js.scrollOf(tabIdx) == 0;
        }
        check("journal: every tab with long content is scrollable (more lines than fit)", allScroll);
        check("journal: scrolling stops exactly at the last line and returns to the top", bounded && back);
        // End / Home / PageDown / PageUp / mouse wheel
        js.showTab(3); js.render(g, 320, 180);
        int maxS = js.lineCount(g) - js.visibleLines();
        tap(in, src, java.awt.event.KeyEvent.VK_END); js.update(0.02, in); js.render(g, 320, 180);
        boolean endOk = js.scrollOf(3) == maxS;
        tap(in, src, java.awt.event.KeyEvent.VK_HOME); js.update(0.02, in); js.render(g, 320, 180);
        boolean homeOk = js.scrollOf(3) == 0;
        tap(in, src, java.awt.event.KeyEvent.VK_PAGE_DOWN); js.update(0.02, in); js.render(g, 320, 180);
        boolean pgOk = js.scrollOf(3) == js.visibleLines() - 1;
        in.addWheel(1); in.poll(); js.update(0.02, in); js.render(g, 320, 180);
        boolean wheelOk = js.scrollOf(3) == js.visibleLines() - 1 + 3;
        check("journal: End, Home, PageDown and the mouse wheel scroll as expected", endOk && homeOk && pgOk && wheelOk);
        js.showTab(0);
        for (int i = 0; i < 5; i++) { tap(in, src, java.awt.event.KeyEvent.VK_RIGHT); js.update(0.02, in); }
        check("journal: Left/Right switch tabs (wraps around)", js.tab() == 1);
        GameState fresh = new GameState();
        for (int i = 1; i <= 6; i++) fresh.addFragment(Fragments.get(i));
        tuktok.scene.JournalScene before = new tuktok.scene.JournalScene(fresh, "g", "h");
        before.showTab(2);
        int hidden = before.lineCount(g);
        fresh.set("reconstructed");
        int shown = before.lineCount(g);
        check("journal: memories show no time label until the night is reconstructed (then all six do)", shown == hidden + 6);

        // stuck keys are cleared on focus loss
        in.keyPressed(new java.awt.event.KeyEvent(src, java.awt.event.KeyEvent.KEY_PRESSED, 0, 0, java.awt.event.KeyEvent.VK_D, 'd'));
        boolean held = in.right();
        in.clear();
        check("input: clear() releases held keys (window focus lost)", held && !in.right());

        // starting scrambles differ between games
        java.util.Set<String> scrambles = new java.util.HashSet<>();
        for (long seed = 1; seed <= 12; seed++) {
            PuzzleKit.Plan plan = new PuzzleKit.Plan(seedState(5));
            tuktok.puzzle.ArrangePuzzle ap = new tuktok.puzzle.ArrangePuzzle("Papa's Journals", "h", plan.journalPieces(), false, seed);
            try { java.lang.reflect.Field f = ap.getClass().getDeclaredField("cur"); f.setAccessible(true); scrambles.add(String.valueOf(f.get(ap).hashCode() * 0 + ((List<?>) f.get(ap)).size()) + orderString((List<?>) f.get(ap))); }
            catch (ReflectiveOperationException e) { check("scramble reflection", false); }
        }
        check("puzzle scrambles vary with the game seed", scrambles.size() >= 3);
    }
    private static GameState seedState(long seed) { GameState s = new GameState(); s.setSeed(seed); return s; }
    private static String orderString(List<?> pieces) {
        StringBuilder sb = new StringBuilder();
        try { for (Object p : pieces) { java.lang.reflect.Field f = p.getClass().getDeclaredField("order"); f.setAccessible(true); sb.append(f.get(p)).append(','); } }
        catch (ReflectiveOperationException e) { sb.append("?"); }
        return sb.toString();
    }
    /** A key tap: press, register it for the next update, release. */
    private static void tap(tuktok.core.Input in, java.awt.Component src, int key) {
        in.keyPressed(new java.awt.event.KeyEvent(src, java.awt.event.KeyEvent.KEY_PRESSED, 0, 0, key, ' '));
        in.poll();
        in.keyReleased(new java.awt.event.KeyEvent(src, java.awt.event.KeyEvent.KEY_RELEASED, 0, 0, key, ' '));
    }

    // ------------------------------------------------------------------ newer features
    private static void features() {
        // every chapter has a non-empty hint
        Story story = new Story();
        boolean hints = true;
        for (int ch = 0; ch <= 7; ch++) { GameState s = new GameState(); s.setChapter(ch); hints &= !story.current(s).hint(s).isEmpty() && story.current(s).number() == ch; }
        check("every chapter (0-7) provides a hint", hints);
        // echoes appear in the past house and leave once their puzzle is solved
        GameState s = new GameState();
        WorldBuilder wb = new WorldBuilder(s);
        int echoes = 0;
        for (String id : new String[]{"living", "bedroom", "office"}) for (Entity e : wb.rooms().get(id).entities()) if (e instanceof Echo) echoes++;
        check("four echoes placed in the remembered house", echoes == 4);
        Room living = wb.rooms().get("living");
        living.update(0.01, s);
        boolean allShown = true;
        for (Entity e : living.entities()) if (e instanceof Echo) allShown &= !e.isHidden();
        s.set("clock_done"); s.set("tape_done");
        living.update(0.01, s);
        boolean allHidden = true;
        for (Entity e : living.entities()) if (e instanceof Echo) allHidden &= e.isHidden();
        check("echoes show at first and vanish after their puzzles are solved", allShown && allHidden);
        // stamina: sprinting runs you out of breath, then forces a walk until partly recovered
        javax.swing.JPanel src = new javax.swing.JPanel();
        tuktok.core.Input in = new tuktok.core.Input();
        in.keyPressed(new java.awt.event.KeyEvent(src, java.awt.event.KeyEvent.KEY_PRESSED, 0, 0, java.awt.event.KeyEvent.VK_D, 'd'));
        in.keyPressed(new java.awt.event.KeyEvent(src, java.awt.event.KeyEvent.KEY_PRESSED, 0, 0, java.awt.event.KeyEvent.VK_SHIFT, ' '));
        Room open = new Room("t", "t", 80, 5, "floor_wood").carve(1, 1, 78, 3, '.');
        Player p = new Player(); p.placeOnTile(2, 2); open.add(p);
        p.setStaminaOn(true);
        Audio au = new Audio();
        double ran = 0; boolean becameTired = false, walkedWhileTired = false;
        for (int i = 0; i < 400; i++) {
            double before = p.x();
            p.control(in, open, 0.02, au);
            if (p.tired()) { becameTired = true; walkedWhileTired |= !p.running(); }
            if (!becameTired) ran += p.x() - before;
        }
        check("stamina: ~5s of sprinting, then forced to walk", becameTired && walkedWhileTired && ran > 5 * Player.RUN * 0.8 && ran < 6 * Player.RUN);
    }

    // ------------------------------------------------------------------ scripted walkthrough
    /** Minimal headless Context: puzzles solve instantly, memories apply instantly. */
    private static final class Stub implements Context {
        final GameState st; final Story story = new Story(); final Map<String, Room> rooms; final WorldBuilder wb; final Audio audio = new Audio();
        Room cur; String moved; boolean chase, stalk, recon, boss, memory; int ending = -1, lastOptions, pick; boolean evaluating; final Player pl = new Player();
        Stub(GameState st) { this.st = st; wb = new WorldBuilder(st); rooms = wb.rooms(); cur = rooms.get("bedroom"); }
        public Game game() { return null; }
        public GameState state() { return st; }
        public Audio audio() { return audio; }
        public Player player() { return pl; }
        public Room room() { return cur; }
        public Room room(String id) { return rooms.get(id); }
        public void say(String... l) {}
        public void sayThen(Runnable d, String... l) { if (d != null) d.run(); }
        public void toast(String m) {}
        public void choose(String p, String[] opts, IntConsumer cb) { lastOptions = opts.length; cb.accept(Math.min(pick, opts.length - 1)); }
        public void openPuzzle(Puzzle p, Runnable done) { done.run(); evaluate(); }
        public void give(Item i) { st.addItem(i); evaluate(); }
        public void flag(String f) { st.set(f); evaluate(); }
        public void evaluate() { if (evaluating) return; evaluating = true; try { story.current(st).evaluate(this); } finally { evaluating = false; } }
        public void gainFragment(int id, Runnable then) { st.addFragment(Fragments.get(id)); if (then != null) then.run(); evaluate(); }
        public void goTo(String id, int tx, int ty) { cur = rooms.get(id); moved = id; }
        public void shake(double m, double d) {}
        public void flash(Color c, double d) {}
        public void save() {}
        public void startMemory() { memory = true; st.setChapter(1); }
        public void hideIn(Entity e) {}
        public void hold(String label, double seconds, Runnable done) { done.run(); }
        public void startChase() { chase = true; cur = rooms.get("chase"); }
        public void startStalk(int[][] route) { stalk = true; }
        public void alertStalker() {}
        public void endChase() { chase = false; }
        public void checkpoint(String r, int a, int b, int c, int d) {}
        public void startReconstruction() { recon = true; st.set("reconstructed"); }
        public void startBoss() { boss = true; }
        public void finish(int c) { ending = c; }

        Entity at(String room, int x, int y) {
            for (Entity e : rooms.get(room).entities()) if ((int) e.x() == x && (int) e.y() == y && e instanceof Interactive) return e;
            throw new IllegalStateException("No interactable at " + room + " " + x + "," + y);
        }
        void use(String room, int x, int y) { cur = rooms.get(room); ((Interactive) at(room, x, y)).interact(this); }
        void takeAll(String room) {
            cur = rooms.get(room);
            for (Entity en : new ArrayList<>(rooms.get(room).entities())) if (en instanceof Pickup && !en.isHidden() && !en.removed) ((Pickup) en).interact(this);
        }
        void searchAll(String room) {
            cur = rooms.get(room);
            for (Entity en : new ArrayList<>(rooms.get(room).entities())) if (en instanceof Searchable) ((Searchable) en).interact(this);
        }
        void useByPrompt(String room, String text) {
            cur = rooms.get(room);
            for (Entity en : rooms.get(room).entities()) if (en instanceof Interactive && ((Interactive) en).prompt().contains(text)) { ((Interactive) en).interact(this); return; }
            throw new IllegalStateException("No '" + text + "' in " + room);
        }
        void refresh() { for (Room r : rooms.values()) r.update(0.01, st); }
    }

    /** Checks everything random about a game: counts of hidden items, and that each clue document really gives the solution order. */
    private static void plans() {
        boolean counts = true, order = true, hall = true, codes = true, unique = true, timeline = true, notListed = true, filled = true;
        for (long seed = 1; seed <= 100; seed++) {
            GameState s = new GameState(); s.setSeed(seed);
            PuzzleKit.Plan p = new PuzzleKit.Plan(s);
            counts &= countItems(p.photoSpots) == 3 && countItems(p.livingSpots) == 4 && countItems(p.docSpots) == 3 && p.docSpots.get("cabinet").equals("doc1");
            order &= p.journalPieces().size() == 4 && p.tapePieces().size() == 3 && p.logPieces().size() == 3;
            order &= p.journalKeys().size() == 4 && p.tapeKeys().size() == 3 && p.logKeys().size() == 3;
            // Task 2: the documents only give relative statements, yet exactly one order fits them: the true one
            unique &= tuktok.story.Facts.uniqueAndTrue(p.journalFacts(), 4) && tuktok.story.Facts.uniqueAndTrue(p.tapeFacts(), 3) && tuktok.story.Facts.uniqueAndTrue(p.logFacts(), 3);
            notListed &= !tuktok.story.Facts.readsInOrder(p.journalFacts(), 4) && !tuktok.story.Facts.readsInOrder(p.tapeFacts(), 3) && !tuktok.story.Facts.readsInOrder(p.logFacts(), 3);
            // Task 1: Mama's page pins down the order of the six memories
            timeline &= tuktok.story.Facts.uniqueAndTrue(p.timelineFacts(), 6) && !tuktok.story.Facts.readsInOrder(p.timelineFacts(), 6);
            String all = p.journalClue() + p.tapeClue() + p.logClue() + p.timelineClue() + p.hallSaying();
            filled &= all.indexOf('{') < 0 && all.indexOf('}') < 0;
            String[] h = p.hallOrder();
            hall &= h.length == 3 && !h[0].equals(h[1]) && !h[1].equals(h[2]) && !h[0].equals(h[2]);
            String say = p.hallSaying();
            hall &= say.indexOf(p.adjective(h[0])) < say.indexOf(p.adjective(h[1])) && say.indexOf(p.adjective(h[1])) < say.indexOf(p.adjective(h[2]));
            codes &= s.pcCode().length() == 4 && s.knockText().matches("1[01]:[0-5][0-9]") && s.dateText().matches("\\d\\d-\\d\\d")
                  && s.pcCode().equals(s.pcByTime() ? s.knockText().replace(":", "") : s.dateText().replace("-", ""));
        }
        check("100 seeds: every game hides exactly 3 photo / 3 tape / 1 hand / 3 page items", counts);
        check("100 seeds: each text puzzle has its cards and its event names", order);
        check("100 seeds: each clue document's relative statements allow exactly one order, and it is the true one", unique);
        check("100 seeds: no clue document simply lists its events in order from top to bottom", notListed);
        check("100 seeds: Mama's timeline page allows exactly one order of the six memories, the true one", timeline);
        check("100 seeds: clue documents have every blank filled in", filled);
        check("100 seeds: the hallway saying names three different things in the answer order", hall);
        check("100 seeds: the computer password always matches the clue it points to", codes);
        // different seeds really do produce different games
        java.util.Set<String> variety = new java.util.HashSet<>();
        for (long seed = 1; seed <= 60; seed++) { GameState s = new GameState(); s.setSeed(seed); variety.add(new PuzzleKit.Plan(s).photoSpots + s.knockText() + new PuzzleKit.Plan(s).journalClue()); }
        check("seeds produce varied games (at least 40 distinct of 60)", variety.size() >= 40);
    }
    private static int countItems(Map<String, String> spots) { int n = 0; for (String v : spots.values()) if (v != null) n++; return n; }

    /** Task 4 and 5: solved rooms look different on a return visit; the storeroom encounter is laid out soundly. */
    private static void worldChanges() {
        GameState s = new GameState(); s.setSeed(3);
        WorldBuilder wb = new WorldBuilder(s);
        Room hall = wb.rooms().get("hallway"), bed = wb.rooms().get("bedroom"), living = wb.rooms().get("living"), entry = wb.rooms().get("p_entry");
        for (Room r : wb.rooms().values()) r.update(0.01, s);
        double hall0 = hall.darkness(), bed0 = bed.darkness(), living0 = living.darkness(), entry0 = entry.darkness();
        boolean photoBefore = hasSprite(hall, "pic_family"), lampBefore = hasSprite(hall, "lamp_on"), sofaBefore = hasSprite(entry, "old_sofa");
        s.set("photo_done"); s.set("clock_done"); s.set("tape_done"); s.set("tv_event"); s.set("boss_done");
        for (Room r : wb.rooms().values()) r.update(0.01, s);
        check("rooms: the rebuilt family photograph hangs in the hallway afterwards", !photoBefore && hasSprite(hall, "pic_family"));
        check("rooms: the hallway lamps come back on once the clock runs again", !lampBefore && hasSprite(hall, "lamp_on"));
        check("rooms: solved rooms are lit more warmly on a return visit", hall.darkness() < hall0 && bed.darkness() < bed0 && living.darkness() < living0);
        check("rooms: at the end the present-day house is sunlit and the sheets are off", entry.darkness() < entry0 && !sofaBefore && hasSprite(entry, "old_sofa") && hasSprite(entry, "light_shaft_sun"));
        // the storeroom: Trauma's patrol is walkable and joined up, and every part of it can be reached from the door
        Room store = wb.rooms().get("storeroom");
        boolean[][] ghost = store.walkGrid(true), walk = store.walkGrid(false);
        boolean patrolOk = true;
        int[][] route = WorldBuilder.STORE_PATROL;
        for (int i = 0; i < route.length; i++) {
            int[] a2 = route[i], b2 = route[(i + 1) % route.length];
            patrolOk &= walk[a2[1]][a2[0]] && !Pathfinder.aStar(ghost, a2[0], a2[1], b2[0], b2[1]).isEmpty();
        }
        check("storeroom: Trauma's patrol route is walkable and every leg has an A* path", patrolOk);
        boolean[][] reach = Pathfinder.reachable(walk, 2, 1);
        int closets = 0;
        for (Entity e : store.entities()) if (e instanceof HideSpot) closets++;
        check("storeroom: two closets to hide in, and the far corner by the box can be reached", closets == 2 && reach[9][16] && reach[3][16]);
        check("storeroom: only open in chapter 3", locked(hall, "storeroom", 2) && !locked(hall, "storeroom", 3) && locked(hall, "storeroom", 4));
    }
    private static boolean hasSprite(Room r, String sprite) {
        for (Entity e : r.entities()) if (e instanceof Prop && sprite.equals(((Prop) e).spriteName())) return true;
        return false;
    }
    /** Is the door to `target` in this room locked in the given chapter? */
    private static boolean locked(Room r, String target, int chapter) {
        GameState g = new GameState(); g.setChapter(chapter);
        Stub st = new Stub(g);
        st.cur = r;
        for (Entity e : r.entities()) if (e instanceof DoorWay) {
            st.moved = null;
            ((DoorWay) e).interact(st);
            if (target.equals(st.moved)) return false;
        }
        return true;
    }

    /** Task 6: the hint ladder, the assist options, and rebindable controls. */
    private static void assists() {
        // every goal along a playthrough has a three-step ladder: area, object, action, all different
        GameState s = new GameState(); s.setSeed(9);
        Story story = new Story();
        String[][] steps = {{}, {"got_letter"}, {"opened_journal"}};
        boolean ladders = true;
        for (String[] f : steps) { for (String x : f) s.set(x); String[] h = story.current(s).hints(s); ladders &= h.length == 3 && !h[0].equals(h[1]) && !h[1].equals(h[2]); }
        GameState pc = new GameState(); pc.setSeed(9); pc.setChapter(3); pc.set("books_done"); pc.set("doc_done");
        String[] pcHints = story.current(pc).hints(pc);
        GameState loop = new GameState(); loop.setSeed(9); loop.setChapter(4);
        String[] loopHints = story.current(loop).hints(loop);
        PuzzleKit.Plan lp = new PuzzleKit.Plan(loop);
        String[] o = lp.hallOrder();
        GameState rec = new GameState(); rec.setChapter(6);
        String[] recHints = story.current(rec).hints(rec);
        check("hints: each goal has a three-step ladder (where, what, how), each step different", ladders && pcHints.length == 3 && loopHints.length == 3 && recHints.length == 3);
        check("hints: the last step gives the computer password", pcHints[2].contains(pc.pcCode()) && !pcHints[0].contains(pc.pcCode()));
        check("hints: the last step names the hallway order", loopHints[2].indexOf(lp.adjective(o[0])) < loopHints[2].indexOf(lp.adjective(o[1])) && loopHints[2].indexOf(lp.adjective(o[1])) < loopHints[2].indexOf(lp.adjective(o[2])));
        check("hints: the last step of the reconstruction lists the memories first to last", recHints[2].indexOf(Fragments.get(1).title()) < recHints[2].indexOf(Fragments.get(4).title()) && recHints[2].indexOf(Fragments.get(4).title()) < recHints[2].indexOf(Fragments.get(3).title()));
        // the assists default to the game as designed, and persist through the settings file format
        check("assists: boss speed and hold-E time default to 100% (unchanged game)", tuktok.core.Settings.bossSpeed == 1.0 && tuktok.core.Settings.holdScale == 1.0);
        java.util.Properties saved = tuktok.core.Settings.toProperties();
        tuktok.core.Settings.bossSpeed = 0.7; tuktok.core.Settings.holdScale = 0.5; tuktok.core.Settings.captions = true; tuktok.core.Settings.language = "tl";
        tuktok.core.Keys.bind(tuktok.core.Keys.RUN, java.awt.event.KeyEvent.VK_K);
        java.util.Properties changed = tuktok.core.Settings.toProperties();
        java.util.Properties reread = new java.util.Properties();
        try { java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); changed.store(bo, "t"); reread.load(new java.io.ByteArrayInputStream(bo.toByteArray())); }
        catch (java.io.IOException e) { check("settings stream", false); }
        tuktok.core.Settings.fromProperties(saved); tuktok.core.Keys.resetAll();
        boolean back = tuktok.core.Settings.bossSpeed == 1.0 && tuktok.core.Keys.code(tuktok.core.Keys.RUN) == java.awt.event.KeyEvent.VK_SHIFT;
        tuktok.core.Settings.fromProperties(reread);
        boolean persisted = tuktok.core.Settings.bossSpeed == 0.7 && tuktok.core.Settings.holdScale == 0.5 && tuktok.core.Settings.captions && tuktok.core.Settings.language.equals("tl")
                && tuktok.core.Keys.code(tuktok.core.Keys.RUN) == java.awt.event.KeyEvent.VK_K;
        tuktok.core.Settings.fromProperties(saved); tuktok.core.Keys.resetAll();
        check("assists: boss speed, hold time, captions, language and key bindings survive a restart", back && persisted && tuktok.core.Settings.language.equals("en"));
        // controls: rebinding swaps on a clash, and the spare keys can never be taken
        tuktok.core.Keys.resetAll();
        boolean swapped = tuktok.core.Keys.bind(tuktok.core.Keys.UP, java.awt.event.KeyEvent.VK_S)
                && tuktok.core.Keys.code(tuktok.core.Keys.UP) == java.awt.event.KeyEvent.VK_S && tuktok.core.Keys.code(tuktok.core.Keys.DOWN) == java.awt.event.KeyEvent.VK_W;
        boolean reservedOk = !tuktok.core.Keys.bind(tuktok.core.Keys.ACT, java.awt.event.KeyEvent.VK_ESCAPE) && !tuktok.core.Keys.bind(tuktok.core.Keys.LEFT, java.awt.event.KeyEvent.VK_UP);
        javax.swing.JPanel src = new javax.swing.JPanel();
        tuktok.core.Input in = new tuktok.core.Input();
        tap(in, src, java.awt.event.KeyEvent.VK_UP);
        boolean arrowsStill = in.tapUp();
        tuktok.core.Keys.resetAll();
        check("controls: binding a used key swaps the two actions; spare keys (arrows, Esc) cannot be taken and still work", swapped && reservedOk && arrowsStill);
    }

    /** Replay features: chapter select starts each chapter in a playable state; progress remembers endings and the best time. */
    private static void replay() {
        int[] expectChapter = {0, 1, 2, 3, 4, 5, 6, 6, 7};
        int[] expectFragments = {0, 0, 1, 3, 4, 5, 6, 6, 6};
        boolean shapes = true, enters = true;
        for (int start = 1; start <= tuktok.story.ChapterStart.COUNT; start++) {
            GameState g = tuktok.story.ChapterStart.build(start, 40 + start);
            shapes &= g.chapter() == expectChapter[start] && g.fragments().size() == expectFragments[start] && !tuktok.story.ChapterStart.title(start).isEmpty();
            Stub st = new Stub(g);
            st.cur = st.rooms.get(g.room());
            try { st.story.current(g).onEnter(st); } catch (RuntimeException e) { enters = false; }
            enters &= st.cur != null && !st.story.current(g).objective(g).isEmpty();
        }
        check("chapter select: every start point is the right chapter with the right memories", shapes);
        check("chapter select: every start point loads into a real room and its chapter begins", enters);
        // from the start of chapter 3, the office can be played through as in a normal game
        GameState g3 = tuktok.story.ChapterStart.build(3, 77);
        Stub c = new Stub(g3);
        c.searchAll("office"); c.use("office", 32, 16); c.searchAll("office");
        c.use("office", 64, 0); c.use("office", 128, 16); c.refresh();
        c.use("office", 192, 80); c.use("office", 128, 0); c.use("office", 144, 80);
        check("chapter select: chapter 3 started from the menu plays through to chapter 4", g3.chapter() == 4 && g3.hasFragment(4));
        GameState g8 = tuktok.story.ChapterStart.build(8, 78);
        Stub e = new Stub(g8);
        e.use("office_final", 160, 16);
        check("chapter select: the final choice can be started and finished", e.ending == 0);
        // progress: endings and the best time (chapter-select runs never set a best time)
        java.util.Properties saved = Progress.toProperties();
        Progress.fromProperties(new java.util.Properties());
        Progress.record(1, 900, true); Progress.record(0, 1200, true); Progress.record(2, 300, false);
        boolean recorded = Progress.finished && Progress.endings.size() == 3 && Progress.bestTime == 900;
        java.util.Properties pp = Progress.toProperties();
        Progress.fromProperties(new java.util.Properties());
        Progress.fromProperties(pp);
        boolean reread = Progress.finished && Progress.endings.contains(2) && Progress.bestTime == 900;
        Progress.fromProperties(saved);
        check("progress: endings found and the best full-run time are kept (chapter-select runs do not count)", recorded && reread);
        GameState timed = new GameState(); timed.addTime(3723.45);
        GameState back = roundTrip(timed);
        check("timer: play time is saved with the game and shown as h:mm:ss.t", back != null && Math.abs(back.playTime() - 3723.45) < 0.01 && GameState.clock(3723.45).equals("1:02:03.4") && GameState.clock(61.2).equals("1:01.2"));
    }

    /** The backlog extras: Papa's knock (rhythm puzzle), captions, the boss's lines, and the debug overlay's data. */
    private static void extras() {
        // the rhythm puzzle, played through the real input path: listen, then knock back
        double[] pattern = tuktok.puzzle.RhythmPuzzle.PATTERNS[1];
        tuktok.puzzle.RhythmPuzzle rp = new tuktok.puzzle.RhythmPuzzle(pattern);
        java.util.List<Double> right = new java.util.ArrayList<>(), wrong = new java.util.ArrayList<>();
        for (double t : pattern) { right.add(t + 2.0 + (t > 0 ? 0.08 : 0)); wrong.add(t * 1.6); }
        check("rhythm: the same gaps match (starting late is fine); different gaps do not", rp.matches(right) && !rp.matches(wrong));
        javax.swing.JPanel src = new javax.swing.JPanel();
        tuktok.core.Input in = new tuktok.core.Input();
        double dt = 0.01;
        int guard = 0;
        while (rp.listening() && guard++ < 1000) { in.poll(); rp.update(dt, in); }
        boolean heard = !rp.listening();
        double clock = 0; int next = 0;
        for (int f = 0; f < 600 && !rp.isSolved(); f++) {
            boolean press = next < pattern.length && clock >= 0.5 + pattern[next];
            if (press) { in.keyPressed(new java.awt.event.KeyEvent(src, java.awt.event.KeyEvent.KEY_PRESSED, 0, 0, java.awt.event.KeyEvent.VK_E, ' ')); next++; }
            in.poll(); rp.update(dt, in);
            if (press) in.keyReleased(new java.awt.event.KeyEvent(src, java.awt.event.KeyEvent.KEY_RELEASED, 0, 0, java.awt.event.KeyEvent.VK_E, ' '));
            clock += dt;
        }
        check("rhythm: after listening, knocking the rhythm back with E solves it", heard && rp.isSolved());
        // captions name the sound and where it came from
        tuktok.core.Captions.clear();
        new Audio().farKnockAt(-1);
        java.util.List<String> caps = tuktok.core.Captions.current();
        check("captions: a far knock from the left is captioned with its direction", caps.size() == 1 && caps.get(0).contains(tuktok.core.Text.get("cap.dir.left").replace(",", "").trim()));
        tuktok.core.Captions.clear();
        // the boss speaks differently in each phase
        boolean barks = tuktok.core.Text.lines("boss.bark.denial").length >= 3 && tuktok.core.Text.lines("boss.bark.bargain").length >= 3 && tuktok.core.Text.lines("boss.bark.plead").length >= 3;
        check("boss: denial, bargaining and pleading lines exist for the three phases", barks);
        // the F3 overlay reads Trauma's path, which stays private to Trauma
        GameState s = new GameState(); s.setSeed(1);
        WorldBuilder wb = new WorldBuilder(s);
        Room chase = wb.rooms().get("chase");
        Trauma tr = new Trauma(1 * 16 + 3, 12 * 16 + 5);
        Player target = new Player(); target.placeOnTile(6, 10);
        tr.chase(target, chase, 0.01);
        boolean readOnly = false;
        try { tr.path().add(new int[]{0, 0}); } catch (UnsupportedOperationException ex) { readOnly = true; }
        check("debug overlay: Trauma's A* path can be read but not changed", !tr.path().isEmpty() && readOnly);
    }

    /** Task 9: across 100 seeds, every hiding place that holds an item, and every loose item, can be reached from the door. */
    private static void itemReachability() {
        boolean ok = true;
        String[][] doors = {{"bedroom", "12", "1"}, {"living", "10", "1"}, {"office", "7", "1"}};
        for (long seed = 1; seed <= 100; seed++) {
            GameState s = new GameState(); s.setSeed(seed); s.set("tv_event");
            WorldBuilder wb = new WorldBuilder(s);
            for (String[] d : doors) {
                Room r = wb.rooms().get(d[0]);
                r.update(0.01, s);
                boolean[][] reach = Pathfinder.reachable(walk(r), Integer.parseInt(d[1]), Integer.parseInt(d[2]));
                for (Entity e : r.entities()) {
                    boolean holds = (e instanceof Searchable && ((Searchable) e).isGoal(s)) || (e instanceof Pickup && !e.isHidden());
                    if (!holds) continue;
                    java.awt.geom.Rectangle2D.Double t = e.touchBox();
                    boolean any = false;
                    for (int ty = (int) (t.y / 16); ty <= (int) ((t.y + t.height) / 16) && !any; ty++)
                        for (int tx = (int) (t.x / 16); tx <= (int) ((t.x + t.width) / 16) && !any; tx++)
                            if (tx >= 0 && ty >= 0 && tx < r.w && ty < r.h && reach[ty][tx]) any = true;
                    if (!any) { ok = false; System.out.println("   unreachable item spot in " + d[0] + " seed " + seed + " at " + (int) e.x() + "," + (int) e.y()); }
                }
            }
        }
        check("100 seeds: every random item location (photo pieces, tape strips, clock hands, logbook pages, the key) is reachable from the door", ok);
    }

    /** Task 3: the final choice depends on how you played, and every branch reads differently. */
    private static void endings() {
        GameState hurried = new GameState(); hurried.setSeed(5); hurried.set("boss_done"); hurried.setChapter(7);
        Stub plain = new Stub(hurried);
        plain.use("office_final", 160, 16);
        check("ending: a hurried player is offered two choices", plain.lastOptions == 2 && plain.ending == 0);
        GameState thorough = new GameState(); thorough.setSeed(5); thorough.set("boss_done"); thorough.setChapter(7);
        for (String f : tuktok.story.Endings.ECHOES) thorough.set(f);
        for (String f : tuktok.story.Endings.TRUTHS) thorough.set(f);
        Stub th = new Stub(thorough);
        th.pick = 2;
        th.use("office_final", 160, 16);
        check("ending: a thorough player is offered a hidden third choice, and can take it", th.lastOptions == 3 && th.ending == 2);
        GameState almost = new GameState(); almost.setSeed(5); almost.set("boss_done"); almost.setChapter(7);
        for (String f : tuktok.story.Endings.ECHOES) almost.set(f);
        almost.set("heard_voicemail"); almost.set("read_clipping");
        check("ending: the third choice needs enough truths as well as Echoes", !tuktok.story.Endings.thorough(almost) && tuktok.story.Endings.thorough(thorough));
        // every branch has its own text
        java.util.Set<String> texts = new java.util.HashSet<>();
        GameState hid = new GameState(); hid.set("chase_hid");
        for (int choice = 0; choice < 3; choice++) for (GameState g : new GameState[]{hurried, thorough, hid}) texts.add(endingText(choice, g));
        check("ending: three endings played three ways give nine different texts", texts.size() == 9);
        check("ending: hiding in the chase and only running read differently", !endingText(0, hurried).equals(endingText(0, hid))
              && endingText(0, hid).contains(tuktok.core.Text.get("cut.var.hid")) && endingText(0, hurried).contains(tuktok.core.Text.get("cut.var.ran")));
        check("ending: listening to the Echoes changes the ending", endingText(1, thorough).contains(tuktok.core.Text.get("cut.var.listened")) && endingText(1, hurried).contains(tuktok.core.Text.get("cut.var.not_listened")));
        check("ending: each ending has its own epilogue", endingText(0, hurried).contains(tuktok.core.Text.get("cut.reveal.epilogue"))
              && endingText(1, hurried).contains(tuktok.core.Text.get("cut.keep.epilogue")) && endingText(2, hurried).contains(tuktok.core.Text.get("cut.together.epilogue")));
        check("ending: the truths you found are named when you reveal them", endingText(0, thorough).contains(tuktok.core.Text.get("cut.var.rosary")) && !endingText(0, hurried).contains(tuktok.core.Text.get("cut.var.rosary")));
        // listening to an Echo records it
        GameState s = new GameState();
        Stub st = new Stub(s);
        for (Entity en : st.rooms.get("bedroom").entities()) if (en instanceof Echo) ((Echo) en).interact(st);
        check("ending: listening to an Echo is remembered", s.has("echo_papa_bedroom") && tuktok.story.Endings.echoes(s) == 1);
        // the flags survive the save file format that SaveManager writes
        GameState back = roundTrip(thorough);
        boolean kept = back != null && tuktok.story.Endings.thorough(back);
        GameState hidBack = roundTrip(hid);
        check("save: the ending flags (Echoes, truths, hiding) survive saving and loading", kept && hidBack != null && hidBack.has("chase_hid"));
    }
    private static String endingText(int choice, GameState g) {
        StringBuilder sb = new StringBuilder();
        for (tuktok.scene.CutsceneScene.Beat b : tuktok.story.Cutscenes.ending(choice, g)) sb.append(b.text()).append('\n');
        return sb.toString();
    }
    /** Saves and loads a game through the same Properties file format SaveManager uses, in memory. */
    private static GameState roundTrip(GameState s) {
        try {
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            s.toProperties().store(bo, "test");
            java.util.Properties p = new java.util.Properties();
            p.load(new java.io.ByteArrayInputStream(bo.toByteArray()));
            return GameState.fromProperties(p);
        } catch (java.io.IOException e) { return null; }
    }

    /** Task 8: the text files. Every key the game asked for exists, and the Tagalog file only uses English keys. */
    private static void textFiles() {
        java.util.Set<String> missing = tuktok.core.Text.missing();
        if (!missing.isEmpty()) System.out.println("   missing text keys: " + missing);
        check("text: every key the game asked for exists in en.properties", missing.isEmpty());
        java.util.Set<String> en = tuktok.core.Text.keys("en"), tl = tuktok.core.Text.keys("tl");
        java.util.Set<String> extra = new java.util.TreeSet<>(tl); extra.removeAll(en);
        if (!extra.isEmpty()) System.out.println("   Tagalog keys that English lacks: " + extra);
        check("text: the Tagalog file has no keys that English lacks", extra.isEmpty());
        boolean placeholders = true;
        for (String k : tl) {
            String e = tuktok.core.Text.raw("en", k), t = tuktok.core.Text.raw("tl", k);
            if (e == null) continue;
            for (int i = 0; i < 4; i++) if (e.contains("{" + i + "}") != t.contains("{" + i + "}")) { placeholders = false; System.out.println("   placeholder {" + i + "} differs in " + k); }
            for (String named : new String[]{"{knock}", "{date}", "{journal}", "{tape}", "{log}", "{hall}", "{timeline}"}) if (e.contains(named) != t.contains(named)) { placeholders = false; System.out.println("   " + named + " differs in " + k); }
            if (e.contains("|") != t.contains("|")) { placeholders = false; System.out.println("   speaker mark | differs in " + k); }
        }
        check("text: every Tagalog line keeps the same blanks ({0}, {knock}, ...) and speaker marks as the English one", placeholders);
    }

    /** The final puzzle: pieces connect only when their shapes fit. Solve it through the real input path. */
    private static void jigsaw() {
        List<MemoryFragment> frags = new ArrayList<>(Arrays.asList(Fragments.ALL));
        tuktok.puzzle.JigsawPuzzle jp = new tuktok.puzzle.JigsawPuzzle(frags);
        try {
            java.lang.reflect.Field fc = jp.getClass().getDeclaredField("cur"), fs = jp.getClass().getDeclaredField("sorted"), fcur = jp.getClass().getDeclaredField("cursor");
            fc.setAccessible(true); fs.setAccessible(true); fcur.setAccessible(true);
            java.lang.reflect.Method joints = jp.getClass().getDeclaredMethod("joints"); joints.setAccessible(true);
            @SuppressWarnings("unchecked") List<Object> cur = (List<Object>) fc.get(jp);
            @SuppressWarnings("unchecked") List<Object> sorted = (List<Object>) fs.get(jp);
            check("jigsaw: starts scrambled with at most one fitting joint", (Integer) joints.invoke(jp) <= 1);
            javax.swing.JPanel src = new javax.swing.JPanel();
            tuktok.core.Input in = new tuktok.core.Input();
            int[] keys = {java.awt.event.KeyEvent.VK_RIGHT, java.awt.event.KeyEvent.VK_E};
            for (int guard = 0; guard < 60 && !jp.isSolved(); guard++) {
                int wrong = -1;
                for (int i = 0; i < cur.size(); i++) if (cur.get(i) != sorted.get(i)) { wrong = i; break; }
                if (wrong < 0) break;
                int target = cur.indexOf(sorted.get(wrong));
                for (int step = 0; step < 2; step++) {
                    int want = step == 0 ? wrong : target;
                    while ((Integer) fcur.get(jp) != want) { tap(in, jp, src, keys[0]); }
                    tap(in, jp, src, keys[1]);
                }
            }
            for (int i = 0; i < 80; i++) { in.poll(); jp.update(0.02, in); }
            check("jigsaw: swapping pieces until every joint fits solves it", jp.isSolved() && (Integer) joints.invoke(jp) == frags.size() - 1);
        } catch (ReflectiveOperationException e) { check("jigsaw reflection: " + e, false); }
    }
    private static void tap(tuktok.core.Input in, Puzzle p, java.awt.Component src, int key) {
        in.keyPressed(new java.awt.event.KeyEvent(src, java.awt.event.KeyEvent.KEY_PRESSED, 0, 0, key, ' '));
        in.poll(); p.update(0.01, in);
        in.keyReleased(new java.awt.event.KeyEvent(src, java.awt.event.KeyEvent.KEY_RELEASED, 0, 0, key, ' '));
        in.poll();
    }

    private static void walkthrough(long seed) {
        GameState s = new GameState(); s.setSeed(seed);
        Stub c = new Stub(s);
        String tag = " [seed " + seed + "]";
        // Prologue (present-day tutorial): find the letter, open the journal, trigger the memory
        c.takeAll("p_entry");
        check("prologue: letter found and its clue recorded" + tag, s.hasItem("letter") && s.clues().size() == 1 && s.chapter() == 0);
        s.set("opened_journal");
        c.use("p_bedroom", 9 * 16 + 8, 6 * 16 - 10);
        check("prologue: the photograph frame triggers the memory -> chapter 1" + tag, s.has("memory_started") && s.chapter() == 1 && c.memory);
        // Chapter 1: five hiding places, three pieces
        c.searchAll("bedroom");
        check("ch1: three photo pieces found among five hiding places" + tag, s.countItems("photo1", "photo2", "photo3") == 3);
        c.use("bedroom", 9 * 16 + 8, 6 * 16 - 10);
        check("ch1: photograph rebuilt -> fragment 1, chapter 2" + tag, s.hasFragment(1) && s.chapter() == 2 && s.clues().size() == 2 && tuktok.story.Clues.text(s, s.clues().get(1)).contains(s.dateText()));
        // Chapter 2
        c.refresh(); c.takeAll("living"); c.searchAll("living");
        c.useByPrompt("living", "Read the pinned note"); c.useByPrompt("living", "Read the note");
        check("ch2: three tape strips, both clock hands, and both clue notes" + tag,
              s.countItems("tape1", "tape2", "tape3", "handh", "handm") == 5 && tuktok.story.Clues.all(s).contains("So it makes sense") && tuktok.story.Clues.all(s).contains(s.knockText()));
        c.use("living", 80, 90); c.use("living", 112, 16);
        check("ch2: fragments 2 and 3 recovered, TV event fired" + tag, s.hasFragment(2) && s.hasFragment(3) && s.has("tv_event"));
        c.refresh(); c.takeAll("living");
        check("ch2: key found -> chapter 3" + tag, s.hasItem("key") && s.chapter() == 3);
        // Chapter 3
        c.searchAll("office");
        check("ch3: the desk note (the journals' clue document) found" + tag, s.hasItem("note") && tuktok.story.Clues.all(s).contains("Read my journals"));
        c.use("office", 32, 16);
        check("ch3: journals ordered -> cabinet key" + tag, s.hasItem("cabkey"));
        c.searchAll("office"); c.useByPrompt("office", "Read the calendar");
        check("ch3: all three logbook pages found" + tag, s.countItems("doc1", "doc2", "doc3") == 3);
        c.use("office", 64, 0); c.use("office", 128, 16);
        check("ch3: logbook + computer done -> fragment 4 + distortion" + tag, s.hasFragment(4) && s.has("office_distort"));
        c.refresh();
        c.use("office", 192, 80); c.use("office", 128, 0); c.use("office", 144, 80);
        check("ch3: restored the room -> chapter 4 in the endless hallway" + tag, s.chapter() == 4 && c.cur.id.equals("loop_hall") && tuktok.story.Clues.all(s).contains("Papa used to say"));
        // Chapter 4: five suspicious things, three in a seed-specific order
        String[] order = c.wb.plan().hallOrder();
        java.util.Map<String, String> word = new java.util.HashMap<>();
        word.put("pic", "frame"); word.put("lamp", "lamp"); word.put("door", "door"); word.put("clock", "clock"); word.put("chair", "chair");
        String wrong = null;
        for (String id : word.keySet()) if (!id.equals(order[0])) { wrong = id; break; }
        c.useByPrompt("loop_hall", word.get(wrong));
        check("ch4: a wrong first step does not solve" + tag, !s.has("loop_solved"));
        c.useByPrompt("loop_hall", word.get(order[0])); c.useByPrompt("loop_hall", word.get(order[1]));
        check("ch4: two correct steps are not enough" + tag, !s.has("loop_solved"));
        c.useByPrompt("loop_hall", word.get(order[2]));
        check("ch4: the saying's three things, in order, solve the loop" + tag, s.has("loop_solved"));
        c.refresh(); c.takeAll("hiding");
        check("ch4: Papa's jacket holds Mama's timeline page (the reconstruction clue)" + tag, s.has("c4_timeline") && tuktok.story.Clues.all(s).contains("Folded in the pocket of Papa's jacket"));
        c.use("hiding", 64, 16);
        check("ch4: closet -> fragment 5 -> chase begins (chapter 5)" + tag, s.hasFragment(5) && s.chapter() == 5 && c.chase);
        // Chapter 5
        c.refresh(); c.takeAll("chase");
        check("ch5: rusted key found" + tag, s.hasItem("chasekey"));
        c.use("chase", 480, 144);
        check("ch5: locked door opens with the key" + tag, s.has("chase_door_open") && !s.hasItem("chasekey"));
        c.use("chase", 528, 256);
        c.evaluate();   // in the real game this runs when the reconstruction puzzle is solved
        check("ch5: fragment 6 -> reconstruction -> boss" + tag, s.hasFragment(6) && s.chapter() == 6 && c.boss && !c.chase);
        // Ending
        s.set("boss_done"); s.setChapter(7);
        Stub e = new Stub(s);
        e.use("office_final", 160, 16);
        check("ch7: mother appears and the choice ends the game" + tag, e.ending == 0 && s.has("mother_here") && e.lastOptions == 2);
        GameState copy = GameState.fromProperties(s.toProperties());
        check("save/load round-trips seed, flags, items, fragments, clues" + tag, copy.seed() == s.seed() && copy.flags().equals(s.flags()) && copy.items().size() == s.items().size()
              && copy.fragments().size() == 6 && copy.clues().equals(s.clues()) && copy.chapter() == 7 && copy.knockText().equals(s.knockText()));
    }
}
