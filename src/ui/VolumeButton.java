package ui;

import java.awt.Graphics;
import java.awt.image.BufferedImage;

import utilz.LoadSave;
import utilz.SoundManager;
import static utilz.Constants.UI.VolumeButtons.*;

/** Pause-menu slider that converts horizontal mouse position into volume. */
public class VolumeButton extends PauseButton {

	private BufferedImage[] imgs;
	private BufferedImage slider;
	private int index = 0;
	private boolean mouseOver, mousePressed;
	private int buttonX, minX, maxX;

	// Initializes this object.
	public VolumeButton(int x, int y, int width, int height) {
		super(x + width / 2, y, VOLUME_WIDTH, height);
		bounds.x -= VOLUME_WIDTH / 2;
		buttonX = x + width / 2;
		this.x = x;
		this.width = width;
		minX = x + VOLUME_WIDTH / 2;
		maxX = x + width - VOLUME_WIDTH / 2;
		loadImgs();
		setVolume(SoundManager.getVolume());
	}

	// Handles the loadImgs operation.
	private void loadImgs() {
		BufferedImage temp = LoadSave.GetSpriteAtlas(LoadSave.VOLUME_BUTTONS);
		imgs = new BufferedImage[3];
		for (int i = 0; i < imgs.length; i++)
			imgs[i] = temp.getSubimage(i * VOLUME_DEFAULT_WIDTH, 0, VOLUME_DEFAULT_WIDTH, VOLUME_DEFAULT_HEIGHT);

		slider = temp.getSubimage(3 * VOLUME_DEFAULT_WIDTH, 0, SLIDER_DEFAULT_WIDTH, VOLUME_DEFAULT_HEIGHT);
		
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

		g.drawImage(slider, x, y, width, height, null);
		g.drawImage(imgs[index], buttonX - VOLUME_WIDTH / 2, y, VOLUME_WIDTH, height, null);

	}

	// Performs the changeX operation.
	public void changeX(int x) {
		if (x < minX)
			buttonX = minX;
		else if (x > maxX)
			buttonX = maxX;
		else
			buttonX = x;

		bounds.x = buttonX - VOLUME_WIDTH / 2;
		SoundManager.setVolume((buttonX - minX) / (float) (maxX - minX));

	}

	// Handles the setVolume operation.
	public void setVolume(float volume) {
		buttonX = minX + Math.round(Math.max(0f, Math.min(1f, volume)) * (maxX - minX));
		bounds.x = buttonX - VOLUME_WIDTH / 2;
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
