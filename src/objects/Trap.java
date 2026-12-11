package objects;

import java.awt.Graphics;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Optional;

import entities.Player;
import main.Game;
import static utilz.Constants.ObjectConstants.*;

public abstract class Trap extends GameObject {
	private static final int ANIMATION_SPEED = 8;

	private final Type type;
	private BufferedImage[] frames;
	private int frameTick;
	private boolean touchingPlayer;
	private boolean triggered;
	private boolean wasNearby;
	private boolean wasDangerousFrame;
	private int damageCooldown;
	private int triggerCooldown;

	// Initializes this object.
	protected Trap(int x, int y, int objType) {
		super(x, y, objType);
		type = Type.forObjectId(objType)
				.orElseThrow(() -> new IllegalArgumentException("Unknown trap type: " + objType));
		initHitbox(32, 32);
		hitbox.y -= Game.TILES_SIZE - (int) (8 * Game.SCALE);
	}

	/** Trap-specific timing and hit behavior is supplied by each concrete trap. */
	protected boolean isOneShot() { return false; }
	// Returns or checks isAlwaysActive.
	protected boolean isAlwaysActive() { return false; }
	// Returns or checks isDangerousFrame.
	protected boolean isDangerousFrame(int frame) { return false; }
	// Performs the retriggerWhileNearby operation.
	protected boolean retriggerWhileNearby() { return false; }
	// Performs the triggerCooldownTicks operation.
	protected int triggerCooldownTicks() { return 0; }
	// Performs the onDangerousFrameStarted operation.
	protected void onDangerousFrameStarted() { }

	// Handles the create operation.
	public static Trap create(int x, int y, int objType) {
		Type type = Type.forObjectId(objType)
				.orElseThrow(() -> new IllegalArgumentException("Unknown trap type: " + objType));
		switch (type) {
		case CRUMBLING_PLATFORM:
			return new CrumblingPlatformTrap(x, y);
		case VOLCANIC_FIRE_JET:
			return new VolcanicFireJetTrap(x, y);
		default:
			throw new IllegalArgumentException("Unsupported trap type: " + type);
		}
	}

	// Handles the setFrames operation.
	public void setFrames(BufferedImage[] frames) {
		if (frames == null || frames.length == 0)
			throw new IllegalArgumentException("Trap animation must contain at least one frame.");
		this.frames = Arrays.copyOf(frames, frames.length);
	}

	// Returns or checks getAnimationFrameCount.
	protected int getAnimationFrameCount() {
		return frames == null ? 0 : frames.length;
	}

	// Handles the update operation.
	public void update(Player player) {
		if (frames == null)
			throw new IllegalStateException("Trap animation has not been loaded: " + type.label);

		Rectangle2D.Float playerHitbox = player.getHitbox();
		Rectangle2D.Float activationArea = new Rectangle2D.Float(
				hitbox.x - Game.TILES_SIZE,
				hitbox.y - Game.TILES_SIZE,
				hitbox.width + Game.TILES_SIZE * 2,
				hitbox.height + Game.TILES_SIZE * 2);
		boolean nearby = activationArea.intersects(playerHitbox);
		if (damageCooldown > 0)
			damageCooldown--;
		if (triggerCooldown > 0)
			triggerCooldown--;

		// Rotating and swinging hazards are live continuously. Triggered hazards
		// play their animation only when a player approaches them.
		if (isAlwaysActive() || !isOneShot() && nearby || triggered) {
			frameTick++;
			if (frameTick >= ANIMATION_SPEED) {
				frameTick = 0;
				if (isOneShot() && aniIndex == frames.length - 1) {
					triggered = false;
					aniIndex = 0;
					triggerCooldown = triggerCooldownTicks();
				} else
					aniIndex = (aniIndex + 1) % frames.length;
			}
		} else {
			frameTick = 0;
			aniIndex = 0;
		}

		boolean touching = hitbox.intersects(playerHitbox);
		if (nearby && isOneShot() && !triggered && triggerCooldown == 0
				&& (!wasNearby || retriggerWhileNearby()))
			triggered = true;
		wasNearby = nearby;
		boolean dangerousFrame = isAlwaysActive() || isDangerousFrame(aniIndex);
		if (dangerousFrame && !wasDangerousFrame)
			onDangerousFrameStarted();
		wasDangerousFrame = dangerousFrame;
		if (touching && dangerousFrame && damageCooldown == 0) {
			player.changeHealth(-12);
			damageCooldown = isAlwaysActive() ? 20 : 30;
		}
		touchingPlayer = touching;
	}

