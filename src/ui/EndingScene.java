package ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import entities.Player;
import main.Game;
import utilz.Constants.PlayerConstants;
import utilz.LoadSave;

/**
 * Ending scene, played in the last stage right after Magellan is defeated (Battle of Mactan, April 27, 1521).
 *
 * <p>It is staged inside the real level: Playing draws the parallax background, tiles and ground life, then this class
 * draws the actors and dialogue on top. Everything comes from existing game assets: the hero the player chose
 * (through {@link Player#renderPose}), the last frame of Magellan's own death animation, and the conquistador sheet.
 *
 * <p>Controls: SPACE / ENTER / left click advance the dialogue (the first press completes the typewriter text),
 * ESC skips the scene. Dialogue also advances by itself after a reading delay.
 */
public class EndingScene {

	// ------------------------------------------------------------------ script
	private enum StepType { TITLE, FADE_IN, CUT_OUT, LINE, MOVE, WAIT, FADE_OUT }

	private enum Who {
		NARRATOR(null), MAGELLAN("FERDINAND MAGELLAN"), LAPULAPU("LAPULAPU"), SOLDIER("SPANISH SOLDIER");

		private final String label;

		// Initializes this object.
		Who(String label) {
			this.label = label;
		}
	}

	private enum Pose { IDLE, WALK, ATTACK }

	private static final class Step {
		private final StepType type;
		private final Who who;
		private final String text;
		private final String subtitle; // title cards only
		private final float duration;
		private final Runnable begin;

		// Initializes this object.
		private Step(StepType type, Who who, String text, String subtitle, float duration, Runnable begin) {
			this.type = type;
			this.who = who;
			this.text = text;
			this.subtitle = subtitle;
			this.duration = duration;
			this.begin = begin;
		}
	}

	// ----------------------------------------------------------------- actors
	private static final class Actor {
		private float x; // screen x of the feet, as a fraction of Game.GAME_WIDTH
		private float targetX;
		private boolean faceRight = true;
		private boolean visible = true;
		private float speed = 1f; // multiplier on the walking speed
		private Pose forced; // ATTACK etc.; null = idle / walk chosen from movement
		private float animTime;

		// Performs the moving operation.
		private boolean moving() {
			return Math.abs(targetX - x) > 0.002f;
		}

		// Performs the pose operation.
		private Pose pose() {
			if (forced != null)
				return forced;
			return moving() ? Pose.WALK : Pose.IDLE;
		}

		// Performs the force operation.
		private void force(Pose pose) {
			if (forced != pose)
				animTime = 0f;
			forced = pose;
		}
	}

	/** A run of frames cut from an existing sheet. */
	private static final class Strip {
		private final BufferedImage[] frames;
		private final int pad; // transparent native rows under the boots

		// Initializes this object.
		private Strip(BufferedImage[] frames, int pad) {
			this.frames = frames;
			this.pad = pad;
		}
	}

	// ---------------------------------------------------------------- timing
	private static final float WALK_SPEED = 0.115f; // screen widths per second
	private static final float IDLE_FRAME = 0.15f;
	private static final float WALK_FRAME = 0.085f;
	private static final float ATTACK_FRAME = 0.075f;
	private static final float CHARS_PER_SECOND = 60f;
	private static final float AUTO_ADVANCE_BASE = 1.2f;
	private static final float AUTO_ADVANCE_PER_CHAR = 0.032f;

	// --------------------------------------------------------------- state
	private final BufferedImage dialogBox = LoadSave.GetSpriteAtlas("menu/dialog_box.png");
	private final List<Step> steps = new ArrayList<>();
	private final Actor hero = new Actor();
	private final Actor magellan = new Actor();
	private final Actor[] guards = { new Actor(), new Actor(), new Actor() };

	private Strip guardIdle, guardWalk, guardAttack;
	private Strip magellanFallen;
	private boolean magellanIsFallen;
	private float stepStartAlpha;
	private float guardAnchorX; // native px: where the feet are inside a conquistador frame
	private BufferedImage magellanPortrait, heroPortrait, soldierPortrait;

