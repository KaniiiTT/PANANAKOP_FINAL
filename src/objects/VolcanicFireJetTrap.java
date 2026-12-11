package objects;

import static utilz.Constants.ObjectConstants.TRAP_VOLCANIC_FIRE_JET;

import audio.EnemySound;
import utilz.SoundManager;

/** Periodic trap that damages nearby entities during its dangerous animation frames. */
public class VolcanicFireJetTrap extends Trap {
	private static final int FIRE_COOLDOWN_TICKS = 140;

	// Initializes this object.
	public VolcanicFireJetTrap(int x, int y) {
		super(x, y, TRAP_VOLCANIC_FIRE_JET);
	}

	@Override protected boolean isOneShot() { return true; }
	@Override protected boolean retriggerWhileNearby() { return true; }
	@Override protected int triggerCooldownTicks() { return FIRE_COOLDOWN_TICKS; }
	@Override protected boolean isDangerousFrame(int frame) { return frame >= 4 && frame <= 8; }
	@Override protected void onDangerousFrameStarted() {
		SoundManager.enemySound(EnemySound.VOLCANIC_FIRE_JET);
	}
}
