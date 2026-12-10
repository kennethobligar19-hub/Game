package game.story.boss;

import game.Sound;
import game.entity.Player;
import game.rooms.TangledRoom;
import game.story.Part;
import game.story.Scene;
import game.story.Script;
import game.story.Stage;
import game.story.StoryScenes;
import game.ui.Input;
import java.awt.Graphics2D;

/**
 * The final encounter as a Scene: Trauma towering in the tangled house, three stages (BossFight). When it has shrunk to the
 * MC's size, the reveal follows.
 * INHERITANCE: a BossScene is a Scene.  COMPOSITION: it HAS the BossFight, which has all the rules.
 */
public final class BossScene extends Scene {
    private static final String[] MUSIC = {"music/boss", "music/boss_2", "music/boss_3"};
    private final BossFight boss = new BossFight();
    private Player player;
    private boolean started;
    private final int from;                     // the stage it starts at

    public BossScene() { this(0); }
    /** Starts at stage `from` (0 - 2): a loaded game. */
    public BossScene(int from) { this.from = from; }

    @Override
    public void update(double dt, Stage st, Input in) {
        player = st.player();
        if (!started) {
            started = true;
            player.setPose(null);
            st.world().enterAt(TangledRoom.ID, player, BossFight.START_X, BossFight.START_Y);
            boss.start(player, from);
        }
        boss.update(dt, player, st.world().getCurrent());
        say(st, boss.takeMessage());
        if (boss.playing()) { player.step(0, 0, st.world().getCurrent()); return; }
        int dx = (in.right() ? 1 : 0) - (in.left() ? 1 : 0), dy = (in.down() ? 1 : 0) - (in.up() ? 1 : 0);
        if (boss.mayStep()) {
            int x = player.getX(), y = player.getY();
            player.step(dx, dy, st.world().getCurrent());
            if ((player.getX() != x || player.getY() != y) && player.footDown()) Sound.play("step_run");
        }
        if (in.tapAct()) say(st, boss.use(player));
    }

    private static void say(Stage st, Script.Line line) { if (line != null) st.box().show(line); }

    @Override public boolean done() { return boss.ended(); }
    @Override public Scene next() { return StoryScenes.reveal(boss.bossX()); }
    @Override public Part part() { return boss.won() ? Part.REVEAL : Part.BOSS; }
    @Override public int checkpoint() { return started ? Math.min(boss.phase(), MUSIC.length - 1) : from; }
    @Override public boolean playable() { return true; }
    @Override public boolean showsPlayer() { return !boss.blinkedOut(); }
    @Override public int darkness() { return boss.darkness(); }
    @Override public int flash() { return boss.flash(); }
    @Override public int shakeX() { return boss.shakeX(); }
    @Override public int shakeY() { return boss.shakeY(); }
    @Override public int dream() { return boss.won() ? 1 : 2; }
    @Override public String music() { return boss.won() ? null : MUSIC[Math.min(boss.phase(), MUSIC.length - 1)]; }

    @Override
    public String[] goal() {
        String g = boss.goal();
        return g == null ? null : new String[]{g, null};
    }

    @Override
    public String prompt(Stage st) {
        String p = boss.prompt(st.player());
        return p == null ? null : "[E] " + p;
    }

    @Override
    public void drawThings(Graphics2D g, Stage st, int feetY, boolean front) { boss.draw(g, feetY, front, st.player()); }

    @Override
    public void drawScreen(Graphics2D g) { boss.drawHud(g); }

    /** For the tests. */
    public BossFight fight() { return boss; }
}
