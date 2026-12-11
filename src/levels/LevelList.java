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

	// Handles the addLast operation.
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

	// Returns or checks get.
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

	// Returns or checks getFirst.
	public LevelNode getFirst() { return head; }
	// Returns or checks getLast.
	public LevelNode getLast() { return tail; }
	// Performs the size operation.
	public int size() { return size; }
	// Returns or checks hasNext.
	public boolean hasNext(LevelNode node) { return node != null && node.next != null; }
	// Returns or checks hasPrev.
	public boolean hasPrev(LevelNode node) { return node != null && node.prev != null; }

	@Override
	// Performs the iterator operation.
	public Iterator<LevelNode> iterator() {
		return new Iterator<>() {
			private LevelNode next = head;
			// Returns or checks hasNext.
			public boolean hasNext() { return next != null; }
			// Performs the next operation.
			public LevelNode next() {
				if (next == null) throw new NoSuchElementException();
				LevelNode current = next;
				next = next.next;
				return current;
			}
		};
	}
}
