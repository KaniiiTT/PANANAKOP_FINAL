package effects;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/** Coordinates hit-stop, screen flash, and camera shake effects after impacts. */
public class HitEffects {
	private static HitEffects activeInstance;
	private static final float HIT_STOP_SECONDS = 0.06f;
	private static final float HEAVY_HIT_STOP_SECONDS = 0.09f;
	private static final float FLASH_SECONDS = 0.1f;
	private static final float SHAKE_SECONDS = 0.1f;
	private static final float HEAVY_SHAKE_SECONDS = 0.15f;
	private static final int SHAKE_STRENGTH = 5;
	private static final int HEAVY_SHAKE_STRENGTH = 7;

	private final Random random = new Random();
	private boolean hitEffectsEnabled = true;
	private float hitStopTimer;
	private float shakeTimer;
	private int shakeX, shakeY;

	// Initializes this object.
	public HitEffects() {
		activeInstance = this;
	}

	// Performs the triggerAttackShake operation.
	public static void triggerAttackShake() {
		if (activeInstance == null || !activeInstance.hitEffectsEnabled)
			return;
		activeInstance.shakeTimer = Math.max(activeInstance.shakeTimer, SHAKE_SECONDS);
		activeInstance.shakeX = activeInstance.random.nextInt(SHAKE_STRENGTH * 2 + 1) - SHAKE_STRENGTH;
		activeInstance.shakeY = activeInstance.random.nextInt(SHAKE_STRENGTH * 2 + 1) - SHAKE_STRENGTH;
	}

	// Performs the trigger operation.
	public void trigger(boolean heavy) {
		if (!hitEffectsEnabled)
			return;
		hitStopTimer = Math.max(hitStopTimer, heavy ? HEAVY_HIT_STOP_SECONDS : HIT_STOP_SECONDS);
		shakeTimer = Math.max(shakeTimer, heavy ? HEAVY_SHAKE_SECONDS : SHAKE_SECONDS);
		int strength = heavy ? HEAVY_SHAKE_STRENGTH : SHAKE_STRENGTH;
		shakeX = random.nextInt(strength * 2 + 1) - strength;
		shakeY = random.nextInt(strength * 2 + 1) - strength;
	}

	// Handles the update operation.
	public void update(float dt) {
		hitStopTimer = Math.max(0, hitStopTimer - dt);
		shakeTimer = Math.max(0, shakeTimer - dt);
	}

	// Returns or checks isFrozen.
	public boolean isFrozen() {
		return hitEffectsEnabled && hitStopTimer > 0;
	}

	// Handles the applyShake operation.
	public void applyShake(Graphics2D g) {
		if (hitEffectsEnabled && shakeTimer > 0)
			g.translate(shakeX, shakeY);
	}

	// Handles the removeShake operation.
	public void removeShake(Graphics2D g) {
		if (hitEffectsEnabled && shakeTimer > 0)
			g.translate(-shakeX, -shakeY);
	}

	// Performs the whiteSilhouette operation.
	public static BufferedImage whiteSilhouette(BufferedImage src) {
		BufferedImage copy = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < src.getHeight(); y++)
			for (int x = 0; x < src.getWidth(); x++) {
				int alpha = src.getRGB(x, y) >>> 24;
				copy.setRGB(x, y, alpha << 24 | 0x00FFFFFF);
			}
		return copy;
	}

	// Performs the flashSeconds operation.
	public float flashSeconds() {
		return FLASH_SECONDS;
	}
}
