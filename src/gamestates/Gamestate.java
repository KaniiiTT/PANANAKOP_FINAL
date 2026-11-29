package gamestates;

public enum Gamestate {

	PLAYING, MENU, CHARACTER_SELECT, LEVEL_SELECT, OPTIONS, QUIT;

	/**
	 * Swing input callbacks and the game loop run on different threads.
	 * Volatile makes menu clicks visible to the game loop immediately.
	 */
	public static volatile Gamestate state = MENU;

}
