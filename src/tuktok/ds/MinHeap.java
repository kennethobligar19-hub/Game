package tuktok.ds;

import java.util.ArrayList;
import java.util.Comparator;

/** Binary min-heap (hand-written priority queue) powering the A* open set. */
public class MinHeap<T> {
    private final ArrayList<T> a = new ArrayList<>();
    private final Comparator<? super T> cmp;

    public MinHeap(Comparator<? super T> cmp) { this.cmp = cmp; }
    public boolean isEmpty() { return a.isEmpty(); }
    public int size() { return a.size(); }

    public void add(T v) {
        a.add(v);
        int i = a.size() - 1;
        while (i > 0) {
            int p = (i - 1) / 2;
            if (cmp.compare(a.get(i), a.get(p)) >= 0) break;
            swap(i, p); i = p;
        }
    }
    public T poll() {
        if (a.isEmpty()) return null;
        T top = a.get(0);
        T last = a.remove(a.size() - 1);
        if (!a.isEmpty()) {
            a.set(0, last);
            int i = 0, n = a.size();
            while (true) {
                int l = 2 * i + 1, r = l + 1, m = i;
                if (l < n && cmp.compare(a.get(l), a.get(m)) < 0) m = l;
                if (r < n && cmp.compare(a.get(r), a.get(m)) < 0) m = r;
                if (m == i) break;
                swap(i, m); i = m;
            }
        }
        return top;
    }
    private void swap(int i, int j) { T t = a.get(i); a.set(i, a.get(j)); a.set(j, t); }
}
