package tuktok.ds;

import java.util.*;

/** Grid pathfinding. A* (Manhattan heuristic, MinHeap open set) drives Trauma's pursuit. */
public final class Pathfinder {
    private Pathfinder() {}

    private static final class Node {
        final int x, y; int g; Node parent;
        Node(int x, int y) { this.x = x; this.y = y; }
    }
    private static final class Entry {
        final Node n; final double f;
        Entry(Node n, double f) { this.n = n; this.f = f; }
    }
    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** walk[y][x]; returns cells from the step after start up to and including the goal (empty if none). */
    public static List<int[]> aStar(boolean[][] walk, int sx, int sy, int gx, int gy) {
        int h = walk.length, w = walk[0].length;
        List<int[]> out = new ArrayList<>();
        if (sx == gx && sy == gy) return out;
        if (!in(w, h, sx, sy) || !in(w, h, gx, gy)) return out;
        Node[][] nodes = new Node[h][w];
        boolean[][] closed = new boolean[h][w];
        MinHeap<Entry> open = new MinHeap<>((a, b) -> Double.compare(a.f, b.f));
        Node s = new Node(sx, sy);
        nodes[sy][sx] = s;
        open.add(new Entry(s, heur(sx, sy, gx, gy)));
        int guard = 0;
        while (!open.isEmpty() && guard++ < 8000) {
            Node c = open.poll().n;
            if (closed[c.y][c.x]) continue;
            closed[c.y][c.x] = true;
            if (c.x == gx && c.y == gy) {
                LinkedList<int[]> p = new LinkedList<>();
                for (Node n = c; n.parent != null; n = n.parent) p.addFirst(new int[]{n.x, n.y});
                return new ArrayList<>(p);
            }
            for (int[] d : DIRS) {
                int nx = c.x + d[0], ny = c.y + d[1];
                if (!in(w, h, nx, ny) || closed[ny][nx]) continue;
                if (!walk[ny][nx] && !(nx == gx && ny == gy)) continue;
                int ng = c.g + 1;
                Node n = nodes[ny][nx];
                if (n == null || ng < n.g) {
                    if (n == null) { n = new Node(nx, ny); nodes[ny][nx] = n; }
                    n.g = ng; n.parent = c;
                    open.add(new Entry(n, ng + heur(nx, ny, gx, gy)));
                }
            }
        }
        return out;
    }

    /** Breadth-first flood fill: which cells can be reached from (sx,sy). Used to validate level layouts. */
    public static boolean[][] reachable(boolean[][] walk, int sx, int sy) {
        int h = walk.length, w = walk[0].length;
        boolean[][] seen = new boolean[h][w];
        CircularQueue<int[]> q = new CircularQueue<>();
        q.enqueue(new int[]{sx, sy}); seen[sy][sx] = true;
        while (!q.isEmpty()) {
            int[] c = q.dequeue();
            for (int[] d : DIRS) {
                int nx = c[0] + d[0], ny = c[1] + d[1];
                if (in(w, h, nx, ny) && !seen[ny][nx] && walk[ny][nx]) { seen[ny][nx] = true; q.enqueue(new int[]{nx, ny}); }
            }
        }
        return seen;
    }
    private static boolean in(int w, int h, int x, int y) { return x >= 0 && y >= 0 && x < w && y < h; }
    private static double heur(int x, int y, int gx, int gy) { return Math.abs(x - gx) + Math.abs(y - gy); }
}
