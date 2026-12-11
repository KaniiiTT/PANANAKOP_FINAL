package ui;

import java.awt.Rectangle;

/** Base bounds and state-independent behavior for pause-screen buttons. */
public class PauseButton {

	protected int x, y, width, height;
	protected Rectangle bounds;

	// Initializes this object.
	public PauseButton(int x, int y, int width, int height) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
		createBounds();
	}

	// Handles the createBounds operation.
	private void createBounds() {
		bounds = new Rectangle(x, y, width, height);
	}

	// Returns or checks getX.
	public int getX() {
		return x;
	}

	// Handles the setX operation.
	public void setX(int x) {
		this.x = x;
	}

	// Returns or checks getY.
	public int getY() {
		return y;
	}

	// Handles the setY operation.
	public void setY(int y) {
		this.y = y;
	}

	// Returns or checks getWidth.
	public int getWidth() {
		return width;
	}

	// Handles the setWidth operation.
	public void setWidth(int width) {
		this.width = width;
	}

	// Returns or checks getHeight.
	public int getHeight() {
		return height;
	}

	// Handles the setHeight operation.
	public void setHeight(int height) {
		this.height = height;
	}

	// Returns or checks getBounds.
	public Rectangle getBounds() {
		return bounds;
	}

	// Handles the setBounds operation.
	public void setBounds(Rectangle bounds) {
		this.bounds = bounds;
	}

}
