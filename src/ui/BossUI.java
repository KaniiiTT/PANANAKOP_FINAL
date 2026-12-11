package ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.RadialGradientPaint;


import entities.Enemy;
import entities.Boss;
import entities.Player;
import main.Game;
import audio.EnemySound;
import static utilz.Constants.EnemyConstants.DEAD;
import utilz.SoundManager;

/**
 * Elden Ring styled boss health bar plus Magellan's introduction subtitles.
 *
 * - Thin, wide bar with a gold hairline frame and the boss name above it.
 * - A pale "chip" bar trails behind the red fill after a hit and then drains.
 * - Total recent damage is shown as a number above the right end of the bar.
 * - Dialogue is a small shadowed subtitle (no box) under the bar so it does not
 *   cover the playfield, and it fades in/out per line.
 *
 * Timings are in update ticks (the game runs at 200 UPS).
 */
public class BossUI {
	private static final int INTRO_LINE_TICKS = 240;
	private static final int INTRO_RANGE_TILES = 8;
	private static final String[] MAGELLAN_LINES = {
			"So... you finally arrived.",
			"You dare challenge Magellan?",
			"Kukuku... your journey ends here!"
	};
	private static final String[] MAGELLAN_DEATH_LINES = {
			"No... this cannot be my fate...",
			"History will remember my name..."
	};
	private static final String[] ESPINOSA_LINES = {
			"In the name of the King, stand down!",
			"You will not pass me, native."
	};
	private static final String[] GORILLA_LINES = {
			"*ROOOAAARRR!*"
	};

	private String[] introLines = MAGELLAN_LINES;
	private String speaker = "Magellan";
	private String bossName = "Ferdinand Magellan";
	private Enemy trackedBoss;
	private final java.util.Set<String> introducedBosses = new java.util.HashSet<>();

	private static final int FADE_IN_TICKS = 60;
	private static final int CHIP_DELAY_TICKS = 100; // pause before the chip bar drains
	private static final int DAMAGE_SHOW_TICKS = 400; // how long the damage number stays
	private static final int LINE_FADE_TICKS = 30;
	private static final int DEATH_CINEMATIC_TICKS = 520;
	private static final int DEATH_CINEMATIC_EXIT_TICKS = 180;
	private static final float DEATH_CINEMATIC_EASE_PER_TICK = 1f / 120f;

	private static final Color GOLD = new Color(196, 164, 96);
	private static final Color GOLD_DARK = new Color(110, 88, 48);
	private static final Color NAME_COLOR = new Color(232, 224, 205);

	// cinematic (dialogue) camera
	private static final float MAX_ZOOM = 1.45f;
	private static final float CINEMATIC_EASE_PER_TICK = 1f / 70f;
	private static final int SHAKE_TICKS = 50;
	private float cinematic; // 0 = normal, 1 = full zoom/effects
	private int shakeTicks;
	private float focusX, focusY; // boss center in world coordinates
	private java.awt.geom.AffineTransform savedTransform;

	// ---- boss lock: bosses call BossUI.isLocked(this) at the top of update() and just idle while true
	/** If true, the boss also stays idle from the moment it is shown until its intro dialogue has finished. */
	private static final boolean LOCK_UNTIL_INTRO = true;
	private static boolean locked;
	private static Enemy lockedBoss;

	/** True while this boss must stand idle (intro not played yet, or dialogue in progress). */
	public static boolean isLocked(Enemy boss) {
		return locked && boss == lockedBoss;
	}

	private static boolean dialogueActive;
	private static Enemy deathDialogueBoss;
	private boolean deathDialogue;
	private boolean deathDialoguePlayed;
	private boolean deathCinematicActive;

	/** True only while the dialogue is playing: use it to freeze the player's input. */
	public static boolean isDialogueActive() {
		return dialogueActive;
	}

	/** True while the improved Magellan death dialogue is holding its death animation. */
	public static boolean isDeathDialogueActive(Enemy boss) {
		return boss != null && deathDialogueBoss == boss && dialogueActive;
	}

	private int dialogueTicks;
	private int dialogueLine;
	private int deathCinematicTicks;
	private int deathCinematicExitTicks;

	// bar state
	private int fadeTicks;
	private float chipHealth = -1;
	private int chipDelay;
	private int lastHealth = -1;
	private int recentDamage;
	private int damageTimer;

	// Initializes this object.
	public BossUI() {
	}

