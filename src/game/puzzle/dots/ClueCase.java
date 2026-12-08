package game.puzzle.dots;

import java.util.*;

/**
 * The clue case that sits inside the office safe: a grey panel with a column of dots, up to three per row
 * (LEFT and CENTER orange, RIGHT blue). It is the picture of how the peg board has to end up.
 * The dots live in a min-heap ordered by y, so they always come out top to bottom.
 */
public class ClueCase implements Openable {
    private boolean open;
    private final PriorityQueue<Dot> dots = new PriorityQueue<>();

    public ClueCase() {
        add(new OrangeDot(520, Column.CENTER)); add(new BlueDot(538, Column.RIGHT)); add(new OrangeDot(548, Column.LEFT));
        add(new BlueDot(588, Column.RIGHT));    add(new OrangeDot(593, Column.LEFT)); add(new OrangeDot(620, Column.CENTER));
        add(new BlueDot(641, Column.RIGHT));    add(new OrangeDot(648, Column.LEFT)); add(new OrangeDot(696, Column.LEFT));
        add(new BlueDot(697, Column.RIGHT));    add(new OrangeDot(730, Column.CENTER)); add(new BlueDot(751, Column.RIGHT));
        add(new OrangeDot(753, Column.LEFT));   add(new OrangeDot(802, Column.LEFT)); add(new BlueDot(802, Column.RIGHT));
        add(new OrangeDot(836, Column.CENTER));
    }
    private void add(Dot d) { dots.add(d); }

    @Override public void open() { open = true; }
    @Override public void close() { open = false; }
    @Override public boolean isOpen() { return open; }

    /** Every dot, top to bottom (a copy: looking never destroys the clue). */
    public List<Dot> ordered() {
        PriorityQueue<Dot> copy = new PriorityQueue<>(dots);
        List<Dot> out = new ArrayList<>();
        while (!copy.isEmpty()) out.add(copy.poll());
        return out;
    }
    /** Rows grouped by y, each [left, centre, right] holding "O", "B" or " ". */
    public TreeMap<Integer, String[]> rows() {
        TreeMap<Integer, String[]> rows = new TreeMap<>();
        for (Dot d : ordered()) {
            rows.computeIfAbsent(d.getY(), k -> new String[]{" ", " ", " "});
            rows.get(d.getY())[d.getColumn().ordinal()] = d.symbol();
        }
        return rows;
    }
    public Map<String, Integer> summary() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Dot d : dots) counts.merge(d.colorName(), 1, Integer::sum);
        return counts;
    }
    public List<String> columnColors(Column col) {
        List<String> out = new ArrayList<>();
        for (Dot d : ordered()) if (d.getColumn() == col) out.add(d.colorName());
        return out;
    }
}
