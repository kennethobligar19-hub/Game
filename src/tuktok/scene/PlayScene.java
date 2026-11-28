package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.core.Scene;
import tuktok.core.Audio;
import tuktok.core.Game;
import tuktok.ds.CircularQueue;
import tuktok.ds.RoomGraph;
import tuktok.model.*;
import tuktok.puzzle.ArrangePuzzle;
import tuktok.puzzle.Puzzle;
import tuktok.story.Chapter;
import tuktok.story.Story;
import tuktok.story.WorldBuilder;
import tuktok.world.*;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

/** The main exploration scene: rooms, interaction, puzzles, the chase and the HUD. Implements Context for the story code. */
public class PlayScene extends Scene implements Context {
    private final GameState state;
    private final Story story = new Story();
    private final Map<String, Room> rooms;
    private final RoomGraph graph;
    private final Player player = new Player();
    private final DialogueBox dialogue = new DialogueBox();
    private final CircularQueue<String> toastQ = new CircularQueue<>();
    private final java.util.Random rnd = new java.util.Random();
    private Room room;
    private Puzzle puzzle;
    private Runnable puzzleDone;
    private boolean puzzleMandatory;
    private ChoiceBox choice;
    private String toast;
    private double toastT, camX, camY, time, hudT, ambT = 9, flickerT, boltT;
    private final double[][] motes = new double[34][4];
    private double musicSpike;
    private Trauma glimpse;
    private double glimpseT, idleT;
    private int progressSig;
    private boolean hintOffered;
    private String lastObjective = "", lastRoomId = "";
    private boolean evaluating;
    private Interactive hover;
    // chase state
    private Trauma trauma;
    private boolean chasing, respawning;
    private double grace, heartT, intensity;
    private int catches;
    // hiding in closets during the chase
    private enum Hide { NONE, SEEN, SEARCH, LEAVING, GONE }
    private Hide hideState = Hide.NONE;
    private HideSpot hideSpot;
    private double hideT, searchT;
    private double preHideX, preHideY;
    private Entity waypoint;
    // held tasks (pry the key loose, force the lock)
    private String holdLabel;
    private double holdNeed, holdT;
    private Runnable holdDone;
    private String cpRoom = "chase";
    private int cpX = 6, cpY = 10, cpTx = 1, cpTy = 12;

    public PlayScene(GameState state) {
        this.state = state;
        for (double[] m : motes) { m[0] = Math.random() * 330; m[1] = Math.random() * 190; m[2] = -2 + Math.random() * 4; m[3] = 1 + Math.random() * 4; }
        WorldBuilder wb = new WorldBuilder(state);
        rooms = wb.rooms();
        graph = wb.graph();
    }

    @Override protected void onEnter() {
        room = rooms.get(state.room());
        if (room == null) room = rooms.get("p_entry");
        player.teleport(state.px(), state.py());
        room.add(player);
        updateEra();
        game.audio.startLoops();
        updateMood(0);
        snapCamera();
        story.current(state).onEnter(this);
    }

