package entities;

import java.awt.Graphics;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import gamestates.Playing;
import effects.HitEffects;
import levels.Level;
import main.Game;
import ui.DamageUI;
import utilz.LoadSave;
import static utilz.Constants.Directions.LEFT;
import static utilz.Constants.EnemyConstants.*;

public class EnemyManager {

	private Playing playing;
	private BufferedImage[][] alimangoArr;
	private BufferedImage[][] boarArr;
	private BufferedImage[][] conquistadorArr;
	private BufferedImage[][] monkeyArr;
	private BufferedImage[][] alimangoWhiteArr;
	private BufferedImage[][] boarWhiteArr;
	private BufferedImage[][] conquistadorWhiteArr;
	private BufferedImage[][] monkeyWhiteArr;
	private ArrayList<Alimango> alimangos = new ArrayList<>();
	private ArrayList<Boar> boars = new ArrayList<>();
	private ArrayList<Conquistador> conquistadors = new ArrayList<>();
	private ArrayList<MagellanImproved> magellanImproveds = new ArrayList<>();
	private ArrayList<Espinosa> espinosas = new ArrayList<>();
	private ArrayList<Monkey> monkeys = new ArrayList<>();
	private ArrayList<Gorilla> gorillas = new ArrayList<>();
	private final DamageUI damageUI = new DamageUI();
	private final BufferedImage mobHealthEmpty = LoadSave.GetSpriteAtlas("mobhp/health_empty.png");
	private final BufferedImage mobHealthFilling = LoadSave.GetSpriteAtlas("mobhp/health_filling.png");

	// Initializes this object.
	public EnemyManager(Playing playing) {
		this.playing = playing;
		loadEnemyImgs();
	}

	// Handles the loadEnemies operation.
	public void loadEnemies(Level level) {
		alimangos = level.getCrabs();
		boars = level.getBoars();
		conquistadors = level.getConquistadors();
		magellanImproveds = level.getMagellanImproveds();
		espinosas = level.getEspinosas();
		monkeys = level.getMonkeys();
		gorillas = level.getGorillas();
	}

	// Returns or checks isMagellanDefeated.
	public boolean isMagellanDefeated() {
		if (magellanImproveds.isEmpty())
			return false;
		for (MagellanImproved boss : magellanImproveds)
			if (boss.isActive() || boss.getState() != DEAD)
				return false;
		return true;
	}

	// Handles the update operation.
	public void update(int[][] lvlData, Player player) {
		boolean isAnyActive = false;
		for (Alimango c : alimangos)
			if (c.isActive()) {
				c.update(lvlData, player);
				isAnyActive = true;
			}
		for (Boar boar : boars)
			if (boar.isActive()) {
				boar.update(lvlData, player);
				isAnyActive = true;
			}
		for (Conquistador conquistador : conquistadors)
			if (conquistador.isActive()) {
				conquistador.update(lvlData, player);
				isAnyActive = true;
			}
		for (MagellanImproved boss : magellanImproveds)
			if (boss.isActive()) { boss.update(lvlData, player); isAnyActive = true; }
		for (Espinosa e : espinosas)
			if (e.isActive()) {
				e.update(lvlData, player);
				// A dead Espinosa stays drawn on his last frame but no longer blocks level completion.
				if (!e.isDefeated())
					isAnyActive = true;
			}
		for (Monkey monkey : monkeys)
			if (monkey.isActive()) {
				monkey.update(lvlData, player);
				isAnyActive = true;
			}
		for (Gorilla gorilla : gorillas)
			if (gorilla.isActive()) {
				gorilla.update(lvlData, player);
				isAnyActive = true;
			}
		if (!isAnyActive)
			playing.setLevelCompleted(true);
	}

	// Handles the updateFlash operation.
	public void updateFlash(float dt) {
		for (Alimango c : alimangos)
			c.updateFlash(dt);
		for (Boar boar : boars)
			boar.updateFlash(dt);
		for (Conquistador conquistador : conquistadors)
			conquistador.updateFlash(dt);
		for (MagellanImproved boss : magellanImproveds)
			boss.updateFlash(dt);
		for (Espinosa e : espinosas)
			e.updateFlash(dt);
		for (Monkey monkey : monkeys)
			monkey.updateFlash(dt);
		for (Gorilla gorilla : gorillas)
			gorilla.updateFlash(dt);
	}