	private Player player;
	private java.util.function.IntUnaryOperator floorProbe; // screen x (px) -> floor y (px); null = one flat floor
	private Runnable onFinished;
	private boolean active;
	private float floorY;
	private int stepIndex;
	private float stepTime;
	private float blackAlpha;
	private float typed;
	private boolean lineComplete;
	private float completeTime;
	private float globalTime;

	// cached text layout
	private List<String> wrapped = new ArrayList<>();
	private int layoutStep = -1, layoutFontSize = -1, layoutWidth = -1;
	private Font textFont;
	private int lastGradientHeight = -1;
	private GradientPaint topShade, bottomShade;

	// -------------------------------------------------------------------- API
	/** Lets actors stand on uneven ground: maps a screen x in pixels to the floor's y in pixels. */
	public void setFloorProbe(java.util.function.IntUnaryOperator probe) {
		this.floorProbe = probe;
	}

	// Performs the floorAt operation.
	private float floorAt(float screenFraction) {
		if (floorProbe == null)
			return floorY;
		return floorProbe.applyAsInt(Math.round(screenFraction * Game.GAME_WIDTH));
	}

	// Returns or checks isActive.
	public boolean isActive() {
		return active;
	}

	/**
	 * Starts the ending scene.
	 *
	 * @param heroScreenX where the hero stands, as a fraction of the screen width (the ending keeps him where the
	 *                    player stood when Magellan fell)
	 */
	public void start(Player player, float floorY, float heroScreenX, Runnable onFinished) {
		this.player = player;
		this.floorY = floorY;
		this.onFinished = onFinished;
		loadSprites();
		heroPortrait = bust(player.getPoseFrame(PlayerConstants.IDLE, 0));
		float x = Math.max(0.15f, Math.min(0.85f, heroScreenX));
		int side = x < 0.5f ? 1 : -1; // the soldiers stand on the side with more room
		resetActors(x, side);
		buildEndingScript(side);
		stepIndex = -1;
		blackAlpha = 0f;
		globalTime = 0f;
		active = true;
		nextStep();
	}

	// Handles the update operation.
	public void update(float dt) {
		if (!active)
			return;
		globalTime += dt;
		updateActors(dt);
		stepTime += dt;
		Step step = steps.get(stepIndex);
		switch (step.type) {
		case TITLE:
			blackAlpha = 1f;
			if (stepTime >= step.duration)
				nextStep();
			break;
		case FADE_IN:
			blackAlpha = Math.max(0f, 1f - stepTime / step.duration);
			if (stepTime >= step.duration) {
				blackAlpha = 0f;
				nextStep();
			}
			break;
		case CUT_OUT:
			blackAlpha = Math.min(1f, stepTime / step.duration);
			if (stepTime >= step.duration) {
				blackAlpha = 1f;
				nextStep();
			}
			break;
		case WAIT:
			if (stepTime >= step.duration)
				nextStep();
			break;
		case MOVE:
			if (!anyoneWalking() || stepTime > step.duration)
				nextStep();
			break;
		case LINE:
			typed = Math.min(step.text.length(), typed + CHARS_PER_SECOND * dt);
			if (typed >= step.text.length()) {
				if (!lineComplete) {
					lineComplete = true;
					completeTime = 0f;
				}
				completeTime += dt;
				if (completeTime > AUTO_ADVANCE_BASE + step.text.length() * AUTO_ADVANCE_PER_CHAR)
					nextStep();
			}
			break;
		case FADE_OUT:
			blackAlpha = stepStartAlpha + (1f - stepStartAlpha) * Math.min(1f, stepTime / step.duration);
			if (stepTime >= step.duration)
				finish();
			break;
		}
	}

	// Performs the keyPressed operation.
	public void keyPressed(KeyEvent e) {
		switch (e.getKeyCode()) {
		case KeyEvent.VK_SPACE:
		case KeyEvent.VK_ENTER:
			advance();
			break;
		case KeyEvent.VK_ESCAPE:
			skip();
			break;
		default:
			break;
		}
	}

