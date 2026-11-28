package tuktok.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

/**
 * Every word the player reads, loaded at start-up from tuktok/text/en.properties and tl.properties inside the jar
 * (UTF-8 text files, one "key = text" per line). Keys are stable names such as "ch1.intro.2", so the text can be
 * proofread or translated without touching the Java code.
 *
 * In a line, {0}, {1}, ... are replaced by the extra arguments given to get(). A Tagalog line that is missing falls
 * back to the English one, and a key missing from both is shown as the key itself (SelfTest checks that never happens).
 */
public final class Text {
    private Text() {}

    /** Language codes and their names, in the order the Options screen cycles through them. */
    public static final String[] LANGS = {"en", "tl"};
    public static final String[] LANG_NAMES = {"English", "Tagalog"};

    private static final Properties EN = load("en");
    private static final Properties TL = load("tl");
    private static final Set<String> MISSING = new TreeSet<>();

    private static Properties load(String lang) {
        Properties p = new Properties();
        InputStream in = Text.class.getResourceAsStream("/tuktok/text/" + lang + ".properties");
        if (in == null) return p;
        try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            p.load(r);
        } catch (IOException e) {
            // an unreadable file just means every line falls back to English or its key
        }
        return p;
    }

    /** The text for a key in the current language. */
    public static String get(String key) {
        String v = null;
        if ("tl".equals(Settings.language)) v = TL.getProperty(key);
        if (v == null) v = EN.getProperty(key);
        if (v == null) {
            synchronized (MISSING) { MISSING.add(key); }
            return key;
        }
        return v;
    }

    /** The text for a key with {0}, {1}, ... filled in. */
    public static String get(String key, Object... args) {
        String v = get(key);
        for (int i = 0; i < args.length; i++) v = v.replace("{" + i + "}", String.valueOf(args[i]));
        return v;
    }

    /** All lines key.1, key.2, key.3 ... (stops at the first number that does not exist). */
    public static String[] lines(String key, Object... args) {
        List<String> out = new ArrayList<>();
        int i = 1;
        while (has(key + "." + i)) {
            out.add(get(key + "." + i, args));
            i++;
        }
        if (out.isEmpty()) { synchronized (MISSING) { MISSING.add(key + ".1"); } }
        return out.toArray(new String[0]);
    }

    /** Does this key exist (in English, which has every key)? */
    public static boolean has(String key) { return EN.getProperty(key) != null; }

    /** Upper-cases the first letter, for a sentence that starts with a filled-in name. */
    public static String capitalize(String s) {
        if (s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ---- for SelfTest -----------------------------------------------------------------------------
    public static Set<String> missing() { synchronized (MISSING) { return new TreeSet<>(MISSING); } }
    public static Set<String> keys(String lang) {
        Set<String> out = new TreeSet<>();
        for (Object k : (lang.equals("tl") ? TL : EN).keySet()) out.add((String) k);
        return out;
    }
    public static String raw(String lang, String key) { return (lang.equals("tl") ? TL : EN).getProperty(key); }
}