    // ------------------------------------------------------------------ Context
    @Override public Game game() { return game; }
    @Override public GameState state() { return state; }
    @Override public Audio audio() { return game.audio; }
    @Override public Player player() { return player; }
    @Override public Room room() { return room; }
    @Override public Room room(String id) { return rooms.get(id); }
    @Override public void say(String... lines) { dialogue.add(null, lines); }
    @Override public void sayThen(Runnable done, String... lines) { dialogue.add(done, lines); }
    @Override public void toast(String msg) { if (toast == null) { toast = msg; toastT = 2.6; } else toastQ.enqueue(msg); }
    @Override public void choose(String prompt, String a, String b, IntConsumer cb) { choice = new ChoiceBox(prompt, a, b, cb); }
    @Override public void openPuzzle(Puzzle p, Runnable onSolved) { puzzle = p; puzzleDone = onSolved; p.bind(game.audio); }
    @Override public void give(Item item) {
        state.addItem(item);
        game.audio.pickup();
        toast("Obtained: " + item.name());
        evaluate();
    }
    @Override public void flag(String f) { state.set(f); evaluate(); }
    @Override public void evaluate() {
        if (evaluating) return;
        evaluating = true;
        try { story.current(state).evaluate(this); } finally { evaluating = false; }
        save();
    }
    @Override public void gainFragment(int id, Runnable then) {
        MemoryFragment f = Fragments.get(id);
        state.addFragment(f);
        game.push(new MemoryFlashScene(f, state.fragments().size(), () -> { if (then != null) then.run(); evaluate(); }));
    }
    @Override public void goTo(String id, int tx, int ty) {
        game.transition(() -> {
            Room next = rooms.get(id);
            if (next == null) return;
            room.remove(player); room = next;
            player.placeOnTile(tx, ty); player.face(0);
            room.add(player);
            updateEra();
            snapCamera();
        });
    }
    @Override public void shake(double mag, double dur) { game.shake(mag, dur); }
    @Override public void flash(Color c, double dur) { game.flash(c, dur); }
    @Override public void save() {
        if (chasing) return;
        state.place(room.id, player.x(), player.y());
        SaveManager.save(state);
    }
    @Override public void checkpoint(String roomId, int tx, int ty, int trx, int trY) { cpRoom = roomId; cpX = tx; cpY = ty; cpTx = trx; cpTy = trY; }
    @Override public void startChase() {
        game.transition(() -> {
            room.remove(player);
            room = rooms.get(cpRoom);
            player.placeOnTile(cpX, cpY); player.face(2);
            room.add(player);
            trauma = new Trauma(cpTx * Room.T + 3, cpTy * Room.T + 5);
            trauma.speed = 66;
            room.add(trauma);
            updateEra();
            chasing = true; respawning = false; grace = 3.0; catches = 0;
            hideSpot = null; hideState = Hide.NONE; player.concealed = false;
            snapCamera();
            player.setStaminaOn(true); applySoundProfile();
            toast("Run! Hold SHIFT to sprint (it drains your breath).");
            toast("Closets (E) hide you, if Trauma has not seen you.");
        });
    }
    /**
     * Hide in a closet. If Trauma is close it has seen you go in and will come for you. If it is far, it searches nearby
     * for a few seconds, then wanders off; wait until it is gone before coming out (E).
     */
    @Override public void hideIn(Entity e) {
        if (!chasing || trauma == null || hideSpot != null || !(e instanceof HideSpot) || respawning) return;
        cancelHold();
        hideSpot = (HideSpot) e;
        preHideX = player.x(); preHideY = player.y();
        player.concealed = true;
        player.teleport(e.cx() - player.w() / 2, e.y() + e.h() - 12);
        hideT = 0; searchT = 5.0;
        boolean seen = trauma.distanceTo(e) < 80;
        hideState = seen ? Hide.SEEN : Hide.SEARCH;
        game.audio.door();
        toast(seen ? "It saw me go in..." : "Hold still. Do not breathe.");
    }
    private void leaveHide() {
        double d = trauma.distanceTo(hideSpot);
        boolean tooClose = (hideState == Hide.SEEN || hideState == Hide.SEARCH) && d < 56;
        if (hideState == Hide.GONE) hideSpot.used = true;
        player.concealed = false;
        player.teleport(preHideX, preHideY);
        hideSpot = null; hideState = Hide.NONE; waypoint = null;
        if (tooClose) caught(); else grace = 1.5;
    }
    private void updateHiding(double dt) {
        hideT += dt;
        double d = trauma.distanceTo(hideSpot);
        intensity = Fx.clamp(1 - d / 150, 0, 1);
        if ((heartT -= dt) <= 0) { game.audio.heart(); heartT = 0.5 + d / 200; }
        switch (hideState) {
            case SEEN:
                trauma.chase(hideSpot, room, dt);
                if (d < 22) { leaveHide(); }
                break;
            case SEARCH:
                if (d > 44) trauma.chase(hideSpot, room, dt);
                else { trauma.drift(dt); searchT -= dt; if (searchT <= 0) { pickWaypoint(); hideState = Hide.LEAVING; } }
                break;
            case LEAVING:
                trauma.chase(waypoint, room, dt);
                if (trauma.distanceTo(waypoint) < 12) { hideState = Hide.GONE; toast("It is gone. (E to come out)"); }
                break;
            default:
                trauma.drift(dt);
        }
        if (hideT > 30) leaveHide();                         // safety: never stay hidden forever
    }
    /** Trauma gives up and wanders to a far corner of the house. */
    private void pickWaypoint() {
        boolean[][] w = room.walkGrid(true);
        double bx = hideSpot.cx(), by = hideSpot.cy(), best = -1;
        for (int i = 0; i < 80; i++) {
            int tx = rnd.nextInt(room.w), ty = rnd.nextInt(room.h);
            if (!w[ty][tx]) continue;
            double d = Math.hypot(tx * Room.T + 8 - bx, ty * Room.T + 8 - by);
            if (d > best) { best = d; waypoint = new Marker(tx * Room.T + 8, ty * Room.T + 8); }
        }
        if (waypoint == null) waypoint = new Marker(bx + 200, by);
    }
    /** An invisible point Trauma can walk to. */
    private static final class Marker extends Entity {
        Marker(double x, double y) { super(x - 1, y - 1, 2, 2); }
        @Override public void render(Graphics2D g) {}
    }