	// Handles the draw operation.
	public void draw(Graphics g, int xLvlOffset) {
		drawCrabs(g, xLvlOffset);
		drawBoars(g, xLvlOffset);
		drawConquistadors(g, xLvlOffset);
		for (MagellanImproved boss : magellanImproveds)
			if (boss.isActive()) boss.draw(g, xLvlOffset);
		for (Espinosa e : espinosas)
			if (e.isActive())
				e.draw(g, xLvlOffset);
		drawMonkeys(g, xLvlOffset);
		for (Gorilla gorilla : gorillas)
			if (gorilla.isActive() || gorilla.getState() == DEAD)
				gorilla.draw(g, xLvlOffset);
		drawMobHealthBars(g, xLvlOffset);
		damageUI.draw(g, xLvlOffset);
	}

	// Handles the updateDamageUI operation.
	public void updateDamageUI(float dt) {
		damageUI.update(dt);
	}

	// Handles the drawMobHealthBars operation.
	private void drawMobHealthBars(Graphics g, int xLvlOffset) {
		for (Alimango enemy : alimangos)
			if (enemy.isActive()) drawMobHealthBar(g, enemy, xLvlOffset);
		for (Boar enemy : boars)
			if (enemy.isActive()) drawMobHealthBar(g, enemy, xLvlOffset);
		for (Conquistador enemy : conquistadors)
			if (enemy.isActive()) drawMobHealthBar(g, enemy, xLvlOffset);
		for (MagellanImproved enemy : magellanImproveds)
			if (enemy.isActive()) drawMobHealthBar(g, enemy, xLvlOffset);
		for (Espinosa enemy : espinosas)
			if (enemy.isActive() && !enemy.isDefeated()) drawMobHealthBar(g, enemy, xLvlOffset);
		for (Monkey enemy : monkeys)
			if (enemy.isActive()) drawMobHealthBar(g, enemy, xLvlOffset);
		for (Gorilla enemy : gorillas)
			if (enemy.isActive()) drawMobHealthBar(g, enemy, xLvlOffset);
	}

	// Handles the drawMobHealthBar operation.
	private void drawMobHealthBar(Graphics g, Enemy enemy, int xLvlOffset) {
		Rectangle2D.Float hitbox = enemy.getHitbox();
		int barWidth = Math.max(28, Math.round(42 * Game.SCALE));
		int barHeight = Math.max(5, Math.round(7 * Game.SCALE));
		int x = Math.round(hitbox.x + hitbox.width / 2f - xLvlOffset - barWidth / 2f);
		int y = Math.round(hitbox.y - barHeight - 4 * Game.SCALE);
		g.drawImage(mobHealthEmpty, x, y, barWidth, barHeight, null);
		float healthRatio = enemy.maxHealth <= 0 ? 0f
				: Math.max(0f, Math.min(1f, enemy.currentHealth / (float) enemy.maxHealth));
		int fillWidth = Math.round(barWidth * healthRatio);
		if (fillWidth > 0)
			g.drawImage(mobHealthFilling, x, y, x + fillWidth, y + barHeight,
					0, 0, Math.round(mobHealthFilling.getWidth() * healthRatio), mobHealthFilling.getHeight(), null);
	}

	// Handles the drawBoars operation.
	private void drawBoars(Graphics g, int xLvlOffset) {
		for (Boar boar : boars)
			if (boar.isActive())
				g.drawImage(boar.getFlashTimer() > 0 ? boarWhiteArr[boar.getState()][boar.getAniIndex()]
						: boarArr[boar.getState()][boar.getAniIndex()],
						(int) boar.getHitbox().x - xLvlOffset - BOAR_DRAWOFFSET_X + boar.flipX(),
						(int) boar.getHitbox().y - BOAR_DRAWOFFSET_Y,
						BOAR_WIDTH * boar.flipW(), BOAR_HEIGHT, null);
	}

