import tuktok.boss.Hazard;
import tuktok.core.Game;
import tuktok.core.Input;
import tuktok.model.GameState;
import tuktok.scene.BossScene;
import tuktok.world.Player;
import tuktok.world.Trauma;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.event.KeyEvent;
import java.awt.geom.Rectangle2D;
import java.lang.reflect.Field;
import java.util.*;

/** Headless difficulty check: plays the boss at three skill levels, deterministically and far faster than real time. */
public class BossSim {
    static Game game;
    static JPanel src = new JPanel();
    static Object get(Object o, String f) throws Exception { Field x = o.getClass().getDeclaredField(f); x.setAccessible(true); return x.get(o); }

    static final class Keys {
        final Input in = new Input(); final Set<Integer> pressed = new HashSet<>();
        void set(int k, boolean want) {
            if (want && pressed.add(k)) in.keyPressed(new KeyEvent(src, KeyEvent.KEY_PRESSED, 0, 0, k, ' '));
            if (!want && pressed.remove(k)) in.keyReleased(new KeyEvent(src, KeyEvent.KEY_RELEASED, 0, 0, k, ' '));
        }
    }
    static final Map<String, Integer> CAUSES = new TreeMap<>();
    static final class Result { boolean won; int minComp = 5; double time; String phaseAtEnd; int hits; }

