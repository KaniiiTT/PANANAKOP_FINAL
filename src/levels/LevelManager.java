package levels;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;

import gamestates.Gamestate;
import main.Game;
import utilz.LoadSave;
import background.StageLook;

/** Loads levels, tracks the selected level, and delegates level rendering. */
public class LevelManager {

	private Game game;
	private BufferedImage[] levelSprite;
	private ArrayList<Level> levels;
	private final LevelList levelList = new LevelList();
	private int lvlIndex = 0;

	// Initializes this object.
	public LevelManager(Game game) {
		this(game, null);
	}

	// Initializes this object.
	public LevelManager(Game game, Level testLevel) {
		this.game = game;
		importOutsideSprites();
		levels = new ArrayList<>();
		if (testLevel == null)
			buildAllLevels();
		else
			levels.add(testLevel);
			levelList.addLast(0, StageLook.forStage(0).getName(), testLevel);
	}

	// Handles the loadNextLevel operation.
	public void loadNextLevel() {
		// Advance only when another level exists, then load its assets.
		lvlIndex++;
		if (lvlIndex >= levels.size()) {
			lvlIndex = 0;
			System.out.println("No more levels! Game Completed!");
			Gamestate.state = Gamestate.MENU;
		}

		loadCurrentLevel();
	}

	// Handles the loadLevel operation.
	public void loadLevel(int levelIndex) {
		// Validate the requested index before replacing the current level.
		if (levelIndex < 0 || levelIndex >= levels.size())
			throw new IllegalArgumentException("Invalid level index: " + levelIndex);
		lvlIndex = levelIndex;
		loadCurrentLevel();
	}

	// Handles the loadCurrentLevel operation.
	private void loadCurrentLevel() {
		// Read the selected level's layout and create its gameplay managers.
		Level newLevel = levels.get(lvlIndex);
		game.getPlaying().getEnemyManager().loadEnemies(newLevel);
		game.getPlaying().getPlayer().loadLvlData(newLevel.getLevelData());
		game.getPlaying().getPlayer().setSpawn(newLevel.getPlayerSpawn());
		game.getPlaying().setMaxLvlOffset(newLevel.getLvlOffset());
		game.getPlaying().getObjectManager().loadObjects(newLevel);
	}

	// Handles the buildAllLevels operation.
	private void buildAllLevels() {
		// Convert each level resource into a playable Level object.
		BufferedImage[] allLevels = LoadSave.GetAllLevels();
		for (int i = 0; i < allLevels.length; i++)
			{
				Level level = new Level(allLevels[i], i + 1);
				levels.add(level);
				levelList.addLast(i, StageLook.forStage(i).getName(), level);
			}

	}

	// Performs the importOutsideSprites operation.
	private void importOutsideSprites() {
		BufferedImage img = LoadSave.GetSpriteAtlas(LoadSave.LEVEL_ATLAS);
		levelSprite = new BufferedImage[48];
		for (int j = 0; j < 4; j++)
			for (int i = 0; i < 12; i++) {
				int index = j * 12 + i;
				levelSprite[index] = img.getSubimage(i * 32, j * 32, 32, 32);
			}
	}

	// Handles the draw operation.
	public void draw(Graphics g, int lvlOffset) {
		// Draw the current level with the camera's horizontal offset.
		Level currentLevel = levels.get(lvlIndex);
		for (int j = 0; j < Game.TILES_IN_HEIGHT; j++)
			for (int i = 0; i < currentLevel.getLevelData()[0].length; i++) {
				int index = currentLevel.getSpriteIndex(i, j);
				g.drawImage(levelSprite[index], Game.TILES_SIZE * i - lvlOffset, Game.TILES_SIZE * j, Game.TILES_SIZE, Game.TILES_SIZE, null);
				BufferedImage modernTile = currentLevel.getModernTile(i, j);
				if (modernTile != null)
					g.drawImage(modernTile, Game.TILES_SIZE * i - lvlOffset, Game.TILES_SIZE * j,
							Game.TILES_SIZE, Game.TILES_SIZE, null);
			}
		float decorationScale = (float) Game.TILES_SIZE / Game.TILES_DEFAULT_SIZE;
		for (LevelDecoration decoration : currentLevel.getDecorations()) {
			int x = Math.round(decoration.getX() * decorationScale) - lvlOffset;
			int y = Math.round(decoration.getY() * decorationScale);
			int width = Math.max(1, Math.round(decoration.getWidth() * decorationScale));
			int height = Math.max(1, Math.round(decoration.getHeight() * decorationScale));
			Graphics2D rotated = (Graphics2D) g.create();
			rotated.rotate(Math.toRadians(decoration.getRotationDegrees()), x + width / 2.0, y + height / 2.0);
			rotated.drawImage(decoration.getImage(), x, y, width, height, null);
			rotated.dispose();
		}
	}

	// Handles the update operation.
	public void update() {
		// Update animated content belonging to the current level.

	}

	// Returns or checks getLevelIndex.
	public int getLevelIndex() {
		return lvlIndex;
	}

	// Returns or checks getCurrentLevel.
	public Level getCurrentLevel() {
		return levels.get(lvlIndex);
	}

	// Returns or checks getAmountOfLevels.
	public int getAmountOfLevels() {
		return levels.size();
	}

	// Returns or checks getLevelList.
	public LevelList getLevelList() {
		return levelList;
	}

}