	// Handles the drawConquistadors operation.
	private void drawConquistadors(Graphics g, int xLvlOffset) {
		for (Conquistador conquistador : conquistadors)
			if (conquistador.isActive())
				g.drawImage(conquistador.getFlashTimer() > 0
						? conquistadorWhiteArr[conquistador.getState()][conquistador.getAniIndex()]
						: conquistadorArr[conquistador.getState()][conquistador.getAniIndex()],
						(int) conquistador.getHitbox().x - xLvlOffset - CONQUISTADOR_DRAWOFFSET_X + conquistador.flipX(),
						(int) conquistador.getHitbox().y - CONQUISTADOR_DRAWOFFSET_Y - 2,
						CONQUISTADOR_WIDTH * conquistador.flipW(), CONQUISTADOR_HEIGHT, null);
	}

	// Handles the drawMonkeys operation.
	private void drawMonkeys(Graphics g, int xLvlOffset) {
		for (Monkey monkey : monkeys) {
			if (!monkey.isActive())
				continue;

			int state = monkey.getState();
			int spriteState = state == DEAD ? DEAD : state == ATTACK ? ATTACK : IDLE;
			BufferedImage frame = monkey.getFlashTimer() > 0
					? monkeyWhiteArr[spriteState][monkey.getAniIndex()]
					: monkeyArr[spriteState][monkey.getAniIndex()];
			int size = Math.round(Monkey.CELL * Game.SCALE);
			int drawX = (int) (monkey.getHitbox().x + monkey.getHitbox().width / 2f) - xLvlOffset - size / 2;
			int drawY = (int) (monkey.getHitbox().y + monkey.getHitbox().height - size);
			if (monkey.walkDir == LEFT)
				g.drawImage(frame, drawX, drawY, size, size, null);
			else
				g.drawImage(frame, drawX + size, drawY, -size, size, null);
		}
	}

	/**
	 * A living boss (improved Magellan, Espinosa, or Gorilla) within {@code range} pixels of the player, or null.
	 * Used by the music system to start boss music.
	 */
	public Enemy findBossNear(Player player, float range) {
		float px = player.getHitbox().x + player.getHitbox().width / 2f;
		float py = player.getHitbox().y;
		for (MagellanImproved boss : magellanImproveds)
			if (boss.isActive() && boss.getState() != DEAD && isNear(boss, px, py, range)) return boss;
		for (Espinosa e : espinosas)
			if (e.isActive() && !e.isDefeated() && e.getState() != DEAD && isNear(e, px, py, range))
				return e;
		for (Gorilla gorilla : gorillas)
			if (gorilla.isActive() && gorilla.getState() != DEAD && isNear(gorilla, px, py, range))
				return gorilla;
		return null;
	}

	// Returns or checks getActiveBossEnemy.
	public Enemy getActiveBossEnemy() {
		for (MagellanImproved improved : magellanImproveds) if (improved.isActive()) return improved;
		return null;
	}

	private static final int BOSS_BAR_ENGAGE_TILES = 12; // Espinosa / Gorilla bar appears this close
	private static final int BOSS_BAR_LEAVE_TILES = 22;  // and stays until the player is this far (no flicker)
	private Enemy shownBoss;

	/**
	 * The boss BossUI should show: Magellan(improved) as before, otherwise the Espinosa or Gorilla
	 * the player is close to. Call once per update (it remembers the last pick).
	 */
	public Enemy getActiveBossEnemy(Player player) {
		Enemy improved = getActiveBossEnemy();
		if (improved != null)
			return improved;
		if (shownBoss != null && shownBoss.isActive()
				&& (isBossAlive(shownBoss) || shownBoss.getState() == DEAD)
				&& Math.abs(shownBoss.getHitbox().x - player.getHitbox().x) <= BOSS_BAR_LEAVE_TILES * Game.TILES_SIZE)
			return shownBoss;
		shownBoss = findBossNear(player, BOSS_BAR_ENGAGE_TILES * Game.TILES_SIZE);
		return shownBoss;
	}

	// Returns or checks isBossAlive.
	private static boolean isBossAlive(Enemy e) {
		return e.isActive() && e.getState() != DEAD && !(e instanceof Espinosa esp && esp.isDefeated());
	}

	// Returns or checks isNear.
	private static boolean isNear(Enemy enemy, float px, float py, float range) {
		return Math.abs(enemy.getHitbox().x + enemy.getHitbox().width / 2f - px) <= range
				&& Math.abs(enemy.getHitbox().y - py) <= range; // same floor area, not just the same column
	}

