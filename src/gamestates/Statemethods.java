package gamestates;

import java.awt.Graphics;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

/** Lifecycle and input callbacks implemented by interactive game states. */
public interface Statemethods {
	// Handles the update operation.
	public void update();

	// Handles the draw operation.
	public void draw(Graphics g);

	// Performs the mouseClicked operation.
	public void mouseClicked(MouseEvent e);

	// Performs the mousePressed operation.
	public void mousePressed(MouseEvent e);

	// Performs the mouseReleased operation.
	public void mouseReleased(MouseEvent e);

	// Performs the mouseMoved operation.
	public void mouseMoved(MouseEvent e);

	// Performs the keyPressed operation.
	public void keyPressed(KeyEvent e);

	// Performs the keyReleased operation.
	public void keyReleased(KeyEvent e);

}
