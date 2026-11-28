package tuktok.ds;

import java.util.List;

/** Binary search over a sorted list. Used to find where a piece belongs for the assist hints. */
public final class BinarySearch {
    private BinarySearch() {}

    public static <T extends Comparable<? super T>> int indexOf(List<T> sorted, T key) {
        int lo = 0, hi = sorted.size() - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            int c = sorted.get(mid).compareTo(key);
            if (c == 0) return mid;
            if (c < 0) lo = mid + 1; else hi = mid - 1;
        }
        return -1;
    }
}
