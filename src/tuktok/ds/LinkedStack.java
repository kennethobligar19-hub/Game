package tuktok.ds;

import java.util.Iterator;
import java.util.NoSuchElementException;

/** Singly-linked LIFO stack (hand-written). Used for the scene stack. Iterates top to bottom. */
public class LinkedStack<T> implements Iterable<T> {
    private static final class Node<T> {
        final T val; final Node<T> next;
        Node(T v, Node<T> n) { val = v; next = n; }
    }
    private Node<T> head;
    private int size;

    public void push(T v) { head = new Node<>(v, head); size++; }
    public T pop() {
        if (head == null) throw new NoSuchElementException("stack is empty");
        T v = head.val; head = head.next; size--; return v;
    }
    public T peek() { return head == null ? null : head.val; }
    public boolean isEmpty() { return head == null; }
    public int size() { return size; }

    @Override public Iterator<T> iterator() {
        return new Iterator<T>() {
            private Node<T> cur = head;
            public boolean hasNext() { return cur != null; }
            public T next() { T v = cur.val; cur = cur.next; return v; }
        };
    }
}
