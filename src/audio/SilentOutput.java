package audio;

/** Output that plays nothing; used when there is no sound device (or in tests, which render the mixer by hand). */
public final class SilentOutput implements AudioOutput {
	private boolean running;

	@Override
	// Handles the start operation.
	public boolean start(AudioMixer mixer) {
		running = true;
		return true;
	}

	@Override
	// Handles the close operation.
	public void close() {
		running = false;
	}

	@Override
	// Returns or checks isRunning.
	public boolean isRunning() {
		return running;
	}
}
