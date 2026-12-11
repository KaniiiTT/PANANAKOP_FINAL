package audio;

import java.util.EnumMap;
import java.util.Map;

/** Low-latency, preloaded sound effects for enemies and minibosses. */
public final class EnemySounds {
	private static final float GROUP_CUT_SECONDS = 0.04f;
	private final AudioEngine engine;
	private final java.util.function.LongSupplier nanoClock;
	private final Map<EnemySound, Long> lastPlayedNanos = new EnumMap<>(EnemySound.class);
	private final Map<EnemySound.Group, SfxHandle> groupVoice = new EnumMap<>(EnemySound.Group.class);

	// Initializes this object.
	public EnemySounds(AudioEngine engine) {
		this(engine, System::nanoTime);
	}

	// Initializes this object.
	public EnemySounds(AudioEngine engine, java.util.function.LongSupplier nanoClock) {
		this.engine = engine;
		this.nanoClock = nanoClock;
		String[] ids = new String[EnemySound.values().length];
		for (EnemySound sound : EnemySound.values())
			ids[sound.ordinal()] = sound.id();
		engine.preloadAndWait(ids);
	}

	// Handles the play operation.
	public synchronized boolean play(EnemySound sound) {
		long now = nanoClock.getAsLong();
		Long last = lastPlayedNanos.get(sound);
		if (last != null && now - last < sound.cooldownMs() * 1_000_000L)
			return false;
		SfxHandle previous = groupVoice.get(sound.group());
		if (previous != null)
			engine.stopSfx(previous, GROUP_CUT_SECONDS);
		SfxHandle started = engine.playSfx(sound.id(), 1f);
		if (started == null)
			return false;
		lastPlayedNanos.put(sound, now);
		groupVoice.put(sound.group(), started);
		return true;
	}
}
