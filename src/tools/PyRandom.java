package tools;

/**
 * The random numbers of Python's `random.Random(seed)`, so a map made with a seed (the boss room, seed 404) comes out exactly as
 * it did when the Python tool made it. It is the Mersenne Twister (MT19937) with Python's own way of turning it into
 * random(), randrange() and choice().
 *
 * ENCAPSULATION: the 624-number state is private; callers only ask for numbers.
 * DSA: an int[624] state table that is "twisted" in one pass when it runs out; rejection sampling (try again until the number is below n)
 * so every value is equally likely.
 */
final class PyRandom {
    private static final int N = 624, M = 397;
    private final int[] mt = new int[N];
    private int index;

    PyRandom(long seed) {
        init(19650218);
        int[] key = seed < (1L << 32) ? new int[]{(int) seed} : new int[]{(int) seed, (int) (seed >>> 32)};   // Python splits the seed into 32-bit words
        int i = 1, j = 0;
        for (int k = Math.max(N, key.length); k > 0; k--) {
            mt[i] = (mt[i] ^ ((mt[i - 1] ^ (mt[i - 1] >>> 30)) * 1664525)) + key[j] + j;
            i++; j++;
            if (i >= N) { mt[0] = mt[N - 1]; i = 1; }
            if (j >= key.length) j = 0;
        }
        for (int k = N - 1; k > 0; k--) {
            mt[i] = (mt[i] ^ ((mt[i - 1] ^ (mt[i - 1] >>> 30)) * 1566083941)) - i;
            i++;
            if (i >= N) { mt[0] = mt[N - 1]; i = 1; }
        }
        mt[0] = 0x80000000;
        index = N;
    }

    private void init(int s) {
        mt[0] = s;
        for (int i = 1; i < N; i++) mt[i] = 1812433253 * (mt[i - 1] ^ (mt[i - 1] >>> 30)) + i;
    }

    private int next32() {
        if (index >= N) {
            for (int k = 0; k < N; k++) {
                int y = (mt[k] & 0x80000000) | (mt[(k + 1) % N] & 0x7fffffff);
                mt[k] = mt[(k + M) % N] ^ (y >>> 1) ^ ((y & 1) != 0 ? 0x9908b0df : 0);
            }
            index = 0;
        }
        int y = mt[index++];
        y ^= y >>> 11;
        y ^= (y << 7) & 0x9d2c5680;
        y ^= (y << 15) & 0xefc60000;
        y ^= y >>> 18;
        return y;
    }

    /** A number in [0, 1), like random.random(). */
    double random() {
        long a = (next32() & 0xffffffffL) >>> 5, b = (next32() & 0xffffffffL) >>> 6;
        return (a * 67108864.0 + b) / 9007199254740992.0;
    }

    /** A number in [0, n), like Python's internal _randbelow (n >= 1). */
    int below(int n) {
        int bits = 32 - Integer.numberOfLeadingZeros(n);
        long r;
        do r = (next32() & 0xffffffffL) >>> (32 - bits); while (r >= n);
        return (int) r;
    }

    /** A number in [from, to), like random.randrange(from, to). */
    int range(int from, int to) { return from + below(to - from); }

    /** One of the items, like random.choice(items). */
    <T> T choice(java.util.List<T> items) { return items.get(below(items.size())); }
}
