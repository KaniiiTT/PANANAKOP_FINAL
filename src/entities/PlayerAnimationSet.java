package entities;

import static utilz.Constants.*;
import static utilz.Constants.PlayerConstants.*;

import java.awt.image.BufferedImage;

import effects.HitEffects;
import utilz.LoadSave;

/** Defines, loads, and slices the animation sheets for a player sprite set. */
final class PlayerAnimationSet {
	private final boolean female;
	private final AnimationDefinition[] definitions;
	private final BufferedImage[][] frames;
	private final BufferedImage[][] whiteFrames;

	// Initializes this object.
	PlayerAnimationSet(String spriteSheet) {
		boolean splitMaleSheet = LoadSave.MALE_PLAYER_ATLAS.equals(spriteSheet);
		female = LoadSave.FEMALE_PLAYER_ATLAS.equals(spriteSheet);
		definitions = splitMaleSheet ? createMaleDefinitions()
				: female ? createFemaleDefinitions() : createLegacyDefinitions(spriteSheet);
		frames = new BufferedImage[definitions.length][];
		whiteFrames = new BufferedImage[definitions.length][];
		loadFrames();
	}

	// Returns or checks getDefinitions.
	AnimationDefinition[] getDefinitions() {
		return definitions;
	}

	// Returns or checks getFrames.
	BufferedImage[][] getFrames() {
		return frames;
	}

	// Returns or checks getWhiteFrames.
	BufferedImage[][] getWhiteFrames() {
		return whiteFrames;
	}

	// Returns or checks isFemale.
	boolean isFemale() {
		return female;
	}

	// Handles the loadFrames operation.
	private void loadFrames() {
		for (int state = 0; state < definitions.length; state++) {
			AnimationDefinition animation = definitions[state];
			BufferedImage sheet = LoadSave.GetSpriteAtlas(animation.sheet);
			validateSheet(animation, sheet);
			frames[state] = new BufferedImage[animation.frameCount];
			whiteFrames[state] = new BufferedImage[animation.frameCount];

			for (int frame = 0; frame < animation.frameCount; frame++) {
				int sourceCell = animation.sourceStartCell + frame;
				int sourceX = animation.sourceColumns > 0
						? (sourceCell % animation.sourceColumns) * animation.frameWidth
						: frame * animation.frameWidth;
				int sourceY = animation.sourceColumns > 0
						? (sourceCell / animation.sourceColumns) * animation.frameHeight
						: animation.row * animation.frameHeight;
				frames[state][frame] = sheet.getSubimage(sourceX, sourceY,
						animation.frameWidth, animation.frameHeight);
				whiteFrames[state][frame] = HitEffects.whiteSilhouette(frames[state][frame]);
			}
		}
	}

	// Handles the createMaleDefinitions operation.
	private AnimationDefinition[] createMaleDefinitions() {
		String main = LoadSave.MALE_PLAYER_ATLAS;
		String continuation = LoadSave.MALE_PLAYER_CONTINUATION_ATLAS;
		String ultimate = LoadSave.MALE_LAPULAPU_ULTIMATE_ATLAS;
		return new AnimationDefinition[] {
				new AnimationDefinition(main, 64, 64, 0, 9, 17, true, false),
				new AnimationDefinition(main, 64, 64, 1, 9, 17, true, false),
				new AnimationDefinition(continuation, 96, 64, 1, 9, continuationFrameTicks(RUNNING_FRAME_SECONDS),
						continuationFrameTicks(RUNNING_FRAME_SECONDS), 0, 1, 2, 8, true, false),
				new AnimationDefinition(continuation, 96, 64, 0, 13,
						continuationFrameTicks(ATTACK_HORIZONTAL_FRAME_SECONDS), false, false),
				new AnimationDefinition(main, 64, 64, 2, 5, 20, false, true),
				new AnimationDefinition(main, 64, 64, 3, 5, 20, false, false),
				new AnimationDefinition(main, 64, 64, 4, 9, 12, false, false),
				new AnimationDefinition(main, 64, 64, 5, 5, 20, false, false),
				new AnimationDefinition(main, 64, 64, 6, 9, 14, false, false),
				new AnimationDefinition(main, 64, 64, 7, 5, 20, true, false),
				new AnimationDefinition(main, 64, 64, 8, 5, 20, false, false),
				new AnimationDefinition(main, 64, 64, 9, 9, 18, false, true),
				new AnimationDefinition(main, 64, 64, 10, 9, 18, false, true),
				new AnimationDefinition(continuation, 96, 64, 2, 5,
						continuationFrameTicks(DASH_FRAME_SECONDS), false, true),
				new AnimationDefinition(ultimate, 96, 96, 1, 5, 16,
						continuationFrameTicks(ULTIMATE_FRAME_SECONDS), false, false, false, 23)
		};
	}

