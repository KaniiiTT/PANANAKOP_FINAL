package objects;

import java.awt.geom.Rectangle2D;

import main.Game;

import static utilz.Constants.Projectiles.*;

/** A cannon projectile with direction, movement, and collision state. */
public class Projectile {
	private Rectangle2D.Float hitbox;
	private int dir;
	private boolean active = true;

	// Initializes this object.
	public Projectile(int x, int y, int dir) {
		int xOffset = (int) (-3 * Game.SCALE);
		int yOffset = (int) (5 * Game.SCALE);

		if (dir == 1)
			xOffset = (int) (29 * Game.SCALE);

		hitbox = new Rectangle2D.Float(x + xOffset, y + yOffset, CANNON_BALL_WIDTH, CANNON_BALL_HEIGHT);
		this.dir = dir;
	}

	// Handles the updatePos operation.
	public void updatePos() {
		hitbox.x += dir * SPEED;
	}

	// Handles the setPos operation.
	public void setPos(int x, int y) {
		hitbox.x = x;
		hitbox.y = y;
	}

	// Returns or checks getHitbox.
	public Rectangle2D.Float getHitbox() {
		return hitbox;
	}

	// Handles the setActive operation.
	public void setActive(boolean active) {
		this.active = active;
	}

	// Returns or checks isActive.
	public boolean isActive() {
		return active;
	}

	// Returns or checks getDirection.
	public int getDirection() {
		return dir;
	}

	// Handles the setDirection operation.
	public void setDirection(int direction) {
		if (direction != -1 && direction != 1)
			throw new IllegalArgumentException("Projectile direction must be -1 or 1.");
		dir = direction;
	}

}
