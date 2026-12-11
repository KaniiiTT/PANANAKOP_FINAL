package main;

import java.awt.Graphics;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.util.prefs.Preferences;

import gamestates.GameOptions;
import gamestates.Gamestate;
import gamestates.Menu;
import gamestates.Playing;
import gamestates.CharacterSelect;
import gamestates.LevelSelect;
import levels.Level;
import utilz.SoundManager;

/** Owns the main game loop, active state, window, and global game services. */
public class Game implements Runnable {
	private static final Preferences PROGRESS = Preferences.userNodeForPackage(Game.class);
	private static final String UNLOCKED_LEVELS_KEY = "unlockedLevelCount";

	private GamePanel gamePanel;
	private Thread gameThread;
	private final int FPS_SET = 120;
	private final int UPS_SET = 200;

	private Playing playing;
	private Menu menu;
	private GameOptions gameOptions;
	private CharacterSelect characterSelect;
	private LevelSelect levelSelect;
	private int selectedLevelIndex;
	private int unlockedLevelCount = 1;
	private GameWindow gameWindow;
	private volatile boolean running = true;
	private final boolean testMode;

	public final static int TILES_DEFAULT_SIZE = 32;
	public final static float SCALE = calculateScale();
	public final static int TILES_IN_WIDTH = 26;
	public final static int TILES_IN_HEIGHT = 14;
	public final static int TILES_SIZE = (int) (TILES_DEFAULT_SIZE * SCALE);
	public final static int GAME_WIDTH = TILES_SIZE * TILES_IN_WIDTH;
	public final static int GAME_HEIGHT = TILES_SIZE * TILES_IN_HEIGHT;

	// Handles the calculateScale operation.
	private static float calculateScale() {
		// Reserve room for the operating-system window frame and taskbar so the
		// complete game area fits on smaller laptop displays.
		Rectangle usableScreen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
		float widthScale = (usableScreen.width - 40f) / (TILES_DEFAULT_SIZE * TILES_IN_WIDTH);
		float heightScale = (usableScreen.height - 80f) / (TILES_DEFAULT_SIZE * TILES_IN_HEIGHT);
		return Math.max(0.5f, Math.min(2f, Math.min(widthScale, heightScale)));
	}

	// Initializes this object.
	public Game() {
		// Use the standard startup path with no test level or test-window callback.
		this(null, null);
	}

	// Initializes this object.
	public Game(Level testLevel, Runnable onTestClosed) {
		// Initialize every game state before creating the visible window.
		testMode = testLevel != null;
		initClasses(testLevel);
		// Set the state before creating the visible window. Otherwise the first
		// Swing paint can happen while the game is still in the menu state.
		if (testLevel != null)
			Gamestate.state = Gamestate.PLAYING;

		gamePanel = new GamePanel(this);
		gameWindow = new GameWindow(gamePanel, testMode, onTestClosed);
		gamePanel.setFocusable(true);
		gamePanel.requestFocus();

		startGameLoop();
	}

	// Handles the initClasses operation.
	private void initClasses(Level testLevel) {
		// Construct the screens and load the persisted number of unlocked levels.
		menu = new Menu(this);
		playing = new Playing(this, testLevel);
		unlockedLevelCount = Math.min(playing.getLevelManager().getAmountOfLevels(),
				Math.max(1, PROGRESS.getInt(UNLOCKED_LEVELS_KEY, 1)));
		gameOptions = new GameOptions(this);
		characterSelect = new CharacterSelect(this);
		levelSelect = new LevelSelect(this);
	}

	// Handles the startGameLoop operation.
	private void startGameLoop() {
		// Run updates and rendering on a dedicated thread.
		gameThread = new Thread(this);
		gameThread.start();
	}

	// Handles the update operation.
	public void update() {
		// Use the fixed update timestep used by the normal game loop.
		update(1f / UPS_SET);
	}

	// Handles the update operation.
	public void update(float dt) {
		// Update only the state currently visible to the player.
		switch (Gamestate.state) {
		case MENU:
			SoundManager.musicMenu();
			menu.update();
			break;
		case PLAYING:
			playing.update(dt);
			break;
		case CHARACTER_SELECT:
			SoundManager.musicMenu();
			characterSelect.update();
			break;
		case LEVEL_SELECT:
			SoundManager.musicMenu();
			levelSelect.update();
			break;
		case OPTIONS:
			SoundManager.musicMenu();
			gameOptions.update();
			break;
		case QUIT:
		default:
			SoundManager.shutdown();
			if (testMode)
				gameWindow.close();
			else
				System.exit(0);
			break;

		}
	}

