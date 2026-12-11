package entities;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import utilz.LoadSave;

/** Loads Magellan's animation sheets and measures their sprite alignment. */
final class MagellanSprites {
	private static final Map<String, BufferedImage[]> SHEETS = new HashMap<>();
	private static final Map<String, Float> FOOT_SHIFTS = new HashMap<>();
	private static final Map<String, Integer> FOOT_PADS = new HashMap<>();
	private static final String[] BODY_SHEETS = { "idle", "walk", "block", "thrust", "slash", "gun", "interrupt",
			"transition", "p2idle", "p2walk", "death", "p2interrupt", "dash", "raise", "hold", "down" };
	static final float FOOT_NUDGE_Y = 0f;
	private static boolean loaded;

	// Initializes this object.
	private MagellanSprites() {
	}

	// Handles the loadOnce operation.
	static synchronized void loadOnce() {
		if (loaded)
			return;

		Path root = LoadSave.GetProjectRoot().resolve("res").resolve("MAGELLAN(improved)");
		sheet(root, "idle", 96, 96, false, "phase1", "idle");
		sheet(root, "walk", 96, 96, false, "phase1", "walk");
		sheet(root, "block", 128, 96, true, "phase1", "block");
		sheet(root, "thrust", 128, 96, true, "rapier");
		sheet(root, "slash", 128, 96, true, "phase1", "slash");
		sheet(root, "gun", 96, 96, false, "phase1", "gun");
		sheet(root, "interrupt", 96, 96, false, "phase1", "interrupt");
		sheet(root, "bullet", 16, 12, false, "bullet");
		sheet(root, "transition", 96, 96, false, "transition");
		sheet(root, "p2idle", 96, 96, false, "phase2", "idle");
		sheet(root, "p2walk", 96, 96, false, "phase2", "walk");
		sheet(root, "death", 96, 96, false, "phase2", "death");
		sheet(root, "p2interrupt", 96, 96, false, "phase2", "interrupt");
		sheet(root, "dash", 128, 128, false, "dashslash");
		sheet(root, "raise", 128, 128, false, "raise");
		sheet(root, "hold", 128, 128, false, "hold");
		sheet(root, "down", 128, 128, false, "down");
		sheet(root, "sword", 16, 32, false, "sword");
		sheet(root, "falling", 32, 64, false, "falling");
		sheet(root, "warning", 32, 16, false, "warning");
		sheet(root, "impact", 48, 48, false, "impact");

		for (String key : new String[] { "block", "slash", "thrust" })
			FOOT_SHIFTS.put(key, calculateFootShift(key));
		for (String key : BODY_SHEETS)
			FOOT_PADS.put(key, calculateFootPad(key));
		loaded = true;
	}

	// Performs the frames operation.
	static BufferedImage[] frames(String key) {
		return SHEETS.get(key);
	}

	// Performs the footShift operation.
	static float footShift(String key) {
		return FOOT_SHIFTS.getOrDefault(key, 0f);
	}

	// Performs the footPad operation.
	static int footPad(String key) {
		return FOOT_PADS.getOrDefault(key, 0);
	}

	// Handles the calculateFootPad operation.
	private static int calculateFootPad(String key) {
		BufferedImage frame = frames(key)[0];
		int lowestOpaqueRow = -1;
		for (int y = frame.getHeight() - 1; y >= 0 && lowestOpaqueRow < 0; y--) {
			for (int x = 0; x < frame.getWidth(); x++) {
				if ((frame.getRGB(x, y) >>> 24) != 0) {
					lowestOpaqueRow = y;
					break;
				}
			}
		}
		return lowestOpaqueRow < 0 ? 0 : frame.getHeight() - 1 - lowestOpaqueRow;
	}

	/** Finds the average x-coordinate of opaque pixels in the lowest four rows. */
	private static float detectFootX(BufferedImage image) {
		int rows = 0;
		long sum = 0;
		long count = 0;
		for (int y = image.getHeight() - 1; y >= 0 && rows < 4; y--) {
			boolean hasPixels = false;
			for (int x = 0; x < image.getWidth(); x++) {
				if ((image.getRGB(x, y) >>> 24) != 0) {
					sum += x;
					count++;
					hasPixels = true;
				}
			}
			if (hasPixels)
				rows++;
			else if (rows > 0)
				break;
		}
		return count == 0 ? image.getWidth() / 2f : sum / (float) count + 0.5f;
	}

	// Handles the calculateFootShift operation.
	private static float calculateFootShift(String key) {
		BufferedImage idle = frames("idle")[0];
		BufferedImage frame = frames(key)[0];
		return (detectFootX(frame) - frame.getWidth() / 2f)
				- (detectFootX(idle) - idle.getWidth() / 2f);
	}

	// Handles the find operation.
	private static Path find(Path root, String... tokens) {
		try (Stream<Path> paths = Files.list(root)) {
			return paths.filter(Files::isRegularFile)
					.filter(path -> {
						String name = path.getFileName().toString().toLowerCase();
						if (!name.endsWith(".png"))
							return false;
						for (String token : tokens) {
							if (!name.contains(token))
								return false;
						}
						return true;
					})
					.min(Comparator.comparingInt(path -> path.getFileName().toString().length()))
					.orElse(null);
		} catch (IOException e) {
			throw new IllegalStateException("Cannot list " + root, e);
		}
	}

	// Performs the sheet operation.
	private static void sheet(Path root, String key, int cellWidth, int cellHeight, boolean trimTrailing,
			String... tokens) {
		Path path = find(root, tokens);
		if (path == null)
			throw new IllegalStateException(
					"Magellan(improved): no png in " + root + " matching " + String.join("+", tokens));
		try {
			BufferedImage image = ImageIO.read(path.toFile());
			int columns = Math.max(1, image.getWidth() / cellWidth);
			int rows = Math.max(1, image.getHeight() / cellHeight);
			boolean[] filled = new boolean[columns * rows];
			int last = filled.length - 1;
			for (int i = 0; i < filled.length; i++)
				filled[i] = cellHasPixels(image, (i % columns) * cellWidth, (i / columns) * cellHeight,
						cellWidth, cellHeight);
			if (trimTrailing) {
				while (last > 0 && !filled[last])
					last--;
			}

			BufferedImage[] frames = new BufferedImage[last + 1];
			for (int i = 0; i <= last; i++)
				frames[i] = image.getSubimage((i % columns) * cellWidth, (i / columns) * cellHeight,
						cellWidth, cellHeight);
			SHEETS.put(key, frames);
		} catch (IOException e) {
			throw new IllegalStateException("Unable to load " + path, e);
		}
	}

	// Performs the cellHasPixels operation.
	private static boolean cellHasPixels(BufferedImage image, int x0, int y0, int width, int height) {
		for (int y = y0; y < y0 + height && y < image.getHeight(); y++) {
			for (int x = x0; x < x0 + width && x < image.getWidth(); x++) {
				if ((image.getRGB(x, y) >>> 24) != 0)
					return true;
			}
		}
		return false;
	}
}
