package gamestates;

import java.awt.Graphics;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

import main.Game;
import levels.LevelList;
import levels.LevelNode;
import ui.LevelSelectUI;

/** Lets the player choose a stage that has been unlocked. */
public class LevelSelect extends State implements Statemethods {
	private final LevelSelectUI ui = new LevelSelectUI();
	private int selectedLevel;
	private int pressedLevel = -1;
	private boolean backPressed;

	// Initializes this object.
	public LevelSelect(Game game) {
		super(game);
		setSelectedLevel(game.getUnlockedLevelCount() - 1);
	}

	// Handles the setSelectedLevel operation.
	public void setSelectedLevel(int level) {
		selectedLevel = Math.max(0, Math.min(game.getUnlockedLevelCount() - 1, level));
	}

	@Override
	// Handles the update operation.
	public void update() {
		ui.update();
	}

	@Override
	// Handles the draw operation.
	public void draw(Graphics g) {
		ui.draw(g, selectedLevel, game.getUnlockedLevelCount());
	}

	@Override
	// Performs the mousePressed operation.
	public void mousePressed(MouseEvent e) {
		backPressed = ui.isBackAt(e.getX(), e.getY());
		pressedLevel = backPressed ? -1 : ui.getLevelAt(e.getX(), e.getY());
		if (pressedLevel >= 0 && pressedLevel < game.getUnlockedLevelCount())
			selectedLevel = pressedLevel;
	}

	@Override
	// Performs the mouseReleased operation.
	public void mouseReleased(MouseEvent e) {
		if (backPressed && ui.isBackAt(e.getX(), e.getY())) {
			Gamestate.state = Gamestate.MENU;
		} else {
			int level = ui.getLevelAt(e.getX(), e.getY());
			if (level == pressedLevel && level >= 0 && level < game.getUnlockedLevelCount())
				game.startUnlockedLevel(level + 1);
		}
		pressedLevel = -1;
		backPressed = false;
	}

	@Override
	// Performs the mouseMoved operation.
	public void mouseMoved(MouseEvent e) {
		int level = ui.getLevelAt(e.getX(), e.getY());
		ui.setHoveredLevel(level);
		if (level >= 0 && level < game.getUnlockedLevelCount())
			selectedLevel = level;
	}

	@Override
	// Performs the keyPressed operation.
	public void keyPressed(KeyEvent e) {
		if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
			Gamestate.state = Gamestate.MENU;
		} else if (e.getKeyCode() == KeyEvent.VK_UP || e.getKeyCode() == KeyEvent.VK_LEFT) {
			LevelList levels = game.getPlaying().getLevelManager().getLevelList();
			LevelNode node = levels.get(selectedLevel);
			if (levels.hasPrev(node))
				selectedLevel = node.getPrev().getLevelIndex();
		} else if (e.getKeyCode() == KeyEvent.VK_DOWN || e.getKeyCode() == KeyEvent.VK_RIGHT) {
			LevelList levels = game.getPlaying().getLevelManager().getLevelList();
			LevelNode node = levels.get(selectedLevel);
			if (levels.hasNext(node) && node.getNext().getLevelIndex() < game.getUnlockedLevelCount())
				selectedLevel = node.getNext().getLevelIndex();
		} else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
			game.startUnlockedLevel(selectedLevel + 1);
		}
	}

	@Override
	// Performs the keyReleased operation.
	public void keyReleased(KeyEvent e) {
	}

	@Override
	// Performs the mouseClicked operation.
	public void mouseClicked(MouseEvent e) {
	}
}