	// Performs the mousePressed operation.
	public void mousePressed(MouseEvent e) {
		if (e.getButton() == MouseEvent.BUTTON1)
			advance();
	}

	/** Completes the typewriter text, or moves on to the next beat of the story. */
	public void advance() {
		if (!active || stepIndex < 0)
			return;
		Step step = steps.get(stepIndex);
		if (step.type != StepType.LINE)
			return;
		if (typed < step.text.length()) {
			typed = step.text.length();
		} else {
			nextStep();
		}
	}

	/** Jumps straight to the closing fade. */
	public void skip() {
		if (!active || steps.get(stepIndex).type == StepType.FADE_OUT)
			return;
		stepIndex = steps.size() - 2;
		nextStep();
	}

	// ----------------------------------------------------------------- script
	// Handles the buildEndingScript operation.
	private void buildEndingScript(int side) {
		steps.clear();
		final float away = side > 0 ? 1.25f : -0.25f; // where the soldiers run to
		steps.add(step(StepType.WAIT, null, "", 0.6f, null));
		steps.add(line(Who.NARRATOR,
				"On the shore of Mactan, Ferdinand Magellan falls, struck down by the very people he came to subdue.",
				null));
		steps.add(line(Who.SOLDIER, "The captain is dead! Back to the boats, retreat!", () -> {
			for (Actor guard : guards) {
				guard.speed = 1.7f;
				guard.targetX = away;
			}
		}));
		steps.add(step(StepType.MOVE, null, "", 6f, null));
		steps.add(line(Who.LAPULAPU, "Let the sea carry you home, strangers. Mactan is not yours to take.", null));
		steps.add(line(Who.NARRATOR,
				"April 27, 1521. The Battle of Mactan ends in victory for Lapulapu and his warriors, one of the "
						+ "earliest recorded acts of resistance against foreign conquest in the Philippines.",
				null));
		steps.add(line(Who.NARRATOR,
				"But the story is not over. In 1565, Spain returns with Miguel L\u00f3pez de Legazpi, and the long "
						+ "years of conquest begin.",
				null));
		steps.add(line(Who.LAPULAPU, "Let them return. We will stand again. This land will always be ours.",
				() -> hero.force(Pose.ATTACK)));
		steps.add(step(StepType.WAIT, null, "", 0.6f, () -> hero.force(null)));
		steps.add(step(StepType.CUT_OUT, null, "", 1.0f, null));
		steps.add(card("LAPULAPU", "Hero of Mactan  ·  April 27, 1521", 3.6f));
		steps.add(card("PANANAKOP", "Thank you for playing", 3.6f));
		steps.add(step(StepType.FADE_OUT, null, "", 0.4f, null));
	}

	// Performs the step operation.
	private static Step step(StepType type, Who who, String text, float duration, Runnable begin) {
		return new Step(type, who, text, "", duration, begin);
	}

	// Performs the line operation.
	private static Step line(Who who, String text, Runnable begin) {
		return new Step(StepType.LINE, who, text, "", 0f, begin);
	}

	// Performs the card operation.
	private static Step card(String title, String subtitle, float duration) {
		return new Step(StepType.TITLE, null, title, subtitle, duration, null);
	}

	// Performs the nextStep operation.
	private void nextStep() {
		stepIndex++;
		if (stepIndex >= steps.size()) {
			finish();
			return;
		}
		stepTime = 0f;
		stepStartAlpha = blackAlpha;
		typed = 0f;
		lineComplete = false;
		completeTime = 0f;
		Step step = steps.get(stepIndex);
		if (step.begin != null)
			step.begin.run();
	}

	// Performs the finish operation.
	private void finish() {
		if (!active)
			return;
		active = false;
		if (onFinished != null)
			onFinished.run();
	}

