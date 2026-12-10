package levels;

/** One stage in the hand-written doubly linked level list. */
public class LevelNode {
	private final int levelIndex;
	private final String stageName;
	private final Level level;
	LevelNode prev;
	LevelNode next;

	LevelNode(int levelIndex, String stageName, Level level) {
		this.levelIndex = levelIndex;
		this.stageName = stageName;
		this.level = level;
	}

	public int getLevelIndex() { return levelIndex; }
	public String getStageName() { return stageName; }
	public Level getLevel() { return level; }
	public LevelNode getPrev() { return prev; }
	public LevelNode getNext() { return next; }
}
