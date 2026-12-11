package gamestates;

import java.awt.Graphics;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

import background.MenuBg;
import background.ParallaxBackground;
import main.Game;
import ui.MenuButton;
import utilz.HelpMethods;
import utilz.LoadSave;
import utilz.SoundManager;

/** Main menu state, including animated background and navigation buttons. */
public class Menu extends State implements Statemethods {
	private static final float DESIGN_WIDTH = 1280f;

	private final MenuButton[] buttons = new MenuButton[4];
	private final ParallaxBackground background;
	private final MenuBg animatedBackground;
	private final int[][] backgroundLevelData;
	private final BufferedImage titleLogo;
	private final int titleWidth;
	private final int titleHeight;
	private long lastUpdateNanos;

	// Initializes this object.
	public Menu(Game game) {
		super(game);
		background = new ParallaxBackground();
		animatedBackground = new MenuBg();
		backgroundLevelData = HelpMethods.GetLevelData(LoadSave.GetAllLevels()[0]);
		titleLogo = LoadSave.GetSpriteAtlas("menu/title_logo.png");

		float scale = Game.GAME_WIDTH / DESIGN_WIDTH;
		int centerX = Game.GAME_WIDTH / 2;
		String[] names = { "play", "continue", "options", "exit" };
		Gamestate[] states = { Gamestate.CHARACTER_SELECT, Gamestate.LEVEL_SELECT,
				Gamestate.OPTIONS, Gamestate.QUIT };
		float[] centerY = { 0.52f, 0.625f, 0.73f, 0.835f };
		for (int i = 0; i < buttons.length; i++) {
			int buttonHeight = Math.round(72 * scale);
			int y = Math.round(Game.GAME_HEIGHT * centerY[i] - buttonHeight / 2f);
			buttons[i] = new MenuButton(centerX, y, names[i], states[i], scale);
		}

		titleWidth = Math.round(800 * scale);
		titleHeight = Math.round(250 * scale);
	}

	@Override
	// Handles the update operation.
	public void update() {
		long now = System.nanoTime();
		if (lastUpdateNanos == 0 || now - lastUpdateNanos > 500_000_000L)
			animatedBackground.enter();
		lastUpdateNanos = now;
		animatedBackground.update();
		background.update();
		for (MenuButton button : buttons)
			button.update();
	}

	@Override
	// Handles the draw operation.
	public void draw(Graphics g) {
		if (!animatedBackground.draw(g))
			background.draw(g, 0, backgroundLevelData);
		int titleX = (Game.GAME_WIDTH - titleWidth) / 2;
		int titleY = Math.round(12 * Game.GAME_WIDTH / DESIGN_WIDTH);
		g.drawImage(titleLogo, titleX, titleY, titleWidth, titleHeight, null);

		for (MenuButton button : buttons)
			button.draw(g);
	}

	@Override
	// Performs the mouseClicked operation.
	public void mouseClicked(MouseEvent e) {
	}

	@Override
	// Performs the mousePressed operation.
	public void mousePressed(MouseEvent e) {
		for (MenuButton button : buttons)
			if (isIn(e, button))
				button.setMousePressed(true);
	}

	@Override
	// Performs the mouseReleased operation.
	public void mouseReleased(MouseEvent e) {
		for (int i = 0; i < buttons.length; i++) {
			MenuButton button = buttons[i];
			if (isIn(e, button)) {
				if (button.isMousePressed()) {
					SoundManager.play(SoundManager.Effect.MENU);
					if (i == 0)
						game.beginNewGameSelection();
					else if (i == 1)
						game.openLevelSelect();
					else
						button.applyGamestate();
				}
				break;
			}
		}
		resetButtons();
	}

	// Handles the resetButtons operation.
	private void resetButtons() {
		for (MenuButton button : buttons)
			button.resetBools();
	}

	@Override
	// Performs the mouseMoved operation.
	public void mouseMoved(MouseEvent e) {
		for (MenuButton button : buttons)
			button.setMouseOver(isIn(e, button));
	}

	@Override
	// Performs the keyPressed operation.
	public void keyPressed(KeyEvent e) {
		if (e.getKeyCode() == KeyEvent.VK_ENTER)
			game.beginNewGameSelection();
	}

	@Override
	// Performs the keyReleased operation.
	public void keyReleased(KeyEvent e) {
	}
}
