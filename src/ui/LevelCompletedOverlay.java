package ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

import gamestates.Gamestate;
import gamestates.Playing;
import main.Game;
import utilz.LoadSave;

/** Completion screen styled with the shared menu artwork. */
public class LevelCompletedOverlay {
	private static final float DESIGN_WIDTH = 1280f;
	private static final float DESIGN_HEIGHT = 720f;
	private static final Color INK = new Color(35, 42, 58);
	private static final Color MUTED_INK = new Color(83, 94, 112);
	private final Playing playing;
	private final float scaleX = Game.GAME_WIDTH / DESIGN_WIDTH;
	private final float scaleY = Game.GAME_HEIGHT / DESIGN_HEIGHT;
	private final BufferedImage panel = LoadSave.GetSpriteAtlas("menu/panel_small.png");
	private final BufferedImage divider = LoadSave.GetSpriteAtlas("menu/divider.png");
	private final BufferedImage mapContinueArtwork = LoadSave.GetSpriteAtlas("continue_ui/btn_continue.png");
	private final ProgressMapUI progressMap = new ProgressMapUI();
	private final MenuButton menuButton;
	private final MenuButton continueButton;
	private final MenuButton mapContinueButton;
	private boolean showingMap;

	// Initializes this object.
	public LevelCompletedOverlay(Playing playing) {
		this.playing = playing;
		float buttonScale = Math.min(scaleX, scaleY) * 0.62f;
		int centerX = Game.GAME_WIDTH / 2;
		continueButton = new MenuButton(centerX, sy(367), "continue", Gamestate.PLAYING, buttonScale);
		menuButton = new MenuButton(centerX, sy(425), "mainmenu", Gamestate.MENU, buttonScale);
		mapContinueButton = new MenuButton(centerX, Game.GAME_HEIGHT - sy(62), "continue", Gamestate.PLAYING,
				buttonScale);
	}

	// Performs the sx operation.
	private int sx(int value) { return Math.round(value * scaleX); }
	// Performs the sy operation.
	private int sy(int value) { return Math.round(value * scaleY); }

	// Handles the draw operation.
	public void draw(Graphics graphics) {
		if (showingMap) {
			progressMap.drawFullMap(graphics, playing.getLevelManager().getLevelIndex() + 1);
			if (progressMap.isRouteTransitionComplete())
				drawMapContinueButton(graphics);
			return;
		}
		Graphics2D g = (Graphics2D) graphics.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(new Color(12, 18, 30, 172));
		g.fillRect(0, 0, Game.GAME_WIDTH, Game.GAME_HEIGHT);

		int panelWidth = sx(600);
		int panelHeight = sy(380);
		int panelX = (Game.GAME_WIDTH - panelWidth) / 2;
		int panelY = (Game.GAME_HEIGHT - panelHeight) / 2;
		g.drawImage(panel, panelX, panelY, panelWidth, panelHeight, null);

		g.setColor(INK);
		g.setFont(new Font(Font.SERIF, Font.BOLD, Math.max(24, sy(42))));
		drawCentered(g, "LEVEL COMPLETE", Game.GAME_WIDTH / 2, panelY + sy(100));

		g.drawImage(divider, sx(430), panelY + sy(116), sx(420), sy(28), null);
		g.setColor(MUTED_INK);
		g.setFont(new Font(Font.SERIF, Font.PLAIN, Math.max(12, sy(17))));
		drawCentered(g, "A NEW JOURNEY AWAITS", Game.GAME_WIDTH / 2, panelY + sy(184));

		continueButton.draw(g);
		menuButton.draw(g);
		g.dispose();
	}

	// Handles the drawMapContinueButton operation.
	private void drawMapContinueButton(Graphics graphics) {
		java.awt.Rectangle bounds = mapContinueButton.getBounds();
		float hoverScale = mapContinueButton.isMouseOver() ? 1.05f : 1f;
		int width = Math.round(sx(300) * hoverScale);
		int height = Math.round(width * mapContinueArtwork.getHeight() / (float) mapContinueArtwork.getWidth());
		int x = bounds.x + (bounds.width - width) / 2;
		int y = bounds.y + (bounds.height - height) / 2;
		Graphics2D g = (Graphics2D) graphics.create();
		if (mapContinueButton.isMouseOver()) {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setColor(new Color(255, 205, 92, 90));
			g.fillRoundRect(x - sx(7), y - sy(5), width + sx(14), height + sy(10), sy(20), sy(20));
		}
		g.drawImage(mapContinueArtwork, x, y, width, height, null);
		g.dispose();
	}

	// Handles the drawCentered operation.
	private void drawCentered(Graphics2D g, String text, int centerX, int baselineY) {
		FontMetrics metrics = g.getFontMetrics();
		g.drawString(text, centerX - metrics.stringWidth(text) / 2, baselineY);
	}

	// Handles the update operation.
	public void update(float dt) {
		continueButton.update();
		menuButton.update();
		mapContinueButton.update();
		if (showingMap)
			progressMap.update(dt);
	}

	// Returns or checks isIn.
	private boolean isIn(MenuButton button, MouseEvent e) {
		return button.getBounds().contains(e.getPoint());
	}

	// Performs the mouseMoved operation.
	public void mouseMoved(MouseEvent e) {
		if (showingMap) {
			mapContinueButton.setMouseOver(isIn(mapContinueButton, e));
			return;
		}
		continueButton.setMouseOver(isIn(continueButton, e));
		menuButton.setMouseOver(isIn(menuButton, e));
	}

	// Performs the mousePressed operation.
	public void mousePressed(MouseEvent e) {
		if (showingMap) {
			mapContinueButton.setMousePressed(progressMap.isRouteTransitionComplete() && isIn(mapContinueButton, e));
			return;
		}
		continueButton.setMousePressed(isIn(continueButton, e));
		menuButton.setMousePressed(isIn(menuButton, e));
	}

	// Performs the mouseReleased operation.
	public void mouseReleased(MouseEvent e) {
		if (showingMap) {
			if (progressMap.isRouteTransitionComplete() && isIn(mapContinueButton, e)
					&& mapContinueButton.isMousePressed()) {
				showingMap = false;
				playing.loadNextLevel();
			}
			mapContinueButton.resetBools();
			return;
		}
		if (isIn(continueButton, e) && continueButton.isMousePressed()) {
			showingMap = true;
			progressMap.beginRouteTransition(playing.getLevelManager().getLevelIndex() + 1);
		} else if (isIn(menuButton, e) && menuButton.isMousePressed()) {
			playing.resetAll();
			Gamestate.state = Gamestate.MENU;
		}
		continueButton.resetBools();
		menuButton.resetBools();
	}
}
