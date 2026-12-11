package gamestates;

import java.awt.Graphics;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

import main.Game;
import ui.OptionsScreenUI;

/** State that displays and processes the game's audio and display options. */
public class GameOptions extends State implements Statemethods {
	private final OptionsScreenUI optionsUI;
	private boolean backPressed;

	// Initializes this object.
	public GameOptions(Game game) {
		super(game);
		optionsUI = new OptionsScreenUI();
	}

	@Override
	// Handles the update operation.
	public void update() {
		optionsUI.update();
	}

	@Override
	// Handles the draw operation.
	public void draw(Graphics g) {
		optionsUI.draw(g);
	}

	@Override
	// Performs the mousePressed operation.
	public void mousePressed(MouseEvent e) {
		backPressed = optionsUI.isBackAt(e);
		if (!backPressed)
			optionsUI.mousePressed(e);
	}

	@Override
	// Performs the mouseReleased operation.
	public void mouseReleased(MouseEvent e) {
		if (backPressed && optionsUI.isBackAt(e))
			Gamestate.state = Gamestate.MENU;
		else
			optionsUI.mouseReleased(e);
		backPressed = false;
	}

	// Performs the mouseDragged operation.
	public void mouseDragged(MouseEvent e) {
		optionsUI.mouseDragged(e);
	}

	@Override
	// Performs the mouseMoved operation.
	public void mouseMoved(MouseEvent e) {
	}

	@Override
	// Performs the keyPressed operation.
	public void keyPressed(KeyEvent e) {
		if (e.getKeyCode() == KeyEvent.VK_ESCAPE)
			Gamestate.state = Gamestate.MENU;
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
