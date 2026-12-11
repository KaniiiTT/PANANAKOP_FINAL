package gamestates;

import java.awt.Graphics;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

import main.Game;
import ui.CharacterSelectUI;
import utilz.LoadSave;

/** A small screen where the player chooses a hero before the level starts. */
public class CharacterSelect extends State implements Statemethods {

	private final CharacterSelectUI ui;
	private int selected = 0;

	// Initializes this object.
	public CharacterSelect(Game game) {
		super(game);
		ui = new CharacterSelectUI();
	}

	@Override
	// Handles the update operation.
	public void update() {
		// This screen does not need an update loop.
	}

	@Override
	// Handles the draw operation.
	public void draw(Graphics g) {
		ui.draw(g, selected);
	}

	// Handles the choose operation.
	private void choose() {
		String sheet = selected == 0 ? LoadSave.MALE_PLAYER_ATLAS : LoadSave.FEMALE_PLAYER_ATLAS;
		game.chooseCharacter(sheet);
	}

	// Performs the heroAt operation.
	private int heroAt(MouseEvent e) {
		return ui.getHeroAt(e.getX(), e.getY());
	}

	// Handles the selectFromMouse operation.
	private void selectFromMouse(MouseEvent e) {
		int hero = heroAt(e);
		if (hero >= 0)
			selected = hero;
	}

	@Override
	// Performs the mousePressed operation.
	public void mousePressed(MouseEvent e) {
		int action = ui.getActionAt(e.getX(), e.getY());
		if (action >= 0)
			ui.setActionMousePressed(action, true);
		else
			selectFromMouse(e);
	}

	@Override
	// Performs the mouseReleased operation.
	public void mouseReleased(MouseEvent e) {
		int action = ui.getActionAt(e.getX(), e.getY());
		if (action >= 0 && ui.isActionMousePressed(action)) {
			if (action == 0)
				choose();
			else
				Gamestate.state = Gamestate.MENU;
		}
		ui.resetActionButtons();
	}

	@Override
	// Performs the mouseMoved operation.
	public void mouseMoved(MouseEvent e) {
		ui.setActionMouseOver(ui.getActionAt(e.getX(), e.getY()));
		selectFromMouse(e);
	}

	@Override
	// Performs the keyPressed operation.
	public void keyPressed(KeyEvent e) {
		if (e.getKeyCode() == KeyEvent.VK_LEFT || e.getKeyCode() == KeyEvent.VK_A)
			selected = 0;
		else if (e.getKeyCode() == KeyEvent.VK_RIGHT || e.getKeyCode() == KeyEvent.VK_D)
			selected = 1;
		else if (e.getKeyCode() == KeyEvent.VK_ENTER)
			choose();
		else if (e.getKeyCode() == KeyEvent.VK_ESCAPE)
			Gamestate.state = Gamestate.MENU;
	}

	@Override public void mouseClicked(MouseEvent e) { }
	@Override public void keyReleased(KeyEvent e) { }
}
