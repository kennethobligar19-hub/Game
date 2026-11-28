package tuktok.ds;

import java.util.ArrayList;
import java.util.List;

/** Classic top-down merge sort, O(n log n), stable. Decides the "correct" order of puzzle pieces. */
public final class MergeSort {
    private MergeSort() {}

    public static <T extends Comparable<? super T>> List<T> sort(List<T> in) {
        if (in.size() <= 1) return new ArrayList<>(in);
        int mid = in.size() / 2;
        return merge(sort(in.subList(0, mid)), sort(in.subList(mid, in.size())));
    }
    private static <T extends Comparable<? super T>> List<T> merge(List<T> l, List<T> r) {
        List<T> out = new ArrayList<>(l.size() + r.size());
        int i = 0, j = 0;
        while (i < l.size() && j < r.size())
            out.add(l.get(i).compareTo(r.get(j)) <= 0 ? l.get(i++) : r.get(j++));
        while (i < l.size()) out.add(l.get(i++));
        while (j < r.size()) out.add(r.get(j++));
        return out;
    }
}
