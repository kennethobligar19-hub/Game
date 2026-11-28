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
        uiFixes();
        music();
        boss();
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
        String[][] spawns = {{"p_entry", "3", "2"}, {"p_hall", "2", "1"}, {"p_bedroom", "12", "1"}, {"office_final", "7", "1"}, {"bedroom", "4", "5"}, {"hallway", "2", "1"}, {"living", "10", "1"}, {"office", "7", "1"}, {"office_final", "7", "4"}, {"loop_hall", "2", "2"}, {"hiding", "5", "7"}};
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
        Room cur; boolean chase, recon, boss, memory; int ending = -1; boolean evaluating; final Player pl = new Player();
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
        public void choose(String p, String x, String y, IntConsumer cb) { cb.accept(0); }
        public void openPuzzle(Puzzle p, Runnable done) { done.run(); evaluate(); }
        public void give(Item i) { st.addItem(i); evaluate(); }
        public void flag(String f) { st.set(f); evaluate(); }
        public void evaluate() { if (evaluating) return; evaluating = true; try { story.current(st).evaluate(this); } finally { evaluating = false; } }
        public void gainFragment(int id, Runnable then) { st.addFragment(Fragments.get(id)); if (then != null) then.run(); evaluate(); }
        public void goTo(String id, int tx, int ty) { cur = rooms.get(id); }
        public void shake(double m, double d) {}
        public void flash(Color c, double d) {}
        public void save() {}
        public void startMemory() { memory = true; st.setChapter(1); }
        public void hideIn(Entity e) {}
        public void hold(String label, double seconds, Runnable done) { done.run(); }
        public void startChase() { chase = true; cur = rooms.get("chase"); }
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
        boolean counts = true, order = true, hall = true, codes = true;
        for (long seed = 1; seed <= 60; seed++) {
            GameState s = new GameState(); s.setSeed(seed);
            PuzzleKit.Plan p = new PuzzleKit.Plan(s);
            counts &= countItems(p.photoSpots) == 3 && countItems(p.livingSpots) == 4 && countItems(p.docSpots) == 3 && p.docSpots.get("cabinet").equals("doc1");
            order &= clueOrder(p.journalClue(), p.journalKeys()) && clueOrder(p.tapeClue(), p.tapeKeys()) && clueOrder(p.logClue(), p.logKeys());
            order &= p.journalPieces().size() == 4 && p.tapePieces().size() == 3 && p.logPieces().size() == 3;
            String[] h = p.hallOrder();
            hall &= h.length == 3 && !h[0].equals(h[1]) && !h[1].equals(h[2]) && !h[0].equals(h[2]);
            String say = p.hallSaying();
            hall &= say.indexOf(p.adjective(h[0])) < say.indexOf(p.adjective(h[1])) && say.indexOf(p.adjective(h[1])) < say.indexOf(p.adjective(h[2]));
            codes &= s.pcCode().length() == 4 && s.knockText().matches("1[01]:[0-5][0-9]") && s.dateText().matches("\\d\\d-\\d\\d")
                  && s.pcCode().equals(s.pcByTime() ? s.knockText().replace(":", "") : s.dateText().replace("-", ""));
        }
        check("60 seeds: every game hides exactly 3 photo / 3 tape / 1 hand / 3 page items", counts);
        check("60 seeds: each clue document lists its puzzle's events once each, in the correct order", order);
        check("60 seeds: the hallway saying names three different things in the answer order", hall);
        check("60 seeds: the computer password always matches the clue it points to", codes);
        // different seeds really do produce different games
        java.util.Set<String> variety = new java.util.HashSet<>();
        for (long seed = 1; seed <= 60; seed++) { GameState s = new GameState(); s.setSeed(seed); variety.add(new PuzzleKit.Plan(s).photoSpots + s.knockText() + new PuzzleKit.Plan(s).journalClue()); }
        check("seeds produce varied games (at least 40 distinct of 60)", variety.size() >= 40);
    }
    private static int countItems(Map<String, String> spots) { int n = 0; for (String v : spots.values()) if (v != null) n++; return n; }
    private static boolean clueOrder(String clue, List<String> keys) {
        int last = -1;
        for (String k : keys) { int i = clue.indexOf(k); if (i <= last || i != clue.lastIndexOf(k)) return false; last = i; }
        return true;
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
        check("ch1: photograph rebuilt -> fragment 1, chapter 2" + tag, s.hasFragment(1) && s.chapter() == 2 && s.clues().size() == 2 && s.clues().get(1).contains(s.dateText()));
        // Chapter 2
        c.refresh(); c.takeAll("living"); c.searchAll("living");
        c.useByPrompt("living", "Read the pinned note"); c.useByPrompt("living", "Read the note");
        check("ch2: three tape strips, both clock hands, and both clue notes" + tag,
              s.countItems("tape1", "tape2", "tape3", "handh", "handm") == 5 && s.clues().toString().contains("So it makes sense") && s.clues().toString().contains(s.knockText()));
        c.use("living", 80, 90); c.use("living", 112, 16);
        check("ch2: fragments 2 and 3 recovered, TV event fired" + tag, s.hasFragment(2) && s.hasFragment(3) && s.has("tv_event"));
        c.refresh(); c.takeAll("living");
        check("ch2: key found -> chapter 3" + tag, s.hasItem("key") && s.chapter() == 3);
        // Chapter 3
        c.searchAll("office");
        check("ch3: the desk note (the journals' clue document) found" + tag, s.hasItem("note") && s.clues().toString().contains("Read my journals"));
        c.use("office", 32, 16);
        check("ch3: journals ordered -> cabinet key" + tag, s.hasItem("cabkey"));
        c.searchAll("office"); c.useByPrompt("office", "Read the calendar");
        check("ch3: all three logbook pages found" + tag, s.countItems("doc1", "doc2", "doc3") == 3);
        c.use("office", 64, 0); c.use("office", 128, 16);
        check("ch3: logbook + computer done -> fragment 4 + distortion" + tag, s.hasFragment(4) && s.has("office_distort"));
        c.refresh();
        c.use("office", 192, 80); c.use("office", 128, 0); c.use("office", 144, 80);
        check("ch3: restored the room -> chapter 4 in the endless hallway" + tag, s.chapter() == 4 && c.cur.id.equals("loop_hall") && s.clues().toString().contains("Papa used to say"));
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
        check("ch7: mother appears and the choice ends the game" + tag, e.ending == 0 && s.has("mother_here"));
        GameState copy = GameState.fromProperties(s.toProperties());
        check("save/load round-trips seed, flags, items, fragments, clues" + tag, copy.seed() == s.seed() && copy.flags().equals(s.flags()) && copy.items().size() == s.items().size()
              && copy.fragments().size() == 6 && copy.clues().equals(s.clues()) && copy.chapter() == 7 && copy.knockText().equals(s.knockText()));
    }
}
