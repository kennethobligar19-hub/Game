package game.puzzle.radio;

import game.puzzle.radio.Control.Dial;
import game.puzzle.radio.PaperItem.Gap;
import game.puzzle.radio.PaperItem.TickLine;
import java.util.*;

/** The framed paper in the painting: 8 lines of 4 ticks, one red X on each. Its X positions are the radio's secret order. */
public class ClueFrame implements Readable {
    private final List<PaperItem> items = new ArrayList<>();

    public ClueFrame() {
        for (int i = 0; i < Radio.SECRET.length; i++) {
            items.add(new TickLine(Dial.STOPS, Radio.SECRET[i]));
            if (i < Radio.SECRET.length - 1) items.add(new Gap());
        }
    }
    public List<PaperItem> items() { return items; }
    @Override public List<String> lines() { List<String> l = new ArrayList<>(); for (PaperItem p : items) l.add(p.render()); return l; }

    /** Positions of the X on each line, top to bottom. */
    public List<Integer> decode() {
        List<Integer> seq = new ArrayList<>();
        for (PaperItem p : items) if (p.isLine()) seq.add(((TickLine) p).getXIndex());
        return seq;
    }
    public Map<Integer, Integer> frequency() {
        Map<Integer, Integer> freq = new TreeMap<>();
        for (int x : decode()) {
            Integer n = freq.get(x);
            freq.put(x, n == null ? 1 : n + 1);
        }
        return freq;
    }
}
