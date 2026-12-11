package gamestates;

import java.awt.event.MouseEvent;

import main.Game;
import ui.MenuButton;

/** Common game reference and menu hit-testing helper for game states. */
public class State {

	protected Game game;

	// Initializes this object.
	public State(Game game) {
		this.game = game;
	}
	
	// Returns or checks isIn.
	public boolean isIn(MouseEvent e, MenuButton mb) {
		return mb.getBounds().contains(e.getX(), e.getY());
	}
	

	// Returns or checks getGame.
	public Game getGame() {
		return game;
	}
}
