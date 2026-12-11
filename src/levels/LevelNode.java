package levels;

/** One stage in the hand-written doubly linked level list. */
public class LevelNode {
	private final int levelIndex;
	private final String stageName;
	private final Level level;
	LevelNode prev;
	LevelNode next;

	// Initializes this object.
	LevelNode(int levelIndex, String stageName, Level level) {
		this.levelIndex = levelIndex;
		this.stageName = stageName;
		this.level = level;
	}

	// Returns or checks getLevelIndex.
	public int getLevelIndex() { return levelIndex; }
	// Returns or checks getStageName.
	public String getStageName() { return stageName; }
	// Returns or checks getLevel.
	public Level getLevel() { return level; }
	// Returns or checks getPrev.
	public LevelNode getPrev() { return prev; }
	// Returns or checks getNext.
	public LevelNode getNext() { return next; }
}
