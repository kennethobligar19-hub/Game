import tuktok.core.Game;
import tuktok.core.Scene;
import tuktok.model.*;
import tuktok.scene.*;
import tuktok.world.*;

import javax.swing.SwingUtilities;
import java.awt.event.KeyEvent;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class Fuzz {
    static Game g;
    static final List<String> errors = new CopyOnWriteArrayList<>();
    static void edt(Runnable r) throws Exception { SwingUtilities.invokeAndWait(r); }
    static final int[] KEYS = {KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_W, KeyEvent.VK_A, KeyEvent.VK_S, KeyEvent.VK_D,
            KeyEvent.VK_E, KeyEvent.VK_E, KeyEvent.VK_E, KeyEvent.VK_SPACE, KeyEvent.VK_ENTER, KeyEvent.VK_SHIFT, KeyEvent.VK_TAB, KeyEvent.VK_ESCAPE, KeyEvent.VK_H, KeyEvent.VK_J, KeyEvent.VK_M, KeyEvent.VK_L, KeyEvent.VK_F3};
    static void press(int k, int ms) throws Exception {
        g.input.keyPressed(new KeyEvent(g, KeyEvent.KEY_PRESSED, 0, 0, k, ' ')); Thread.sleep(ms);
        g.input.keyReleased(new KeyEvent(g, KeyEvent.KEY_RELEASED, 0, 0, k, ' ')); Thread.sleep(15);
    }
    static GameState st(String room, int chapter, long seed) {
        GameState s = new GameState(); s.setSeed(seed); s.setChapter(chapter); s.place(room, 0, 0);
        s.set("c0_intro"); s.set("ch1_intro"); s.set("ch7_intro");
        return s;
    }
    public static void main(String[] a) throws Exception {
        System.setProperty("java.awt.headless", "true");
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> { java.io.StringWriter sw = new java.io.StringWriter(); e.printStackTrace(new java.io.PrintWriter(sw)); errors.add(sw.toString().split("\n")[0] + " @ " + (sw.toString().split("\n").length > 1 ? sw.toString().split("\n")[1].trim() : "")); });
        edt(() -> { g = new Game(); g.setSize(960, 540); });
        String[][] scenarios = {{"p_entry", "0"}, {"p_hall", "0"}, {"p_bedroom", "0"}, {"bedroom", "1"}, {"hallway", "2"}, {"living", "2"}, {"office", "3"}, {"loop_hall", "4"}, {"hiding", "4"}, {"chase", "5"}, {"office_final", "7"}, {"storeroom", "3"}, {"p_entry", "7"}};
        Random r = new Random(5);
        int secs = a.length > 0 ? Integer.parseInt(a[0]) : 7;
        for (String[] sc : scenarios) for (long seed = 1; seed <= 2; seed++) {
            GameState s = st(sc[0], Integer.parseInt(sc[1]), seed * 17);
            if (sc[0].equals("chase")) s.set("c5_cp2");
            if (sc[1].equals("7")) s.set("boss_done");                       // the present-day house at the end
            // give the player a rich inventory so stations open their puzzles
            for (String i : new String[]{"photo1", "photo2", "photo3", "tape1", "tape2", "tape3", "handh", "handm", "key", "note", "cabkey", "doc1", "doc2", "doc3", "toy", "jacket", "brokenphoto", "letter"}) s.addItem(Items.get(i));
            for (int f = 1; f <= 6; f++) if (r.nextBoolean()) s.addFragment(Fragments.get(f));
            PlayScene[] p = new PlayScene[1];
            edt(() -> { p[0] = new PlayScene(s); g.replace(p[0]); });
            Thread.sleep(500);
            long end = System.currentTimeMillis() + secs * 1000L;
            while (System.currentTimeMillis() < end) {
                if (!(g.current() instanceof PlayScene) && !(g.current() instanceof JournalScene) && !(g.current() instanceof PauseScene) && !(g.current() instanceof MemoryFlashScene) && !(g.current() instanceof CutsceneScene) && !(g.current() instanceof BossScene) && !(g.current() instanceof TitleScene)) break;
                if (g.current() instanceof TitleScene || g.current() instanceof BossScene) break;
                try {
                    edt(() -> { try { BufferedImage im = new BufferedImage(960, 540, BufferedImage.TYPE_INT_RGB); Graphics2D gg = im.createGraphics(); g.paint(gg); gg.dispose(); } catch (Throwable t) { errors.add("paint: " + t + " @ " + (t.getStackTrace().length > 0 ? t.getStackTrace()[0] : "")); } });
                    int roll = r.nextInt(10);
                    if (roll < 3 && g.current() == p[0]) {
                        final Room room = p[0].room();
                        List<Entity> inter = new ArrayList<>();
                        for (Entity e : room.entities()) if (e instanceof Interactive && !e.isHidden()) inter.add(e);
                        if (!inter.isEmpty()) { Entity e = inter.get(r.nextInt(inter.size())); edt(() -> { try { ((Interactive) e).interact(p[0]); } catch (Throwable t) { errors.add("interact " + e.getClass().getSimpleName() + ": " + t); } }); }
                    } else if (roll == 3 && g.current() == p[0]) {
                        final Room room = p[0].room();
                        for (int i = 0; i < 20; i++) { int tx = r.nextInt(room.w), ty = r.nextInt(room.h); if (room.tile(tx, ty) != '#') { p[0].player().placeOnTile(tx, ty); break; } }
                    } else press(KEYS[r.nextInt(KEYS.length)], 20 + r.nextInt(180));
                } catch (Throwable t) { errors.add("harness: " + t); }
            }
            System.out.println("ran " + sc[0] + " seed " + seed + " errors so far: " + errors.size());
        }
        // title and cutscene
        edt(() -> g.replace(new TitleScene())); Thread.sleep(300);
        for (int i = 0; i < 40; i++) press(KEYS[r.nextInt(KEYS.length)], 40);
        System.out.println("TOTAL ERRORS: " + errors.size());
        for (String e : new LinkedHashSet<>(errors)) System.out.println("  " + e);
        System.exit(errors.isEmpty() ? 0 : 1);
    }
}
