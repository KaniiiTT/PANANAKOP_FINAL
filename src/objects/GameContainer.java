package objects;

import static utilz.Constants.ObjectConstants.*;

import main.Game;

/** Breakable or collectible container with an object-type-specific hitbox. */
public class GameContainer extends GameObject {

	// Initializes this object.
	public GameContainer(int x, int y, int objType) {
		super(x, y, objType);
		createHitbox();
	}

	// Handles the createHitbox operation.
	private void createHitbox() {
		if (objType == BOX) {
			initHitbox(25, 18);

			xDrawOffset = (int) (7 * Game.SCALE);
			yDrawOffset = (int) (12 * Game.SCALE);

		} else {
			initHitbox(23, 25);
			xDrawOffset = (int) (8 * Game.SCALE);
			yDrawOffset = (int) (5 * Game.SCALE);
		}

		hitbox.y += yDrawOffset + (int) (Game.SCALE * 2);
		hitbox.x += xDrawOffset / 2;
	}

	// Handles the update operation.
	public void update() {
		if (doAnimation)
			updateAnimationTick();
	}
}