	// Handles the update operation.
	public void update(Player player, Enemy boss) {
		if (boss == null || !boss.isActive()) {
			if (deathCinematicActive || deathCinematicTicks > 0 || deathCinematicExitTicks > 0) {
				deathCinematicActive = false;
				deathCinematicTicks = 0;
				if (deathCinematicExitTicks <= 0)
					deathCinematicExitTicks = DEATH_CINEMATIC_EXIT_TICKS;
				cinematic = Math.max(0f, cinematic - DEATH_CINEMATIC_EASE_PER_TICK);
				deathCinematicExitTicks--;
				if (cinematic > 0f || deathCinematicExitTicks > 0)
					return;
			}
			locked = false;
			lockedBoss = null;
			dialogueActive = false;
			cinematic = 0;
			shakeTicks = 0;
			dialogueTicks = 0;
			deathDialogueBoss = null;
			deathDialogue = false;
			deathDialoguePlayed = false;
			deathCinematicActive = false;
			deathCinematicTicks = 0;
			deathCinematicExitTicks = 0;
			fadeTicks = 0;
			chipHealth = -1;
			lastHealth = -1;
			recentDamage = 0;
			damageTimer = 0;
			return;
		}

		if (boss != trackedBoss)
			switchBoss(boss);

		updateBar(boss);
		focusX = boss.getHitbox().x + boss.getHitbox().width / 2;
		focusY = boss.getHitbox().y + boss.getHitbox().height / 2;

		String key = boss.getClass().getSimpleName();
		if (boss.getState() == DEAD && !deathCinematicActive && typeIsGorillaOrEspinosa(boss)) {
			deathCinematicActive = true;
			deathCinematicTicks = DEATH_CINEMATIC_TICKS;
			shakeTicks = SHAKE_TICKS;
		} else if (boss.getState() == DEAD && !deathDialogue && !deathDialoguePlayed && typeIsMagellan(boss)) {
			deathDialogue = true;
			deathDialogueBoss = boss;
			introLines = MAGELLAN_DEATH_LINES;
			speaker = "Magellan";
			bossName = "Ferdinand Magellan";
			dialogueLine = 0;
			dialogueTicks = INTRO_LINE_TICKS * introLines.length;
			shakeTicks = SHAKE_TICKS;
		} else if (boss.getState() != DEAD && !introducedBosses.contains(key) && isPlayerNearBoss(player, boss)) {
			introducedBosses.add(key);
			if (typeIsMagellan(boss))
				SoundManager.enemySound(EnemySound.MAG_INTRO_LAUGH);
			dialogueLine = 0;
			dialogueTicks = INTRO_LINE_TICKS * introLines.length;
			shakeTicks = SHAKE_TICKS;
		}

		// ease the cinematic camera in while talking and out afterwards
		if (dialogueTicks > 0)
			cinematic = Math.min(1f, cinematic + CINEMATIC_EASE_PER_TICK);
		else if (deathCinematicTicks > 0)
			cinematic = Math.min(1f, cinematic + DEATH_CINEMATIC_EASE_PER_TICK);
		else if (deathCinematicExitTicks > 0)
			cinematic = Math.max(0f, cinematic - DEATH_CINEMATIC_EASE_PER_TICK);
		else
			cinematic = Math.max(0f, cinematic - CINEMATIC_EASE_PER_TICK);
		if (shakeTicks > 0)
			shakeTicks--;
		if (deathCinematicTicks > 0)
			deathCinematicTicks--;
		if (deathCinematicTicks == 0 && deathCinematicActive) {
			deathCinematicActive = false;
			deathCinematicExitTicks = DEATH_CINEMATIC_EXIT_TICKS;
		}
		if (deathCinematicExitTicks > 0)
			deathCinematicExitTicks--;

		lockedBoss = boss;
		dialogueActive = dialogueTicks > 0;
		locked = dialogueTicks > 0 || (LOCK_UNTIL_INTRO && !introducedBosses.contains(key));

		if (dialogueTicks > 0) {
			dialogueTicks--;
			dialogueLine = Math.min(introLines.length - 1,
					(INTRO_LINE_TICKS * introLines.length - dialogueTicks) / INTRO_LINE_TICKS);
		}
		if (deathDialogue && dialogueTicks <= 0) {
			deathDialogue = false;
			deathDialoguePlayed = true;
			deathDialogueBoss = null;
			dialogueActive = false;
		}
	}