	// ----------------------------------------------------------------- actors
	// Handles the resetActors operation.
	private void resetActors(float heroX, int side) {
		magellan.speed = 1f;
		magellan.forced = null;
		hero.forced = null;
		hero.speed = 1f;
		magellanIsFallen = false;
		{
			hero.x = hero.targetX = heroX;
			hero.faceRight = side > 0;
			hero.visible = true;
			// Magellan lies defeated between the hero and the soldiers, face-down toward the hero's side.
			magellanIsFallen = true;
			magellan.x = magellan.targetX = heroX + side * 0.14f;
			magellan.faceRight = side > 0;
			for (int i = 0; i < guards.length; i++) {
				guards[i].x = guards[i].targetX = heroX + side * (0.28f + 0.06f * i);
				guards[i].faceRight = side < 0; // facing the hero
				guards[i].forced = null;
				guards[i].speed = 1f;
			}
		}
	}

	// Performs the anyoneWalking operation.
	private boolean anyoneWalking() {
		if (hero.moving() || magellan.moving())
			return true;
		for (Actor guard : guards)
			if (guard.moving())
				return true;
		return false;
	}

	// Handles the updateActors operation.
	private void updateActors(float dt) {
		moveActor(hero, dt, 1.0f);
		moveActor(magellan, dt, 1.0f);
		for (int i = 0; i < guards.length; i++)
			moveActor(guards[i], dt, 1.0f);
	}

	// Handles the moveActor operation.
	private void moveActor(Actor a, float dt, float speedScale) {
		a.animTime += dt;
		if (!a.moving())
			return;
		float step = WALK_SPEED * speedScale * a.speed * dt;
		float delta = a.targetX - a.x;
		if (Math.abs(delta) <= step) {
			a.x = a.targetX;
		} else {
			a.x += Math.signum(delta) * step;
			// Keep the body pointing the way it walks, except while a pose is forced.
			if (a.forced == null)
				a.faceRight = delta > 0;
		}
	}

	// ---------------------------------------------------------------- sprites
	// Handles the loadSprites operation.
	private void loadSprites() {
		if (magellanFallen != null)
			return;
		BufferedImage idle = LoadSave.GetSpriteAtlas("MAGELLAN(improved)/magellan_phase1_idle.png");
		magellanPortrait = bust(grid(idle, 96, 96).frames[0]);

		BufferedImage guardSheet = LoadSave.GetSpriteAtlas(LoadSave.CONQUISTADOR_SPRITE);
		guardIdle = row(guardSheet, 96, 64, 4);
		guardWalk = row(guardSheet, 96, 64, 0);
		guardAttack = row(guardSheet, 96, 64, 1);
		guardAnchorX = footCenter(guardIdle.frames[0]);
		soldierPortrait = bust(guardIdle.frames[0]);
		BufferedImage death = LoadSave.GetSpriteAtlas("MAGELLAN(improved)/magellan_phase2_death.png");
		Strip deathFrames = grid(death, 96, 96);
		BufferedImage last = deathFrames.frames[deathFrames.frames.length - 1];
		magellanFallen = new Strip(new BufferedImage[] { last }, boots(last));
	}

	/** Cuts a sheet laid out left-to-right, top-to-bottom, dropping empty cells. */
	private static Strip grid(BufferedImage sheet, int cellW, int cellH) {
		int cols = sheet.getWidth() / cellW;
		int rows = sheet.getHeight() / cellH;
		List<BufferedImage> frames = new ArrayList<>();
		for (int i = 0; i < cols * rows; i++) {
			BufferedImage cell = sheet.getSubimage((i % cols) * cellW, (i / cols) * cellH, cellW, cellH);
			if (!isBlank(cell))
				frames.add(cell);
		}
		return new Strip(frames.toArray(new BufferedImage[0]), boots(frames.get(0)));
	}

