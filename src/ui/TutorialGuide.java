package ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;

import entities.EnemyManager;
import levels.Level;
import main.Game;
import utilz.LoadSave;

/** Skill prompts and enemy-gated checkpoints for the Stage 1 tutorial. */
public class TutorialGuide {
	private static final int[] GATES = { 52, 94, 136, 173 };
	private static final int[][] LESSONS = {
			{ 0, 13 }, { 13, 25 }, { 25, 36 }, { 36, 52 }, { 52, 70 },
			{ 70, 94 }, { 94, 112 }, { 112, 136 }, { 136, 154 }, { 154, 173 }, { 173, Integer.MAX_VALUE }
	};
	private static final String[] TITLES = {
			"WELCOME TO MACTAN", "MOVE + SPRINT", "JUMP + DOUBLE JUMP",
			"BASIC ATTACK", "DASH COURSE", "BLOCK + PARRY",
			"ATTACK CHAIN", "COMBAT TRIAL", "UNLEASH ULTIMATE",
			"FINAL TRIAL", "FINAL ENCOUNTER"
	};
	private static final String[] INSTRUCTIONS = {
			"A / D move  ·  SHIFT sprint",
			"A / D move  ·  SHIFT sprint",
			"SPACE twice to double jump",
			"Left-click to attack",
			"Q dashes forward ",
			"Right-click to block and parry",
			"Attack repeatedly to chain combos",
			"Mix skills. Clear every enemy.",
			"Press R to unleash your ultimate",
			"Defeat the wave to advance",
			"Defeat the final enemy"
	};

	private final Level level;
	private final EnemyManager enemies;
	private final BufferedImage villageBoard = loadVillageBoard();
	private final boolean[] openGates = new boolean[GATES.length];
	private volatile boolean openingActionPerformed;
	private static final String VILLAGE_LABEL = "MACTAN VILLAGE  /  SKILL TRAIL";

	// Initializes this object.
	public TutorialGuide(Level level, EnemyManager enemies) {
		this.level = level;
		this.enemies = enemies;
		reset();
	}

	// Returns or checks supports.
	public static boolean supports(Level level) {
		return level != null && level.getLevelData()[0].length >= 190;
	}

	// Handles the update operation.
	public void update(float playerWorldX) {
		for (int i = 0; i < GATES.length; i++) {
			if (openGates[i])
				continue;
			int firstTile = i == 0 ? 0 : GATES[i - 1] + 1;
			if (!enemies.hasActiveEnemyBetweenTiles(firstTile, GATES[i])) {
				openGates[i] = true;
				level.setTutorialGateOpen(GATES[i], true);
			}
		}
	}

	// Handles the drawGates operation.
	public void drawGates(Graphics graphics, int cameraX) {
		Graphics2D g = (Graphics2D) graphics.create();
		int gateHeight = Game.GAME_HEIGHT - Game.TILES_SIZE * 2;
		int scale = Math.max(1, Math.round(Game.SCALE));
		for (int i = 0; i < GATES.length; i++) {
			if (openGates[i])
				continue;
			int x = GATES[i] * Game.TILES_SIZE - cameraX;
			if (x < -Game.TILES_SIZE || x > Game.GAME_WIDTH)
				continue;
			g.setColor(new Color(18, 25, 39, 228));
			g.fillRect(x - 4 * scale, 0, Game.TILES_SIZE + 8 * scale, gateHeight);
			g.setColor(new Color(218, 171, 76));
			g.setStroke(new java.awt.BasicStroke(Math.max(1, scale * 2)));
			g.drawRect(x - 4 * scale, 0, Game.TILES_SIZE + 8 * scale, gateHeight);
			g.drawLine(x + 7 * scale, 0, x + 7 * scale, gateHeight);
			g.drawLine(x + 24 * scale, 0, x + 24 * scale, gateHeight);
			for (int y = 40 * scale; y < gateHeight; y += 72 * scale)
				g.drawLine(x - 4 * scale, y, x + Game.TILES_SIZE + 4 * scale, y);
		}
		g.dispose();
	}