	// Performs the typeIsMagellan operation.
	private static boolean typeIsMagellan(Enemy boss) {
		return boss.getClass().getSimpleName().equals("MagellanImproved");
	}

	// Performs the typeIsGorillaOrEspinosa operation.
	private static boolean typeIsGorillaOrEspinosa(Enemy boss) {
		String type = boss.getClass().getSimpleName();
		return type.equals("Gorilla") || type.equals("Espinosa");
	}

	/** Called whenever the boss being shown changes: picks name/lines and resets the bar. */
	private void switchBoss(Enemy boss) {
		trackedBoss = boss;
		String type = boss.getClass().getSimpleName().toLowerCase();
		if (boss instanceof Boss bossEntity)
			bossName = bossEntity.getBossName();
		if (type.contains("espinosa")) {
			speaker = "Espinosa";
			introLines = ESPINOSA_LINES;
		} else if (type.contains("gorilla")) {
			speaker = "Gorilla";
			introLines = GORILLA_LINES;
		} else {
			speaker = "Magellan";
			introLines = MAGELLAN_LINES;
		}
		dialogueTicks = 0;
		deathDialogue = false;
		deathDialoguePlayed = false;
		deathCinematicActive = false;
		deathCinematicTicks = 0;
		deathCinematicExitTicks = 0;
		if (deathDialogueBoss == boss) deathDialogueBoss = null;
		dialogueLine = 0;
		fadeTicks = 0;
		chipHealth = -1;
		chipDelay = 0;
		lastHealth = -1;
		recentDamage = 0;
		damageTimer = 0;
	}

	// Handles the updateBar operation.
	private void updateBar(Enemy boss) {
		if (fadeTicks < FADE_IN_TICKS)
			fadeTicks++;

		int health = Math.max(0, boss.getHealth());
		if (lastHealth < 0) {
			lastHealth = health;
			chipHealth = health;
		}

		if (health < lastHealth) {
			recentDamage += lastHealth - health;
			damageTimer = DAMAGE_SHOW_TICKS;
			chipDelay = CHIP_DELAY_TICKS;
		} else if (health > lastHealth) {
			// healed or phase change: snap the chip bar up
			chipHealth = Math.max(chipHealth, health);
		}
		lastHealth = health;

		if (chipDelay > 0) {
			chipDelay--;
		} else if (chipHealth > health) {
			float drain = Math.max(0.15f, boss.getMaxHealth() / 600f);
			chipHealth = Math.max(health, chipHealth - drain);
		}

		if (damageTimer > 0) {
			damageTimer--;
			if (damageTimer == 0)
				recentDamage = 0;
		}
	}

	// ---------------------------------------------------------------- cinematic API

	/** True while the boss dialogue is playing (use it to freeze player/boss input and AI). */
	public boolean isCinematic() {
		return dialogueTicks > 0;
	}

	/** 1.0 normally, eases up to MAX_ZOOM during dialogue. */
	public float getZoom() {
		return 1f + (MAX_ZOOM - 1f) * smooth(cinematic);
	}

	// Performs the smooth operation.
	private static float smooth(float t) {
		return t * t * (3f - 2f * t);
	}

	/**
	 * Call right before drawing the world (level, enemies, player). It zooms toward the
	 * boss and adds a short screen shake when the dialogue starts. Pair with endCamera().
	 *
	 * @param xLvlOffset the horizontal level scroll offset the game already uses
	 * @param yLvlOffset vertical scroll offset, or 0 if the game does not scroll vertically
	 */
	public void beginCamera(Graphics2D g, int xLvlOffset, int yLvlOffset) {
		savedTransform = g.getTransform();
		float e = smooth(cinematic);
		if (e <= 0f && shakeTicks <= 0)
			return;

		float cx = Game.GAME_WIDTH / 2f;
		float cy = Game.GAME_HEIGHT / 2f;
		float bossX = focusX - xLvlOffset;
		float bossY = focusY - yLvlOffset;
		// slide the view from the normal center toward the boss while zooming
		float viewX = cx + (bossX - cx) * e;
		float viewY = cy + (bossY - cy) * e;
		float zoom = getZoom();

		float shakeX = 0, shakeY = 0;
		if (shakeTicks > 0) {
			float k = shakeTicks / (float) SHAKE_TICKS;
			float amp = 5f * Game.SCALE * k * k;
			shakeX = (float) Math.sin(shakeTicks * 1.9f) * amp;
			shakeY = (float) Math.cos(shakeTicks * 2.7f) * amp * 0.6f;
		}

		g.translate(cx + shakeX, cy + shakeY);
		g.scale(zoom, zoom);
		g.translate(-viewX, -viewY);
	}