	// Handles the render operation.
	public void render(Graphics g) {
		// Delegate drawing to the currently active game state.
		switch (Gamestate.state) {
		case MENU:
			menu.draw(g);
			break;
		case PLAYING:
			playing.draw(g);
			break;
		case CHARACTER_SELECT:
			characterSelect.draw(g);
			break;
		case LEVEL_SELECT:
			levelSelect.draw(g);
			break;
		case OPTIONS:
			gameOptions.draw(g);
			break;
		default:
			break;
		}
	}

	@Override
	// Handles the run operation.
	public void run() {
		// Accumulate elapsed time so update and render rates remain stable.

		double timePerFrame = 1000000000.0 / FPS_SET;
		double timePerUpdate = 1000000000.0 / UPS_SET;

		long previousTime = System.nanoTime();
		long previousUpdateTime = previousTime;

		int frames = 0;
		int updates = 0;
		long lastCheck = System.currentTimeMillis();

		double deltaU = 0;
		double deltaF = 0;

		while (running) {
			long currentTime = System.nanoTime();

			deltaU += (currentTime - previousTime) / timePerUpdate;
			deltaF += (currentTime - previousTime) / timePerFrame;
			previousTime = currentTime;

			if (deltaU >= 1) {
				float realDeltaTime = Math.min(0.1f, (currentTime - previousUpdateTime) / 1000000000f);
				previousUpdateTime = currentTime;
				update(realDeltaTime);
				updates++;
				deltaU--;
			}

			if (deltaF >= 1) {
				gamePanel.repaint();
				frames++;
				deltaF--;
			}

			if (System.currentTimeMillis() - lastCheck >= 1000) {
				lastCheck = System.currentTimeMillis();
				System.out.println("FPS: " + frames + " | UPS: " + updates);
				frames = 0;
				updates = 0;

			}
		}

	}

	// Handles the stopGameLoop operation.
	public void stopGameLoop() {
		// Stop the loop and close resources when the game window is closed.
		running = false;
	}

	// Performs the windowFocusGained operation.
	public void windowFocusGained() {
		SoundManager.windowFocusChanged(true);
	}

	// Performs the windowFocusLost operation.
	public void windowFocusLost() {
		// Pause the active gameplay state while the window is not focused.
		SoundManager.windowFocusChanged(false);
		if (Gamestate.state == Gamestate.PLAYING)
			playing.getPlayer().resetDirBooleans();
	}

	// Handles the chooseCharacter operation.
	public void chooseCharacter(String spriteSheet) {
		playing.startLevel(selectedLevelIndex);
		playing.getPlayer().setSpriteSheet(spriteSheet);
		playing.startIntroCutscene();
		Gamestate.state = Gamestate.PLAYING;
	}

	// Performs the beginNewGameSelection operation.
	public void beginNewGameSelection() {
		selectedLevelIndex = 0;
		Gamestate.state = Gamestate.CHARACTER_SELECT;
	}

	// Handles the startUnlockedLevel operation.
	public boolean startUnlockedLevel(int levelNumber) {
		if (levelNumber < 1 || levelNumber > unlockedLevelCount
				|| levelNumber > playing.getLevelManager().getAmountOfLevels())
			return false;
		selectedLevelIndex = levelNumber - 1;
		playing.startLevel(selectedLevelIndex);
		Gamestate.state = Gamestate.PLAYING;
		return true;
	}

	// Returns or checks getUnlockedLevelCount.
	public int getUnlockedLevelCount() {
		return unlockedLevelCount;
	}

	// Handles the recordLevelCompletion operation.
	public void recordLevelCompletion(int levelNumber) {
		if (levelNumber == unlockedLevelCount
				&& unlockedLevelCount < playing.getLevelManager().getAmountOfLevels()) {
			unlockedLevelCount++;
			PROGRESS.putInt(UNLOCKED_LEVELS_KEY, unlockedLevelCount);
		}
	}

	// Handles the openLevelSelect operation.
	public void openLevelSelect() {
		levelSelect.setSelectedLevel(unlockedLevelCount - 1);
		Gamestate.state = Gamestate.LEVEL_SELECT;
	}

	// Returns or checks getMenu.
	public Menu getMenu() {
		return menu;
	}

	// Returns or checks getPlaying.
	public Playing getPlaying() {
		return playing;
	}

	// Returns or checks getGameOptions.
	public GameOptions getGameOptions() {
		return gameOptions;
	}

	// Returns or checks getCharacterSelect.
	public CharacterSelect getCharacterSelect() {
		return characterSelect;
	}

	// Returns or checks getLevelSelect.
	public LevelSelect getLevelSelect() {
		return levelSelect;
	}

}
