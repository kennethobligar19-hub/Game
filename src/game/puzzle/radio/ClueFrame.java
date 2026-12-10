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
}
