package tuktok.ds;

import java.util.Iterator;
import java.util.NoSuchElementException;

/** Array-backed circular FIFO queue that doubles when full. Used for dialogue, BFS and puzzle sequences. */
public class CircularQueue<T> implements Iterable<T> {
    private Object[] buf = new Object[8];
    private int head, size;

    public void enqueue(T v) {
        if (size == buf.length) grow();
        buf[(head + size) % buf.length] = v;
        size++;
    }
    @SuppressWarnings("unchecked")
    public T dequeue() {
        if (size == 0) throw new NoSuchElementException("queue is empty");
        T v = (T) buf[head];
        buf[head] = null;
        head = (head + 1) % buf.length;
        size--;
        return v;
    }
    @SuppressWarnings("unchecked")
    public T peek() { return size == 0 ? null : (T) buf[head]; }
    public boolean isEmpty() { return size == 0; }
    public int size() { return size; }
    public void clear() { buf = new Object[8]; head = 0; size = 0; }

    private void grow() {
        Object[] n = new Object[buf.length * 2];
        for (int i = 0; i < size; i++) n[i] = buf[(head + i) % buf.length];
        buf = n; head = 0;
    }
    @Override public Iterator<T> iterator() {
        return new Iterator<T>() {
            int i = 0;
            public boolean hasNext() { return i < size; }
            @SuppressWarnings("unchecked")
            public T next() { return (T) buf[(head + i++) % buf.length]; }
        };
    }
}