    @Override public void hold(String label, double seconds, Runnable done) {
        if (holdDone != null) return;
        holdLabel = label; holdNeed = seconds; holdT = 0; holdDone = done;
    }
    private void cancelHold() { holdDone = null; holdLabel = null; holdT = 0; }
    /** The player stands still and must keep E held; letting go drains progress, and once it is empty the task is abandoned. */
    private void holdLogic(double dt, Input in) {
        player.stand();
        boolean key = in.holdAct();
        holdT = key ? holdT + dt : holdT - dt * 1.5;
        if (holdT >= holdNeed) { Runnable r = holdDone; cancelHold(); r.run(); evaluate(); }
        else if (holdT <= 0 && !key) cancelHold();
    }

    @Override public void startMemory() {
        game.push(new CutsceneScene(tuktok.story.Cutscenes.memoryEntry(), () -> { game.pop(); enterPast(); }));
    }
    /** The trigger fires: the abandoned house becomes the lived-in house of fifteen years ago, and the protagonist is a child again. */
    private void enterPast() {
        state.setChapter(1);
        room.remove(player);
        room = rooms.get("bedroom");
        player.placeOnTile(4, 5); player.face(0);
        room.add(player);
        updateEra(); snapCamera();
        story.current(state).onEnter(this);
        save();
    }
    private void updateEra() {
        boolean present = room.isPresent();
        player.setChild(!present); player.setCreaky(present);
        clearGlimpse();
        applySoundProfile();
    }
    /**
     * What you hear depends on where you are:
     *  - abandoned present-day house: rain, drone, creaks, whispers, far-off knocks, thunder;
     *  - remembered house (chapters 1-3): the music box only, with a rare whisper;
     *  - looping hallway, hiding place, chase: no rain and no music, only the drone (and its own knocks / heartbeat);
     *  - the calm ending in the present: nothing but the drone, very low.
     */
    private void applySoundProfile() {
        boolean present = room.isPresent();
        game.audio.setRain(present && !state.has("boss_done") && !chasing);
    }
    @Override public void endChase() {
        chasing = false; hideSpot = null; hideState = Hide.NONE; player.concealed = false;
        player.setStaminaOn(false);
        if (trauma != null) { room.remove(trauma); trauma = null; }
        intensity = 0;
        applySoundProfile();
    }
    @Override public void startReconstruction() {
        puzzleMandatory = true;
        openPuzzle(new tuktok.puzzle.JigsawPuzzle(new ArrayList<>(state.fragments()), state.seed()), () -> state.set("reconstructed"));
    }
    @Override public void startBoss() { game.transition(() -> game.replace(new BossScene(state))); }
    @Override public void finish(int choiceIdx) {
        SaveManager.delete();
        game.transition(() -> game.replace(new CutsceneScene(tuktok.story.Cutscenes.ending(choiceIdx), () -> game.replace(new TitleScene()))));
    }
    private void saveAndQuit() {
        if (!chasing) state.place(room.id, player.x(), player.y());
        SaveManager.save(state);
        game.transition(() -> game.replace(new TitleScene()));
    }

