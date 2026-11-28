package tuktok.scene;

import tuktok.core.Fx;
import tuktok.core.Input;
import tuktok.core.Scene;
import tuktok.core.Audio;
import tuktok.core.Game;
import tuktok.core.Text;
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
    // the listen key: a knock from the direction of the next goal, shown as a ring where it came from
    private double listenCd, listenPulse, listenX, listenY;
    private double pendingKnock;          // a far knock waits for a moment of silence first
    private boolean debug;                // F3: Trauma's A* path, the tiles it avoids, and the room graph
    // the hint ladder: which rung the player has reached for the current goal
    private int hintLevel;
    private String hintStep = "";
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
    // stalking (the storeroom): Trauma walks a patrol route until it notices you, then chases
    private static final double PATROL_SPEED = 30, STALK_SPEED = 60;
    private boolean stalking, noticed;
    private int[][] patrol;
    private int patrolIdx;
    private double lostT;
    private Marker patrolTarget;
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
        room.entered(this);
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
    @Override public void choose(String prompt, String[] options, IntConsumer cb) { choice = new ChoiceBox(prompt, options, cb); }
    @Override public void openPuzzle(Puzzle p, Runnable onSolved) { puzzle = p; puzzleDone = onSolved; p.bind(game.audio); }
    @Override public void give(Item item) {
        state.addItem(item);
        game.audio.pickup();
        toast(Text.get("ui.obtained", item.name()));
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
            if (chasing) endChase();                 // leaving the storeroom ends the encounter
            room.remove(player); room = next;
            player.placeOnTile(tx, ty); player.face(0);
            room.add(player);
            updateEra();
            snapCamera();
            room.entered(this);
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
            toast(Text.get("ui.chase.run"));
            toast(Text.get("ui.chase.closets"));
        });
    }
    @Override public void startStalk(int[][] route) {
        patrol = route; patrolIdx = 1; stalking = true; noticed = false; lostT = 0;
        trauma = new Trauma(route[0][0] * Room.T + 3, route[0][1] * Room.T + 5);
        trauma.speed = PATROL_SPEED;
        room.add(trauma);
        chasing = true; respawning = false; grace = 0; catches = 0;
        hideSpot = null; hideState = Hide.NONE; player.concealed = false;
        player.setStaminaOn(true); applySoundProfile();
        toast(Text.get("ui.stalk.quiet"));
    }
    @Override public void alertStalker() { if (stalking && trauma != null && !noticed) notice(); }
    private void notice() {
        noticed = true; lostT = 0; trauma.speed = STALK_SPEED;
        game.audio.glitch(); game.shake(1.5, 0.3);
        toast(Text.get("ui.stalk.seen"));
    }
    /** Trauma walks its route. Walking near it, or running anywhere close, gets you noticed. */
    private void patrolStep(double dt) {
        int[] wp = patrol[patrolIdx];
        if (patrolTarget == null || patrolTarget.cx() != wp[0] * Room.T + 8 || patrolTarget.cy() != wp[1] * Room.T + 8) patrolTarget = new Marker(wp[0] * Room.T + 8, wp[1] * Room.T + 8);
        trauma.chase(patrolTarget, room, dt);
        if (trauma.distanceTo(patrolTarget) < 6) patrolIdx = (patrolIdx + 1) % patrol.length;
        double d = trauma.distanceTo(player);
        intensity = Fx.clamp(1 - d / 150, 0, 0.6);
        if ((heartT -= dt) <= 0) { game.audio.heart(); heartT = 0.6 + d / 200; }
        boolean heard = player.running() && d < 110;      // running is loud
        if (!player.concealed && (d < 40 || heard)) notice();
    }
    /** Read-only view of the current stealth state (for the debug overlay and tests). */
    public boolean stalking() { return stalking; }
    public boolean noticed() { return noticed; }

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
        toast(seen ? Text.get("ui.hide.seen") : Text.get("ui.hide.still"));
    }
    private void leaveHide() {
        double d = trauma.distanceTo(hideSpot);
        boolean tooClose = (hideState == Hide.SEEN || hideState == Hide.SEARCH) && d < 56;
        if (hideState == Hide.GONE) { hideSpot.used = true; state.set("chase_hid"); }
        player.concealed = false;
        player.teleport(preHideX, preHideY);
        hideSpot = null; hideState = Hide.NONE; waypoint = null;
        if (tooClose) caught();
        else if (stalking) { noticed = false; trauma.speed = PATROL_SPEED; patrolIdx = nearestWaypoint(); }   // it never saw you leave
        else grace = 1.5;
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
                if (trauma.distanceTo(waypoint) < 12) { hideState = Hide.GONE; toast(Text.get("ui.hide.gone")); }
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
        holdLabel = label; holdNeed = seconds * tuktok.core.Settings.holdScale; holdT = 0; holdDone = done;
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
    private int nearestWaypoint() {
        int best = 0; double bd = Double.MAX_VALUE;
        for (int i = 0; i < patrol.length; i++) {
            double d = Math.hypot(patrol[i][0] * Room.T + 8 - trauma.cx(), patrol[i][1] * Room.T + 8 - trauma.cy());
            if (d < bd) { bd = d; best = i; }
        }
        return best;
    }
    @Override public void endChase() {
        stalking = false; noticed = false;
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
        Progress.recordEnding(choiceIdx, state.playTime(), !state.has("chapter_select"));
        game.transition(() -> game.replace(new CutsceneScene(tuktok.story.Cutscenes.ending(choiceIdx, state), () -> game.replace(new TitleScene()))));
    }
    private void saveAndQuit() {
        if (!chasing) state.place(room.id, player.x(), player.y());
        SaveManager.save(state);
        game.transition(() -> game.replace(new TitleScene()));
    }

    // ------------------------------------------------------------------ update
    @Override public void update(double dt, Input in) {
        time += dt;
        state.addTime(dt);
        listenCd = Math.max(0, listenCd - dt); listenPulse = Math.max(0, listenPulse - dt);
        hudT = Math.max(0, hudT - dt);
        String ob = story.current(state).objective(state);
        if (!ob.equals(lastObjective)) { lastObjective = ob; hudT = 6; }
        boolean busy = puzzle != null || choice != null || dialogue.active();
        if (!busy && toast != null && (toastT -= dt) <= 0) toast = toastQ.isEmpty() ? null : toastQ.dequeue();
        if (toast != null && toastT <= 0) toastT = 2.6;

        if (puzzle != null) {
            // the journal can be read without losing the puzzle: Tab opens the Clues, H the goal and hint
            if (in.tapJournal()) { openJournal(1); return; }
            if (in.tapHint()) { nextHint(); openJournal(0); return; }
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
        if (in.tapJournal()) { openJournal(0); return; }
        if (in.tapBack()) { game.push(new PauseScene(this::saveAndQuit)); return; }

        if (in.tapHint()) { dialogue.add(null, nextHint()); return; }
        if (in.tapListen()) listen();
        if (in.tapDebug()) debug = !debug;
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
        if (pendingKnock > 0 && (pendingKnock -= dt) <= 0) { game.audio.farKnockAt(rnd.nextDouble() * 2 - 1); soundToast("ui.amb.knock"); }
        if (chasing || room.id.equals("loop_hall") || room.id.equals("hiding") || (ambT -= dt) > 0) return;
        boolean present = room.isPresent();
        int[] events;
        if (present && state.has("boss_done")) {                                     // the ending: a quiet street waking up
            ambT = 22 + rnd.nextInt(16);
            events = new int[]{6, 7, 8};
        } else {
            ambT = present ? 18 + rnd.nextInt(20) : 26 + rnd.nextInt(24);
            events = present ? new int[]{0, 1, 2, 3, 4, 5, 6}                         // creak, whisper, far knock, flicker, glimpse, lightning, tricycle
                    : (state.chapter() >= 3 ? new int[]{1, 2, 4, 6, 7} : new int[]{1, 4, 6, 7});   // the remembered house: whispers, glimpses, the street outside (knocks later on)
        }
        double pan = rnd.nextDouble() * 2 - 1;
        switch (events[rnd.nextInt(events.length)]) {
            case 0: game.audio.creak(); break;
            case 1: game.audio.whisperAt(pan); soundToast("ui.amb.whisper"); break;
            case 2: game.audio.duck(2.6); pendingKnock = 1.6; break;                 // a moment of silence first, then the knock
            case 3: if (!tuktok.core.Settings.calm()) flickerT = 0.6; break;
            case 4: spawnGlimpse(); break;
            case 5: if (!tuktok.core.Settings.calm()) boltT = 0.35; game.audio.thunder(); break;
            case 6: game.audio.tricycle(rnd.nextBoolean() ? 1 : -1); soundToast("ui.amb.tricycle"); break;
            case 7: game.audio.murmur(pan); soundToast("ui.amb.murmur"); break;
            default: game.audio.taho(pan); soundToast("ui.amb.taho"); break;
        }
    }
    /** A small note about a sound, unless the captions already show it. */
    private void soundToast(String key) { if (!tuktok.core.Settings.captions) toast(Text.get(key)); }

    /** L: listen. A knock answers from the direction of what you need next. */
    private void listen() {
        if (listenCd > 0) return;
        listenCd = 2.5;
        if (chasing) { toast(Text.get("ui.listen.no_time")); return; }
        Entity e = listenTarget();
        if (e == null) { toast(Text.get("ui.listen.nothing")); return; }
        double dx = e.cx() - player.cx(), dy = e.cy() - player.cy();
        game.audio.duck(0.9);
        game.audio.knockAt(Fx.clamp(dx / 120, -1, 1));
        String dir;
        if (Math.hypot(dx, dy) < 30) dir = "here";
        else if (Math.abs(dx) > Math.abs(dy)) dir = dx < 0 ? "left" : "right";
        else dir = dy < 0 ? "up" : "down";
        toast(Text.get("ui.listen." + dir));
        listenPulse = 1.4; listenX = e.cx(); listenY = e.cy();
    }
    /** What the listen key points at: the door towards the goal's room, or else the nearest thing here the story still needs. */
    public Entity listenTarget() {
        String target = story.current(state).targetRoom(state);
        if (target != null && !target.equals(room.id)) {
            List<String> route = graph.route(room.id, target);
            if (route.size() > 1) for (Entity e : room.entities()) if (e instanceof DoorWay && !e.isHidden() && ((DoorWay) e).target().equals(route.get(1))) return e;
        }
        Entity best = null;
        double bd = Double.MAX_VALUE;
        for (Entity e : room.entities()) {
            if (e.isHidden() || e.removed) continue;
            boolean wanted = e instanceof Pickup || (e instanceof Prop && ((Prop) e).isGoal(state));
            if (!wanted) continue;
            double d = Math.hypot(e.cx() - player.cx(), e.cy() - player.cy());
            if (d < bd) { bd = d; best = e; }
        }
        return best;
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
            game.audio.whisperAt(Fx.clamp((px - player.cx()) / 120, -1, 1));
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
        if (idleT > 90 && !hintOffered && !chasing) { hintOffered = true; toast(Text.get("ui.stuck")); }
    }
    /** The score follows where you are and how afraid you should be. */
    private void updateMood(double dt) {
        musicSpike = Math.max(0, musicSpike - dt * 0.3);
        tuktok.core.Mood m; double I;
        if (chasing && stalking && !noticed && hideSpot == null) { m = tuktok.core.Mood.DREAD; I = 0.4 + intensity * 0.6; }
        else if (chasing) { m = hideSpot != null ? tuktok.core.Mood.HIDING : tuktok.core.Mood.CHASE; I = Fx.clamp(intensity + (hideSpot != null ? 0.2 : 0), 0, 1); }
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
        if (stalking && !noticed) { patrolStep(dt); return; }
        trauma.boost = holdDone != null ? 1.25 : 1.0;      // it senses you standing still
        if (grace > 0) { grace -= dt; trauma.drift(dt); } else trauma.chase(player, room, dt);
        double d = trauma.distanceTo(player);
        intensity = Fx.clamp(1 - d / 150, 0, 1);
        if (grace <= 0 && (heartT -= dt) <= 0) { game.audio.heart(); heartT = 0.35 + d / 220; }
        if (intensity > 0.6) game.shake(1.2, 0.05);
        if (grace <= 0 && d < 9) caught();
        if (stalking) {                                    // get far enough away for long enough and it loses you
            if (d > 140) { lostT += dt; if (lostT > 2.5) { noticed = false; trauma.speed = PATROL_SPEED; patrolIdx = nearestWaypoint(); toast(Text.get("ui.stalk.lost")); } }
            else lostT = 0;
        }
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
            if (stalking) { noticed = false; trauma.speed = PATROL_SPEED; patrolIdx = 1; state.set("store_caught"); }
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
        if (listenPulse > 0) {                                    // where the knock came from
            double k = 1 - listenPulse / 1.4;
            int r = (int) (5 + 24 * k), lx = (int) (listenX - camX), ly = (int) (listenY - camY);
            g.setColor(new Color(255, 230, 160, (int) (200 * (1 - k))));
            g.drawOval(lx - r, ly - r, 2 * r, 2 * r);
            g.drawOval(lx - r / 2, ly - r / 2, r, r);
        }
        if (debug) debugOverlay(g);
        if (holdDone != null) Fx.textC(g, holdLabel + "   " + Text.get("ui.keep_holding"), 160, 136, Fx.GOLD);
        if (hideSpot != null) {
            g.setColor(new Color(0, 0, 0, 90)); g.fillRect(0, 0, 320, 180);
            Fx.textC(g, hideState == Hide.GONE ? Text.get("ui.hiding_gone") : Text.get("ui.hiding"), 160, 136, hideState == Hide.GONE ? new Color(0x80ff9a) : Fx.PINK);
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
    /** The next rung of the hint ladder: area, then object, then action. It starts again when the goal changes. */
    private String nextHint() {
        String[] h = story.current(state).hints(state);
        if (!h[0].equals(hintStep)) { hintStep = h[0]; hintLevel = 0; }
        int i = Math.min(hintLevel, h.length - 1);
        hintLevel = Math.min(hintLevel + 1, h.length);
        return Text.get("ui.hint_n", i + 1, h.length, h[i]);
    }
    /** The hints shown so far for this goal (at least the first), for the journal. */
    private String revealedHints() {
        String[] h = story.current(state).hints(state);
        int shown = h[0].equals(hintStep) ? Math.max(1, hintLevel) : 1;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < shown; i++) { if (i > 0) sb.append('\n'); sb.append(h[i]); }
        if (shown < h.length) sb.append('\n').append(Text.get("journal.more_hint"));
        return sb.toString();
    }
    private void openJournal(int tab) {
        state.set("opened_journal"); hudT = 0;
        JournalScene js = new JournalScene(state, goalText(), revealedHints());
        js.showTab(tab);
        game.push(js);
    }
    private boolean busyForHud() { return puzzle != null || choice != null || dialogue.active(); }
    /** Goal plus the shortest door route to it (BFS over the room graph), shown in the Journal. */
    private String goalText() {
        Chapter ch = story.current(state);
        String goal = ch.objective(state);
        String target = ch.targetRoom(state);
        if (target != null && !target.equals(room.id) && !chasing) {
            List<String> r = graph.route(room.id, target);
            if (r.size() > 1) { StringBuilder sb = new StringBuilder(" " + Text.get("ui.route") + " "); for (int i = 1; i < r.size(); i++) sb.append(i > 1 ? " > " : "").append(rooms.get(r.get(i)).name); goal += sb; }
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
        if (state.has("boss_done")) return;                      // the house is at peace in the ending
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
    /**
     * F3: what the algorithms are doing. Tiles Trauma's A* may not cross are red, its current path is gold, the
     * storeroom patrol points are blue, and the room graph (top right) shows the BFS route to the goal's room.
     */
    private void debugOverlay(Graphics2D g) {
        Graphics2D wg = (Graphics2D) g.create();
        wg.translate(-Math.round(camX), -Math.round(camY));
        boolean[][] ghost = room.walkGrid(true);
        wg.setColor(new Color(255, 60, 60, 55));
        for (int ty = 0; ty < room.h; ty++) for (int tx = 0; tx < room.w; tx++) if (!ghost[ty][tx] && room.tile(tx, ty) != '#') wg.fillRect(tx * Room.T, ty * Room.T, Room.T, Room.T);
        int steps = 0;
        if (trauma != null) {
            List<int[]> path = trauma.path();
            steps = path.size();
            wg.setColor(new Color(255, 220, 90, 220));
            int px = (int) trauma.cx(), py = (int) trauma.cy();
            for (int[] n : path) { int nx = n[0] * Room.T + 8, ny = n[1] * Room.T + 8; wg.drawLine(px, py, nx, ny); wg.fillRect(nx - 2, ny - 2, 4, 4); px = nx; py = ny; }
        }
        if (stalking && patrol != null) { wg.setColor(new Color(120, 200, 255, 220)); for (int[] w : patrol) wg.drawRect(w[0] * Room.T + 4, w[1] * Room.T + 4, 8, 8); }
        wg.dispose();
        // the room graph, laid out on a circle
        List<String> names = new ArrayList<>(graph.rooms());
        java.util.Collections.sort(names);
        int cx = 246, cy = 62, rad = 38;
        g.setColor(new Color(0, 0, 0, 180)); g.fillRect(cx - 74, 14, 148, 108);
        String goal = story.current(state).targetRoom(state);
        List<String> route = goal == null ? new ArrayList<>() : graph.route(room.id, goal);
        double[][] at = new double[names.size()][2];
        for (int i = 0; i < names.size(); i++) { double a = 2 * Math.PI * i / names.size() - Math.PI / 2; at[i][0] = cx + Math.cos(a) * rad; at[i][1] = cy + Math.sin(a) * rad; }
        for (int i = 0; i < names.size(); i++) for (String nb : graph.neighbours(names.get(i))) {
            int j = names.indexOf(nb);
            boolean onRoute = route.contains(names.get(i)) && route.contains(nb) && Math.abs(route.indexOf(names.get(i)) - route.indexOf(nb)) == 1;
            g.setColor(onRoute ? Fx.GOLD : new Color(120, 110, 140));
            g.drawLine((int) at[i][0], (int) at[i][1], (int) at[j][0], (int) at[j][1]);
        }
        for (int i = 0; i < names.size(); i++) {
            boolean here = names.get(i).equals(room.id);
            Color col = here ? Fx.PINK : (route.contains(names.get(i)) ? Fx.GOLD : new Color(200, 190, 220));
            g.setColor(col);
            g.fillOval((int) at[i][0] - 3, (int) at[i][1] - 3, 6, 6);
            String label = names.get(i).length() > 8 ? names.get(i).substring(0, 8) : names.get(i);   // short names keep the map readable
            double out = at[i][0] < cx - 4 ? -Fx.width(g, label) - 4 : (at[i][0] > cx + 4 ? 4 : -Fx.width(g, label) / 2);
            Fx.text(g, label, at[i][0] + out, at[i][1] + (at[i][1] < cy ? -3 : 9), col);
        }
        Fx.textC(g, Text.get("ui.debug.graph"), cx, 119, new Color(0xe8e0f0));
        Fx.text(g, Text.get("ui.debug.astar", steps), 6, 10, Fx.GOLD);
    }
    private void hud(Graphics2D g) {
        g.setFont(Fx.SMALL);
        // No banner at all. When the goal changes, a tiny note fades in the bottom-left corner (over the
        // dark margin, never over the play area). The full goal and route hint live in the Journal (Tab).
        if (hudT > 0 && !busyForHud()) {
            int a = (int) (255 * Math.min(1, hudT / 1.2));
            g.setColor(new Color(255, 90, 168, a)); g.fillPolygon(new int[]{9, 12, 9, 6}, new int[]{171, 174, 177, 174}, 4);
            Fx.text(g, Text.get("ui.goal_updated"), 16, 177, new Color(235, 225, 245, a));
        }
        if (chasing) {
            g.setColor(new Color(0, 0, 0, 140)); g.fillRect(124, 168, 72, 7);
            g.setColor(player.tired() ? new Color(0xff9a50) : new Color(0x80d8ff));
            g.fillRect(126, 170, (int) (68 * player.stamina()), 3);
            Fx.textC(g, player.tired() ? Text.get("ui.out_of_breath") : Text.get("ui.breath"), 160, 166, new Color(0xe8e0f0));
        }
        if (tuktok.core.Settings.showTimer) {
            String tm = GameState.clock(state.playTime());
            Fx.text(g, tm, 314 - Fx.width(g, tm), 10, new Color(0xe8e0f0));
        }
        // fragments counter
        int n = state.fragments().size();
        g.setColor(Fx.PINK); g.fillPolygon(new int[]{296, 299, 296, 293}, new int[]{172, 175, 178, 175}, 4);
        Fx.text(g, n + "/6", 302, 178, Color.WHITE);
        if (toast != null && !busyForHud()) {                        // long messages wrap upwards instead of running off the screen
            List<String> lines = Fx.wrap(g, toast, 306);
            int y = (chasing ? 152 : 164) - (lines.size() - 1) * 9;
            for (String l : lines) { Fx.text(g, l, 6, y, new Color(0xf0e8ff)); y += 9; }
        }
    }
}
