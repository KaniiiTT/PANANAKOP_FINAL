package entities;

import static utilz.Constants.Directions.*;
import static utilz.Constants.EnemyConstants.*;
import static utilz.HelpMethods.*;

import java.awt.geom.Rectangle2D;

import main.Game;
import audio.EnemySound;
import utilz.SoundManager;

/** A stationary monkey that leaps at the player when he enters its sight range. */
public class Monkey extends Enemy {
	static final int CELL = 64;
	private static final int SIGHT_RANGE = 300;
	private static final int VERTICAL_TOLERANCE = 64;
	private static final int MAX_HEALTH = 10;
	private static final int ATTACK_DAMAGE = 15;
	private static final int ATTACK_COOLDOWN_TICKS = 300;
	private static final int IDLE_FRAME_TICKS = 24; // 120 ms at 200 updates/second
	private static final int ATTACK_FRAME_TICKS = 16; // 80 ms at 200 updates/second
	private static final int DEATH_FRAME_TICKS = 20; // 100 ms at 200 updates/second
	private static final float JUMP_SPEED = -1.25f * Game.SCALE;
	private static final float LEAP_SPEED = 2.5f * Game.SCALE;
	private static final float MAX_LEAP_SPEED = 5f * Game.SCALE;
	private static final float GRAVITY = 0.04f * Game.SCALE;
	private static final float MAX_FALL_SPEED = 4f * Game.SCALE;

	private int attackDirection;
	private boolean leaping;
	private boolean attackSoundPlayed;
	private float leapSpeed = LEAP_SPEED;

	// Initializes this object.
	public Monkey(float x, float y) {
		super(x, y, CELL, CELL, MONKEY);
		maxHealth = MAX_HEALTH;
		currentHealth = maxHealth;
		// Must be shorter than one tile, or GetEntityYPosUnderRoofOrAboveFloor snaps a tile too high.
		initHitbox(40, 30);
		attackBox = new Rectangle2D.Float(x, y, 42 * Game.SCALE, 28 * Game.SCALE);
	}

	// Handles the update operation.
	public void update(int[][] lvlData, Player player) {
		updateAttackCooldown();
		if (firstUpdate) {
			tileY = (int) (hitbox.y / Game.TILES_SIZE);
			firstUpdateCheck(lvlData);
		}
		if (state == DEAD) {
			if (inAir)
				fall(lvlData);
			else
				updateAnimationTick();
			return;
		}
		updateAttackBox();
		if (state == ATTACK)
			updateAttack(lvlData, player);
		else {
			if (!inAir && !IsEntityOnFloor(hitbox, lvlData))
				inAir = true;
			if (inAir)
				fall(lvlData);
			else if (state == IDLE) {
				turnTowardsPlayer(player);
				if (canSeeMonkey(lvlData, player) && canAttack())
					startAttack(player);
			}
		}

		updateAnimationTick();
		updateAttackBox();
	}

	/** The monkey's own gravity, so it does not depend on the base class's updateInAir. */
	private void fall(int[][] lvlData) {
		if (CanMoveHere(hitbox.x, hitbox.y + airSpeed, hitbox.width, hitbox.height, lvlData)) {
			hitbox.y += airSpeed;
			airSpeed = Math.min(airSpeed + GRAVITY, MAX_FALL_SPEED);
		} else {
			hitbox.y = GetEntityYPosUnderRoofOrAboveFloor(hitbox, airSpeed);
			airSpeed = 0;
			inAir = false;
		}
		tileY = (int) (hitbox.y / Game.TILES_SIZE);
	}

	// Returns or checks canSeeMonkey.
	private boolean canSeeMonkey(int[][] lvlData, Player player) {
		float dx = Math.abs(centerX(player.getHitbox()) - centerX(hitbox));
		float dy = Math.abs(player.getHitbox().y - hitbox.y);
		return dx <= SIGHT_RANGE * Game.SCALE && dy <= VERTICAL_TOLERANCE * Game.SCALE
				&& IsAllTilesClear(Math.min((int) (hitbox.x / Game.TILES_SIZE),
						(int) (player.getHitbox().x / Game.TILES_SIZE)),
						Math.max((int) (hitbox.x / Game.TILES_SIZE),
								(int) (player.getHitbox().x / Game.TILES_SIZE)), tileY, lvlData);
	}

