package inputs;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

import gamestates.Gamestate;
import main.GamePanel;

/** Routes keyboard events from the game window to the active game state. */
public class KeyboardInputs implements KeyListener {

	private GamePanel gamePanel;

	// Initializes this object.
	public KeyboardInputs(GamePanel gamePanel) {
		this.gamePanel = gamePanel;
	}

	@Override
	// Performs the keyTyped operation.
	public void keyTyped(KeyEvent e) {
		// TODO Auto-generated method stub
	}

	@Override
	// Performs the keyReleased operation.
	public void keyReleased(KeyEvent e) {
		// Forward key-release events to the currently active game state.
		switch (Gamestate.state) {
		case MENU:
			gamePanel.getGame().getMenu().keyReleased(e);
			break;
		case PLAYING:
			gamePanel.getGame().getPlaying().keyReleased(e);
			break;
		case CHARACTER_SELECT:
			gamePanel.getGame().getCharacterSelect().keyReleased(e);
			break;
		case LEVEL_SELECT:
			gamePanel.getGame().getLevelSelect().keyReleased(e);
			break;
		default:
			break;

		}
	}

	@Override
	// Performs the keyPressed operation.
	public void keyPressed(KeyEvent e) {
		// Route navigation and gameplay key presses according to the active state.
		switch (Gamestate.state) {
		case MENU:
			gamePanel.getGame().getMenu().keyPressed(e);
			break;
		case PLAYING:
			gamePanel.getGame().getPlaying().keyPressed(e);
			break;
		case CHARACTER_SELECT:
			gamePanel.getGame().getCharacterSelect().keyPressed(e);
			break;
		case OPTIONS:
			gamePanel.getGame().getGameOptions().keyPressed(e);
			break;
		case LEVEL_SELECT:
			gamePanel.getGame().getLevelSelect().keyPressed(e);
			break;
		default:
			break;
		}
	}
}
