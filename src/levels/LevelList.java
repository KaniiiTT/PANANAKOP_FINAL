package levels;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * A custom doubly linked list: next/prev make level-select navigation direct and readable.
 */
public class LevelList implements Iterable<LevelNode> {
	private LevelNode head;
	private LevelNode tail;
	private int size;

	public void addLast(int levelIndex, String stageName, Level level) {
		LevelNode node = new LevelNode(levelIndex, stageName, level);
		if (tail == null)
			head = tail = node;
		else {
			node.prev = tail;
			tail.next = node;
			tail = node;
		}
		size++;
	}

	public LevelNode get(int index) {
		if (index < 0 || index >= size)
			throw new IndexOutOfBoundsException("Invalid level index: " + index);
		LevelNode node = index < size / 2 ? head : tail;
		if (index < size / 2)
			for (int i = 0; i < index; i++) node = node.next;
		else
			for (int i = size - 1; i > index; i--) node = node.prev;
		return node;
	}

	public LevelNode getFirst() { return head; }
	public LevelNode getLast() { return tail; }
	public int size() { return size; }
	public boolean hasNext(LevelNode node) { return node != null && node.next != null; }
	public boolean hasPrev(LevelNode node) { return node != null && node.prev != null; }

	@Override
	public Iterator<LevelNode> iterator() {
		return new Iterator<>() {
			private LevelNode next = head;
			public boolean hasNext() { return next != null; }
			public LevelNode next() {
				if (next == null) throw new NoSuchElementException();
				LevelNode current = next;
				next = next.next;
				return current;
			}
		};
	}
}
