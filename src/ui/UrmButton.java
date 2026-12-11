package ui;

import java.awt.Graphics;
import java.awt.image.BufferedImage;

import utilz.LoadSave;
import static utilz.Constants.UI.URMButtons.*;

/** Pause-menu button using the shared URM sprite sheet for its visual state. */
public class UrmButton extends PauseButton {
	private BufferedImage[] imgs;
	private int rowIndex, index;
	private boolean mouseOver, mousePressed;

	// Initializes this object.
	public UrmButton(int x, int y, int width, int height, int rowIndex) {
		super(x, y, width, height);
		this.rowIndex = rowIndex;
		loadImgs();
	}

	// Handles the loadImgs operation.
	private void loadImgs() {
		BufferedImage temp = LoadSave.GetSpriteAtlas(LoadSave.URM_BUTTONS);
		imgs = new BufferedImage[3];
		for (int i = 0; i < imgs.length; i++)
			imgs[i] = temp.getSubimage(i * URM_DEFAULT_SIZE, rowIndex * URM_DEFAULT_SIZE, URM_DEFAULT_SIZE, URM_DEFAULT_SIZE);

	}

	// Handles the update operation.
	public void update() {
		index = 0;
		if (mouseOver)
			index = 1;
		if (mousePressed)
			index = 2;

	}

	// Handles the draw operation.
	public void draw(Graphics g) {
		g.drawImage(imgs[index], x, y, URM_SIZE, URM_SIZE, null);
	}

	// Handles the resetBools operation.
	public void resetBools() {
		mouseOver = false;
		mousePressed = false;
	}

	// Returns or checks isMouseOver.
	public boolean isMouseOver() {
		return mouseOver;
	}

	// Handles the setMouseOver operation.
	public void setMouseOver(boolean mouseOver) {
		this.mouseOver = mouseOver;
	}

	// Returns or checks isMousePressed.
	public boolean isMousePressed() {
		return mousePressed;
	}

	// Handles the setMousePressed operation.
	public void setMousePressed(boolean mousePressed) {
		this.mousePressed = mousePressed;
	}

}