	// Handles the drawPrompt operation.
	public void drawPrompt(Graphics graphics, float playerWorldX) {
		int tileX = Math.max(0, (int) (playerWorldX / Game.TILES_SIZE));
		int lesson = lessonAt(tileX);
		// The opening lesson is a required tutorial step, so make the board large
		// and centered instead of letting it compete with the area announcement.
		int scale = Math.max(1, Math.round(Game.SCALE));
		int width = Math.min(Game.GAME_WIDTH - 24 * scale, 340 * scale);
		boolean ultimateLesson = lesson == 8;
		int height = (ultimateLesson ? 104 : 88) * scale;
		int x = (Game.GAME_WIDTH - width) / 2;
		// Match the area-title position at the top of the playfield.
		int y = Math.round(Game.GAME_HEIGHT * 0.055f);
		Graphics2D g = (Graphics2D) graphics.create();
		drawVillageBoard(g, x, y, width, height, scale);
		int iconSize = 52 * scale;
		if (villageBoard != null)
			g.drawImage(villageBoard, x + 10 * scale, y + (height - iconSize) / 2, iconSize, iconSize, null);
		else
			drawVillageEmblem(g, x + 10 * scale, y + 18 * scale, 52 * scale);
		int textX = x + 70 * scale;
		g.setColor(new Color(255, 232, 187));
		g.setFont(new Font(Font.SERIF, Font.BOLD, 18 * scale));
		g.drawString(TITLES[lesson], textX, y + 28 * scale);
		g.setColor(new Color(255, 246, 220));
		if (ultimateLesson) {
			g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14 * scale));
			g.drawString("Press R when the yellow bar", textX, y + 49 * scale);
			g.drawString("is full to unleash your ultimate", textX, y + 65 * scale);
		} else {
			g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16 * scale));
			g.drawString(INSTRUCTIONS[lesson], textX, y + 54 * scale);
		}
		int gate = firstClosedGate();
		if (gate >= 0 && tileX >= GATES[gate] - 5 && tileX <= GATES[gate]) {
			int remaining = countEnemiesForGate(gate);
			g.setColor(new Color(255, 207, 115));
			String challenge = "GATE " + (gate + 1) + "  ·  " + remaining + " "
					+ (remaining == 1 ? "ENEMY" : "ENEMIES") + " LEFT";
			g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14 * scale));
			g.drawString(challenge, textX, y + (ultimateLesson ? 94 : 78) * scale);
		} else {
			g.setColor(new Color(235, 195, 128));
			g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14 * scale));
			g.drawString(VILLAGE_LABEL, textX, y + (ultimateLesson ? 94 : 78) * scale);
		}
		g.dispose();
	}

	/** Marks the opening movement lesson complete when the player performs it. */
	public boolean handleRequiredKey(int keyCode) {
		if (openingActionPerformed)
			return false;
		if (keyCode == KeyEvent.VK_A || keyCode == KeyEvent.VK_D || keyCode == KeyEvent.VK_SHIFT) {
			openingActionPerformed = true;
			return true;
		}
		return false;
	}

	// Returns or checks isOpeningActionPerformed.
	public boolean isOpeningActionPerformed() {
		return openingActionPerformed;
	}

	// Handles the drawVillageBoard operation.
	private void drawVillageBoard(Graphics2D g, int x, int y, int width, int height, int scale) {
		g.setColor(new Color(8, 13, 15, 145));
		g.fillRoundRect(x + 2 * scale, y + 3 * scale, width, height, 7 * scale, 7 * scale);
		g.setColor(new Color(45, 29, 22, 245));
		g.fillRoundRect(x, y, width, height, 7 * scale, 7 * scale);
		g.setColor(new Color(111, 66, 38, 248));
		g.fillRoundRect(x + 2 * scale, y + 2 * scale, width - 4 * scale, height - 4 * scale,
				5 * scale, 5 * scale);
		g.setColor(new Color(151, 94, 53, 235));
		g.fillRect(x + 4 * scale, y + 3 * scale, width - 8 * scale, 10 * scale);
		g.setColor(new Color(76, 45, 29, 190));
		g.drawLine(x + 4 * scale, y + 17 * scale, x + width - 4 * scale, y + 17 * scale);
		g.drawLine(x + 4 * scale, y + 32 * scale, x + width - 4 * scale, y + 32 * scale);
		g.setColor(new Color(224, 181, 104));
		g.setStroke(new java.awt.BasicStroke(Math.max(1, scale * 2)));
		g.drawRoundRect(x + 1 * scale, y + 1 * scale, width - 3 * scale, height - 3 * scale,
				6 * scale, 6 * scale);
		g.setColor(new Color(235, 203, 141, 190));
		g.fillOval(x + width - 9 * scale, y + 6 * scale, 3 * scale, 3 * scale);
		g.fillOval(x + width - 9 * scale, y + height - 9 * scale, 3 * scale, 3 * scale);
	}

	// Handles the drawVillageEmblem operation.
	private void drawVillageEmblem(Graphics2D g, int x, int y, int size) {
		g.setColor(new Color(225, 190, 113));
		g.fillPolygon(new int[] { x, x + size / 2, x + size },
				new int[] { y + size / 3, y, y + size / 3 }, 3);
		g.setColor(new Color(73, 46, 30));
		g.fillRect(x + size / 7, y + size / 3, size * 5 / 7, size / 2);
		g.setColor(new Color(242, 218, 167));
		g.drawRect(x + size / 3, y + size / 2, size / 5, size / 3);
	}

	// Handles the loadVillageBoard operation.
	private static BufferedImage loadVillageBoard() {
		Path asset = LoadSave.GetProjectRoot().resolve("pananakop_modern_assets")
				.resolve("Environment")
				.resolve("Cartoon_Medieval_Field_Work_Level_Set_Environment - Quest Board.png");
		try {
			return ImageIO.read(asset.toFile());
		} catch (IOException | RuntimeException exception) {
			return null;
		}
	}

	// Handles the reset operation.
	public void reset() {
		openingActionPerformed = false;
		for (int i = 0; i < GATES.length; i++) {
			openGates[i] = false;
			level.setTutorialGateOpen(GATES[i], false);
		}
	}

	// Performs the lessonAt operation.
	private int lessonAt(int tileX) {
		for (int i = 0; i < LESSONS.length; i++)
			if (tileX >= LESSONS[i][0] && tileX < LESSONS[i][1])
				return i;
		return LESSONS.length - 1;
	}

	// Performs the firstClosedGate operation.
	private int firstClosedGate() {
		for (int i = 0; i < openGates.length; i++)
			if (!openGates[i])
				return i;
		return -1;
	}

	// Performs the countEnemiesForGate operation.
	private int countEnemiesForGate(int gate) {
		int firstTile = gate == 0 ? 0 : GATES[gate - 1] + 1;
		int count = 0;
		for (int tile = firstTile; tile <= GATES[gate]; tile++)
			if (enemies.hasActiveEnemyBetweenTiles(tile, tile))
				count++;
		return count;
	}
}
