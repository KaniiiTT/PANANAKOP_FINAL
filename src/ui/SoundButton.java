package ui;

import java.awt.Graphics;
import java.awt.image.BufferedImage;

import utilz.LoadSave;
import static utilz.Constants.UI.PauseButtons.*;

/** Pause-menu button that toggles a sound bus between muted and unmuted. */
public class SoundButton extends PauseButton {

	private BufferedImage[][] soundImgs;
	private boolean mouseOver, mousePressed;
	private boolean muted;
	private int rowIndex, colIndex;

	// Initializes this object.
	public SoundButton(int x, int y, int width, int height) {
		super(x, y, width, height);

		loadSoundImgs();
	}

	// Handles the loadSoundImgs operation.
	private void loadSoundImgs() {
		BufferedImage temp = LoadSave.GetSpriteAtlas(LoadSave.SOUND_BUTTONS);
		soundImgs = new BufferedImage[2][3];
		for (int j = 0; j < soundImgs.length; j++)
			for (int i = 0; i < soundImgs[j].length; i++)
				soundImgs[j][i] = temp.getSubimage(i * SOUND_SIZE_DEFAULT, j * SOUND_SIZE_DEFAULT, SOUND_SIZE_DEFAULT, SOUND_SIZE_DEFAULT);
	}

	// Handles the update operation.
	public void update() {
		if (muted)
			rowIndex = 1;
		else
			rowIndex = 0;

		colIndex = 0;
		if (mouseOver)
			colIndex = 1;
		if (mousePressed)
			colIndex = 2;

	}

	// Handles the resetBools operation.
	public void resetBools() {
		mouseOver = false;
		mousePressed = false;
	}

	// Handles the draw operation.
	public void draw(Graphics g) {
		g.drawImage(soundImgs[rowIndex][colIndex], x, y, width, height, null);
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

	// Returns or checks isMuted.
	public boolean isMuted() {
		return muted;
	}

	// Handles the setMuted operation.
	public void setMuted(boolean muted) {
		this.muted = muted;
	}

}