    static Result run(long seed, String skill) throws Exception {
        GameState s = new GameState(); s.setSeed(seed);
        BossScene scene = new BossScene(s);
        scene.enter(game);
        Object dialogue = get(scene, "dialogue");
        java.lang.reflect.Method active = dialogue.getClass().getMethod("active");
        Player player = (Player) get(scene, "player");
        Trauma trauma = (Trauma) get(scene, "trauma");
        Keys k = new Keys();
        Result res = new Result();
        double dt = 1.0 / 60, t = 0;
        int frame = 0, lastComp = 5;
        boolean tapNext = false;
        int curDir = 0, commitUntil = 0;
        final double speed = skill.equals("walk") ? 52 : 84;
        while (t < 240) {
            frame++; t += dt;
            String phase = String.valueOf(get(scene, "phase"));
            if (phase.equals("WON")) { res.won = true; break; }
            int comp = (Integer) get(scene, "composure");
            if (comp < lastComp) {
                res.hits += lastComp - comp; lastComp = comp;
                String cause = "trauma contact";
                @SuppressWarnings("unchecked") List<Hazard> hl = (List<Hazard>) get(scene, "hazards");
                for (Hazard h : hl) if (h.hits(player.bounds())) { cause = h.getClass().getSimpleName(); break; }
                CAUSES.merge(phase + "/" + cause, 1, Integer::sum);
            }
            res.minComp = Math.min(res.minComp, comp);
            if (comp <= 0) { res.phaseAtEnd = phase; break; }
            boolean wantE = false, tapE = false;
            boolean dx_l = false, dx_r = false, dy_u = false, dy_d = false;
            if ((Boolean) active.invoke(dialogue)) { tapE = frame % 10 == 0; }
            else {
                double px = player.cx(), py = player.cy();
                double[] tgt = {160, 100}; boolean stand = false, tapAction = false;
                if (phase.equals("ANCHOR")) {
                    double best = 1e9;
                    for (Object tk : (List<?>) get(scene, "tasks")) {
                        if ((Boolean) get(tk, "complete")) continue;
                        double cx = (Double) get(tk, "x") + (Double) get(tk, "w") / 2, cy = (Double) get(tk, "y") + (Double) get(tk, "h") / 2;
                        double d = Math.hypot(cx - px, cy - py);
                        if (d < best) { best = d; tgt = new double[]{cx, cy}; }
                    }
                    double lead = Math.hypot(trauma.cx() - px, trauma.cy() - py);
                    int comp0 = (Integer) get(scene, "composure");
                    if (best < 28) { wantE = true; if (best < 14) stand = true; }
                    if (comp0 <= 2 && lead < 50) {                     // badly hurt and Trauma right here: back off first
                        double fx = px + (px - trauma.cx()), fy = py + (py - trauma.cy());
                        tgt = new double[]{Math.max(40, Math.min(280, fx)), Math.max(40, Math.min(145, fy))};
                        wantE = false; stand = false;
                    }
                } else if (phase.equals("RECOLLECT")) {
                    boolean carrying = (Boolean) get(scene, "carrying");
                    if (!carrying) {
                        double[][] pcs = (double[][]) get(scene, "pieces"); boolean[] taken = (boolean[]) get(scene, "pieceTaken");
                        double best = 1e9;
                        for (int i = 0; i < 3; i++) if (!taken[i]) { double d = Math.hypot(pcs[i][0] - px, pcs[i][1] - py); if (d < best) { best = d; tgt = pcs[i]; } }
                        if (best < 14) { stand = true; tapAction = true; }
                    } else { tgt = new double[]{160, 92}; if (Math.hypot(160 - px, 92 - py) < 20) { stand = true; tapAction = true; } }
                }
                @SuppressWarnings("unchecked") List<Hazard> hz = (List<Hazard>) get(scene, "hazards");
                int bestDir = -1; double bestRisk = 1e9; double[] riskOf = new double[9];
                double[][] dirs = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {.707, .707}, {-.707, .707}, {.707, -.707}, {-.707, -.707}};
                for (int di = 0; di < dirs.length; di++) {
                    if (skill.equals("naive")) { // walk straight at the objective and ignore every attack
                        double ddx = tgt[0] - px, ddy = tgt[1] - py, dl = Math.hypot(ddx, ddy);
                        if (dl > 14 && !stand) { bestDir = -2; dx_l = ddx < -4; dx_r = ddx > 4; dy_u = ddy < -4; dy_d = ddy > 4; }
                        break;
                    }
                    double risk = 0;
                    for (int step = 1; step <= 20; step++) {
                        double off = step * 0.1;
                        double nx = Math.max(20, Math.min(300, px + dirs[di][0] * speed * off)), ny = Math.max(20, Math.min(156, py + dirs[di][1] * speed * off));
                        Rectangle2D.Double r = new Rectangle2D.Double(nx - 4, ny - 3, 8, 6);
                        for (Hazard h : hz) if (h.hitsAt(r, off)) risk += 10 * Math.max(0.2, 1.15 - off * 0.5);
                        if (off <= 1.0 && Math.hypot(nx - trauma.cx(), ny - trauma.cy()) < 28) risk += 6 * (1.15 - off);
                    }
                    double fx = Math.max(20, Math.min(300, px + dirs[di][0] * speed * 0.6)), fy = Math.max(20, Math.min(156, py + dirs[di][1] * speed * 0.6));
                    risk += 0.02 * Math.hypot(tgt[0] - fx, tgt[1] - fy);
                    if (di == 0 && !stand) risk += 0.6;                     // prefer to keep moving towards the goal
                    if (di == 0 && stand) risk -= 0.5;                      // but stand still to work, when it is safe
                    riskOf[di] = risk;
                    if (risk < bestRisk) { bestRisk = risk; bestDir = di; }
                }
                if (!skill.equals("naive") && bestDir >= 0) {            // commit to a direction for a moment, like a person would
                    if (frame >= commitUntil || bestRisk + 1.0 < riskOf[curDir]) { curDir = bestDir; commitUntil = frame + 10; }
                    bestDir = curDir;
                }
                if (bestDir >= 0) { dx_l = dirs[bestDir][0] < -0.1; dx_r = dirs[bestDir][0] > 0.1; dy_u = dirs[bestDir][1] < -0.1; dy_d = dirs[bestDir][1] > 0.1; }
                boolean moving = dx_l || dx_r || dy_u || dy_d;
                if (tapAction && !moving) tapE = frame % 6 == 0;
            }
            if (System.getenv("SIMDEBUG") != null && frame % 30 == 0 && phase.equals("ANCHOR") && !(Boolean) active.invoke(dialogue)) {
                StringBuilder pr = new StringBuilder();
                try { for (Object tk : (List<?>) get(scene, "tasks")) pr.append(String.format("%.2f%s ", (Double) get(tk, "prog"), (Boolean) get(tk, "complete") ? "*" : "")); } catch (Exception e) {}
                System.out.println(String.format("t=%.1f comp=%d pos=%d,%d trauma=%d,%d speed=%.0f E=%b move=%b%b%b%b prog=%s", t, comp, (int) player.cx(), (int) player.cy(), (int) trauma.cx(), (int) trauma.cy(), trauma.speed, wantE || tapE, dx_l, dx_r, dy_u, dy_d, pr));
            }
            k.set(KeyEvent.VK_LEFT, dx_l); k.set(KeyEvent.VK_RIGHT, dx_r); k.set(KeyEvent.VK_UP, dy_u); k.set(KeyEvent.VK_DOWN, dy_d);
            k.set(KeyEvent.VK_SHIFT, !skill.equals("walk"));
            k.set(KeyEvent.VK_E, wantE || tapE);
            k.in.poll();
            scene.update(dt, k.in);
        }
        res.time = t; if (res.phaseAtEnd == null) res.phaseAtEnd = String.valueOf(get(scene, "phase"));
        return res;
    }

    public static void main(String[] a) throws Exception {
        System.setProperty("java.awt.headless", "true");
        SwingUtilities.invokeAndWait(() -> game = new Game());
        int n = a.length > 0 ? Integer.parseInt(a[0]) : 20;
        if (System.getProperty("bossSpeed") != null) tuktok.core.Settings.bossSpeed = Double.parseDouble(System.getProperty("bossSpeed"));   // try the assist
        if (System.getenv("SIMDEBUG") != null) { Result rr = run(Long.parseLong(System.getenv("SEED")), "good"); System.out.println("result won=" + rr.won + " phaseAtEnd=" + rr.phaseAtEnd + " t=" + rr.time); System.exit(0); }
        for (String skill : new String[]{"good", "walk", "naive"}) {
            int wins = 0, hits = 0; double time = 0; int[] minHist = new int[6]; Map<String, Integer> ends = new TreeMap<>();
            for (long seed = 1; seed <= n; seed++) {
                Result r = run(seed, skill);
                if (r.won) { wins++; time += r.time; } else ends.merge(r.phaseAtEnd, 1, Integer::sum);
                hits += r.hits; minHist[Math.max(0, r.minComp)]++;
            }
            if (skill.equals("good")) { System.out.println("   what hurt the good bot: " + CAUSES); }
            CAUSES.clear();
            System.out.printf("%-6s wins %2d/%d  avg win time %5.1fs  avg hits/run %.1f  min-composure histogram %s  defeats in: %s%n", skill, wins, n, wins == 0 ? 0 : time / wins, hits / (double) n, Arrays.toString(minHist), ends);
        }
        System.exit(0);
    }
}
