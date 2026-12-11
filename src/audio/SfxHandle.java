package audio;

/** Identifies one playing effect so it can be stopped later; stays harmless once the voice has finished or been reused. */
final class SfxHandle {
	final Voice voice;
	final int generation;

	// Initializes this object.
	SfxHandle(Voice voice) {
		this.voice = voice;
		this.generation = voice.generation;
	}
}
