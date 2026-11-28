package tuktok.core;

import java.awt.event.KeyEvent;
import java.util.Properties;

/**
 * Rebindable controls. Every action has one main key the player can change in Options > Controls.
 * Some spare keys always work as well, so the game can never become unplayable: the arrow keys move,
 * Space and Enter interact, J opens the journal and Esc goes back. Those spare keys cannot be bound to anything else.
 */
public final class Keys {
    private Keys() {}

    public static final int UP = 0, DOWN = 1, LEFT = 2, RIGHT = 3, ACT = 4, RUN = 5, JOURNAL = 6, HINT = 7, LISTEN = 8;
    /** Names used in settings.properties and for the text keys "keys.action.NAME". */
    public static final String[] NAMES = {"up", "down", "left", "right", "act", "run", "journal", "hint", "listen"};
    private static final int[] DEFAULTS = {KeyEvent.VK_W, KeyEvent.VK_S, KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_E,
            KeyEvent.VK_SHIFT, KeyEvent.VK_TAB, KeyEvent.VK_H, KeyEvent.VK_L};
    /** Keys that always keep their fixed job. */
    private static final int[] RESERVED = {KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_SPACE,
            KeyEvent.VK_ENTER, KeyEvent.VK_ESCAPE, KeyEvent.VK_J, KeyEvent.VK_M, KeyEvent.VK_F11, KeyEvent.VK_F3};

    private static final int[] codes = DEFAULTS.clone();

    public static int code(int action) { return codes[action]; }
    public static boolean reserved(int keyCode) {
        for (int r : RESERVED) if (r == keyCode) return true;
        return false;
    }
    /**
     * Binds a key to an action. If another action already used that key, the two swap keys, so no key ever does two
     * jobs. Returns false (and changes nothing) for a reserved key.
     */
    public static boolean bind(int action, int keyCode) {
        if (reserved(keyCode)) return false;
        for (int i = 0; i < codes.length; i++) if (i != action && codes[i] == keyCode) codes[i] = codes[action];
        codes[action] = keyCode;
        return true;
    }
    public static void resetAll() { for (int i = 0; i < codes.length; i++) codes[i] = DEFAULTS[i]; }
    /** A readable name for a key ("W", "Shift", "Tab"). */
    public static String keyName(int keyCode) { return KeyEvent.getKeyText(keyCode); }

    static void load(Properties p) {
        for (int i = 0; i < NAMES.length; i++) {
            String v = p.getProperty("key." + NAMES[i]);
            if (v == null) continue;
            int k = Integer.parseInt(v.trim());
            if (k > 0 && !reserved(k)) codes[i] = k;
        }
        // never leave two actions on one key (for example after editing the file by hand)
        for (int i = 0; i < codes.length; i++) for (int j = i + 1; j < codes.length; j++) if (codes[i] == codes[j]) { resetAll(); return; }
    }
    static void save(Properties p) {
        for (int i = 0; i < NAMES.length; i++) p.setProperty("key." + NAMES[i], String.valueOf(codes[i]));
    }
}