	/** True while a living enemy spawned inside the requested horizontal tile range remains. */
	public boolean hasActiveEnemyBetweenTiles(int firstTile, int lastTile) {
		return hasActiveEnemyBetweenTiles(alimangos, firstTile, lastTile)
				|| hasActiveEnemyBetweenTiles(boars, firstTile, lastTile)
				|| hasActiveEnemyBetweenTiles(conquistadors, firstTile, lastTile)
				|| hasActiveEnemyBetweenTiles(espinosas, firstTile, lastTile)
				|| hasActiveEnemyBetweenTiles(monkeys, firstTile, lastTile)
				|| hasActiveEnemyBetweenTiles(gorillas, firstTile, lastTile)
				|| hasActiveEnemyBetweenTiles(magellanImproveds, firstTile, lastTile);
	}

	// Returns or checks hasActiveEnemyBetweenTiles.
	private boolean hasActiveEnemyBetweenTiles(java.util.List<? extends Enemy> enemies, int firstTile, int lastTile) {
		for (Enemy enemy : enemies) {
			int spawnTile = (int) (enemy.x / Game.TILES_SIZE);
			if (enemy.isActive() && enemy.getState() != DEAD && spawnTile >= firstTile && spawnTile <= lastTile)
				return true;
		}
		return false;
	}

	// Handles the drawCrabs operation.
	private void drawCrabs(Graphics g, int xLvlOffset) {
		for (Alimango c : alimangos)
			if (c.isActive()) {

				g.drawImage(c.getFlashTimer() > 0 ? alimangoWhiteArr[c.getState()][c.getAniIndex()]
						: alimangoArr[c.getState()][c.getAniIndex()], (int) c.getHitbox().x - xLvlOffset - CRABBY_DRAWOFFSET_X + c.flipX(), (int) c.getHitbox().y - CRABBY_DRAWOFFSET_Y,
						CRABBY_WIDTH * c.flipW(), CRABBY_HEIGHT, null);

//				c.drawHitbox(g, xLvlOffset);
//				c.drawAttackBox(g, xLvlOffset);
			}

	}

	// Handles the checkEnemyHit operation.
	public boolean checkEnemyHit(Rectangle2D.Float attackBox) {
		return checkEnemyHit(attackBox, 10, 0, 1, new HashSet<>());
	}

	// Handles the checkEnemyHit operation.
	public boolean checkEnemyHit(Rectangle2D.Float attackBox, int damage, int knockback, int direction,
			Set<Enemy> hitTargets) {
		return checkEnemyHit(attackBox, damage, knockback, direction, hitTargets, false);
	}

	// Handles the checkEnemyHit operation.
	public boolean checkEnemyHit(Rectangle2D.Float attackBox, int damage, int knockback, int direction,
			Set<Enemy> hitTargets, boolean heavy) {
		for (Alimango c : alimangos)
			if (hitEnemy(c, attackBox, damage, knockback, direction, hitTargets, heavy))
				return true;
		for (Boar boar : boars)
			if (hitEnemy(boar, attackBox, damage, knockback, direction, hitTargets, heavy))
				return true;
		for (Conquistador conquistador : conquistadors)
			if (hitEnemy(conquistador, attackBox, damage, knockback, direction, hitTargets, heavy))
				return true;
		for (MagellanImproved boss : magellanImproveds)
			if (hitEnemy(boss, attackBox, damage, knockback, direction, hitTargets, heavy)) return true;
		for (Espinosa e : espinosas)
			if (hitEnemy(e, attackBox, damage, knockback, direction, hitTargets, heavy))
				return true;
		for (Monkey monkey : monkeys)
			if (hitEnemy(monkey, attackBox, damage, knockback, direction, hitTargets, heavy))
				return true;
		for (Gorilla gorilla : gorillas)
			if (hitEnemy(gorilla, attackBox, damage, knockback, direction, hitTargets, heavy))
				return true;
		return false;
	}

