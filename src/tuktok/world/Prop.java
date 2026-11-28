package tuktok.world;

import tuktok.gfx.Assets;
import tuktok.model.GameState;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Function;
import java.util.function.Predicate;

/** A sprite placed in the world, optionally solid. Sprite and visibility can be driven by story flags. */
public class Prop extends Entity {
    protected BufferedImage img;
    private String imgKey;
    protected final double solidH;
    private Function<GameState, String> spriteFn;
    private Predicate<GameState> showIf;
    public boolean glitch;
    private double reach, sortAdd;
    private BufferedImage flickerImg;
    private Predicate<GameState> glitchIf;
    private Predicate<GameState> goalIf;
    private BufferedImage blinkImg;
    private Predicate<GameState> blinkIf;
    private boolean blinking;

    public Prop(String sprite, double x, double y, double solidH) {
        super(x, y, Assets.img(sprite).getWidth(), Assets.img(sprite).getHeight());
        this.img = Assets.img(sprite);
        this.imgKey = sprite;
        this.solidH = solidH;
        this.solid = solidH > 0;
    }
    public Prop sprite(Function<GameState, String> f) { spriteFn = f; return this; }
    public Prop showIf(Predicate<GameState> p) { showIf = p; return this; }
    /** Swap to another sprite in rare, irregular bursts (a dying bulb). */
    public Prop flicker(String altSprite) { flickerImg = Assets.img(altSprite); return this; }
    public Prop onGround() { layer = -1; return this; }
    /** Swap to another sprite every half second while the condition holds (a message light). Steady when flashing is reduced. */
    public Prop blink(String altSprite, Predicate<GameState> when) { blinkImg = Assets.img(altSprite); blinkIf = when; return this; }
    public Prop glitchWhen(Predicate<GameState> p) { glitchIf = p; return this; }
    /** Extends the interaction area downwards (for things the player reaches over, like a desk). */
    public Prop reach(double r) { reach = r; return this; }
    /** Draw this prop in front of neighbours that share its depth (items sitting on furniture). */
    public Prop front(double d) { sortAdd = d; return this; }
    @Override public double sortKey() { return y + h + sortAdd; }
    /** Marks this as something the story still needs while the condition holds (the listen key leads to it). */
    public Prop goal(Predicate<GameState> p) { goalIf = p; return this; }
    /** Does the story still need this? */
    public boolean isGoal(GameState s) { return goalIf != null && goalIf.test(s); }
    /** The sprite currently shown (it can change with story flags). */
    public String spriteName() { return imgKey; }
    @Override public Rectangle2D.Double touchBox() { return new Rectangle2D.Double(x - 3, y - 3, w + 6, h + 6 + reach); }

    @Override public Rectangle2D.Double solidBox() { return new Rectangle2D.Double(x, y + h - solidH, w, solidH); }
    @Override public void refresh(GameState s) {
        if (spriteFn != null) { imgKey = spriteFn.apply(s); img = Assets.img(imgKey); }
        if (showIf != null) hidden = !showIf.test(s);
        if (glitchIf != null) glitch = glitchIf.test(s);
        if (blinkIf != null) blinking = blinkIf.test(s);
    }
    @Override public void render(Graphics2D g) {
        int ox = 0, oy = 0;
        if (glitch) { long k = System.nanoTime() / 140_000_000L; ox = (int) ((k * 7919) % 5 == 0 ? 1 : ((k * 31) % 7 == 0 ? -1 : 0)); }
        BufferedImage use = img;
        if (blinking && (tuktok.core.Settings.calm() || (System.nanoTime() / 500_000_000L) % 2 == 0)) use = blinkImg;
        if (flickerImg != null && !tuktok.core.Settings.calm()) { double ms = System.nanoTime() / 1e6; if (Math.sin(ms * 0.0131) * Math.sin(ms * 0.0071) > 0.55) use = flickerImg; }
        g.drawImage(use, (int) x + ox, (int) y + oy, null);
        if (glitch && (System.nanoTime() / 140_000_000L) % 9 == 0) { g.setColor(new java.awt.Color(255, 90, 168, 90)); g.fillRect((int) x, (int) y + 2, (int) w, 2); }
    }
}
