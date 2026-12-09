package game.puzzle.dots;

import game.puzzle.dots.Move.RotateCCW;
import game.puzzle.dots.Move.RotateCW;
import java.util.*;

/** DSA: BFS over the bitmask states finds the shortest list of moves. Used to prove the puzzle can be solved. */
public class Solver {
    private final List<Move> moves = new ArrayList<>();
    public Solver() { for (int h = 0; h < Board.HUBS; h++) { moves.add(new RotateCW(h)); moves.add(new RotateCCW(h)); } }

    /** Shortest moves from the given state to the goal, or null when there is none. */
    public List<Move> solve(int start) {
        int goal = Board.goalState();
        Queue<Integer> queue = new ArrayDeque<>();
        Map<Integer, Integer> parentState = new HashMap<>();
        Map<Integer, Move> parentMove = new HashMap<>();
        queue.add(start); parentState.put(start, -1);
        Board scratch = new Board();
        while (!queue.isEmpty()) {
            int cur = queue.poll();
            if (cur == goal) break;
            for (Move m : moves) {
                scratch.decode(cur); m.apply(scratch);
                int next = scratch.encode();
                if (!parentState.containsKey(next)) { parentState.put(next, cur); parentMove.put(next, m); queue.add(next); }
            }
        }
        if (!parentState.containsKey(goal)) return null;
        Deque<Move> stack = new ArrayDeque<>();
        for (int s = goal; s != start; s = parentState.get(s)) stack.push(parentMove.get(s));
        return new ArrayList<>(stack);
    }
}
