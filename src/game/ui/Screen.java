package game.ui;

/** Sizes of the game screen, in virtual pixels (the window draws everything at 3x). */
public final class Screen {
    private Screen() {}
    /** The play area: the Living Room, the biggest room, fills it exactly. */
    public static final int VIEW_W = 320, VIEW_H = 192;
    /** The inventory tab down the right-hand side. */
    public static final int PANEL_W = 32;
    public static final int TOTAL_W = VIEW_W + PANEL_W;
    /** A puzzle screen is 288 x 180 and sits centred in the play area. */
    public static final int PAGE_W = 288, PAGE_H = 180;
    public static final int PAGE_X = (VIEW_W - PAGE_W) / 2, PAGE_Y = (VIEW_H - PAGE_H) / 2;
}