	/** Cuts one row of a sheet, dropping empty cells. */
	private static Strip row(BufferedImage sheet, int cellW, int cellH, int rowIndex) {
		int cols = sheet.getWidth() / cellW;
		List<BufferedImage> frames = new ArrayList<>();
		for (int i = 0; i < cols; i++) {
			BufferedImage cell = sheet.getSubimage(i * cellW, rowIndex * cellH, cellW, cellH);
			if (!isBlank(cell))
				frames.add(cell);
		}
		return new Strip(frames.toArray(new BufferedImage[0]), boots(frames.get(0)));
	}

	// Returns or checks isBlank.
	private static boolean isBlank(BufferedImage image) {
		for (int y = 0; y < image.getHeight(); y++)
			for (int x = 0; x < image.getWidth(); x++)
				if ((image.getRGB(x, y) >>> 24) != 0)
					return false;
		return true;
	}

	/** Transparent rows under the boots, so the feet land exactly on the floor. */
	private static int boots(BufferedImage frame) {
		for (int y = frame.getHeight() - 1; y >= 0; y--)
			for (int x = 0; x < frame.getWidth(); x++)
				if ((frame.getRGB(x, y) >>> 24) != 0)
					return frame.getHeight() - 1 - y;
		return 0;
	}

	/** Mean x of the lowest opaque rows in the left part of the frame (the boots, not the sword tip). */
	private static float footCenter(BufferedImage frame) {
		long sum = 0, count = 0;
		int rows = 0;
		int maxX = Math.round(frame.getWidth() * 0.6f);
		for (int y = frame.getHeight() - 1; y >= 0 && rows < 4; y--) {
			boolean any = false;
			for (int x = 0; x < maxX; x++)
				if ((frame.getRGB(x, y) >>> 24) != 0) {
					sum += x;
					count++;
					any = true;
				}
			if (any)
				rows++;
		}
		return count == 0 ? frame.getWidth() / 2f : sum / (float) count + 0.5f;
	}

	/** Head-and-shoulders crop from a full-body frame, for the dialogue portrait. */
	private static BufferedImage bust(BufferedImage frame) {
		int minX = frame.getWidth(), maxX = -1, minY = frame.getHeight(), maxY = -1;
		for (int y = 0; y < frame.getHeight(); y++)
			for (int x = 0; x < frame.getWidth(); x++)
				if ((frame.getRGB(x, y) >>> 24) != 0) {
					minX = Math.min(minX, x);
					maxX = Math.max(maxX, x);
					minY = Math.min(minY, y);
					maxY = Math.max(maxY, y);
				}
		if (maxX < 0)
			return frame;
		int height = Math.max(8, Math.round((maxY - minY + 1) * 0.42f));
		int width = Math.min(frame.getWidth(), Math.max(height, Math.round(height * 1.05f)));
		int cx = (minX + maxX) / 2;
		int x0 = Math.max(0, Math.min(frame.getWidth() - width, cx - width / 2));
		int y0 = minY;
		height = Math.min(height, frame.getHeight() - y0);
		return frame.getSubimage(x0, y0, width, height);
	}

	// ------------------------------------------------------------------ draw
	// Handles the draw operation.
	public void draw(Graphics graphics) {
		if (!active)
			return;
		Graphics2D g = (Graphics2D) graphics.create();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		Step step = steps.get(stepIndex);

		if (step.type != StepType.TITLE) {
			drawWarmLight(g);
			drawActors(g);
			drawShade(g);
		}

		if (blackAlpha > 0f) {
			g.setColor(new Color(0f, 0f, 0f, Math.min(1f, blackAlpha)));
			g.fillRect(0, 0, Game.GAME_WIDTH, Game.GAME_HEIGHT);
		}

		if (step.type == StepType.TITLE)
			drawTitleCard(g, step);
		else if (step.type == StepType.LINE)
			drawDialogue(g, step);

		if (step.type != StepType.TITLE && step.type != StepType.FADE_OUT && step.type != StepType.CUT_OUT)
			drawSkipHint(g);
		g.dispose();
	}

	// Handles the drawWarmLight operation.
	private void drawWarmLight(Graphics2D g) {
		// A faint dawn tint over the scene, drawn under the actors so they keep their own colors.
		g.setColor(new Color(255, 196, 120, 22));
		g.fillRect(0, 0, Game.GAME_WIDTH, Game.GAME_HEIGHT);
	}

