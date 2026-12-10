package entities;

/** Shared boss abstraction: boss identity and the hit entry point are polymorphic. */
public abstract class Boss extends Enemy {
	protected Boss(float x, float y, int width, int height, int enemyType) {
		super(x, y, width, height, enemyType);
	}

	public final boolean isBoss() {
		return true;
	}

	public abstract String getBossName();

	/** EnemyManager can call every enemy through one method; special bosses override it. */
	@Override
	public void receiveHit(int amount, int direction) {
		hurt(amount);
	}
}