    // ------------------------------------------------------------------ update
    @Override public void update(double dt, Input in) {
        time += dt;
        hudT = Math.max(0, hudT - dt);
        String ob = story.current(state).objective(state);
        if (!ob.equals(lastObjective)) { lastObjective = ob; hudT = 6; }
        boolean busy = puzzle != null || choice != null || dialogue.active();
        if (!busy && toast != null && (toastT -= dt) <= 0) toast = toastQ.isEmpty() ? null : toastQ.dequeue();
        if (toast != null && toastT <= 0) toastT = 2.6;

        if (puzzle != null) {
            puzzle.update(dt, in);
            if (puzzle.isSolved()) {
                Runnable r = puzzleDone;
                puzzle = null; puzzleDone = null; puzzleMandatory = false;
                if (r != null) r.run();
                evaluate();
            } else if (puzzle.isCancelled()) {
                puzzle = null; puzzleDone = null;
                if (puzzleMandatory) startReconstruction();
            }
            return;
        }
        if (choice != null) { choice.update(in); if (choice.done()) choice = null; return; }
        if (dialogue.active()) { dialogue.update(dt, in); return; }
        if (in.tapped(KeyEvent.VK_TAB) || in.tapped(KeyEvent.VK_J)) { state.set("opened_journal"); hudT = 0; game.push(new JournalScene(state, goalText(), story.current(state).hint(state))); return; }
        if (in.tapBack()) { game.push(new PauseScene(this::saveAndQuit)); return; }

        if (in.tapped(KeyEvent.VK_H)) { dialogue.add(null, "Hint: " + story.current(state).hint(state)); return; }
        trackProgress(dt);
        if (holdDone == null) player.control(in, room, dt, game.audio); else holdLogic(dt, in);
        room.update(dt, state);
        updateGlimpse(dt);
        handleLoop();
        fireTriggers();
        updateChase(dt);
        ambient(dt);
        updateMood(dt);
        if (hideSpot != null) { hover = null; if (in.tapAct()) leaveHide(); }
        else if (holdDone != null) hover = null;
        else {
            hover = room.findInteractive(player.probe(), state);
            if (in.tapAct() && hover != null) hover.interact(this);
        }
        updateCamera();
        double base = room.isPresent() ? (state.has("boss_done") ? 0.06 : 0.3) : 0.04 + Math.max(0, state.chapter() - 1) * 0.09;
        game.audio.setDread(Fx.clamp(base + intensity * 0.5, 0, 1));
    }

