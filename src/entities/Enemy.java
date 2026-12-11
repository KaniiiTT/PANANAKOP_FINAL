package entities;

import static utilz.Constants.EnemyConstants.*;
import static utilz.HelpMethods.*;

import java.awt.geom.Rectangle2D;

import static utilz.Constants.Directions.*;
import static utilz.Constants.*;

import main.Game;

/** Shared movement, collision, health, and attack behavior for all enemies. */
public abstract class Enemy extends Entity {
	protected int enemyType;
	protected boolean firstUpdate = true;
	protected int walkDir = LEFT;
	protected int tileY;
	protected float attackDistance = Game.TILES_SIZE;
	protected boolean active = true;
	protected boolean attackChecked;
	protected int attackCooldown;

	// Initializes this object.
	public Enemy(float x, float y, int width, int height, int enemyType) {
		super(x, y, width, height);
		this.enemyType = enemyType;

		maxHealth = GetMaxHealth(enemyType);
		currentHealth = maxHealth;
		walkSpeed = Game.SCALE * 0.35f;
	}

	// Performs the firstUpdateCheck operation.
	protected void firstUpdateCheck(int[][] lvlData) {
		if (!IsEntityOnFloor(hitbox, lvlData))
			inAir = true;
		else
			tileY = (int) (hitbox.y / Game.TILES_SIZE);
		firstUpdate = false;
	}

	// Handles the updateInAir operation.
	protected void updateInAir(int[][] lvlData) {
		if (CanMoveHere(hitbox.x, hitbox.y + airSpeed, hitbox.width, hitbox.height, lvlData)) {
			hitbox.y += airSpeed;
			airSpeed += GRAVITY;
		} else {
			inAir = false;
			hitbox.y = GetEntityYPosUnderRoofOrAboveFloor(hitbox, airSpeed);
			tileY = (int) (hitbox.y / Game.TILES_SIZE);
		}
	}

	// Handles the move operation.
	protected void move(int[][] lvlData) {
		float xSpeed = 0;

		if (walkDir == LEFT)
			xSpeed = -walkSpeed;
		else
			xSpeed = walkSpeed;

		if (CanMoveHere(hitbox.x + xSpeed, hitbox.y, hitbox.width, hitbox.height, lvlData))
			if (IsFloor(hitbox, xSpeed, lvlData)) {
				hitbox.x += xSpeed;
				return;
			}

		changeWalkDir();
	}

	// Performs the turnTowardsPlayer operation.
	protected void turnTowardsPlayer(Player player) {
		if (player.hitbox.x > hitbox.x)
			walkDir = RIGHT;
		else
			walkDir = LEFT;
	}

	// Returns or checks canSeePlayer.
	protected boolean canSeePlayer(int[][] lvlData, Player player) {
		int playerTileY = (int) (player.getHitbox().y / Game.TILES_SIZE);
		if (playerTileY == tileY)
			if (isPlayerInRange(player)) {
				if (IsSightClear(lvlData, hitbox, player.hitbox, tileY))
					return true;
			}

		return false;
	}

	// Returns or checks isPlayerInRange.
	protected boolean isPlayerInRange(Player player) {
		int absValue = (int) Math.abs(player.hitbox.x - hitbox.x);
		return absValue <= attackDistance * 5;
	}

	// Returns or checks isPlayerCloseForAttack.
	protected boolean isPlayerCloseForAttack(Player player) {
		int absValue = (int) Math.abs(player.hitbox.x - hitbox.x);
		return absValue <= attackDistance;
	}

	// Handles the updateAttackCooldown operation.
	protected void updateAttackCooldown() {
		if (attackCooldown > 0)
			attackCooldown--;
	}

	// Returns or checks canAttack.
	protected boolean canAttack() {
		return attackCooldown == 0;
	}

	// Handles the startAttackCooldown operation.
	protected void startAttackCooldown() {
		attackCooldown = ENEMY_ATTACK_COOLDOWN_TICKS;
	}

	// Performs the newState operation.
	protected void newState(int enemyState) {
		this.state = enemyState;
		aniTick = 0;
		aniIndex = 0;
	}

	// Performs the hurt operation.
	public void hurt(int amount) {
		if (!active || state == DEAD)
			return;
		currentHealth -= amount;
		if (currentHealth <= 0)
			newState(DEAD);
		else
			newState(HIT);
	}

	// Performs the receiveHit operation.
	public void receiveHit(int amount, int direction) {
		hurt(amount);
	}

	// Handles the applyKnockback operation.
	public void applyKnockback(int amount, int direction) {
		if (amount != 0)
			hitbox.x += amount * Game.SCALE * direction;
	}

	// Handles the checkPlayerHit operation.
	protected void checkPlayerHit(Rectangle2D.Float attackBox, Player player) {
		if (attackBox.intersects(player.hitbox)) {
			if (player.isBlocking()) {
				float enemyCenterX = hitbox.x + hitbox.width / 2;
				if (player.isFacingSource(enemyCenterX)) {
					parry();
					player.onGuardHit(true);
				} else
					player.onGuardHit(false);
			} else
				player.changeHealth(-GetEnemyDmg(enemyType));
		}
		attackChecked = true;

	}

	// Performs the parry operation.
	public void parry() {
		if (active && state != DEAD)
			newState(HIT);
	}

	// Handles the updateAnimationTick operation.
	protected void updateAnimationTick() {
		aniTick++;
		if (aniTick >= getAnimationSpeed()) {
			aniTick = 0;
			aniIndex++;
			if (aniIndex >= GetSpriteAmount(enemyType, state)) {
				aniIndex = 0;

				switch (state) {
				case ATTACK, HIT -> state = IDLE;
				case DEAD -> active = false;
				}
			}
		}
	}

	// Returns or checks getAnimationSpeed.
	protected int getAnimationSpeed() {
		return ANI_SPEED;
	}

	// Performs the changeWalkDir operation.
	protected void changeWalkDir() {
		if (walkDir == LEFT)
			walkDir = RIGHT;
		else
			walkDir = LEFT;
	}

	// Handles the resetEnemy operation.
	public void resetEnemy() {
		hitbox.x = x;
		hitbox.y = y;
		firstUpdate = true;
		currentHealth = maxHealth;
		newState(IDLE);
		active = true;
		airSpeed = 0;
		attackCooldown = 0;
	}


	// Returns or checks isActive.
	public boolean isActive() {
		return active;
	}

}
