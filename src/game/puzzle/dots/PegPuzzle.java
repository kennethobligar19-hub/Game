package game.puzzle.dots;

import game.puzzle.dots.Move.RotateCCW;
import game.puzzle.dots.Move.RotateCW;
import java.util.List;

/** The dots puzzle as the game uses it: a board, a move counter and a solved flag. No drawing in here. */
public final class PegPuzzle {
    private final Board board = new Board();
    private int moves;
    private boolean solved;

    public Board board() { return board; }
    public int moves() { return moves; }
    public boolean solved() { return solved; }

    /** Turns a hub. Does nothing once the puzzle is solved. */
    public void rotate(int hub, boolean clockwise) {
        if (solved) return;
        (clockwise ? new RotateCW(hub) : new RotateCCW(hub)).apply(board);
        moves++;
        if (board.isSolved()) solved = true;
    }
    public void reset() { if (!solved) { board.reset(); moves = 0; } }

    /** Check used by tests: the starting state can reach the goal. */
    public static boolean solvable() { return new Solver().solve(Board.startState()) != null; }
    public static int shortest() { List<Move> p = new Solver().solve(Board.startState()); return p == null ? -1 : p.size(); }
}
