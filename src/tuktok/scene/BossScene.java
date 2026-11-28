package tuktok.scene;

import tuktok.boss.AimedBeamHazard;
import tuktok.boss.BeamHazard;
import tuktok.boss.CircleHazard;
import tuktok.boss.Hazard;
import tuktok.boss.RingHazard;
import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.core.Scene;
import tuktok.gfx.Assets;
import tuktok.model.GameState;
import tuktok.model.SaveManager;
import tuktok.world.Player;
import tuktok.world.Prop;
import tuktok.world.Room;
import tuktok.world.Trauma;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * The final confrontation. Non-violent: the player endures telegraphed distortion, then (phase 2) re-anchors three
 * memories and (phase 3) carries memory pieces to the slot. Every attack is telegraphed and every one can be avoided
 * by moving, so it is a skill test: Trauma never moves faster than a sprint, aimed beams are dodged by stepping aside,
 * and rings are crossed through their gap. The room is re-scattered each phase so objects fill the whole arena.
 */
public class BossScene extends Scene {
    private enum Phase { INTRO, SURVIVE, TALK1, ANCHOR, TALK2, RECOLLECT, WON }
    private static final class Task {
        final double x, y, w, h; final String sprite, done; double prog; boolean complete;
        Task(double cx, double cy, String sp, String dn) {
            sprite = sp; done = dn;
            w = Assets.img(sp).getWidth(); h = Assets.img(sp).getHeight();
            x = Fx.clamp(cx - w / 2, 18, 302 - w); y = Fx.clamp(cy - h / 2, 18, 158 - h);
        }
        double cx() { return x + w / 2; }
        double cy() { return y + h / 2; }
    }

    /** The part of the arena where things may be placed. */
    public static final double AX0 = 30, AY0 = 34, AW = 260, AH = 118;

    private final GameState state;
    private final Room arena = new Room("arena", "Memory space", 20, 11, "floor_dark").carve(1, 1, 18, 9, '.').darkness(0.2);
    private final Player player = new Player();
    private final Trauma trauma = new Trauma(0, 0);
    private final DialogueBox dialogue = new DialogueBox();
    private final List<Hazard> hazards = new ArrayList<>();
    private final List<Task> tasks = new ArrayList<>();
    private final List<Prop> decor = new ArrayList<>();
    private double[][] pieces = new double[3][2];
    private final boolean[] pieceTaken = new boolean[3];
    private final Random rnd;
    private Phase phase = Phase.INTRO;
    private double time, phaseT, spawnT, beamT, aimT, ringT, tpT, knockT, invuln, endT;
    private int composure = 5, placed, burst;
    private boolean carrying, leaving;
    private String hint = "";
    private double hintT;

    public BossScene(GameState state) { this.state = state; this.rnd = new Random(state.seed() * 7919L + 3); }