	// Handles the drawShade operation.
	private void drawShade(Graphics2D g) {
		int band = Math.round(Game.GAME_HEIGHT * 0.22f);
		if (band != lastGradientHeight) {
			lastGradientHeight = band;
			topShade = new GradientPaint(0, 0, new Color(0, 0, 0, 150), 0, band, new Color(0, 0, 0, 0));
			bottomShade = new GradientPaint(0, Game.GAME_HEIGHT - band, new Color(0, 0, 0, 0), 0, Game.GAME_HEIGHT,
					new Color(0, 0, 0, 150));
		}
		g.setPaint(topShade);
		g.fillRect(0, 0, Game.GAME_WIDTH, band);
		g.setPaint(bottomShade);
		g.fillRect(0, Game.GAME_HEIGHT - band, Game.GAME_WIDTH, band);
	}

	// Handles the drawActors operation.
	private void drawActors(Graphics2D g) {
		for (int i = guards.length - 1; i >= 0; i--)
			drawGuard(g, guards[i], i);
		drawMagellan(g);
		drawHero(g);
	}

	// Handles the drawHero operation.
	private void drawHero(Graphics2D g) {
		if (!hero.visible)
			return;
		Pose pose = hero.pose();
		int state;
		float frameTime;
		switch (pose) {
		case WALK:
			state = PlayerConstants.WALKING;
			frameTime = WALK_FRAME;
			break;
		case ATTACK:
			state = PlayerConstants.ATTACK;
			frameTime = ATTACK_FRAME;
			break;
		default:
			state = PlayerConstants.IDLE;
			frameTime = IDLE_FRAME;
			break;
		}
		int count = player.getPoseFrameCount(state);
		int frame = pose == Pose.ATTACK ? Math.min(count - 1, (int) (hero.animTime / frameTime))
				: (int) (hero.animTime / frameTime) % count;
		player.renderPose(g, state, frame, hero.x * Game.GAME_WIDTH, floorAt(hero.x), hero.faceRight);
	}

	// Handles the drawMagellan operation.
	private void drawMagellan(Graphics2D g) {
		// The last frame of his death animation: the same sprite the boss fight ends on.
		drawStrip(g, magellanFallen, 0, magellan.x, magellanFallen.frames[0].getWidth() / 2f, magellan.faceRight);
	}

	// Handles the drawGuard operation.
	private void drawGuard(Graphics2D g, Actor guard, int index) {
		Pose pose = guard.pose();
		Strip strip = pose == Pose.WALK ? guardWalk : pose == Pose.ATTACK ? guardAttack : guardIdle;
		float frameTime = pose == Pose.WALK ? WALK_FRAME : pose == Pose.ATTACK ? ATTACK_FRAME * 1.4f : IDLE_FRAME;
		// Offset the guards' animations so they do not move in lockstep.
		int frame = (int) ((guard.animTime + index * 0.11f) / frameTime) % strip.frames.length;
		drawStrip(g, strip, frame, guard.x, guardAnchorX, guard.faceRight);
	}

	// Handles the drawStrip operation.
	private void drawStrip(Graphics2D g, Strip strip, int frame, float screenFraction, float anchorNative,
			boolean faceRight) {
		BufferedImage image = strip.frames[frame];
		float scale = Game.SCALE;
		int w = Math.round(image.getWidth() * scale);
		int h = Math.round(image.getHeight() * scale);
		int anchor = Math.round(anchorNative * scale);
		int feetX = Math.round(screenFraction * Game.GAME_WIDTH);
		int y = Math.round(floorAt(screenFraction) + strip.pad * scale - h);
		if (faceRight) {
			g.drawImage(image, feetX - anchor, y, w, h, null);
		} else {
			int x = feetX - w + anchor;
			g.drawImage(image, x + w, y, -w, h, null);
		}
	}

