package tuktok.ds;

import java.util.*;

/** Undirected graph (adjacency list) of rooms. BFS gives the shortest door-route for the HUD hint. */
public class RoomGraph {
    private final Map<String, List<String>> adj = new HashMap<>();

    public void connect(String a, String b) {
        adj.computeIfAbsent(a, k -> new ArrayList<>()).add(b);
        adj.computeIfAbsent(b, k -> new ArrayList<>()).add(a);
    }
    /** Every room in the graph. */
    public Set<String> rooms() { return Collections.unmodifiableSet(adj.keySet()); }
    /** The rooms one door away. */
    public List<String> neighbours(String room) { return adj.containsKey(room) ? Collections.unmodifiableList(adj.get(room)) : new ArrayList<>(); }
    /** Shortest route including both ends, or an empty list if unreachable. */
    public List<String> route(String from, String to) {
        List<String> path = new ArrayList<>();
        if (!adj.containsKey(from) || !adj.containsKey(to)) return path;
        Map<String, String> parent = new HashMap<>();
        CircularQueue<String> q = new CircularQueue<>();
        q.enqueue(from); parent.put(from, null);
        while (!q.isEmpty()) {
            String c = q.dequeue();
            if (c.equals(to)) break;
            for (String n : adj.get(c)) if (!parent.containsKey(n)) { parent.put(n, c); q.enqueue(n); }
        }
        if (!parent.containsKey(to)) return path;
        for (String c = to; c != null; c = parent.get(c)) path.add(0, c);
        return path;
    }
}