    /** Random unsettling events. Which ones can happen, and how often, depends on the area (see applySoundProfile). */
    private void ambient(double dt) {
        flickerT = Math.max(0, flickerT - dt); boltT = Math.max(0, boltT - dt);
        if (chasing || room.id.equals("loop_hall") || room.id.equals("hiding") || (ambT -= dt) > 0) return;
        boolean present = room.isPresent();
        if (present && state.has("boss_done")) { ambT = 60; return; }              // the ending is calm
        ambT = present ? 18 + rnd.nextInt(20) : 26 + rnd.nextInt(24);
        int[] events = present ? new int[]{0, 1, 2, 3, 4, 5}                        // creak, whisper, far knock, flicker, glimpse, lightning
                : (state.chapter() >= 3 ? new int[]{1, 2, 4} : new int[]{1, 4});     // the remembered house: whispers, glimpses (knocks later on)
        switch (events[rnd.nextInt(events.length)]) {
            case 0: game.audio.creak(); break;
            case 1: game.audio.whisper(); toast("(a whisper, too faint to make out)"); break;
            case 2: game.audio.farKnock(); toast("(three knocks, far away)"); break;
            case 3: if (!tuktok.core.Settings.calm()) flickerT = 0.6; break;
            case 4: spawnGlimpse(); break;
            default: if (!tuktok.core.Settings.calm()) boltT = 0.35; game.audio.thunder(); break;
        }
    }
    /** Trauma appears at the edge of the room for a moment, then is gone. It vanishes if you walk towards it. */
    private void spawnGlimpse() {
        if (glimpse != null || chasing) return;
        boolean[][] w = room.walkGrid(true);
        for (int i = 0; i < 50; i++) {
            int tx = rnd.nextInt(room.w), ty = rnd.nextInt(room.h);
            if (!w[ty][tx]) continue;
            double px = tx * Room.T + 8, py = ty * Room.T + 8;
            double d = Math.hypot(px - player.cx(), py - player.cy());
            if (d < 90 || d > 170 || Math.abs(px - player.cx()) > 150 || Math.abs(py - player.cy()) > 80) continue;
            glimpse = new Trauma(px - 5, py - 3);
            glimpse.alpha = 0; glimpseT = 0; musicSpike = 0.6;
            room.add(glimpse);
            game.audio.whisper();
            return;
        }
    }
    private void clearGlimpse() { if (glimpse != null && room != null) { room.remove(glimpse); } glimpse = null; }
    private void updateGlimpse(double dt) {
        if (glimpse == null) return;
        glimpseT += dt; glimpse.drift(dt);
        glimpse.alpha = glimpseT < 0.3 ? glimpseT / 0.3 * 0.6 : (glimpseT < 1.0 ? 0.6 : Math.max(0, 0.6 - (glimpseT - 1.0) / 0.3 * 0.6));
        if (glimpseT > 1.3 || glimpse.distanceTo(player) < 45) clearGlimpse();
    }
    /** If nothing has changed for a while, offer the hint key once. */
    private void trackProgress(double dt) {
        int sig = state.items().size() * 1000 + state.flags().size() * 13 + state.fragments().size() * 7 + state.chapter();
        if (sig != progressSig) { progressSig = sig; idleT = 0; hintOffered = false; return; }
        idleT += dt;
        if (idleT > 90 && !hintOffered && !chasing) { hintOffered = true; toast("Stuck? Press H for a hint."); }
    }
    /** The score follows where you are and how afraid you should be. */
    private void updateMood(double dt) {
        musicSpike = Math.max(0, musicSpike - dt * 0.3);
        tuktok.core.Mood m; double I;
        if (chasing) { m = hideSpot != null ? tuktok.core.Mood.HIDING : tuktok.core.Mood.CHASE; I = Fx.clamp(intensity + (hideSpot != null ? 0.2 : 0), 0, 1); }
        else if (room.isPresent()) { m = state.has("boss_done") ? tuktok.core.Mood.HOPE : tuktok.core.Mood.PRESENT; I = 0.15 + musicSpike; }
        else if (room.id.equals("loop_hall") || room.id.equals("hiding")) { m = tuktok.core.Mood.DREAD; I = 0.4 + musicSpike; }
        else { m = tuktok.core.Mood.PAST; I = Fx.clamp((state.chapter() - 1) / 4.0 + musicSpike, 0, 1); }
        game.audio.setMood(m, I);
    }
    private void handleLoop() {
        if (room.loops() && !state.has("loop_solved") && player.x() > room.loopEnd()) {
            player.teleport(player.x() - room.loopShift(), player.y());
            game.audio.knock(); game.shake(2, 0.3);
            state.set("looped");
        }
    }
    private void fireTriggers() {
        for (Entity e : new ArrayList<>(room.entities())) {
            if (!(e instanceof TriggerZone)) continue;
            TriggerZone z = (TriggerZone) e;
            if (z.ready(state) && z.bounds().intersects(player.bounds())) z.fire(this);
        }
    }
    private void updateChase(double dt) {
        if (!chasing || trauma == null) return;
        if (hideSpot != null) { updateHiding(dt); return; }
        trauma.boost = holdDone != null ? 1.25 : 1.0;      // it senses you standing still
        if (grace > 0) { grace -= dt; trauma.drift(dt); } else trauma.chase(player, room, dt);
        double d = trauma.distanceTo(player);
        intensity = Fx.clamp(1 - d / 150, 0, 1);
        if (grace <= 0 && (heartT -= dt) <= 0) { game.audio.heart(); heartT = 0.35 + d / 220; }
        if (intensity > 0.6) game.shake(1.2, 0.05);
        if (grace <= 0 && d < 9) caught();
        if (room.tileAtPx(player.cx(), player.y() + player.h() / 2) == 'H') caught();
    }
    private void caught() {
        if (respawning) return;
        respawning = true; catches++;
        game.audio.hit(); game.flash(Fx.PINK, 0.5); game.shake(4, 0.4);
        game.transition(() -> {
            story.current(state).onRespawn(this);
            player.concealed = false; hideSpot = null; hideState = Hide.NONE; cancelHold();
            player.placeOnTile(cpX, cpY); player.face(2); player.refillStamina();
            trauma.reset(cpTx * Room.T + 3, cpTy * Room.T + 5, 2.8);
            trauma.speed = catches >= 3 ? 58 : 66;   // gentle assist after repeated failures
            respawning = false;
        });
    }
    private void snapCamera() { updateCamera(); }
    private void updateCamera() {
        double tx = player.cx() - 160, ty = player.cy() - 90;
        camX = room.pxW() <= 320 ? (room.pxW() - 320) / 2.0 : Fx.clamp(tx, 0, room.pxW() - 320);
        camY = room.pxH() <= 180 ? (room.pxH() - 180) / 2.0 : Fx.clamp(ty, 0, room.pxH() - 180);
    }