	// Handles the draw operation.
	public void draw(Graphics g, int xLvlOffset) {
		if (frames == null)
			throw new IllegalStateException("Trap animation has not been loaded: " + type.label);

		int drawWidth = (int) (type.frameWidth * Game.SCALE);
		int drawHeight = (int) (type.frameHeight * Game.SCALE);
		int drawX = x + (Game.TILES_SIZE - drawWidth) / 2 - xLvlOffset;
		int drawY = y + Game.TILES_SIZE - drawHeight;
		g.drawImage(frames[aniIndex], drawX, drawY, drawWidth, drawHeight, null);
	}

	@Override
	// Handles the reset operation.
	public void reset() {
		super.reset();
		frameTick = 0;
		touchingPlayer = false;
		triggered = false;
		wasNearby = false;
		wasDangerousFrame = false;
		damageCooldown = 0;
		triggerCooldown = 0;
	}

	// Returns or checks getTypes.
	public static Type[] getTypes() {
		return Type.values();
	}

	// Returns or checks getType.
	public static Optional<Type> getType(int objectId) {
		return Type.forObjectId(objectId);
	}

	// Performs the sliceFrames operation.
	public static BufferedImage[] sliceFrames(BufferedImage strip, Type type) {
		if (strip.getHeight() != type.frameHeight || strip.getWidth() % type.frameWidth != 0)
			throw new IllegalArgumentException("Unexpected sprite-strip dimensions for " + type.label
					+ ": " + strip.getWidth() + "x" + strip.getHeight());

		int frameCount = strip.getWidth() / type.frameWidth;
		BufferedImage[] result = new BufferedImage[frameCount];
		for (int i = 0; i < frameCount; i++)
			result[i] = strip.getSubimage(i * type.frameWidth, 0, type.frameWidth, type.frameHeight);
		return result;
	}

	public enum Type {
		CRUMBLING_PLATFORM(TRAP_CRUMBLING_PLATFORM, "Crumbling platform", "crumbling_platform_strip.png", 40, 28, true, false, frames()),
		VOLCANIC_FIRE_JET(TRAP_VOLCANIC_FIRE_JET, "Volcanic fire jet", "volcanic_fire_jet_strip.png", 32, 112, false, false, frames(4, 5, 6, 7, 8));

		public final int objectId;
		public final String label;
		public final String stripFile;
		public final int frameWidth;
		public final int frameHeight;
		public final boolean oneShot;
		public final boolean alwaysActive;
		public final boolean[] damageFrames;
		private static final Type[] TYPES = values();

		// Initializes this object.
		Type(int objectId, String label, String stripFile, int frameWidth, int frameHeight) {
			this(objectId, label, stripFile, frameWidth, frameHeight, false, false, frames());
		}

		Type(int objectId, String label, String stripFile, int frameWidth, int frameHeight,
				boolean oneShot, boolean alwaysActive, boolean[] damageFrames) {
			this.objectId = objectId;
			this.label = label;
			this.stripFile = stripFile;
			this.frameWidth = frameWidth;
			this.frameHeight = frameHeight;
			this.oneShot = oneShot;
			this.alwaysActive = alwaysActive;
			this.damageFrames = damageFrames;
		}

		// Performs the frames operation.
		private static boolean[] frames(int... indices) {
			boolean[] result = new boolean[12];
			for (int index : indices)
				result[index] = true;
			return result;
		}

		// Performs the forObjectId operation.
		private static Optional<Type> forObjectId(int objectId) {
			for (Type type : TYPES)
				if (type.objectId == objectId)
					return Optional.of(type);
			return Optional.empty();
		}
	}
}
