package game.puzzle;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The kitchen water puzzle: three vessels and nothing else. Pouring one into another moves as much as fits (until the
 * target is full or the source is empty); no water is ever added or lost. They start empty. When the player pours a glass
 * of water into them they fill up as in the reference picture (START: pitcher 5, mug 0, pot 6) and the puzzle begins.
 * Get exactly TARGET units into the pitcher. From START it takes 9 pours and no sequence of pours can leave you stuck
 * (checked by solvable() / deadEnds()).
 */
public final class WaterPuzzle {
    public static final String[] NAMES = {"Pitcher", "Mug", "Pot"};
    public static final int[] CAP = {10, 5, 6};
    public static final int[] START = {5, 0, 6};
    public static final int TARGET = 8;
    private final int[] level = new int[3];
    private boolean started, solved, keyTaken;
    private int keyChair = -1;                                   // the kitchen chair the key fell onto (Kitchen.CHAIRS), or -1: not yet

    public int level(int i) { return level[i]; }
    public boolean started() { return started; }
    public boolean solved() { return solved; }
    /** The key is lying on its chair, waiting to be taken. */
    public boolean keyAvailable() { return solved && !keyTaken && keyChair >= 0; }
    /** Which chair the key fell onto, or -1 while it has not fallen yet. */
    public int keyChair() { return keyChair; }
    /** After the memory, the key falls onto chair `i` (Kitchen.CHAIRS). */
    public void dropKey(int i) { if (solved && keyChair < 0) keyChair = i; }
    public boolean keyTaken() { return keyTaken; }
    /** The water appears in the vessels as in the picture and the puzzle begins. */
    public void start() { started = true; System.arraycopy(START, 0, level, 0, 3); }
    /** A loaded game: the water as it was left. (Once solved it stays solved, wherever the water is poured after.) */
    public void setLevels(int a, int b, int c, boolean wasSolved) {
        started = true;
        level[0] = a; level[1] = b; level[2] = c;
        solved = wasSolved || a == TARGET;
    }
    public void takeKey() { if (solved) keyTaken = true; }

    /** Pours `from` into `to`; returns how many units moved. */
    public int pour(int from, int to) {
        if (!started || from == to) return 0;
        int n = Math.min(level[from], CAP[to] - level[to]);
        level[from] -= n; level[to] += n;
        if (level[0] == TARGET) solved = true;
        return n;
    }

    /**
     * The shortest list of pours {from, to} from START to TARGET in the pitcher. A loaded save point replays it, and the tests use it.
     * DSA: BFS over the states, with a map of each state's parent and the pour that made it, walked back from the goal.
     */
    public static List<int[]> solution() {
        Map<Integer, Integer> parent = new HashMap<>();
        Map<Integer, int[]> pourTo = new HashMap<>();
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(START.clone()); parent.put(code(START), null);
        int goal = -1;
        while (!q.isEmpty() && goal < 0) {
            int[] s = q.poll();
            for (int a = 0; a < 3 && goal < 0; a++) for (int b = 0; b < 3; b++) if (a != b) {
                int[] p = s.clone(); int n = Math.min(p[a], CAP[b] - p[b]); p[a] -= n; p[b] += n;
                if (n == 0 || parent.containsKey(code(p))) continue;
                parent.put(code(p), code(s)); pourTo.put(code(p), new int[]{a, b}); q.add(p);
                if (p[0] == TARGET) { goal = code(p); break; }
            }
        }
        LinkedList<int[]> pours = new LinkedList<>();
        for (Integer k = goal; parent.get(k) != null; k = parent.get(k)) pours.addFirst(pourTo.get(k));
        return pours;
    }

    // ---- verification helpers (used by tests) -------------------------------------------------------
    private static int code(int[] s) { return s[0] * 10000 + s[1] * 100 + s[2]; }
    private static Set<Integer> reachable(int[] from) {
        Set<Integer> seen = new HashSet<>(); ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(from); seen.add(code(from));
        while (!q.isEmpty()) {
            int[] s = q.poll();
            for (int a = 0; a < 3; a++) for (int b = 0; b < 3; b++) if (a != b) {
                int[] p = s.clone(); int n = Math.min(p[a], CAP[b] - p[b]); p[a] -= n; p[b] += n;
                if (n > 0 && seen.add(code(p))) q.add(p);
            }
        }
        return seen;
    }
    private static boolean canWin(int[] from) { for (int c : reachable(from)) if (c / 10000 == TARGET) return true; return false; }
    /** Can the target be reached from START by pouring? */
    public static boolean solvable() { return canWin(START); }
    /** How many states reachable from START can no longer reach the target (should be 0: the player can never get stuck). */
    public static int deadEnds() {
        int dead = 0;
        for (int c : reachable(START)) if (!canWin(new int[]{c / 10000, c / 100 % 100, c % 100})) dead++;
        return dead;
    }
}
