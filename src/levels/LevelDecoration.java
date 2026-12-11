package levels;

import java.awt.image.BufferedImage;
import java.nio.file.Path;

/** Immutable image and transform data for a decorative level element. */
public class LevelDecoration {
	private final int x;
	private final int y;
	private final int width;
	private final int height;
	private final int rotationDegrees;
	private final Path assetPath;
	private final BufferedImage image;

	// Initializes this object.
	public LevelDecoration(int x, int y, int width, int height, Path assetPath, BufferedImage image) {
		this(x, y, width, height, 0, assetPath, image);
	}

	// Initializes this object.
	public LevelDecoration(int x, int y, int width, int height, int rotationDegrees, Path assetPath,
			BufferedImage image) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
		this.rotationDegrees = Math.floorMod(rotationDegrees, 360);
		this.assetPath = assetPath;
		this.image = image;
	}

	// Returns or checks getX.
	public int getX() { return x; }
	// Returns or checks getY.
	public int getY() { return y; }
	// Returns or checks getWidth.
	public int getWidth() { return width; }
	// Returns or checks getHeight.
	public int getHeight() { return height; }
	// Returns or checks getRotationDegrees.
	public int getRotationDegrees() { return rotationDegrees; }
	// Returns or checks getAssetPath.
	public Path getAssetPath() { return assetPath; }
	// Returns or checks getImage.
	public BufferedImage getImage() { return image; }
}
