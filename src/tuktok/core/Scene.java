package tuktok.core;

import java.awt.Graphics2D;

/** Abstract game state (title, gameplay, cutscene...). Scenes live on the Game's scene stack. */
public abstract class Scene {
    protected Game game;

    public final void enter(Game g) { this.game = g; onEnter(); }
    protected void onEnter() {}
    public void exit() {}
    public abstract void update(double dt, Input in);
    public abstract void render(Graphics2D g, int w, int h);
    /** If true, the scene below is drawn underneath (used by overlays such as the journal). */
    public boolean transparent() { return false; }
}