	// Handles the checkAllEnemiesHit operation.
	public boolean checkAllEnemiesHit(Rectangle2D.Float attackBox, int damage, int knockback, int direction,
			Set<Enemy> hitTargets, boolean heavy) {
		boolean hitAny = false;
		for (Alimango c : alimangos)
			hitAny |= hitEnemy(c, attackBox, damage, knockback, direction, hitTargets, heavy);
		for (Boar boar : boars)
			hitAny |= hitEnemy(boar, attackBox, damage, knockback, direction, hitTargets, heavy);
		for (Conquistador conquistador : conquistadors)
			hitAny |= hitEnemy(conquistador, attackBox, damage, knockback, direction, hitTargets, heavy);
		for (MagellanImproved boss : magellanImproveds)
			hitAny |= hitEnemy(boss, attackBox, damage, knockback, direction, hitTargets, heavy);
		for (Espinosa e : espinosas)
			hitAny |= hitEnemy(e, attackBox, damage, knockback, direction, hitTargets, heavy);
		for (Monkey monkey : monkeys)
			hitAny |= hitEnemy(monkey, attackBox, damage, knockback, direction, hitTargets, heavy);
		for (Gorilla gorilla : gorillas)
			hitAny |= hitEnemy(gorilla, attackBox, damage, knockback, direction, hitTargets, heavy);
		return hitAny;
	}

	// Performs the hitEnemy operation.
	private boolean hitEnemy(Enemy enemy, Rectangle2D.Float attackBox, int damage, int knockback, int direction,
			Set<Enemy> hitTargets, boolean heavy) {
		if (!enemy.isActive() || enemy.getState() == DEAD || hitTargets.contains(enemy)
				|| !attackBox.intersects(enemy.getHitbox()))
			return false;
		hitTargets.add(enemy);
		int healthBeforeHit = enemy.currentHealth;
		enemy.receiveHit(damage, direction);
		enemy.applyKnockback(knockback, direction);
		int damageDealt = Math.max(0, healthBeforeHit - enemy.currentHealth);
		Rectangle2D.Float hitbox = enemy.getHitbox();
		damageUI.addDamage(damageDealt, hitbox.x + hitbox.width / 2f, hitbox.y, heavy, damageDealt == 0);
		enemy.setFlashTimer(playing.getHitEffects().flashSeconds());
		playing.getHitEffects().trigger(heavy);
		return true;
	}

