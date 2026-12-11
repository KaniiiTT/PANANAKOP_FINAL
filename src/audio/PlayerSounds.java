package audio;

import java.util.EnumMap;
import java.util.Map;

/**
 * Plays {@link PlayerSound}s through the {@link AudioEngine}'s SFX bus, so the SFX mute button and the volume
 * slider apply to them. It adds the two rules every player sound needs:
 * <ul>
 * <li>a per-sound cooldown, so an event that fires on consecutive frames still makes one sound;</li>
 * <li>exclusive groups, so a new sound of a group cuts the previous one instead of stacking on it.</li>
 * </ul>
 * It never blocks: a sound that is not decoded yet is skipped (and loaded for next time), and every sound is
 * preloaded at start-up. Nothing here depends on the music or the area the player is in.
 */
public final class PlayerSounds {
	private static final float GROUP_CUT_SECONDS = 0.04f;
	private static final float STOP_SECONDS = 0.05f;

	private final AudioEngine engine;
	private final java.util.function.LongSupplier nanoClock;
	private final Map<PlayerSound, Long> lastPlayedNanos = new EnumMap<>(PlayerSound.class);
	private final Map<PlayerSound.Group, SfxHandle> groupVoice = new EnumMap<>(PlayerSound.Group.class);
	private final Map<PlayerSound, SfxHandle> handles = new EnumMap<>(PlayerSound.class);
	/** Female-only voice variation counters. */
	private int femaleHurtVariant;
	private int femaleHealVariant;
	private int femaleJumpVariant;

	// Initializes this object.
	public PlayerSounds(AudioEngine engine) {
		this(engine, System::nanoTime);
	}

	/** The clock is injectable so cooldowns can be tested without waiting in real time. */
	public PlayerSounds(AudioEngine engine, java.util.function.LongSupplier nanoClock) {
		this.engine = engine;
		this.nanoClock = nanoClock;
		String[] ids = new String[PlayerSound.values().length * 2 + 5];
		for (PlayerSound s : PlayerSound.values()) {
			ids[s.ordinal() * 2] = s.id();
			ids[s.ordinal() * 2 + 1] = s.id(true);
		}
		ids[ids.length - 5] = "player_female_hurt2";
		ids[ids.length - 4] = "player_female_hurt3";
		ids[ids.length - 3] = "player_female_heal2";
		ids[ids.length - 2] = "player_female_heal3";
		ids[ids.length - 1] = "player_female_jump3";
		// Player actions must be sample-accurate from the first input, so do not allow the initial attack/jump
		// to race the asynchronous decoder.
		engine.preloadAndWait(ids);
	}

	/** Plays the sound now. Returns false if it was skipped (cooldown, not loaded, no free voice). */
	public synchronized boolean play(PlayerSound sound) {
		return play(sound, false);
	}

	// Handles the play operation.
	public synchronized boolean play(PlayerSound sound, boolean female) {
		long now = nanoClock.getAsLong();
		Long last = lastPlayedNanos.get(sound);
		if (last != null && now - last < sound.cooldownMs() * 1_000_000L)
			return false;

		SfxHandle previous = groupVoice.get(sound.group());
		if (previous != null)
			engine.stopSfx(previous, GROUP_CUT_SECONDS);

		String soundId = sound.id(female);
		if (female) {
			if (sound == PlayerSound.HURT) {
				soundId = switch (femaleHurtVariant) {
					case 1 -> "player_female_hurt2";
					case 2 -> "player_female_hurt3";
					default -> sound.id(true);
				};
			} else if (sound == PlayerSound.HEAL) {
				soundId = switch (femaleHealVariant) {
					case 1 -> "player_female_heal2";
					case 2 -> "player_female_heal3";
					default -> sound.id(true);
				};
			} else if (sound == PlayerSound.JUMP && femaleJumpVariant == 1) {
				soundId = "player_female_jump3";
			}
		}
		SfxHandle started = engine.playSfx(soundId, 1f);
		if (started == null)
			return false;
		if (female && sound == PlayerSound.HURT)
			femaleHurtVariant = (femaleHurtVariant + 1) % 3;
		if (female && sound == PlayerSound.HEAL)
			femaleHealVariant = (femaleHealVariant + 1) % 3;
		if (female && sound == PlayerSound.JUMP)
			femaleJumpVariant = (femaleJumpVariant + 1) % 2;
		lastPlayedNanos.put(sound, now);
		groupVoice.put(sound.group(), started);
		handles.put(sound, started);
		return true;
	}

	/** Stops a sound that is still playing (e.g. the special-attack charge when the attack is interrupted). */
	public synchronized void stop(PlayerSound sound) {
		SfxHandle h = handles.remove(sound);
		if (h != null)
			engine.stopSfx(h, STOP_SECONDS);
	}

	// Returns or checks isPlaying.
	public synchronized boolean isPlaying(PlayerSound sound) {
		SfxHandle h = handles.get(sound);
		return h != null && engine.isSfxPlaying(h);
	}
}
