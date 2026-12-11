package inputs;

import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;

import gamestates.Gamestate;
import main.GamePanel;

/** Routes mouse clicks, movement, and dragging to the active game state. */
public class MouseInputs implements MouseListener, MouseMotionListener {

	private GamePanel gamePanel;

	// Initializes this object.
	public MouseInputs(GamePanel gamePanel) {
		this.gamePanel = gamePanel;
	}

	@Override
	// Performs the mouseDragged operation.
	public void mouseDragged(MouseEvent e) {
		// Dragging is meaningful during gameplay and is otherwise ignored.
		switch (Gamestate.state) {
		case PLAYING:
			gamePanel.getGame().getPlaying().mouseDragged(e);
			break;
		case CHARACTER_SELECT:
			gamePanel.getGame().getCharacterSelect().mouseMoved(e);
			break;
		case OPTIONS:
			gamePanel.getGame().getGameOptions().mouseDragged(e);
			break;
		default:
			break;

		}

	}

	@Override
	// Performs the mouseMoved operation.
	public void mouseMoved(MouseEvent e) {
		// Forward cursor movement so buttons and gameplay can update hover/aim state.
		switch (Gamestate.state) {
		case MENU:
			gamePanel.getGame().getMenu().mouseMoved(e);
			break;
		case PLAYING:
			gamePanel.getGame().getPlaying().mouseMoved(e);
			break;
		case CHARACTER_SELECT:
			gamePanel.getGame().getCharacterSelect().mouseMoved(e);
			break;
		case OPTIONS:
			gamePanel.getGame().getGameOptions().mouseMoved(e);
			break;
		case LEVEL_SELECT:
			gamePanel.getGame().getLevelSelect().mouseMoved(e);
			break;
		default:
			break;

		}

	}

	@Override
	// Performs the mouseClicked operation.
	public void mouseClicked(MouseEvent e) {
		// Dispatch a completed click to the state that owns the current screen.
		switch (Gamestate.state) {
		case PLAYING:
			gamePanel.getGame().getPlaying().mouseClicked(e);
			break;
		default:
			break;

		}

	}

	@Override
	// Performs the mousePressed operation.
	public void mousePressed(MouseEvent e) {
		// Notify the active state that a mouse button has been pressed.
		switch (Gamestate.state) {
		case MENU:
			gamePanel.getGame().getMenu().mousePressed(e);
			break;
		case PLAYING:
			gamePanel.getGame().getPlaying().mousePressed(e);
			break;
		case CHARACTER_SELECT:
			gamePanel.getGame().getCharacterSelect().mousePressed(e);
			break;
		case OPTIONS:
			gamePanel.getGame().getGameOptions().mousePressed(e);
			break;
		case LEVEL_SELECT:
			gamePanel.getGame().getLevelSelect().mousePressed(e);
			break;
		default:
			break;

		}

	}

	@Override
	// Performs the mouseReleased operation.
	public void mouseReleased(MouseEvent e) {
		// Notify the active state that a mouse button has been released.
		switch (Gamestate.state) {
		case MENU:
			gamePanel.getGame().getMenu().mouseReleased(e);
			break;
		case PLAYING:
			gamePanel.getGame().getPlaying().mouseReleased(e);
			break;
		case CHARACTER_SELECT:
			gamePanel.getGame().getCharacterSelect().mouseReleased(e);
			break;
		case OPTIONS:
			gamePanel.getGame().getGameOptions().mouseReleased(e);
			break;
		case LEVEL_SELECT:
			gamePanel.getGame().getLevelSelect().mouseReleased(e);
			break;
		default:
			break;

		}

	}

	@Override
	// Performs the mouseEntered operation.
	public void mouseEntered(MouseEvent e) {
		// TODO Auto-generated method stub

	}

	@Override
	// Performs the mouseExited operation.
	public void mouseExited(MouseEvent e) {

	}

}
