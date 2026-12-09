package game.ui.fx;

import java.awt.Color;

/**
 * The game's colours. Everything the puzzle screens draw uses ONLY these 32 colours: the original art-pack palette
 * (see STYLE_README.md) run through the same "faded memory" grade the Past rooms use (src/tools/MakeLivedInArt.java), so
 * the puzzles look like the rooms around them. Code that wants "a blue" or "a red" asks for the nearest palette colour with
 * c(0xRRGGBB) and gets the graded version of it, so the light/dark order of the old colours is kept.
 */
public final class Pal {
    private Pal() {}
    /** {original palette colour, its graded version}. */
    private static final int[][] P = {
        {0x140e0c, 0x1c1b31}, // K
        {0x281f1f, 0x2f2c3d}, // O
        {0x2f2626, 0x363242}, // W
        {0x3b2417, 0x3b323e}, // 3
        {0x5a3a26, 0x54474b}, // 4
        {0x7d553a, 0x715f5b}, // 5
        {0x8a6a3a, 0x7f6e61}, // 6
        {0xc9a15a, 0xb39d7d}, // G
        {0x483d3c, 0x4d4752}, // m
        {0x5c4c4a, 0x5e555c}, // n
        {0x675550, 0x675d61}, // o
        {0x7b665f, 0x786c6c}, // p
        {0x867067, 0x827472}, // q
        {0x917a70, 0x8b7d78}, // r
        {0xac958b, 0xa3938a}, // s
        {0xc0a69a, 0xb4a294}, // t
        {0xd5b9aa, 0xc5b2a0}, // u
        {0x592f2f, 0x50404c}, // 1
        {0x4b2728, 0x453846}, // 2
        {0x6b3a37, 0x5e4a53}, // 7
        {0x3f2022, 0x3c3141}, // 8
        {0x382d2d, 0x3e3947}, // v
        {0x3f3534, 0x45404c}, // w
        {0x524543, 0x564e57}, // x
        {0x715d56, 0x6f6466}, // y
        {0x9c867c, 0x958780}, // z
        {0x2b3a3d, 0x3d404e}, // A
        {0x475a5c, 0x5a5b63}, // B
        {0x6d8283, 0x7d7d7d}, // C
        {0x4a5a3c, 0x595a58}, // D
        {0x2f3a2b, 0x3e4048}, // E
        {0x6b7a4f, 0x767568}, // F
    };
    private static final Color[] GRADED = new Color[P.length];
    static { for (int i = 0; i < P.length; i++) GRADED[i] = new Color(P[i][1]); }

    /** Darkest, outline, lightest, mid: the colours used most often by name. */
    public static final Color DARK = new Color(0x1c1b31), INK = new Color(0x2f2c3d), LIGHT = new Color(0xc5b2a0),
            GOLD = new Color(0xb39d7d), MID = new Color(0x786c6c);
    /** Colours several puzzle screens share (nearest palette colour to the RGB). */
    public static final Color PAGE_INK = c(0xc8c0d4), OUTLINE = c(0x2a1e24), ORANGE = c(0xc9a15a), BLUE = c(0x475a5c);
    /**
     * The siren's light in the siren scene (story/scenes/SirenIntro). Like the shadow's red eyes (ui/fx/ShadowVeil.EYE) these are on purpose
     * OUTSIDE the palette (docs/ART_AND_SOUND.md, "Accent exceptions"): nothing else in the game is this red or this blue.
     */
    public static final Color SIREN_RED = new Color(0xd8283a), SIREN_BLUE = new Color(0x2f5fe0);
    /** The eyes of the stranger at the door (story/scenes/ThatNight): the siren's blue, and a deep blue glow. Also outside the palette. */
    public static final Color STRANGER_EYE = SIREN_BLUE, STRANGER_GLOW = new Color(0x14266a);

    /** The palette colour (graded) nearest to this RGB. */
    public static Color c(int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255, best = 0; long bd = Long.MAX_VALUE;
        for (int i = 0; i < P.length; i++) {
            int pr = P[i][0] >> 16 & 255, pg = P[i][0] >> 8 & 255, pb = P[i][0] & 255;
            long d = 3L * (r - pr) * (r - pr) + 4L * (g - pg) * (g - pg) + 2L * (b - pb) * (b - pb);
            if (d < bd) { bd = d; best = i; }
        }
        return GRADED[best];
    }
}
