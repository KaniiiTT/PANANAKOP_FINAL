package entities;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.geom.Rectangle2D;

import main.Game;

/** Base state and common operations for player and enemy entities. */
public abstract class Entity {

	protected float x, y;
	protected int width, height;
	protected Rectangle2D.Float hitbox;
	protected int aniTick, aniIndex;
	protected int state;
	protected float airSpeed;
	protected boolean inAir = false;
	protected int maxHealth;
	protected int currentHealth;
	protected float flashTimer;
	protected Rectangle2D.Float attackBox;
	protected float walkSpeed;

	// Initializes this object.
	public Entity(float x, float y, int width, int height) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
	}

	// Handles the drawAttackBox operation.
	protected void drawAttackBox(Graphics g, int xLvlOffset) {
		// Draw the attack rectangle after applying the camera's horizontal offset.
		g.setColor(Color.red);
		g.drawRect((int) (attackBox.x - xLvlOffset), (int) attackBox.y, (int) attackBox.width, (int) attackBox.height);
	}

	// Handles the drawHitbox operation.
	protected void drawHitbox(Graphics g, int xLvlOffset) {
		// For debugging the hitbox
		g.setColor(Color.PINK);
		g.drawRect((int) hitbox.x - xLvlOffset, (int) hitbox.y, (int) hitbox.width, (int) hitbox.height);
	}

	// Handles the initHitbox operation.
	protected void initHitbox(int width, int height) {
		// Convert the logical hitbox dimensions into the current display scale.
		hitbox = new Rectangle2D.Float(x, y, (int) (width * Game.SCALE), (int) (height * Game.SCALE));
	}

	// Returns or checks getHitbox.
	public Rectangle2D.Float getHitbox() {
		return hitbox;
	}

	// Returns or checks getFlashTimer.
	public float getFlashTimer() {
		return flashTimer;
	}

	// Handles the setFlashTimer operation.
	public void setFlashTimer(float seconds) {
		flashTimer = Math.max(flashTimer, seconds);
	}

	// Handles the updateFlash operation.
	public void updateFlash(float dt) {
		// Reduce the damage flash timer while preventing it from becoming negative.
		flashTimer = Math.max(0, flashTimer - dt);
	}

	// Returns or checks getState.
	public int getState() {
		return state;
	}

	// Returns or checks getAniIndex.
	public int getAniIndex() {
		return aniIndex;
	}

	// Returns or checks getHealth.
	public int getHealth() { return currentHealth; }

	// Returns or checks getMaxHealth.
	public int getMaxHealth() { return maxHealth; }

}