	// Handles the createLegacyDefinitions operation.
	private AnimationDefinition[] createLegacyDefinitions(String spriteSheet) {
		int[] frameCounts = { 6, 8, 7, 6, 4, 4, 6, 4, 6, 3, 4, 8, 6, 5, 8 };
		AnimationDefinition[] definitions = new AnimationDefinition[15];
		for (int state = 0; state < definitions.length; state++) {
			definitions[state] = new AnimationDefinition(spriteSheet, 64, 64, state,
					frameCounts[state], ANI_SPEED, false, state == BLOCK || state == DASH);
		}
		return definitions;
	}

	// Handles the createFemaleDefinitions operation.
	private AnimationDefinition[] createFemaleDefinitions() {
		String main = LoadSave.FEMALE_LAPULAPU_ATLAS;
		String attack = LoadSave.FEMALE_LAPULAPU_ATTACK_ATLAS;
		String ultimate = LoadSave.FEMALE_LAPULAPU_ULTIMATE_ATLAS;
		return new AnimationDefinition[] {
				new AnimationDefinition(main, 64, 64, 0, 8, 8, 30, true, false, false, 7),
				new AnimationDefinition(main, 64, 64, 8, 8, 8, 20, true, false, false, 7),
				new AnimationDefinition(main, 64, 64, 16, 8, 8, 14, true, false, false, 7),
				new AnimationDefinition(attack, 96, 64, 1, 5, 16, 11, false, false, false, 21.5f),
				new AnimationDefinition(main, 64, 64, 40, 8, 8, 20, false, true, false, 7),
				new AnimationDefinition(main, 64, 64, 48, 8, 8, 12, false, false, false, 7),
				new AnimationDefinition(main, 64, 64, 32, 8, 8, 18, false, false, false, 7),
				new AnimationDefinition(main, 64, 64, 0, 8, 20, 20, 3, -1, 3, 7, false, true,
						24, 8, false, 7),
				new AnimationDefinition(main, 64, 64, 24, 8, 8, 20, false, true, false, 7),
				new AnimationDefinition(main, 64, 64, 32, 8, 8, 18, true, false, false, 7),
				new AnimationDefinition(main, 64, 64, 24, 8, 8, 20, false, false, false, 7),
				new AnimationDefinition(main, 64, 64, 56, 8, 8, 24, false, true, false, 7),
				new AnimationDefinition(main, 64, 64, 56, 8, 8, 24, false, true, false, 7),
				// Eight ticks per frame keeps the 8-frame dash aligned with its duration.
				new AnimationDefinition(main, 64, 64, 64, 8, 8, 8, false, true, false, 7),
				new AnimationDefinition(ultimate, 96, 96, 1, 5, 16, 14, false, false, false, 22)
		};
	}

	// Performs the validateSheet operation.
	private void validateSheet(AnimationDefinition animation, BufferedImage sheet) {
		int requiredWidth;
		int requiredHeight;
		if (animation.sourceColumns > 0) {
			int lastCell = animation.sourceStartCell + animation.frameCount - 1;
			requiredWidth = animation.sourceColumns * animation.frameWidth;
			requiredHeight = (lastCell / animation.sourceColumns + 1) * animation.frameHeight;
		} else {
			requiredWidth = animation.frameWidth * animation.frameCount;
			requiredHeight = animation.frameHeight * (animation.row + 1);
		}
		if (sheet.getWidth() < requiredWidth || sheet.getHeight() < requiredHeight)
			throw new IllegalStateException("Sprite sheet '" + animation.sheet + "' is too small for player animation row "
					+ animation.row + ". Expected at least " + requiredWidth + "x" + requiredHeight + ".");
	}

