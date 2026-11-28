import tuktok.core.Game;
import tuktok.core.Input;
import tuktok.model.GameState;
import tuktok.scene.PlayScene;
import tuktok.world.Player;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Set;

/**
 * Headless check of the chapter 3 storeroom encounter: a scripted player walks the top aisle, opens Papa's box
 * (which alerts Trauma) and sprints back to the door, from 15 different start times. A second, careless player
 * sprints everywhere. Run: java -cp Tuktok.jar:tools_out StealthSim   (use ; instead of : on Windows)
 */
public class StealthSim {
    static Game game;
    static JPanel src = new JPanel();
    static Object get(Object o, String f) throws Exception { Field x = o.getClass().getDeclaredField(f); x.setAccessible(true); return x.get(o); }
    static final Input in = new Input();
    static final Set<Integer> pressed = new HashSet<>();
    static void key(int k, boolean want) {
        if (want && pressed.add(k)) in.keyPressed(new KeyEvent(src, KeyEvent.KEY_PRESSED, 0, 0, k, ' '));
        if (!want && pressed.remove(k)) in.keyReleased(new KeyEvent(src, KeyEvent.KEY_RELEASED, 0, 0, k, ' '));
    }

    /** Waypoints are tiles; {-1, dir} means: face that direction and press E. */
    static String run(double delay, boolean careless) throws Exception {
        pressed.clear(); in.clear();
        GameState s = new GameState(); s.setSeed(3); s.setChapter(3); s.place("storeroom", 2 * 16 + 4, 16 + 8);
        s.set("c0_intro"); s.set("ch1_intro");
        PlayScene p = new PlayScene(s);
        p.enter(game);
        Object dialogue = get(p, "dialogue");
        java.lang.reflect.Method active = dialogue.getClass().getMethod("active");
        Player pl = p.player();
        int[][] route = {{9, 1}, {9, 3}, {16, 3}, {16, 9}, {-1, 1}, {16, 3}, {9, 3}, {9, 1}, {2, 1}, {-1, 3}};
        int step = 0, frame = 0, notices = 0;
        boolean wasNoticed = false;
        double t = 0, dt = 1.0 / 60;
        while (t < 90) {
            frame++; t += dt;
            boolean talk = (Boolean) active.invoke(dialogue);
            boolean l = false, r = false, u = false, d = false, e = false, run = careless;
            if (talk) e = frame % 8 == 0;
            else if (t > delay && step < route.length) {
                int[] w = route[step];
                if (w[0] == -1) {               // face a direction, then press E
                    l = w[1] == 1; u = w[1] == 3;
                    if (frame % 10 == 0) { e = true; step++; }
                } else {
                    double tx = w[0] * 16 + 8, ty = w[1] * 16 + 11, dx = tx - pl.cx(), dy = ty - (pl.y() + 3);
                    l = dx < -1.5; r = dx > 1.5; u = dy < -1.5; d = dy > 1.5;
                    if (!l && !r && !u && !d) step++;
                }
                if (s.has("got_payslip")) run = true;        // once it has heard you, sprint for the door
            }
            key(KeyEvent.VK_LEFT, l); key(KeyEvent.VK_RIGHT, r); key(KeyEvent.VK_UP, u); key(KeyEvent.VK_DOWN, d);
            key(KeyEvent.VK_SHIFT, run); key(KeyEvent.VK_E, e);
            in.poll();
            p.update(dt, in);
            boolean noticed = p.noticed();
            if (noticed && !wasNoticed) notices++;
            wasNoticed = noticed;
            int catches = (Integer) get(p, "catches");
            if (catches > 0) return String.format("CAUGHT at t=%.1f step=%d payslip=%b notices=%d", t, step, s.has("got_payslip"), notices);
            if (step >= route.length) return String.format("ESCAPED at t=%.1f payslip=%b notices=%d (in-room time %.1fs)", t, s.has("got_payslip"), notices, t - delay);
        }
        return "TIMEOUT step=" + step;
    }

    public static void main(String[] a) throws Exception {
        System.setProperty("java.awt.headless", "true");
        SwingUtilities.invokeAndWait(() -> game = new Game());
        int ok = 0, n = 0;
        for (double delay = 0; delay < 15; delay += 1.0) {
            String r = run(delay, false); n++; if (r.startsWith("ESCAPED") && r.contains("payslip=true")) ok++;
            System.out.println("walk, start after " + delay + "s: " + r);
        }
        System.out.println("careful player escaped with the payslip in " + ok + "/" + n);
        int ok2 = 0;
        for (double delay = 0; delay < 15; delay += 3.0) { String r = run(delay, true); if (r.startsWith("ESCAPED")) ok2++; System.out.println("sprint everywhere, start after " + delay + "s: " + r); }
        System.out.println("careless sprinter escaped in " + ok2 + "/5");
        System.exit(0);
    }
}