	// Handles the startAttack operation.
	private void startAttack(Player player) {
		float playerCenterX = player.getHitbox().x + player.getHitbox().width / 2f;
		float monkeyCenterX = hitbox.x + hitbox.width / 2f;
		attackDirection = playerCenterX >= monkeyCenterX ? RIGHT : LEFT;
		walkDir = attackDirection;
		leaping = false;
		float distance = Math.abs(playerCenterX - monkeyCenterX);
		leapSpeed = Math.min(MAX_LEAP_SPEED, Math.max(LEAP_SPEED, distance / (2f * ATTACK_FRAME_TICKS)));
		newState(ATTACK);
		attackChecked = false;
		attackSoundPlayed = false;
		attackCooldown = ATTACK_COOLDOWN_TICKS;
	}

	// Handles the updateAttack operation.
	private void updateAttack(int[][] lvlData, Player player) {
		if (aniIndex >= 3) {
			if (!attackSoundPlayed) {
				attackSoundPlayed = true;
				SoundManager.enemySound(EnemySound.MONKEY_ATTACK);
			}
			if (aniIndex <= 4) {
				if (!leaping) {
					leaping = true;
					inAir = true;
					airSpeed = JUMP_SPEED;
				}
				moveLeap(lvlData);
			}
			if (inAir)
				fall(lvlData); // keep falling until the real floor
		}
		if (!attackChecked) {
			updateAttackBox();
			checkPlayerHit(attackBox, player);
		}
	}

	// Handles the moveLeap operation.
	private void moveLeap(int[][] lvlData) {
		float dx = attackDirection == LEFT ? -leapSpeed : leapSpeed;
		if (CanMoveHere(hitbox.x + dx, hitbox.y, hitbox.width, hitbox.height, lvlData))
			hitbox.x += dx;
	}

	// Handles the updateAttackBox operation.
	private void updateAttackBox() {
		attackBox.width = 42 * Game.SCALE;
		attackBox.height = 28 * Game.SCALE;
		int direction = state == ATTACK ? attackDirection : walkDir;
		attackBox.x = direction == RIGHT ? hitbox.x + hitbox.width : hitbox.x - attackBox.width;
		attackBox.y = hitbox.y + 2 * Game.SCALE;
	}

	@Override
	// Performs the hurt operation.
	public void hurt(int amount) {
		if (!active || state == DEAD)
			return;
		super.hurt(amount);
		if (state == DEAD) {
			attackChecked = true;
			leaping = false;
			attackCooldown = 0;
		}
	}

	@Override
	// Handles the checkPlayerHit operation.
	protected void checkPlayerHit(Rectangle2D.Float attackBox, Player player) {
		if (attackBox.intersects(player.hitbox) || hitbox.intersects(player.hitbox)) {
			if (player.isBlocking()) {
				float monkeyCenterX = hitbox.x + hitbox.width / 2;
				if (player.isFacingSource(monkeyCenterX)) {
					parry();
					player.onGuardHit(true);
				} else
					player.onGuardHit(false);
			} else
				player.changeHealth(-ATTACK_DAMAGE);
			attackChecked = true; // only used up on a hit, so a miss is checked again next tick
		}
	}

	@Override
	// Returns or checks getAnimationSpeed.
	protected int getAnimationSpeed() {
		if (state == DEAD)
			return DEATH_FRAME_TICKS;
		return state == ATTACK ? ATTACK_FRAME_TICKS : IDLE_FRAME_TICKS;
	}

	@Override
	// Handles the updateAnimationTick operation.
	protected void updateAnimationTick() {
		if (state == DEAD) {
			if (aniIndex < 8) {
				aniTick++;
				if (aniTick >= DEATH_FRAME_TICKS) {
					aniTick = 0;
					aniIndex++;
				}
			} else
				active = false;
			return;
		}
		int previousState = state;
		super.updateAnimationTick();
		if (previousState == ATTACK && state == IDLE)
			leaping = false; // inAir is left alone, so it keeps falling if it is still in the air
	}

	@Override
	// Handles the resetEnemy operation.
	public void resetEnemy() {
		super.resetEnemy();
		attackDirection = LEFT;
		leaping = false;
		leapSpeed = LEAP_SPEED;
		attackChecked = false;
		attackSoundPlayed = false;
	}

	// Performs the centerX operation.
	private static float centerX(Rectangle2D.Float box) {
		return box.x + box.width / 2f;
	}

}