	// Performs the endCamera operation.
	public void endCamera(Graphics2D g) {
		if (savedTransform != null) {
			g.setTransform(savedTransform);
			savedTransform = null;
		}
	}

	/** Letterbox bars and a vignette, drawn over the world during the dialogue. */
	private void drawCinematicEffects(Graphics2D g, int scale) {
		float e = smooth(cinematic);
		if (e <= 0f)
			return;
		int w = Game.GAME_WIDTH, h = Game.GAME_HEIGHT;

		// vignette
		float radius = Math.max(w, h) * 0.75f;
		RadialGradientPaint vignette = new RadialGradientPaint(w / 2f, h / 2f, radius,
				new float[] { 0.45f, 1f },
				new Color[] { new Color(0, 0, 0, 0), new Color(10, 0, 4, (int) (190 * e)) });
		g.setPaint(vignette);
		g.fillRect(0, 0, w, h);

		// slight warm-red tint for tension
		g.setColor(new Color(90, 10, 10, (int) (36 * e)));
		g.fillRect(0, 0, w, h);

		// letterbox bars
		int bar = (int) (46 * scale * e);
		g.setColor(Color.BLACK);
		g.fillRect(0, 0, w, bar);
		g.fillRect(0, h - bar, w, bar);
		g.setColor(GOLD_DARK);
		g.fillRect(0, bar, w, Math.max(1, scale / 2));
		g.fillRect(0, h - bar - Math.max(1, scale / 2), w, Math.max(1, scale / 2));
	}

