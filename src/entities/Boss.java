package entities;

/** Shared boss abstraction: boss identity and the hit entry point are polymorphic. */
public abstract class Boss extends Enemy {
	// Initializes this object.
	protected Boss(float x, float y, int width, int height, int enemyType) {
		super(x, y, width, height, enemyType);
	}

	// Returns or checks isBoss.
	public final boolean isBoss() {
		return true;
	}

	// Returns or checks getBossName.
	public abstract String getBossName();

	/** EnemyManager can call every enemy through one method; special bosses override it. */
	@Override
	// Performs the receiveHit operation.
	public void receiveHit(int amount, int direction) {
		hurt(amount);
	}
}
