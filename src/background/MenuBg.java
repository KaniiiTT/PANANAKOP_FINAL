package background;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import main.Game;
import utilz.LoadSave;

/** Asynchronously loaded, scaled, real-time animated menu background. */
public class MenuBg {
	private static final int FRAME_COUNT = 60;
	private static final int FRAME_RATE = 12;
	private volatile BufferedImage[] frames;
	private volatile boolean unavailable;
	private long startNanos = System.nanoTime();
	private int frameIndex;

	public MenuBg() {
		Thread loader = new Thread(this::loadFrames, "menu-background-loader");
		loader.setDaemon(true);
		loader.start();
	}

	/** Resets the animation clock when the menu is entered. */
	public void enter() {
		startNanos = System.nanoTime();
		frameIndex = 0;
	}

	/** Advances only the current frame index from real elapsed time. */
	public void update() {
		long elapsedNanos = System.nanoTime() - startNanos;
		long elapsedFrames = (long) (elapsedNanos * (FRAME_RATE / 1_000_000_000.0));
		frameIndex = (int) (elapsedFrames % FRAME_COUNT);
	}

	/** Draws only the current frame. Returns false while the fallback is needed. */
	public boolean draw(Graphics g) {
		BufferedImage[] loadedFrames = frames;
		if (loadedFrames == null || unavailable)
			return false;
		g.drawImage(loadedFrames[frameIndex], 0, 0, null);
		return true;
	}

	private void loadFrames() {
		Path directory = LoadSave.GetProjectRoot().resolve("res").resolve("menuBg");
		try {
			if (!Files.isDirectory(directory))
				throw new IOException("folder not found: " + directory);
			Path frameDirectory = directory;
			// The supplied asset package keeps the frames in res/menuBg/frames/.
			if (!Files.isRegularFile(frameDirectory.resolve("frame_000.png"))
					&& Files.isDirectory(frameDirectory.resolve("frames")))
				frameDirectory = frameDirectory.resolve("frames");

			BufferedImage[] loadedFrames = new BufferedImage[FRAME_COUNT];
			for (int i = 0; i < FRAME_COUNT; i++) {
				Path path = frameDirectory.resolve(String.format("frame_%03d.png", i));
				if (!Files.isRegularFile(path))
					throw new IOException("missing frame: " + path.getFileName());
				BufferedImage source = ImageIO.read(path.toFile());
				if (source == null)
					throw new IOException("unreadable frame: " + path.getFileName());
				loadedFrames[i] = scaleToMenu(source);
				source.flush();
			}
			frames = loadedFrames;
		} catch (Exception e) {
			unavailable = true;
			System.err.println("[MenuBg] Animated menu background unavailable; using static fallback: "
					+ e.getMessage());
		}
	}

	private static BufferedImage scaleToMenu(BufferedImage source) {
		int targetWidth = Game.GAME_WIDTH;
		int targetHeight = Game.GAME_HEIGHT;
		BufferedImage scaled = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB);

		double coverScale = Math.max(targetWidth / (double) source.getWidth(),
				targetHeight / (double) source.getHeight());
		int drawWidth = Math.max(targetWidth, (int) Math.round(source.getWidth() * coverScale));
		int drawHeight = Math.max(targetHeight, (int) Math.round(source.getHeight() * coverScale));
		int drawX = (targetWidth - drawWidth) / 2;
		int drawY = (targetHeight - drawHeight) / 2;

		Graphics2D graphics = scaled.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
				RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
				RenderingHints.VALUE_ANTIALIAS_OFF);
		graphics.setRenderingHint(RenderingHints.KEY_RENDERING,
				RenderingHints.VALUE_RENDER_SPEED);
		graphics.drawImage(source, drawX, drawY, drawWidth, drawHeight, null);
		graphics.dispose();
		return scaled;
	}
}
