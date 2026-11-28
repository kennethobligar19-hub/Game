package tuktok.story;

import tuktok.ds.CircularQueue;
import tuktok.world.Context;

/** The looping-hallway puzzle: clues must be examined in a fixed order, tracked with a FIFO queue. */
public class SequenceLock {
    private final String[] order;
    private final CircularQueue<String> expected = new CircularQueue<>();

    public SequenceLock(String... order) { this.order = order; reset(); }
    private void reset() { expected.clear(); for (String o : order) expected.enqueue(o); }

    public void attempt(Context ctx, String id, String text) {
        if (ctx.state().has("loop_solved")) { ctx.say(text); return; }
        if (id.equals(expected.peek())) {
            expected.dequeue();
            ctx.audio().tick();
            if (expected.isEmpty()) {
                ctx.say(text, "The knocking stops. Silence. Far down the hall, a door that was not there before.");
                ctx.shake(2, 0.6);
                ctx.flag("loop_solved");
            } else {
                ctx.say(text);
                ctx.toast("Something shifts...  (" + (order.length - expected.size()) + "/" + order.length + ")");
            }
        } else {
            reset();
            ctx.audio().glitch(); ctx.shake(3, 0.5);
            ctx.say(text, "The hallway shudders. That was the wrong order. Whatever I set right has undone itself.");
        }
    }
}
