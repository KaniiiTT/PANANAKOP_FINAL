package objects;

import main.Game;

/** Stationary cannon object that animates and can fire projectiles. */
public class Cannon extends GameObject {

	private int tileY;

	// Initializes this object.
	public Cannon(int x, int y, int objType) {
		super(x, y, objType);
		tileY = y / Game.TILES_SIZE;
		initHitbox(40, 26);
		hitbox.x -= (int) (4 * Game.SCALE);
		hitbox.y += (int) (6 * Game.SCALE);
	}

	// Handles the update operation.
	public void update() {
		if (doAnimation)
			updateAnimationTick();
	}

	// Returns or checks getTileY.
	public int getTileY() {
		return tileY;
	}

}