    // ------------------------------------------------------------------ render
    @Override public void render(Graphics2D g, int w, int h) {
        g.setColor(Color.BLACK); g.fillRect(0, 0, w, h);
        Graphics2D wg = (Graphics2D) g.create();
        wg.translate(-Math.round(camX), -Math.round(camY));
        room.render(wg, camX, camY, w, h);
        sparkles(wg);
        if (holdDone != null) {                                   // progress ring over the player
            int rx = (int) player.cx() - 8, ry = (int) player.y() - 32;
            wg.setColor(new Color(0, 0, 0, 150)); wg.fillOval(rx - 1, ry - 1, 18, 18);
            wg.setColor(new Color(0xff5aa8)); wg.fillArc(rx, ry, 16, 16, 90, -(int) (360 * Math.min(1, holdT / holdNeed)));
            wg.setColor(new Color(0x1a1024)); wg.fillOval(rx + 4, ry + 4, 8, 8);
        }
        if (hideSpot != null) {                                   // my eyes, peeking through the slats
            wg.setColor(Color.WHITE);
            int ex = (int) hideSpot.cx(), ey = (int) (hideSpot.y() + 16);
            wg.fillRect(ex - 4, ey, 2, 2); wg.fillRect(ex + 2, ey, 2, 2);
        }
        wg.dispose();

        double flick = chasing ? 0.9 + 0.1 * Math.sin(time * 31) : 1;
        float radius = (float) ((room.id.equals("loop_hall") ? 105 : (chasing ? 100 : (room.isPresent() ? 105 : 130))) * flick);
        double dk = Math.min(0.95, room.darkness() + (flickerT > 0 ? 0.3 * Math.abs(Math.sin(time * 45)) : 0));
        Fx.light(g, player.cx() - camX, player.cy() - camY - 8, radius, dk);
        atmosphere(g);
        glitchOverlay(g);
        if (holdDone != null) Fx.textC(g, holdLabel + "   (keep holding E)", 160, 136, Fx.GOLD);
        if (hideSpot != null) {
            g.setColor(new Color(0, 0, 0, 90)); g.fillRect(0, 0, 320, 180);
            Fx.textC(g, hideState == Hide.GONE ? "It is gone.  [E] come out" : "HIDING   (wait until it leaves)", 160, 136, hideState == Hide.GONE ? new Color(0x80ff9a) : Fx.PINK);
        }
        hud(g);
        if (hover != null && puzzle == null && !dialogue.active() && choice == null) {
            String p = "[E] " + hover.prompt();
            int pw = (int) Fx.width(g, p) + 10;
            g.setColor(new Color(0, 0, 0, 160)); g.fillRect(160 - pw / 2, 108, pw, 12);
            Fx.textC(g, p, 160, 117, Fx.GOLD);
        }
        dialogue.render(g);
        if (puzzle != null) puzzle.render(g);
        if (choice != null) choice.render(g);
    }
    private boolean busyForHud() { return puzzle != null || choice != null || dialogue.active(); }
    /** Goal plus the shortest door route to it (BFS over the room graph), shown in the Journal. */
    private String goalText() {
        Chapter ch = story.current(state);
        String goal = ch.objective(state);
        String target = ch.targetRoom(state);
        if (target != null && !target.equals(room.id) && !chasing) {
            List<String> r = graph.route(room.id, target);
            if (r.size() > 1) { StringBuilder sb = new StringBuilder(" Route: "); for (int i = 1; i < r.size(); i++) sb.append(i > 1 ? " > " : "").append(rooms.get(r.get(i)).name); goal += sb; }
        }
        return goal;
    }
    /** Faint twinkles over things you can use, so puzzle objects are easy to spot up close. */
    private void sparkles(Graphics2D g) {
        if (puzzle != null || dialogue.active() || chasing) return;
        for (Entity e : room.entities()) {
            if (!(e instanceof Interactive) || e instanceof Pickup || e.isHidden() || e.removed || !((Interactive) e).canInteract(state)) continue;
            if (Math.hypot(e.cx() - player.cx(), e.cy() - player.cy()) > 64) continue;
            int a = Math.max(40, (int) (120 + 100 * Math.sin(time * 5 + e.x())));
            int sx = (int) e.cx(), sy = (int) (e.y() - (e instanceof Echo ? 14 : 3));
            g.setColor(new Color(255, 235, 170, a));
            g.fillRect(sx, sy - 2, 1, 5); g.fillRect(sx - 2, sy, 5, 1);
        }
    }
    /** Colour grade (cold and dead in the present, amber and uneasy in the memory), drifting dust and lightning. */
    private void atmosphere(Graphics2D g) {
        boolean present = room.isPresent();
        g.setColor(present ? new Color(40, 60, 120, 28) : new Color(255, 170, 80, 16));
        g.fillRect(0, 0, 320, 180);
        for (double[] m : motes) {
            double x = ((m[0] + time * m[2]) % 330 + 330) % 330 - 5, y = ((m[1] + time * m[3]) % 190 + 190) % 190 - 5;
            int a = (int) (30 + 45 * Math.abs(Math.sin(time * 0.7 + m[0])));
            g.setColor(present ? new Color(200, 212, 235, a) : new Color(255, 225, 170, a));
            g.fillRect((int) x, (int) y, 1, 1);
        }
        if (boltT > 0) { g.setColor(new Color(210, 225, 255, (int) (110 * boltT / 0.35))); g.fillRect(0, 0, 320, 180); }
    }
    private void glitchOverlay(Graphics2D g) {
        double d = Math.max(intensity, state.chapter() >= 4 ? 0.25 : (state.has("office_distort") ? 0.4 : 0));
        if (d <= 0) return;
        if (intensity > 0) {
            g.setPaint(new RadialGradientPaint(160, 90, 190, new float[]{0.45f, 1f}, new Color[]{new Color(255, 60, 150, 0), new Color(255, 60, 150, (int) (100 * intensity))}));
            g.fillRect(0, 0, 320, 180);
        }
        int bars = tuktok.core.Settings.calm() ? 0 : (int) (d * 5);
        for (int i = 0; i < bars; i++) {
            if (rnd.nextInt(14) != 0) continue;
            g.setColor(new Color(255, 90, 168, 40 + rnd.nextInt(60)));
            g.fillRect(0, rnd.nextInt(180), 320, 1 + rnd.nextInt(3));
        }
    }
    private void hud(Graphics2D g) {
        g.setFont(Fx.SMALL);
        // No banner at all. When the goal changes, a tiny note fades in the bottom-left corner (over the
        // dark margin, never over the play area). The full goal and route hint live in the Journal (Tab).
        if (hudT > 0 && !busyForHud()) {
            int a = (int) (255 * Math.min(1, hudT / 1.2));
            g.setColor(new Color(255, 90, 168, a)); g.fillPolygon(new int[]{9, 12, 9, 6}, new int[]{171, 174, 177, 174}, 4);
            Fx.text(g, "Goal updated  [Tab]", 16, 177, new Color(235, 225, 245, a));
        }
        if (chasing) {
            g.setColor(new Color(0, 0, 0, 140)); g.fillRect(124, 168, 72, 7);
            g.setColor(player.tired() ? new Color(0xff9a50) : new Color(0x80d8ff));
            g.fillRect(126, 170, (int) (68 * player.stamina()), 3);
            Fx.textC(g, player.tired() ? "OUT OF BREATH" : "BREATH", 160, 166, new Color(0xe8e0f0));
        }
        // fragments counter
        int n = state.fragments().size();
        g.setColor(Fx.PINK); g.fillPolygon(new int[]{296, 299, 296, 293}, new int[]{172, 175, 178, 175}, 4);
        Fx.text(g, n + "/6", 302, 178, Color.WHITE);
        if (toast != null && !busyForHud()) {
            Fx.text(g, toast, 6, chasing ? 152 : 164, new Color(0xf0e8ff));
        }
    }
}
