package tuktok.story;

import tuktok.core.Text;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Relative statements about the order of some events, for the clue documents: "the offer came after the stranger",
 * "the call was not the first", "the copies came somewhere between the note and the call".
 * Events are numbered by when they really happened: 0 is the earliest.
 *
 * generate() keeps adding random true statements until only one order fits all of them, then drops every statement
 * that is not needed. So the player can always work out the order, but no statement gives the whole sequence.
 */
public final class Facts {
    private Facts() {}

    static final int BEFORE = 0, FIRST = 1, LAST = 2, NOT_FIRST = 3, NOT_LAST = 4, BETWEEN = 5;

    /** One statement. For BEFORE: a happened before b. For BETWEEN: b happened between a and c. */
    public static final class Fact {
        final int kind, a, b, c;
        final boolean flip;          // which way round the sentence is worded
        Fact(int kind, int a, int b, int c, boolean flip) { this.kind = kind; this.a = a; this.b = b; this.c = c; this.flip = flip; }
        boolean sameAs(Fact o) { return kind == o.kind && a == o.a && b == o.b && c == o.c; }
    }

    /** Is the statement true when event e sits at position pos[e]? */
    static boolean holds(Fact f, int[] pos, int n) {
        switch (f.kind) {
            case BEFORE: return pos[f.a] < pos[f.b];
            case FIRST: return pos[f.a] == 0;
            case LAST: return pos[f.a] == n - 1;
            case NOT_FIRST: return pos[f.a] != 0;
            case NOT_LAST: return pos[f.a] != n - 1;
            default: return (pos[f.a] < pos[f.b] && pos[f.b] < pos[f.c]) || (pos[f.c] < pos[f.b] && pos[f.b] < pos[f.a]);
        }
    }

    /** Every order of n events (as positions) that agrees with all the statements. Stops after `limit` are found. */
    public static List<int[]> solutions(List<Fact> facts, int n, int limit) {
        List<int[]> out = new ArrayList<>();
        search(facts, n, new int[n], new boolean[n], 0, out, limit);
        return out;
    }
    /** Fill pos[] for events 0..e-1 already; try every free position for event e. */
    private static void search(List<Fact> facts, int n, int[] pos, boolean[] used, int e, List<int[]> out, int limit) {
        if (out.size() >= limit) return;
        if (e == n) {
            for (Fact f : facts) if (!holds(f, pos, n)) return;
            out.add(pos.clone());
            return;
        }
        for (int p = 0; p < n; p++) {
            if (used[p]) continue;
            used[p] = true; pos[e] = p;
            search(facts, n, pos, used, e + 1, out, limit);
            used[p] = false;
        }
    }
    /** True when the statements allow exactly one order, and it is the real one (event i at position i). */
    public static boolean uniqueAndTrue(List<Fact> facts, int n) {
        List<int[]> sol = solutions(facts, n, 2);
        if (sol.size() != 1) return false;
        for (int i = 0; i < n; i++) if (sol.get(0)[i] != i) return false;
        return true;
    }

    /** A random statement that is true for the real order 0, 1, ..., n-1. */
    private static Fact randomFact(int n, Random r) {
        int roll = r.nextInt(10);
        boolean flip = r.nextBoolean();
        if (roll < 5) {                                   // a came before b (any two events, not only neighbours)
            int a = r.nextInt(n - 1), b = a + 1 + r.nextInt(n - 1 - a);
            return new Fact(BEFORE, a, b, 0, flip);
        }
        if (roll < 7 && n >= 3) {                         // b came somewhere between a and c
            int a = r.nextInt(n - 2), c = a + 2 + r.nextInt(n - 2 - a), b = a + 1 + r.nextInt(c - a - 1);
            return new Fact(BETWEEN, a, b, c, flip);
        }
        if (roll < 9) {                                   // something was not the first / not the last
            if (flip) return new Fact(NOT_FIRST, 1 + r.nextInt(n - 1), 0, 0, false);
            return new Fact(NOT_LAST, r.nextInt(n - 1), 0, 0, false);
        }
        return flip ? new Fact(FIRST, 0, 0, 0, false) : new Fact(LAST, n - 1, 0, 0, false);
    }

    /** Statements that pin down the order of n events, drawn from r. */
    public static List<Fact> generate(int n, Random r) {
        List<Fact> facts = new ArrayList<>();
        for (int guard = 0; guard < 400 && solutions(facts, n, 2).size() > 1; guard++) {
            Fact f = randomFact(n, r);
            boolean dup = false;
            for (Fact g : facts) if (g.sameAs(f)) dup = true;
            if (!dup) facts.add(f);
        }
        // drop every statement the others make unnecessary (latest first)
        for (int i = facts.size() - 1; i >= 0; i--) {
            Fact f = facts.remove(i);
            if (solutions(facts, n, 2).size() != 1) facts.add(i, f);
        }
        // present them in a random order, but never one that reads like the answer from top to bottom
        for (int tries = 0; tries < 30; tries++) {
            Collections.shuffle(facts, r);
            if (!readsInOrder(facts, n)) break;
        }
        return facts;
    }

    /** The events in the order the sentences first mention them. */
    static List<Integer> mentions(List<Fact> facts) {
        List<Integer> seen = new ArrayList<>();
        for (Fact f : facts) {
            int[] said;
            if (f.kind == BEFORE) said = f.flip ? new int[]{f.b, f.a} : new int[]{f.a, f.b};
            else if (f.kind == BETWEEN) said = f.flip ? new int[]{f.b, f.c, f.a} : new int[]{f.b, f.a, f.c};
            else said = new int[]{f.a};
            for (int e : said) if (!seen.contains(e)) seen.add(e);
        }
        return seen;
    }
    /** True if reading the statements in order mentions every event exactly in the real order. */
    public static boolean readsInOrder(List<Fact> facts, int n) {
        List<Integer> m = mentions(facts);
        if (m.size() != n) return false;
        for (int i = 0; i < n; i++) if (m.get(i) != i) return false;
        return true;
    }

    /** One sentence for a statement, with names[i] being the name of event i. */
    static String sentence(Fact f, String[] names) {
        String s;
        switch (f.kind) {
            case BEFORE: s = f.flip ? Text.get("fact.after", names[f.b], names[f.a]) : Text.get("fact.before", names[f.a], names[f.b]); break;
            case FIRST: s = Text.get("fact.first", names[f.a]); break;
            case LAST: s = Text.get("fact.last", names[f.a]); break;
            case NOT_FIRST: s = Text.get("fact.not_first", names[f.a]); break;
            case NOT_LAST: s = Text.get("fact.not_last", names[f.a]); break;
            default: s = Text.get("fact.between", names[f.b], f.flip ? names[f.c] : names[f.a], f.flip ? names[f.a] : names[f.c]); break;
        }
        return Text.capitalize(s);
    }
    /** All the statements as one paragraph. */
    public static String render(List<Fact> facts, String[] names) {
        StringBuilder sb = new StringBuilder();
        for (Fact f : facts) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(sentence(f, names));
        }
        return sb.toString();
    }

}