	// ------------------------------------------------------------- title card
	// Handles the drawTitleCard operation.
	private void drawTitleCard(Graphics2D g, Step step) {
		float t = stepTime;
		float alpha = Math.min(1f, Math.min(t / 0.8f, (step.duration - t) / 0.8f));
		alpha = Math.max(0f, alpha);
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
		int cx = Game.GAME_WIDTH / 2;
		int cy = Game.GAME_HEIGHT / 2;

		Font big = new Font(Font.SERIF, Font.BOLD, Math.max(30, Math.round(64 * Game.SCALE)));
		g.setFont(big);
		drawCentered(g, step.text, cx, cy - Math.round(6 * Game.SCALE), new Color(236, 196, 104));

		Font small = new Font(Font.SERIF, Font.PLAIN, Math.max(14, Math.round(24 * Game.SCALE)));
		g.setFont(small);
		drawCentered(g, step.subtitle, cx, cy + Math.round(58 * Game.SCALE),
				new Color(226, 220, 205));

		int ruleW = Math.round(Game.GAME_WIDTH * 0.28f);
		g.setColor(new Color(236, 196, 104, 200));
		g.fillRect(cx - ruleW / 2, cy + Math.round(12 * Game.SCALE), ruleW, Math.max(2, Math.round(2 * Game.SCALE)));
		g.setComposite(AlphaComposite.SrcOver);
	}

	// Handles the drawCentered operation.
	private static void drawCentered(Graphics2D g, String text, int cx, int baseline, Color color) {
		FontMetrics fm = g.getFontMetrics();
		int x = cx - fm.stringWidth(text) / 2;
		g.setColor(new Color(0, 0, 0, 160));
		g.drawString(text, x + 2, baseline + 2);
		g.setColor(color);
		g.drawString(text, x, baseline);
	}

