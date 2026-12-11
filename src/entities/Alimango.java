package entities;

import static utilz.Constants.EnemyConstants.*;
import java.awt.geom.Rectangle2D;
import static utilz.Constants.Directions.*;
import main.Game;

/** Enemy that attacks the player with a short-range crab claw hitbox. */
public class Alimango extends Enemy {
	private int attackBoxOffsetX;

	// Initializes this object.
	public Alimango(float x, float y) {
		super(x, y, CRABBY_WIDTH, CRABBY_HEIGHT, CRABBY);
		initHitbox(22, 19);
		initAttackBox();
	}

	// Handles the initAttackBox operation.
	private void initAttackBox() {
		attackBox = new Rectangle2D.Float(x, y, (int) (82 * Game.SCALE), (int) (19 * Game.SCALE));
		attackBoxOffsetX = (int) (Game.SCALE * 30);
	}

	// Handles the update operation.
	public void update(int[][] lvlData, Player player) {
		updateAttackCooldown();
		updateBehavior(lvlData, player);
		updateAnimationTick();
		updateAttackBox();
	}

	// Handles the updateAttackBox operation.
	private void updateAttackBox() {
		attackBox.x = hitbox.x - attackBoxOffsetX;
		attackBox.y = hitbox.y;
	}

	// Handles the updateBehavior operation.
	private void updateBehavior(int[][] lvlData, Player player) {
		if (firstUpdate)
			firstUpdateCheck(lvlData);
		if (inAir)
			updateInAir(lvlData);
		else {
			switch (state) {
			case IDLE:
				newState(RUNNING);
				break;
			case RUNNING:
				if (canSeePlayer(lvlData, player)) {
					turnTowardsPlayer(player);
					if (isPlayerCloseForAttack(player) && canAttack()) {
						newState(ATTACK);
						startAttackCooldown();
					}
				}
				move(lvlData);
				break;
			case ATTACK:
				if (aniIndex == 0)
					attackChecked = false;
				if (aniIndex == 4 && !attackChecked)
					checkPlayerHit(attackBox, player);
				break;
			case HIT:
				break;
			}
		}
	}

	// Performs the flipX operation.
	public int flipX() {
		if (walkDir == RIGHT)
			return width;
		return 0;
	}

	// Performs the flipW operation.
	public int flipW() {
		if (walkDir == RIGHT)
			return -1;
		return 1;
	}
}