    // ------------------------------------------------------------------ layout
    /**
     * Spreads n points evenly over a 4x3 grid covering the whole arena. Rows are used in rotation, so the points are
     * always balanced from top to bottom (never bunched along one edge), and cells near `avoid` points are skipped.
     */
    public static double[][] scatter(Random r, int n, double[][] avoid, double avoidR) {
        final int cols = 4, rows = 3;
        double cw = AW / cols, ch = AH / rows;
        boolean[][] used = new boolean[rows][cols];
        double[][] out = new double[n][2];
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < rows; i++) order.add(i);
        for (int i = 0; i < n; i++) {
            if (i % rows == 0) Collections.shuffle(order, r);
            int row = order.get(i % rows);
            List<Integer> cs = new ArrayList<>();
            for (int c = 0; c < cols; c++) cs.add(c);
            Collections.shuffle(cs, r);
            int pick = -1;
            for (int c : cs) {
                if (used[row][c]) continue;
                double mx = AX0 + (c + 0.5) * cw, my = AY0 + (row + 0.5) * ch;
                boolean clear = true;
                for (double[] a : avoid) if (Math.hypot(mx - a[0], my - a[1]) < avoidR) clear = false;
                if (clear) { pick = c; break; }
            }
            if (pick < 0) for (int c : cs) if (!used[row][c]) { pick = c; break; }
            if (pick < 0) pick = cs.get(0);
            used[row][pick] = true;
            out[i][0] = AX0 + pick * cw + 8 + r.nextDouble() * (cw - 16);
            out[i][1] = AY0 + row * ch + 8 + r.nextDouble() * (ch - 16);
        }
        return out;
    }

    /** The room reshapes itself at the start of each phase: new objects, scattered across the whole arena. */
    private void reshape(Phase p) {
        for (Prop d : decor) arena.remove(d);
        decor.clear();
        String[] set = p == Phase.SURVIVE ? new String[]{"bed", "bookshelf", "pic_tilt", "clock_broken", "door_scratched", "frame_torn", "dresser", "desk", "sofa"}
                : p == Phase.ANCHOR ? new String[]{"cabinet", "desk", "bookshelf_open", "chair", "lamp_off", "board_torn", "wastebin", "pic_straight"}
                : new String[]{"door", "door_scratched", "pic_tilt", "lamp_off", "clock_done", "pic_straight", "fallen_chair", "closet"};
        List<String> names = new ArrayList<>(java.util.Arrays.asList(set));
        Collections.shuffle(names, rnd);
        List<double[]> avoid = new ArrayList<>();
        avoid.add(new double[]{148, 136});
        if (p == Phase.RECOLLECT) avoid.add(new double[]{160, 92});
        for (Task t : tasks) avoid.add(new double[]{t.cx(), t.cy()});
        double[][] pts = scatter(rnd, Math.min(8, names.size()), avoid.toArray(new double[0][]), 34);
        for (int i = 0; i < pts.length; i++) {
            Prop d = new Prop(names.get(i), 0, 0, 0);
            d.setPos(Fx.clamp(pts[i][0] - d.w() / 2, 18, 302 - d.w()), Fx.clamp(pts[i][1] - d.h() / 2, 18, 158 - d.h()));
            d.glitch = true; d.onGround();
            decor.add(d); arena.add(d);
        }
    }

    @Override protected void onEnter() {
        game.audio.setRain(false); game.audio.startLoops(); game.audio.setMood(tuktok.core.Mood.BOSS1, 0.1); game.audio.setDread(0.9);
        player.placeOnTile(9, 8); arena.add(player);
        trauma.scale = 1.4; trauma.reset(150, 40, 0); arena.add(trauma);
        reshape(Phase.SURVIVE);
        dialogue.add(() -> begin(Phase.SURVIVE),
            "The memory lets go of me. I stand up straight. I am not that small child any more.",
            "Trauma|You came all this way for nothing.",
            "Trauma|Every door you opened, I held shut. Every memory you found, I buried first.",
            "Trauma|Go back. Forget. It is kinder.",
            "I cannot fight it. I can only endure, and remember. Pink light means move. A dark line means a shot is coming along it. A ring has one way through.");
    }

    private void begin(Phase p) {
        phase = p; phaseT = 0; hazards.clear(); spawnT = 1.0; beamT = 4; aimT = 3; ringT = 2; tpT = 4; knockT = 3; burst = 0;
        if (composure < 5 && p != Phase.SURVIVE) { composure = 5; invuln = 1.5; }          // a breath between phases: mistakes in one never doom the next
        switch (p) {
            case SURVIVE: hint = "Survive. Leave the pink rings, sidestep dark lines, and run through the gap in each ring."; trauma.speed = 0; break;
            case ANCHOR:
                tasks.clear();
                double[][] pts = scatter(rnd, 3, new double[][]{{148, 136}}, 44);
                String[][] kinds = {{"frame_torn", "frame_done"}, {"clock_broken", "clock_done"}, {"desk_pc_off", "desk_pc_on"}};
                for (int i = 0; i < 3; i++) tasks.add(new Task(pts[i][0], pts[i][1], kinds[i][0], kinds[i][1]));
                reshape(Phase.ANCHOR);
                hint = "Anchor three memories: stand beside each and HOLD E (you may sidestep while holding). Trauma recoils when it touches you."; trauma.speed = 54; break;
            case RECOLLECT:
                pieces = scatter(rnd, 3, new double[][]{{160, 92}, {148, 136}}, 50);
                reshape(Phase.RECOLLECT);
                hint = "Carry each glowing memory piece to the slot in the centre. E to pick up and to place."; trauma.speed = 60; break;
            default: break;
        }
        hintT = 6;
    }

    // ------------------------------------------------------------------ update
    private void updateMusic() {
        tuktok.core.Mood m = phase == Phase.ANCHOR || phase == Phase.TALK2 ? tuktok.core.Mood.BOSS2 : (phase == Phase.RECOLLECT ? tuktok.core.Mood.BOSS3 : (phase == Phase.WON ? tuktok.core.Mood.HOPE : tuktok.core.Mood.BOSS1));
        game.audio.setMood(m, 0.2 + (5 - composure) * 0.15 + (hazards.size() > 3 ? 0.1 : 0));
    }

    @Override public void update(double dt, Input in) {
        time += dt; hintT = Math.max(0, hintT - dt);
        updateMusic();
        if (in.tapBack() && phase != Phase.WON) {
            game.push(new PauseScene(() -> { SaveManager.save(state); game.transition(() -> game.replace(new TitleScene())); }));
            return;
        }
        if (dialogue.active()) { dialogue.update(dt, in); return; }
        if (phase == Phase.WON) { winSequence(dt); return; }
        player.control(in, arena, dt, game.audio);
        arena.update(dt, state);
        invuln = Math.max(0, invuln - dt); phaseT += dt;
        for (Iterator<Hazard> it = hazards.iterator(); it.hasNext(); ) {
            Hazard h = it.next(); h.update(dt);
            if (h.hits(player.bounds())) hurt();
            if (h.done()) it.remove();
        }
        switch (phase) {
            case SURVIVE: survive(dt); break;
            case ANCHOR: anchor(dt, in); break;
            case RECOLLECT: recollect(dt, in); break;
            default: break;
        }
        if (phase == Phase.ANCHOR || phase == Phase.RECOLLECT) {
            trauma.chase(player, arena, dt);
            if (trauma.distanceTo(player) < 10 && invuln <= 0) { hurt(); trauma.stun = 1.2; }     // it recoils after touching you
        } else trauma.drift(dt);
    }

    // ---- attacks ----
    private void spawnCircleAt(double x, double y, double r, double warn) {
        hazards.add(new CircleHazard(Fx.clamp(x, 28, 292), Fx.clamp(y, 28, 150), r, warn));
    }
    private void spawnCircle(double r, double warn) {
        spawnCircleAt(player.cx() + rnd.nextInt(41) - 20, player.cy() + rnd.nextInt(41) - 20, r, warn);
        game.audio.tick();
    }
    private void spawnBeam(double warn) {
        boolean horiz = rnd.nextBoolean();
        hazards.add(new BeamHazard(horiz ? new Rectangle2D.Double(16, Fx.clamp(player.cy() - 8, 16, 144), 288, 16) : new Rectangle2D.Double(Fx.clamp(player.cx() - 8, 16, 288), 16, 16, 144), warn));
    }
    /** A narrow shot from Trauma towards where the player is standing right now. The warning line shows where it lands. */
    private void spawnAimed(double warn) {
        double ox = trauma.cx(), oy = trauma.cy() - 10;
        hazards.add(new AimedBeamHazard(ox, oy, Math.atan2(player.cy() - oy, player.cx() - ox), 460, 14, warn));
    }
    /** The gap points roughly at the player (off by up to about 45 degrees), so there is always a way through: you just have to take it. */
    private void spawnRing(double cx, double cy, double speed, double gapWidth, double warn) {
        double toPlayer = Math.atan2(player.cy() - cy, player.cx() - cx);
        hazards.add(new RingHazard(cx, cy, speed, 10, toPlayer + (rnd.nextDouble() * 1.6 - 0.8), gapWidth, warn));
    }

    private void survive(double dt) {
        if ((spawnT -= dt) <= 0) {
            spawnT = Math.max(1.05, 1.5 - 0.012 * phaseT);
            spawnCircle(20, 0.9);
            if (burst++ % 5 == 4) { spawnCircleAt(player.cx() + 46, player.cy(), 18, 0.9); spawnCircleAt(player.cx() - 46, player.cy(), 18, 0.9); }
        }
        if ((beamT -= dt) <= 0) { beamT = 3.9; spawnBeam(1.25); }
        if ((aimT -= dt) <= 0) { aimT = 5.0; spawnAimed(1.0); }
        if (phaseT > 9 && (ringT -= dt) <= 0) { ringT = 8; spawnRing(trauma.cx(), trauma.cy(), 56, 1.5, 1.0); }
        if ((tpT -= dt) <= 0) { tpT = 3.6; trauma.reset(AX0 + rnd.nextInt((int) AW), AY0 + rnd.nextInt((int) AH), 0); game.audio.glitch(); }
        if (phaseT >= 28) { phase = Phase.TALK1; hazards.clear(); dialogue.add(() -> begin(Phase.ANCHOR), "Trauma|Stop. You are only making it worse.", "The shadow flickers. It is angry, and for a moment, it is afraid. The room reshapes itself into three places I know."); }
    }
    private void anchor(double dt, Input in) {
        int done = 0;
        for (Task t : tasks) if (t.complete) done++;
        if ((spawnT -= dt) <= 0) {
            spawnT = done == 0 ? 1.9 : (done == 1 ? 1.6 : 1.3);
            spawnCircle(18, 0.95);
            if (done >= 2) spawnCircleAt(player.cx() + (rnd.nextBoolean() ? 52 : -52), player.cy() + rnd.nextInt(60) - 30, 16, 0.9);
        }
        if ((aimT -= dt) <= 0) { aimT = done >= 2 ? 4.9 : 5.5; spawnAimed(1.0); }
        for (Task t : tasks) {
            if (t.complete) continue;
            boolean near = Math.hypot(player.cx() - t.cx(), player.cy() - t.cy()) < 30;
            if (near && in.holdAct()) t.prog += dt / 2.0; else t.prog = Math.max(0, t.prog - dt * 0.7);
            if (t.prog >= 1) { t.complete = true; trauma.speed = 54 * Math.pow(0.88, done + 1); game.audio.solve(); game.shake(2, 0.3); thrownBack(); }
        }
        done = 0; for (Task t : tasks) if (t.complete) done++;
        if (done == 3) { phase = Phase.TALK2; hazards.clear(); dialogue.add(() -> begin(Phase.RECOLLECT), "Trauma|No... not that one. Not the door.", "The room folds into the front hallway. A door stands at the end. Three glowing pieces float in the dark. Somewhere, three knocks."); }
    }
    /** A finished memory drives Trauma away to the far side of the arena for a moment. */
    private void thrownBack() {
        double bx = 160, by = 90, best = -1;
        for (int i = 0; i < 12; i++) {
            double x = AX0 + rnd.nextInt((int) AW), y = AY0 + rnd.nextInt((int) AH), d = Math.hypot(x - player.cx(), y - player.cy());
            if (d > best) { best = d; bx = x; by = y; }
        }
        trauma.reset(bx, by, 1.5);
    }
    private void recollect(double dt, Input in) {
        if ((spawnT -= dt) <= 0) { spawnT = 1.7; spawnCircle(18, 0.95); }
        if ((aimT -= dt) <= 0) { aimT = 5.2; spawnAimed(1.0); }
        if ((knockT -= dt) <= 0) {
            knockT = 6.0; game.audio.knock(); game.shake(2, 0.5);
            for (int i = 0; i < 3; i++) spawnCircleAt(AX0 + rnd.nextInt((int) AW), AY0 + rnd.nextInt((int) AH), 16, 1.15);
            spawnRing(160, 92, 56, 1.5, 1.05);
        }
        if (in.tapAct()) {
            if (!carrying) {
                for (int i = 0; i < 3; i++) if (!pieceTaken[i] && Math.hypot(player.cx() - pieces[i][0], player.cy() - pieces[i][1]) < 20) { pieceTaken[i] = true; carrying = true; game.audio.pickup(); break; }
            } else if (Math.hypot(player.cx() - 160, player.cy() - 92) < 26) {
                carrying = false; placed++; game.audio.solve(); trauma.speed = 60 * Math.pow(0.88, placed);
                if (placed == 3) {
                    phase = Phase.WON; hazards.clear(); game.flash(Color.WHITE, 0.8);
                    dialogue.add(null,
                        "Trauma|I only wanted you to forget. If you forget, it cannot hurt.",
                        "Forgetting did not make it hurt less. It only left me alone with it.",
                        "Trauma|...",
                        "The shadow loosens. It does not scream. It simply lets go, and the knocking fades like rain finally ending.");
                }
            }
        }
    }
    private void winSequence(double dt) {
        endT += dt;
        trauma.drift(dt); trauma.alpha = Math.max(0, 1 - endT / 2.5);
        if (endT > 3.2 && !leaving) {
            leaving = true;
            state.set("boss_done"); state.setChapter(7);
            state.place("office_final", 7 * Room.T + 4, 4 * Room.T + 8);
            SaveManager.save(state);
            game.transition(() -> game.replace(new PlayScene(state)));
        }
    }
    private void hurt() {
        if (invuln > 0 || phase == Phase.WON) return;
        composure--; invuln = 1.6;
        game.audio.hit(); game.shake(3, 0.3); game.flash(Fx.PINK, 0.25);
        if (composure <= 0) defeat();
    }
    /** Being overwhelmed is never a hard fail: the current phase restarts with full composure. */
    private void defeat() {
        game.transition(() -> {
            hazards.clear(); composure = 5; invuln = 2.5; carrying = false;
            for (int i = 0; i < 3; i++) pieceTaken[i] = false;
            if (phase == Phase.SURVIVE) phaseT = 0;
            if (phase == Phase.RECOLLECT) placed = 0;
            player.placeOnTile(9, 8); trauma.reset(150, 40, 2);
            hint = "Breathe. Try again."; hintT = 4;
        });
    }

    // ------------------------------------------------------------------ render
    @Override public void render(Graphics2D g, int w, int h) {
        g.setColor(Color.BLACK); g.fillRect(0, 0, w, h);
        Graphics2D wg = (Graphics2D) g.create();
        wg.translate(0, 2);
        arena.render(wg, 0, 0, w, h);
        for (Hazard hz : hazards) hz.render(wg);
        renderTasks(wg);
        wg.dispose();
        Fx.light(g, player.cx(), player.cy(), 150, 0.4);
        g.setColor(new Color(255, 60, 150, phase == Phase.RECOLLECT ? 14 : 30)); g.fillRect(0, 0, w, h);
        hud(g);
        dialogue.render(g);
    }
    private void renderTasks(Graphics2D g) {
        if (phase == Phase.ANCHOR || phase == Phase.TALK2) for (Task t : tasks) {
            g.drawImage(Assets.img(t.complete ? t.done : t.sprite), (int) t.x, (int) t.y, null);
            if (!t.complete && t.prog > 0) { g.setColor(new Color(0, 0, 0, 140)); g.fillRect((int) t.x - 1, (int) (t.y + t.h + 2), (int) t.w + 2, 4); g.setColor(Fx.PINK); g.fillRect((int) t.x, (int) (t.y + t.h + 3), (int) (t.w * t.prog), 2); }
            if (t.complete) { g.setColor(new Color(0x60ff90)); g.fillRect((int) (t.x + t.w / 2 - 2), (int) t.y - 6, 4, 4); }
        }
        if (phase == Phase.RECOLLECT || phase == Phase.WON) {
            g.drawImage(Assets.img("memslot"), 152, 86, null);
            g.setColor(new Color(0x60ff90));
            for (int i = 0; i < placed; i++) g.fillRect(150 + i * 6, 108, 4, 4);
            for (int i = 0; i < 3; i++) if (!pieceTaken[i]) g.drawImage(Assets.img("mempiece"), (int) pieces[i][0] - 5, (int) (pieces[i][1] - 5 + Math.sin(time * 3 + i) * 2), null);
            if (carrying) g.drawImage(Assets.img("mempiece"), (int) player.cx() - 5, (int) player.y() - 26, null);
        }
    }
    private void hud(Graphics2D g) {
        double prog;
        switch (phase) {
            case INTRO: prog = 0; break;
            case SURVIVE: prog = Math.min(1, phaseT / 28.0) / 3; break;
            case TALK1: prog = 1.0 / 3; break;
            case ANCHOR: { int d = 0; for (Task t : tasks) if (t.complete) d++; prog = (1 + d / 3.0) / 3; break; }
            case TALK2: prog = 2.0 / 3; break;
            case RECOLLECT: prog = (2 + placed / 3.0) / 3; break;
            default: prog = 1;
        }
        g.setColor(new Color(0, 0, 0, 150)); g.fillRect(58, 4, 204, 12);
        g.setColor(new Color(0x2a2036)); g.fillRect(62, 8, 196, 4);
        g.setColor(Fx.PINK); g.fillRect(62, 8, (int) (196 * prog), 4);
        Fx.textC(g, "ACCEPTANCE", 160, 22, new Color(0xe8e0f0));
        for (int i = 0; i < 5; i++) {
            g.setColor(i < composure ? (invuln > 0 && (int) (time * 12) % 2 == 0 ? Color.WHITE : new Color(0x80d8ff)) : new Color(0x2a3a4a));
            g.fillRect(6 + i * 9, 6, 7, 7);
        }
        Fx.text(g, "COMPOSURE", 6, 22, new Color(0x9ab8d0));
        if (hintT > 0 && !dialogue.active()) {
            java.util.List<String> lines = Fx.wrap(g, hint, 280);
            int y = 42;
            g.setColor(new Color(0, 0, 0, 150)); g.fillRect(14, y - 9, 292, lines.size() * 9 + 6);
            for (String l : lines) { Fx.textC(g, l, 160, y, Fx.GOLD); y += 9; }
        }
    }
}