	// --------------------------------------------------------------- dialogue
	// Handles the drawDialogue operation.
	private void drawDialogue(Graphics2D g, Step step) {
		int boxW = Math.round(Game.GAME_WIDTH * 0.78f);
		int boxH = Math.round(boxW * dialogBox.getHeight() / (float) dialogBox.getWidth());
		int boxX = (Game.GAME_WIDTH - boxW) / 2;
		int boxY = Math.round(Game.GAME_HEIGHT * 0.035f);
		float appear = Math.min(1f, stepTime / 0.18f);
		if (blackAlpha > 0.6f)
			return;
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, appear)));
		g.drawImage(dialogBox, boxX, boxY + Math.round((1f - appear) * -8 * Game.SCALE), boxW, boxH, null);

		boolean hasPortrait = step.who != Who.NARRATOR;
		int padX = Math.round(boxW * 0.045f);
		int padY = Math.round(boxH * 0.17f);
		int innerX = boxX + padX;
		int innerY = boxY + padY;
		int innerW = boxW - padX * 2;
		int innerH = boxH - padY * 2;

		int textX = innerX;
		int textW = innerW;
		if (hasPortrait) {
			BufferedImage portrait = step.who == Who.MAGELLAN ? magellanPortrait
					: step.who == Who.SOLDIER ? soldierPortrait : heroPortrait;
			int size = innerH;
			int zoom = Math.max(1, size / Math.max(portrait.getWidth(), portrait.getHeight()));
			int pw = portrait.getWidth() * zoom;
			int ph = portrait.getHeight() * zoom;
			g.setColor(new Color(52, 38, 30, 235));
			g.fillRect(innerX, innerY, size, size);
			g.setColor(new Color(168, 132, 70));
			g.drawRect(innerX, innerY, size, size);
			int px = innerX + (size - pw) / 2;
			int py = innerY + size - ph;
			g.setClip(innerX + 1, innerY + 1, size - 1, size - 1);
			g.drawImage(portrait, px, py, pw, ph, null); // all sprite art faces right: toward the text
			g.setClip(null);
			textX = innerX + size + Math.round(padX * 0.7f);
			textW = innerW - size - Math.round(padX * 0.7f);
		}

		int fontSize = Math.max(13, Math.round(19 * Game.SCALE));
		int nameSize = Math.max(11, Math.round(14 * Game.SCALE));
		int nameBlock = hasPortrait ? Math.round(nameSize * 1.55f) : 0;

		layoutText(g, step, fontSize, textW, innerH - nameBlock);
		g.setFont(textFont);
		FontMetrics fm = g.getFontMetrics();

		int y = innerY;
		if (hasPortrait) {
			g.setFont(new Font(Font.SERIF, Font.BOLD, nameSize));
			g.setColor(new Color(138, 38, 30));
			g.drawString(step.who.label, textX, y + g.getFontMetrics().getAscent());
			g.setFont(textFont);
			y += nameBlock;
		}

		int lineH = Math.round(fm.getHeight() * 1.04f);
		int shown = Math.round(typed);
		int count = 0;
		g.setColor(new Color(58, 40, 28));
		for (String wrappedLine : wrapped) {
			if (count >= shown)
				break;
			int take = Math.min(wrappedLine.length(), shown - count);
			g.drawString(wrappedLine.substring(0, take), textX, y + fm.getAscent());
			count += wrappedLine.length() + 1; // +1 for the space removed by wrapping
			y += lineH;
		}

		if (lineComplete) {
			boolean visible = ((int) (globalTime * 2.2f)) % 2 == 0;
			if (visible) {
				int s = Math.max(6, Math.round(8 * Game.SCALE));
				int ax = boxX + boxW - padX - s;
				int ay = boxY + boxH - Math.round(padY * 0.9f) - s;
				g.setColor(new Color(138, 38, 30));
				g.fillPolygon(new int[] { ax, ax + s * 2, ax + s }, new int[] { ay, ay, ay + s }, 3);
			}
		}
		g.setComposite(AlphaComposite.SrcOver);
	}

	/** Wraps the full line once and shrinks the font if it would not fit; the result is cached per line. */
	private void layoutText(Graphics2D g, Step step, int fontSize, int width, int heightLimit) {
		if (layoutStep == stepIndex && layoutFontSize == fontSize && layoutWidth == width)
			return;
		int size = fontSize;
		while (true) {
			int style = step.who == Who.NARRATOR ? Font.ITALIC : Font.PLAIN;
			textFont = new Font(Font.SERIF, style, size);
			FontMetrics fm = g.getFontMetrics(textFont);
			wrapped = wrap(step.text, fm, width);
			int needed = Math.round(fm.getHeight() * 1.04f) * wrapped.size();
			if (needed <= heightLimit || size <= 10)
				break;
			size--;
		}
		layoutStep = stepIndex;
		layoutFontSize = fontSize;
		layoutWidth = width;
	}

	// Performs the wrap operation.
	private static List<String> wrap(String text, FontMetrics fm, int width) {
		List<String> lines = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		for (String word : text.split(" ")) {
			String candidate = current.length() == 0 ? word : current + " " + word;
			if (fm.stringWidth(candidate) > width && current.length() > 0) {
				lines.add(current.toString());
				current = new StringBuilder(word);
			} else {
				current = new StringBuilder(candidate);
			}
		}
		if (current.length() > 0)
			lines.add(current.toString());
		return lines;
	}

	// Handles the drawSkipHint operation.
	private void drawSkipHint(Graphics2D g) {
		Font font = new Font(Font.SANS_SERIF, Font.BOLD, Math.max(10, Math.round(12 * Game.SCALE)));
		g.setFont(font);
		String hint = "SPACE / CLICK  continue     ESC  skip";
		FontMetrics fm = g.getFontMetrics();
		int x = (Game.GAME_WIDTH - fm.stringWidth(hint)) / 2;
		int y = Game.GAME_HEIGHT - Math.round(Game.GAME_HEIGHT * 0.04f);
		g.setColor(new Color(0, 0, 0, 170));
		g.drawString(hint, x + 1, y + 1);
		g.setColor(new Color(236, 226, 200));
		g.drawString(hint, x, y);
	}
}