	// Handles the loadEnemyImgs operation.
	private void loadEnemyImgs() {
		alimangoArr = new BufferedImage[5][9];
		BufferedImage temp = LoadSave.GetSpriteAtlas(LoadSave.ALIMANGO_SPRITE);
		for (int j = 0; j < alimangoArr.length; j++)
			for (int i = 0; i < alimangoArr[j].length; i++)
				alimangoArr[j][i] = temp.getSubimage(i * CRABBY_WIDTH_DEFAULT, j * CRABBY_HEIGHT_DEFAULT, CRABBY_WIDTH_DEFAULT, CRABBY_HEIGHT_DEFAULT);
		boarArr = new BufferedImage[5][10];
		BufferedImage boarSheet = LoadSave.GetSpriteAtlas(LoadSave.BOAR_SPRITE);
		for (int i = 0; i < 10; i++) {
			boarArr[IDLE][i] = boarSheet.getSubimage(i * BOAR_WIDTH_DEFAULT, 0, BOAR_WIDTH_DEFAULT, BOAR_HEIGHT_DEFAULT);
			boarArr[RUNNING][i] = boarArr[IDLE][i];
			if (i < 9)
				boarArr[ATTACK][i] = boarSheet.getSubimage(i * BOAR_WIDTH_DEFAULT, BOAR_HEIGHT_DEFAULT, BOAR_WIDTH_DEFAULT, BOAR_HEIGHT_DEFAULT);
			if (i < 9)
				boarArr[HIT][i] = boarSheet.getSubimage(i * BOAR_WIDTH_DEFAULT,
						BOAR_HEIGHT_DEFAULT * 2, BOAR_WIDTH_DEFAULT, BOAR_HEIGHT_DEFAULT);
			if (i < 9)
				boarArr[DEAD][i] = boarSheet.getSubimage(i * BOAR_WIDTH_DEFAULT,
						BOAR_HEIGHT_DEFAULT * 3, BOAR_WIDTH_DEFAULT, BOAR_HEIGHT_DEFAULT);
		}
		BufferedImage monkeySheet = LoadSave.GetSpriteAtlas(LoadSave.MONKEY_SPRITE);
		monkeyArr = new BufferedImage[5][];
		monkeyArr[IDLE] = new BufferedImage[8];
		monkeyArr[RUNNING] = monkeyArr[IDLE];
		monkeyArr[ATTACK] = new BufferedImage[8];
		monkeyArr[HIT] = monkeyArr[IDLE];
		monkeyArr[DEAD] = new BufferedImage[9];
		for (int i = 0; i < 8; i++) {
			monkeyArr[IDLE][i] = monkeySheet.getSubimage(i * Monkey.CELL, 0, Monkey.CELL, Monkey.CELL);
			monkeyArr[ATTACK][i] = monkeySheet.getSubimage(i * Monkey.CELL, Monkey.CELL, Monkey.CELL, Monkey.CELL);
		}
		for (int i = 0; i < 9; i++)
			monkeyArr[DEAD][i] = monkeySheet.getSubimage(i * Monkey.CELL, 2 * Monkey.CELL, Monkey.CELL, Monkey.CELL);

		conquistadorArr = new BufferedImage[5][9];
		BufferedImage conquistadorSheet = LoadSave.GetSpriteAtlas(LoadSave.CONQUISTADOR_SPRITE);
		for (int i = 0; i < 8; i++) {
			conquistadorArr[RUNNING][i] = conquistadorSheet.getSubimage(i * CONQUISTADOR_WIDTH_DEFAULT, 0,
					CONQUISTADOR_WIDTH_DEFAULT, CONQUISTADOR_HEIGHT_DEFAULT);
			conquistadorArr[IDLE][i] = conquistadorSheet.getSubimage(i * CONQUISTADOR_WIDTH_DEFAULT,
					CONQUISTADOR_HEIGHT_DEFAULT * 4, CONQUISTADOR_WIDTH_DEFAULT, CONQUISTADOR_HEIGHT_DEFAULT);
		}
		for (int i = 0; i < 9; i++) {
			conquistadorArr[ATTACK][i] = conquistadorSheet.getSubimage(i * CONQUISTADOR_WIDTH_DEFAULT,
					CONQUISTADOR_HEIGHT_DEFAULT, CONQUISTADOR_WIDTH_DEFAULT, CONQUISTADOR_HEIGHT_DEFAULT);
		}
		for (int i = 0; i < 4; i++) {
			conquistadorArr[HIT][i] = conquistadorSheet.getSubimage(i * CONQUISTADOR_WIDTH_DEFAULT,
					CONQUISTADOR_HEIGHT_DEFAULT * 2, CONQUISTADOR_WIDTH_DEFAULT, CONQUISTADOR_HEIGHT_DEFAULT);
		}
		for (int i = 0; i < 8; i++) {
			conquistadorArr[DEAD][i] = conquistadorSheet.getSubimage(i * CONQUISTADOR_WIDTH_DEFAULT,
					CONQUISTADOR_HEIGHT_DEFAULT * 3, CONQUISTADOR_WIDTH_DEFAULT, CONQUISTADOR_HEIGHT_DEFAULT);
		}
		alimangoWhiteArr = whiteFrames(alimangoArr);
		boarWhiteArr = whiteFrames(boarArr);
		conquistadorWhiteArr = whiteFrames(conquistadorArr);
		monkeyWhiteArr = whiteFrames(monkeyArr);
	}

	// Performs the whiteFrames operation.
	private BufferedImage[][] whiteFrames(BufferedImage[][] frames) {
		BufferedImage[][] white = new BufferedImage[frames.length][];
		for (int state = 0; state < frames.length; state++) {
			white[state] = new BufferedImage[frames[state].length];
			for (int frame = 0; frame < frames[state].length; frame++)
				if (frames[state][frame] != null)
					white[state][frame] = HitEffects.whiteSilhouette(frames[state][frame]);
		}
		return white;
	}

	// Handles the resetAllEnemies operation.
	public void resetAllEnemies() {
		shownBoss = null;
		for (Alimango c : alimangos)
			c.resetEnemy();
		for (Boar boar : boars)
			boar.resetEnemy();
		for (Conquistador conquistador : conquistadors)
			conquistador.resetEnemy();
		for (MagellanImproved boss : magellanImproveds)
			boss.resetEnemy();
		for (Espinosa e : espinosas)
			e.resetEnemy();
		for (Monkey monkey : monkeys)
			monkey.resetEnemy();
		for (Gorilla gorilla : gorillas)
			gorilla.resetEnemy();
	}

}
