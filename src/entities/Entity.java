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

	public Entity(float x, float y, int width, int height) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
	}

	protected void drawAttackBox(Graphics g, int xLvlOffset) {
		// Draw the attack rectangle after applying the camera's horizontal offset.
		g.setColor(Color.red);
		g.drawRect((int) (attackBox.x - xLvlOffset), (int) attackBox.y, (int) attackBox.width, (int) attackBox.height);
	}

	protected void drawHitbox(Graphics g, int xLvlOffset) {
		// For debugging the hitbox
		g.setColor(Color.PINK);
		g.drawRect((int) hitbox.x - xLvlOffset, (int) hitbox.y, (int) hitbox.width, (int) hitbox.height);
	}

	protected void initHitbox(int width, int height) {
		// Convert the logical hitbox dimensions into the current display scale.
		hitbox = new Rectangle2D.Float(x, y, (int) (width * Game.SCALE), (int) (height * Game.SCALE));
	}

	public Rectangle2D.Float getHitbox() {
		return hitbox;
	}

	public float getFlashTimer() {
		return flashTimer;
	}

	public void setFlashTimer(float seconds) {
		flashTimer = Math.max(flashTimer, seconds);
	}

	public void updateFlash(float dt) {
		// Reduce the damage flash timer while preventing it from becoming negative.
		flashTimer = Math.max(0, flashTimer - dt);
	}

	public int getState() {
		return state;
	}

	public int getAniIndex() {
		return aniIndex;
	}

	public int getHealth() { return currentHealth; }

	public int getMaxHealth() { return maxHealth; }

}