	static final class AnimationDefinition {
		final String sheet;
		final int frameWidth, frameHeight, row, frameCount;
		final int sourceStartCell, sourceColumns;
		final int introFrameDelay, frameDelay, initialFrame, introEndFrame;
		final int loopStartFrame, loopEndFrame;
		final boolean looping, holdFinalFrame;
		final boolean leftAnchored;
		final float drawOffsetX;

		// Initializes this object.
		private AnimationDefinition(String sheet, int frameWidth, int frameHeight, int row, int frameCount,
				int frameDelay, boolean looping, boolean holdFinalFrame) {
			this(sheet, frameWidth, frameHeight, row, frameCount, frameDelay, frameDelay,
					looping ? RUN_START_FRAME : 0, -1, looping ? RUN_START_FRAME : 0,
					looping ? frameCount - 1 : -1, looping, holdFinalFrame, 0, 0, false, 0);
		}

		// Initializes this object.
		private AnimationDefinition(String sheet, int frameWidth, int frameHeight, int sourceStartCell,
				int sourceColumns, int frameCount, int frameDelay, boolean looping, boolean holdFinalFrame,
				boolean leftAnchored) {
			this(sheet, frameWidth, frameHeight, sourceStartCell, sourceColumns, frameCount, frameDelay,
					looping, holdFinalFrame, leftAnchored, 0);
		}

		// Initializes this object.
		private AnimationDefinition(String sheet, int frameWidth, int frameHeight, int sourceStartCell,
				int sourceColumns, int frameCount, int frameDelay, boolean looping, boolean holdFinalFrame,
				boolean leftAnchored, float drawOffsetX) {
			this(sheet, frameWidth, frameHeight, 0, frameCount, frameDelay, frameDelay, 0, -1,
					looping ? RUN_START_FRAME : 0, looping ? frameCount - 1 : -1, looping, holdFinalFrame,
					sourceStartCell, sourceColumns, leftAnchored, drawOffsetX);
		}

		// Initializes this object.
		private AnimationDefinition(String sheet, int frameWidth, int frameHeight, int row, int frameCount,
				int introFrameDelay, int frameDelay, int initialFrame, int introEndFrame, int loopStartFrame,
				int loopEndFrame, boolean looping, boolean holdFinalFrame) {
			this(sheet, frameWidth, frameHeight, row, frameCount, introFrameDelay, frameDelay, initialFrame,
					introEndFrame, loopStartFrame, loopEndFrame, looping, holdFinalFrame, 0, 0, false, 0);
		}

		// Initializes this object.
		private AnimationDefinition(String sheet, int frameWidth, int frameHeight, int row, int frameCount,
				int introFrameDelay, int frameDelay, int initialFrame, int introEndFrame, int loopStartFrame,
				int loopEndFrame, boolean looping, boolean holdFinalFrame, int sourceStartCell, int sourceColumns,
				boolean leftAnchored, float drawOffsetX) {
			this.sheet = sheet;
			this.frameWidth = frameWidth;
			this.frameHeight = frameHeight;
			this.row = row;
			this.frameCount = frameCount;
			this.sourceStartCell = sourceStartCell;
			this.sourceColumns = sourceColumns;
			this.introFrameDelay = introFrameDelay;
			this.frameDelay = frameDelay;
			this.initialFrame = initialFrame;
			this.introEndFrame = introEndFrame;
			this.loopStartFrame = loopStartFrame;
			this.loopEndFrame = loopEndFrame;
			this.looping = looping;
			this.holdFinalFrame = holdFinalFrame;
			this.leftAnchored = leftAnchored;
			this.drawOffsetX = drawOffsetX;
		}

		// Returns or checks hasIntro.
		boolean hasIntro() {
			return introEndFrame >= initialFrame;
		}
	}
}
