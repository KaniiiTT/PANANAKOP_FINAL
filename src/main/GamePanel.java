package main;

import java.awt.Dimension;
import java.awt.Color;
import java.awt.Graphics;
import javax.swing.JPanel;
import inputs.KeyboardInputs;
import inputs.MouseInputs;
import static main.Game.GAME_HEIGHT;
import static main.Game.GAME_WIDTH;

/** Swing drawing surface that forwards input to the game and renders each frame. */
public class GamePanel extends JPanel {

	private MouseInputs mouseInputs;
	private Game game;

	// Initializes this object.
	public GamePanel(Game game) {
		// Register keyboard and mouse listeners on the drawing surface.
		mouseInputs = new MouseInputs(this);
		this.game = game;
		setOpaque(true);
		setBackground(Color.BLACK);
		setPanelSize();
		addKeyListener(new KeyboardInputs(this));
		addMouseListener(mouseInputs);
		addMouseMotionListener(mouseInputs);
	}

	// Handles the setPanelSize operation.
	private void setPanelSize() {
		// Keep Swing's preferred size aligned with the scaled game resolution.
		Dimension size = new Dimension(GAME_WIDTH, GAME_HEIGHT);
		setPreferredSize(size);
	}

	// Handles the updateGame operation.
	public void updateGame() {
		// Reserved hook for panel-specific updates; the Game loop owns updates.

	}

	// Performs the paintComponent operation.
	public void paintComponent(Graphics g) {
		// Clear the old frame before drawing the current game state.
		super.paintComponent(g);
		game.render(g);
	}

	// Returns or checks getGame.
	public Game getGame() {
		return game;
	}

}