	// Handles the draw operation.
	public void draw(Graphics graphics, Enemy boss) {
		if (boss == null || !boss.isActive())
			return;

		Graphics2D g = (Graphics2D) graphics.create();
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		int scale = Math.max(1, Math.round(Game.SCALE));
		float fade = Math.min(1f, fadeTicks / (float) FADE_IN_TICKS);
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade));

		drawCinematicEffects(g, scale);

		int barWidth = 300 * scale;
		int barHeight = 6 * scale;
		int x = (Game.GAME_WIDTH - barWidth) / 2;
		int y = 22 * scale;

		drawName(g, x, y, barWidth, scale);
		drawBar(g, boss, x, y, barWidth, barHeight, scale);

		if (dialogueTicks > 0)
			drawDialogue(g, cinematic > 0.6f ? Game.GAME_HEIGHT - 18 * scale : y + barHeight + 18 * scale, scale);

		g.dispose();
	}

	// Handles the drawName operation.
	private void drawName(Graphics2D g, int x, int y, int barWidth, int scale) {
		g.setFont(new Font(Font.SERIF, Font.BOLD, 13 * scale));
		drawShadowText(g, bossName, x + 2 * scale, y - 6 * scale, NAME_COLOR, scale);

		if (recentDamage > 0) {
			float a = Math.min(1f, damageTimer / 60f);
			g.setFont(new Font(Font.SERIF, Font.BOLD, 12 * scale));
			String text = String.valueOf(recentDamage);
			FontMetrics fm = g.getFontMetrics();
			Color c = new Color(240, 232, 215, Math.max(0, Math.min(255, (int) (255 * a))));
			drawShadowText(g, text, x + barWidth - fm.stringWidth(text) - 2 * scale, y - 6 * scale, c, scale);
		}
	}

	// Handles the drawBar operation.
	private void drawBar(Graphics2D g, Enemy boss, int x, int y, int w, int h, int scale) {
		int max = Math.max(1, boss.getMaxHealth());
		float healthRatio = Math.max(0f, Math.min(1f, boss.getHealth() / (float) max));
		float chipRatio = Math.max(healthRatio, Math.min(1f, chipHealth / max));

		// soft dark backing so the bar reads on any background
		g.setColor(new Color(0, 0, 0, 150));
		g.fillRect(x - 3 * scale, y - 3 * scale, w + 6 * scale, h + 6 * scale);

		// empty track
		g.setColor(new Color(34, 10, 12));
		g.fillRect(x, y, w, h);

		// chip (recent damage) bar
		int chipW = Math.round(w * chipRatio);
		g.setColor(new Color(214, 170, 62));
		g.fillRect(x, y, chipW, h);

		// current health
		int hpW = Math.round(w * healthRatio);
		if (hpW > 0) {
			g.setPaint(new GradientPaint(0, y, new Color(206, 48, 44), 0, y + h, new Color(112, 14, 18)));
			g.fillRect(x, y, hpW, h);
			g.setColor(new Color(255, 150, 130, 110));
			g.fillRect(x, y, hpW, Math.max(1, scale));
		}

		// gold hairline frame
		g.setColor(GOLD_DARK);
		g.drawRect(x - scale, y - scale, w + 2 * scale - 1, h + 2 * scale - 1);
		g.setColor(GOLD);
		g.drawRect(x - 2 * scale, y - 2 * scale, w + 4 * scale - 1, h + 4 * scale - 1);

		// small diamond ornaments on the ends
		drawDiamond(g, x - 5 * scale, y + h / 2, 3 * scale);
		drawDiamond(g, x + w + 5 * scale, y + h / 2, 3 * scale);
	}

	// Handles the drawDiamond operation.
	private void drawDiamond(Graphics2D g, int cx, int cy, int r) {
		int[] xs = { cx, cx + r, cx, cx - r };
		int[] ys = { cy - r, cy, cy + r, cy };
		g.setColor(GOLD);
		g.fillPolygon(xs, ys, 4);
		g.setColor(GOLD_DARK);
		g.drawPolygon(xs, ys, 4);
	}

	/** Small subtitle under the bar: no panel, just shadowed text that fades per line. */
	private void drawDialogue(Graphics2D g, int y, int scale) {
		int lineElapsed = INTRO_LINE_TICKS - 1 - ((dialogueTicks - 1) % INTRO_LINE_TICKS);
		float a = 1f;
		if (lineElapsed < LINE_FADE_TICKS)
			a = lineElapsed / (float) LINE_FADE_TICKS;
		else if (lineElapsed > INTRO_LINE_TICKS - LINE_FADE_TICKS)
			a = (INTRO_LINE_TICKS - lineElapsed) / (float) LINE_FADE_TICKS;
		a = Math.max(0f, Math.min(1f, a));
		int alpha = (int) (255 * a);

		String line = introLines[dialogueLine];
		g.setFont(new Font(Font.SERIF, Font.ITALIC, 12 * scale));
		FontMetrics fm = g.getFontMetrics();
		String speakerLabel = this.speaker + ": ";
		int total = fm.stringWidth(speakerLabel) + fm.stringWidth(line);
		int x = (Game.GAME_WIDTH - total) / 2;

		drawShadowText(g, speakerLabel, x, y, new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), alpha), scale);
		drawShadowText(g, line, x + fm.stringWidth(speakerLabel), y, new Color(240, 236, 226, alpha), scale);
	}

	// Handles the drawShadowText operation.
	private void drawShadowText(Graphics2D g, String text, int x, int y, Color color, int scale) {
		int o = Math.max(1, scale);
		g.setColor(new Color(0, 0, 0, Math.min(200, color.getAlpha())));
		g.drawString(text, x + o, y + o);
		g.drawString(text, x - o, y + o);
		g.setColor(color);
		g.drawString(text, x, y);
	}

	// Returns or checks isPlayerNearBoss.
	private boolean isPlayerNearBoss(Player player, Enemy boss) {
		float playerCenter = player.getHitbox().x + player.getHitbox().width / 2;
		float bossCenter = boss.getHitbox().x + boss.getHitbox().width / 2;
		return Math.abs(playerCenter - bossCenter) <= Game.TILES_SIZE * INTRO_RANGE_TILES;
	}

	// Handles the reset operation.
	public void reset() {
		dialogueTicks = 0;
		dialogueLine = 0;
		locked = false;
		lockedBoss = null;
		dialogueActive = false;
		deathDialogueBoss = null;
		deathDialogue = false;
		deathDialoguePlayed = false;
		deathCinematicActive = false;
		deathCinematicTicks = 0;
		deathCinematicExitTicks = 0;
		cinematic = 0;
		shakeTicks = 0;
		savedTransform = null;
		introducedBosses.clear();
		trackedBoss = null;
		fadeTicks = 0;
		chipHealth = -1;
		chipDelay = 0;
		lastHealth = -1;
		recentDamage = 0;
		damageTimer = 0;
	}
}
