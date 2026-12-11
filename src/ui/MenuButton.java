package ui;

import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import gamestates.Gamestate;
import utilz.LoadSave;

/** Image-backed menu button that tracks hover and pressed states. */
public class MenuButton {
	private int xPos, yPos, index, width, height;
	private Gamestate state;
	private BufferedImage[] imgs;
	private boolean mouseOver, mousePressed;
	private Rectangle bounds;

	// Initializes this object.
	public MenuButton(int xPos, int yPos, String assetName, Gamestate state, float scale) {
		this.xPos = xPos;
		this.yPos = yPos;
		this.state = state;
		loadImgs(assetName);
		width = Math.round(imgs[0].getWidth() * scale);
		height = Math.round(imgs[0].getHeight() * scale);
		initBounds();
	}

	// Handles the initBounds operation.
	private void initBounds() {
		bounds = new Rectangle(xPos - width / 2, yPos, width, height);

	}

	// Handles the loadImgs operation.
	private void loadImgs(String assetName) {
		imgs = new BufferedImage[3];
		String[] states = { "normal", "hover", "pressed" };
		for (int i = 0; i < imgs.length; i++)
			imgs[i] = LoadSave.GetSpriteAtlas("menu/buttons/btn_" + assetName + "_" + states[i] + ".png");
	}

	// Handles the draw operation.
	public void draw(Graphics g) {
		g.drawImage(imgs[index], bounds.x, bounds.y, width, height, null);
	}

	// Handles the update operation.
	public void update() {
		index = 0;
		if (mouseOver)
			index = 1;
		if (mousePressed)
			index = 2;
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

	// Returns or checks getBounds.
	public Rectangle getBounds() {
		return bounds;
	}
 
	// Handles the applyGamestate operation.
	public void applyGamestate() {
		Gamestate.state = state;
	}

	// Handles the resetBools operation.
	public void resetBools() {
		mouseOver = false;
		mousePressed = false;
	}

}
