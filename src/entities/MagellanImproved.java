package entities;

import static utilz.Constants.Directions.LEFT;
import static utilz.Constants.Directions.RIGHT;
import static utilz.Constants.EnemyConstants.DEAD;
import static utilz.Constants.EnemyConstants.MAGELLAN_IMPROVED;
import static utilz.Constants.GRAVITY;
import static utilz.HelpMethods.IsTileSolid;
import static utilz.HelpMethods.CanMoveHere;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import effects.HitEffects;
import main.Game;
import utilz.LoadSave;

/**
 * Magellan(improved): separate two-phase boss. The original Magellan is untouched.
 * All timers are update ticks (200 UPS). Distances/speeds named "native" are multiplied by Game.SCALE.
 */
public class MagellanImproved extends Enemy {

	// ===================== TUNING (everything lives here) =====================
	/** Global animation speed knob: 1.0 = values below, 1.5 = everything 50% slower. Transition timings are not affected. */
	private static final float ANIM_TIME_SCALE = 1.0f;
	// --- general
	private static final int FLASH_TICKS = 16;
	private static final int INTERRUPT_STUN_TICKS = 240; // vulnerable stun window, including the interrupt animation
	private static final int INTERRUPT_FRAME_TICKS = 14; // duration of each interrupt frame
	private static final float INTERRUPT_DAMAGE_MULT = 1.0f; // damage received while interrupted
	private static final int RECOVER_TICKS = 70;
	private static final int ATTACK_COOLDOWN = 180;
	private static final float PHASE2_COOLDOWN_MULT = 0.7f;
	private static final int CANNON_EXTRA_COOLDOWN = 120;
	private static final float WALK_SPEED = 0.6f; // native px / tick
	private static final float ENGAGE_RANGE_TILES = 8f; // farther than this -> walk toward player
	private static final float RAPIER_MAX_RANGE_TILES = 8f, SLASH_MAX_RANGE_TILES = 3f;
	private static final int BODY_WIDTH = 48, BODY_HEIGHT = 90; // native, passed to initHitbox
	// --- attack weights
	private static final int W_RAPIER = 3, W_SLASH = 3, W_GUN = 2, W_DASH = 3, W_CANNON = 2;
	private static final int MAX_SAME_IN_ROW = 2; // never 3 in a row
	// --- idle / walk frame ticks
	private static final int IDLE_TICKS = 28, WALK_TICKS = 20;
	// --- rapier lunge (frame indices are 0-based; GUESSES, tune by eye)
	private static final int THRUST_FRAME_TICKS = 24, RAPIER_WINDUP_FRAME = 2;
	private static final int RAPIER_ACTIVE_FROM = 3, RAPIER_ACTIVE_TO = 6;
	private static final int RAPIER_TELEGRAPH_TICKS = 45, RAPIER_BACKSTEP_TICKS = 30;
	private static final float RAPIER_BACKSTEP_SPEED = 1.2f, RAPIER_DISTANCE_FRAC = 0.5f; // frac of screen width
	private static final int RAPIER_DAMAGE = 35, RAPIER_REACH = 70;
	// --- slash combo
	private static final int SLASH_FRAME_TICKS = 16, SLASH_WINDUP_FRAME = 3, SLASH_TELEGRAPH_TICKS = 45;
	private static final int SLASH_HIT1_FROM = 4, SLASH_HIT1_TO = 4, SLASH_HIT2_FROM = 13, SLASH_HIT2_TO = 13; // frames 5 and 14 (1-based)
	private static final int SLASH_DAMAGE = 30, SLASH_REACH = 55;
	// --- arquebus
	private static final int GUN_FRAME_TICKS = 22, GUN_AIM_FRAME = 4, GUN_FLASH_FRAME = 5; // frame 6 (1-based) = idx 5
	private static final int GUN_TELEGRAPH_TICKS = 100;
	private static final float BULLET_SPEED = 3.5f; // native px/tick = 700 px/s
	private static final int BULLET_DAMAGE = 25, BULLET_FRAME_TICKS = 6;
	private static final float BULLET_SCALE = 1.75f; // sprite size multiplier on top of Game.SCALE (1.0 = old size)
	private static final float BULLET_WALL_SIZE = 8f; // native px, square used only for wall collision
	private static final float BULLET_HIT_W = 18f, BULLET_HIT_H = 14f; // native px, damage box around the bullet center
	/** Damage box also reaches this far DOWN (native px). The muzzle is ~70px above his feet, higher than most player hitboxes. */
	private static final float BULLET_HIT_DOWN = 50f;
	/** Muzzle measured from the gun sheet (aim frames): tip is 44px in front of the frame center, 70.5px above the feet. */
	private static final float BARREL_X = 44f, BARREL_Y_FROM_FEET = 70.5f;
	// --- block
	private static final int BLOCK_FRAME_TICKS = 18, BLOCK_HOLD_FRAME = 4;
	private static final int BLOCK_MIN_TICKS = 200, BLOCK_MAX_TICKS = 400;
	// --- transition (12 frames, per-frame ticks, total 400)
	private static final int[] TRANSITION_TICKS = { 20, 20, 20, 20, 70, 20, 20, 20, 45, 45, 70, 30 };
	private static final int TRANSITION_ROAR_FRAME = 8; // frame 9 (1-based)
	// --- dash slash (16 frames of 128x128; GUESSED frame map)
	private static final int DASH_FRAME_TICKS = 14, DASH_CROUCH_FRAME = 2, DASH_TELEGRAPH_TICKS = 50;
	private static final int DASH_MOVE_FROM = 3, DASH_MOVE_TO = 8, DASH_SLASH_FROM = 9, DASH_SLASH_TO = 12;
	private static final float DASH_SPEED = 3.5f, DASH_STOP_DIST = 20f; // native px/tick, native px
	private static final int DASH_DAMAGE = 30, DASH_REACH = 40, DASH_SLASH_REACH = 90;
	// --- cannon storm
	private static final int CANNON_FRAME_TICKS = 18, CANNON_HOLD_TICKS = 2000, CANNON_RAMP_TICKS = 600;
	private static final int BALL_START_MIN = 120, BALL_START_MAX = 200, BALL_END_MIN = 60, BALL_END_MAX = 100;
	private static final int CANNON_WARNING_TICKS = 200, BALL_FALL_TICKS = 50, ARENA_SAFE_GAP = 100;
	private static final int WARNING_FRAME_TICKS = 12, FALLING_FRAME_TICKS = 6, IMPACT_FRAME_TICKS = 12;
	private static final int IMPACT_DAMAGE_FROM = 1, IMPACT_DAMAGE_TO = 3; // sheet idx 1..3 = frames 2..4
	private static final int IMPACT_HIT_WIDTH = 44, IMPACT_HIT_HEIGHT = 40; // native, GUESS
	private static final int CANNON_DAMAGE = 45, FLAME_FRAME_TICKS = 12;
	/** Cannon storm size multipliers on top of Game.SCALE (1.0 = old size). The impact damage box scales with IMPACT_SCALE. */
	private static final float WARNING_SCALE = 1.75f, FALLING_SCALE = 1.75f, IMPACT_SCALE = 1.75f;
	/** Per hold-frame sword tip: {forward from foot-center, height above feet} in native px. GUESSES: tune with debug dot. */
	private static final int[][] SWORD_TIP_OFFSETS = { { 74, 36 }, { 78, 34 }, { 82, 32 }, { 86, 30 }, { 90, 28 }, { 94, 26 } };
	// --- death
	private static final int DEATH_FRAME_TICKS = 24, DEATH_HOLD_TICKS = 60;

	/** Toggle with MagellanImproved.toggleDebug() (hook it to your existing debug key). */
	public static boolean DEBUG_DRAW = false;
	public static void toggleDebug() { DEBUG_DRAW = !DEBUG_DRAW; }
	// ==========================================================================

	private enum BossState { IDLE, CHOOSE_ATTACK, TELEGRAPH, ATTACK, RECOVER, INTERRUPTED }
	private enum Attack { RAPIER, SLASH, GUN, BLOCK, DASH, CANNON }
	private static final Attack[] POOL_P1 = { Attack.RAPIER, Attack.SLASH, Attack.GUN };
	private static final Attack[] POOL_P2 = { Attack.DASH, Attack.CANNON };

	private final Random random = new Random();
	private final Anim anim = new Anim();
	private BossState bossState = BossState.IDLE;
	private Attack attack, previousAttack;
	private int phase = 1, stateTicks, cooldown, pendingCooldown, sameCount;
	private int hitFlashTicks, transitionTicks, deathTicks, flameTick, interruptTicks;
	private int attackStep, holdTicks, nextBallIn, blockDuration, lastWindow;
	private boolean transitionTriggered, transitioning, shakeFired, hitLanded, gunFired, shockwaveFired;
	private boolean blocking, blockReleased;
	private float lastBallX = Float.NaN, playerCenterX;
	private int[][] data;
	private Rectangle2D.Float debugAttackBox;
	private final List<Shot> shots = new ArrayList<>();
	private final List<Bullet> bullets = new ArrayList<>();

	public MagellanImproved(float x, float y) {
		super(x, y, BODY_WIDTH, BODY_HEIGHT, MAGELLAN_IMPROVED);
		initHitbox(BODY_WIDTH, BODY_HEIGHT);
		// HP (600) comes from Constants.GetMaxHealth(MAGELLAN_IMPROVED) via Enemy's constructor
		attackBox = new Rectangle2D.Float(x, y, 1, 1);
		loadSheetsOnce();
		walkDir = LEFT;
		play("idle", true, uni(IDLE_TICKS), -1);
	}

	// ============================== UPDATE ==============================
	public void update(int[][] levelData, Player player) {
		if (!active) return;
		data = levelData;
		playerCenterX = (float) player.getHitbox().getCenterX();
		if (hitFlashTicks > 0) hitFlashTicks--;
		if (cooldown > 0) cooldown--;
		debugAttackBox = null;
		updateProjectiles(player);
		logic(player);
		anim.tick(); // always ticked, including transition and death
	}

	private void logic(Player player) {
		if (state == DEAD) {
			updateDeath();
			return;
		}
		if (transitioning) {
			updateTransition();
			return;
		}
		if (phase == 1 && !transitionTriggered && currentHealth <= maxHealth / 2) {
			startTransition();
			return;
		}
		if (bossState == BossState.INTERRUPTED) {
			updateInterrupted();
			return;
		}
		if (firstUpdate) firstUpdateCheck(data);
		if (inAir) {
			play(idleKey(), true, uni(IDLE_TICKS), -1, true);
			updateBossInAir();
			return;
		}
		switch (bossState) {
		case IDLE: updateIdle(); break;
		case CHOOSE_ATTACK: chooseAttack(); break;
		case TELEGRAPH: updateTelegraph(); break;
		case ATTACK: updateAttack(player); break;
		case RECOVER:
			play(idleKey(), true, uni(IDLE_TICKS), -1, true);
			if (++stateTicks >= RECOVER_TICKS) {
				bossState = BossState.IDLE;
				cooldown = pendingCooldown;
			}
			break;
		case INTERRUPTED:
			// Handled above so the boss cannot act during the stun.
			break;
		}
	}

	private void updateInterrupted() {
		interruptTicks++;
		if (anim.finished && !idleKey().equals(anim.key))
			play(idleKey(), true, uni(IDLE_TICKS), -1);
		if (interruptTicks >= INTERRUPT_STUN_TICKS) {
			bossState = BossState.RECOVER;
			stateTicks = 0;
			float mult = phase == 2 ? PHASE2_COOLDOWN_MULT : 1f;
			pendingCooldown = Math.round(ATTACK_COOLDOWN * mult);
			previousAttack = null;
			sameCount = 0;
			attack = null;
		}
	}

	private String idleKey() { return phase == 2 ? "p2idle" : "idle"; }
	private String interruptKey() { return phase == 2 ? "p2interrupt" : "interrupt"; }
	private float centerX() { return hitbox.x + hitbox.width / 2f; }
	private boolean facingRight() { return walkDir == RIGHT; }
	private float dir() { return facingRight() ? 1f : -1f; }

	private void updateIdle() {
		float dist = Math.abs(playerCenterX - centerX());
		if (dist > ENGAGE_RANGE_TILES * Game.TILES_SIZE) {
			walkDir = playerCenterX >= centerX() ? RIGHT : LEFT; // walking turns him; attacks only turn in CHOOSE_ATTACK
			moveForward(WALK_SPEED * Game.SCALE);
			play(phase == 2 ? "p2walk" : "walk", true, uni(WALK_TICKS), -1, true);
		} else {
			play(idleKey(), true, uni(IDLE_TICKS), -1, true);
			if (cooldown == 0) bossState = BossState.CHOOSE_ATTACK;
		}
	}

	/** Same landing logic as Magellan: lands the tall hitbox on the first solid tile below his feet. */
	private void updateBossInAir() {
		if (CanMoveHere(hitbox.x, hitbox.y + airSpeed, hitbox.width, hitbox.height, data)) {
			hitbox.y += airSpeed;
			airSpeed += GRAVITY;
			return;
		}
		int leftTile = Math.max(0, (int) (hitbox.x / Game.TILES_SIZE));
		int rightTile = Math.min(data[0].length - 1, (int) ((hitbox.x + hitbox.width) / Game.TILES_SIZE));
		int firstSolidTile = (int) ((hitbox.y + hitbox.height) / Game.TILES_SIZE);
		while (firstSolidTile < data.length && !IsTileSolid(leftTile, firstSolidTile, data)
				&& !IsTileSolid(rightTile, firstSolidTile, data))
			firstSolidTile++;
		if (firstSolidTile < data.length) {
			hitbox.y = firstSolidTile * Game.TILES_SIZE - hitbox.height - 1;
			tileY = (int) (hitbox.y / Game.TILES_SIZE);
			inAir = false;
			airSpeed = 0;
		}
	}

	/** pxPerTick is already in screen pixels; negative moves backwards. */
	private void moveForward(float pxPerTick) {
		float dx = dir() * pxPerTick;
		if (CanMoveHere(hitbox.x + dx, hitbox.y, hitbox.width, hitbox.height, data)) hitbox.x += dx;
	}

	// ============================== ATTACK CHOICE ==============================
	private void chooseAttack() {
		walkDir = playerCenterX >= centerX() ? RIGHT : LEFT; // the ONLY place he turns for an attack
		float dist = Math.abs(playerCenterX - centerX());
		Attack[] pool = phase == 1 ? POOL_P1 : POOL_P2;
		int total = 0;
		for (Attack a : pool) total += weightOf(a, dist);
		Attack pick = null;
		if (total > 0) {
			int r = random.nextInt(total);
			for (Attack a : pool) {
				int w = weightOf(a, dist);
				if (r < w) { pick = a; break; }
				r -= w;
			}
		}
		if (pick == null) { // everything filtered out: take any pool entry that is not the previous one
			pick = pool[0];
			for (Attack a : pool) if (a != previousAttack) { pick = a; break; }
		}
		if (pick == previousAttack) sameCount++; else sameCount = 1;
		previousAttack = pick;
		startAttack(pick);
	}

	private int weightOf(Attack a, float dist) {
		if (a == previousAttack && (a == Attack.CANNON || sameCount >= MAX_SAME_IN_ROW)) return 0;
		switch (a) {
		case RAPIER: return dist <= RAPIER_MAX_RANGE_TILES * Game.TILES_SIZE ? W_RAPIER : 0;
		case SLASH: return dist <= SLASH_MAX_RANGE_TILES * Game.TILES_SIZE ? W_SLASH : 0;
		case GUN: return W_GUN;
		case DASH: return W_DASH;
		case CANNON: return W_CANNON;
		default: return 0;
		}
	}

	private void startAttack(Attack a) {
		attack = a;
		stateTicks = 0;
		attackStep = 0;
		lastWindow = 0;
		hitLanded = false;
		gunFired = false;
		shockwaveFired = false;
		blocking = false;
		blockReleased = false;
		bossState = BossState.TELEGRAPH;
		switch (a) {
		case RAPIER: play("thrust", false, uni(THRUST_FRAME_TICKS), RAPIER_WINDUP_FRAME); break;
		case SLASH: play("slash", false, uni(SLASH_FRAME_TICKS), SLASH_WINDUP_FRAME); break;
		case GUN: play("gun", false, uni(GUN_FRAME_TICKS), GUN_AIM_FRAME); break;
		case BLOCK: play("block", false, uni(BLOCK_FRAME_TICKS), BLOCK_HOLD_FRAME); break;
		case DASH: play("dash", false, uni(DASH_FRAME_TICKS), DASH_CROUCH_FRAME); break;
		case CANNON: play("raise", false, uni(CANNON_FRAME_TICKS), -1); break;
		}
	}

	private int telegraphTicks(Attack a) {
		switch (a) {
		case RAPIER: return RAPIER_TELEGRAPH_TICKS;
		case SLASH: return SLASH_TELEGRAPH_TICKS;
		case GUN: return GUN_TELEGRAPH_TICKS;
		case DASH: return DASH_TELEGRAPH_TICKS;
		default: return 0; // BLOCK / CANNON: the raise animation itself is the telegraph
		}
	}

	private void updateTelegraph() {
		stateTicks++;
		if (attack == Attack.RAPIER && stateTicks <= RAPIER_BACKSTEP_TICKS)
			moveForward(-RAPIER_BACKSTEP_SPEED * Game.SCALE);
		boolean timeDone = stateTicks >= telegraphTicks(attack);
		boolean animReady = attack == Attack.CANNON ? anim.finished : anim.atPause();
		if (!timeDone || !animReady)
			return;
		bossState = BossState.ATTACK;
		stateTicks = 0;
		if (attack == Attack.CANNON) {
			play("hold", true, uni(CANNON_FRAME_TICKS), -1);
			holdTicks = 0; flameTick = 0;
			nextBallIn = BALL_START_MIN + random.nextInt(BALL_START_MAX - BALL_START_MIN + 1);
		} else {
			if (attack != Attack.BLOCK) anim.resume(); // block stays paused on its hold frame until released
			if (attack == Attack.BLOCK) blockDuration = BLOCK_MIN_TICKS + random.nextInt(BLOCK_MAX_TICKS - BLOCK_MIN_TICKS + 1);
		}
	}

	// ============================== ATTACKS ==============================
	private void updateAttack(Player player) {
		stateTicks++;
		int idx = anim.index, window = 0, dmg = 0;
		Rectangle2D.Float box = null;
		switch (attack) {
		case RAPIER:
			if (idx >= RAPIER_ACTIVE_FROM && idx <= RAPIER_ACTIVE_TO) {
				window = 1;
				dmg = RAPIER_DAMAGE;
				box = frontBox(RAPIER_REACH);
				int activeTicks = Math.round((RAPIER_ACTIVE_TO - RAPIER_ACTIVE_FROM + 1) * THRUST_FRAME_TICKS * ANIM_TIME_SCALE);
				moveForward(Game.GAME_WIDTH * RAPIER_DISTANCE_FRAC / activeTicks);
			}
			if (anim.finished) finishAttack();
			break;
		case SLASH:
			if (idx >= SLASH_HIT1_FROM && idx <= SLASH_HIT1_TO) window = 1;
			else if (idx >= SLASH_HIT2_FROM && idx <= SLASH_HIT2_TO) window = 2;
			if (window > 0) {
				dmg = SLASH_DAMAGE;
				box = frontBox(SLASH_REACH);
			}
			if (anim.finished) finishAttack();
			break;
		case GUN:
			if (!gunFired && idx >= GUN_FLASH_FRAME) {
				fireBullet();
				gunFired = true;
			}
			if (anim.finished) finishAttack();
			break;
		case BLOCK:
			if (!blockReleased) {
				blocking = true;
				if (stateTicks >= blockDuration) {
					blocking = false;
					blockReleased = true;
					anim.resume();
				}
			} else if (anim.finished) finishAttack();
			break;
		case DASH:
			if (idx >= DASH_MOVE_FROM && idx <= DASH_MOVE_TO) {
				window = 1;
				dmg = DASH_DAMAGE;
				box = frontBox(DASH_REACH);
				if (Math.abs(playerCenterX - centerX()) > DASH_STOP_DIST * Game.SCALE)
					moveForward(DASH_SPEED * Game.SCALE);
			} else if (idx >= DASH_SLASH_FROM && idx <= DASH_SLASH_TO) {
				window = 2;
				dmg = DASH_DAMAGE;
				box = frontBox(DASH_SLASH_REACH);
				moveForward(DASH_SPEED * 0.4f * Game.SCALE);
				if (!shockwaveFired) {
					shockwaveFired = true;
					spawnCrossShockwave();
				}
			} else if (idx > DASH_SLASH_TO) {
				moveForward(DASH_SPEED * 0.15f * Game.SCALE); // slide
			}
			if (anim.finished) finishAttack();
			break;
		case CANNON:
			updateCannon();
			break;
		}
		if (window != lastWindow) { hitLanded = false; lastWindow = window; }
		if (window > 0 && box != null) {
			debugAttackBox = box;
			if (!hitLanded && box.intersects(player.getHitbox())) {
				if (isPlayerBlocking(player, centerX())) {
					// Reuse Player's existing block angle/window; no Player or EnemyManager change is needed.
					interrupt();
				} else {
					player.changeHealth(-dmg);
					hitLanded = true;
				}
			}
		}
	}

	private boolean isPlayerBlocking(Player player, float sourceX) {
		return player.isBlocking() && player.isFacingSource(sourceX);
	}

	private Rectangle2D.Float frontBox(float reachNative) {
		float reach = reachNative * Game.SCALE;
		float x = facingRight() ? hitbox.x : hitbox.x - reach;
		return new Rectangle2D.Float(x, hitbox.y, hitbox.width + reach, hitbox.height);
	}

	/** TODO: cross shockwave projectile for the end of the dash slash. No art yet, so intentionally empty. */
	private void spawnCrossShockwave() { }

	private void finishAttack() {
		if (attack == Attack.GUN) {
			startAttack(Attack.BLOCK);
			return;
		}
		bossState = BossState.RECOVER;
		stateTicks = 0;
		blocking = false;
		float mult = phase == 2 ? PHASE2_COOLDOWN_MULT : 1f;
		pendingCooldown = Math.round(ATTACK_COOLDOWN * mult) + (attack == Attack.CANNON ? CANNON_EXTRA_COOLDOWN : 0);
	}

	// ============================== CANNON STORM ==============================
	private void updateCannon() {
		if (attackStep == 0) {
			holdTicks++; flameTick++;
			if (--nextBallIn <= 0) {
				spawnShot();
				float prog = Math.max(0f, Math.min(1f, (holdTicks - (CANNON_HOLD_TICKS - CANNON_RAMP_TICKS)) / (float) CANNON_RAMP_TICKS));
				int lo = Math.round(BALL_START_MIN + (BALL_END_MIN - BALL_START_MIN) * prog);
				int hi = Math.round(BALL_START_MAX + (BALL_END_MAX - BALL_START_MAX) * prog);
				nextBallIn = lo + random.nextInt(hi - lo + 1);
			}
			if (holdTicks >= CANNON_HOLD_TICKS) {
				attackStep = 1;
				play("down", false, uni(CANNON_FRAME_TICKS), -1);
			}
		} else if (anim.finished) finishAttack();
	}

	private void spawnShot() {
		float s = Game.SCALE, levelW = data[0].length * Game.TILES_SIZE;
		float left = Math.max(0, playerCenterX - Game.GAME_WIDTH / 2f + 40 * s);
		float right = Math.min(levelW, playerCenterX + Game.GAME_WIDTH / 2f - 40 * s);
		if (right <= left) {
			left = 0;
			right = levelW;
		}
		float gap = ARENA_SAFE_GAP * s, x = left;
		for (int i = 0; i < 30; i++) {
			x = left + random.nextFloat() * (right - left);
			if (Float.isNaN(lastBallX) || Math.abs(x - lastBallX) >= gap) break;
		}
		if (!Float.isNaN(lastBallX) && Math.abs(x - lastBallX) < gap) { // fallback: push to whichever side has room
			x = lastBallX + gap <= right ? lastBallX + gap : lastBallX - gap;
			x = Math.max(left, Math.min(right, x));
		}
		lastBallX = x;
		shots.add(new Shot(x, hitbox.y + hitbox.height + 1));
	}

	// ============================== PROJECTILES ==============================
	private void fireBullet() {
		float s = Game.SCALE;
		float bx = centerX() + dir() * BARREL_X * s;
		float by = hitbox.y + hitbox.height + 1 - BARREL_Y_FROM_FEET * s; // +1: the sprite is drawn 1px below the hitbox bottom
		bullets.add(new Bullet(bx, by, dir() * BULLET_SPEED * s));
	}

	/** Damage box: swept from last tick's x to this tick's x, and extended downward so it can reach the player. */
	private Rectangle2D.Float bulletHitBox(Bullet b, float prevX) {
		float s = Game.SCALE, hw = BULLET_HIT_W * s / 2f, hh = BULLET_HIT_H * s / 2f;
		float left = Math.min(prevX, b.x) - hw, right = Math.max(prevX, b.x) + hw;
		return new Rectangle2D.Float(left, b.y - hh, right - left, hh * 2 + BULLET_HIT_DOWN * s);
	}

	private void updateProjectiles(Player player) {
		float size = BULLET_WALL_SIZE * Game.SCALE;
		for (int i = bullets.size() - 1; i >= 0; i--) {
			Bullet b = bullets.get(i);
			float prevX = b.x;
			b.x += b.vx; b.age++;
			Rectangle2D.Float box = new Rectangle2D.Float(b.x - size / 2, b.y - size / 2, size, size);
			if (bulletHitBox(b, prevX).intersects(player.getHitbox())) {
				if (isPlayerBlocking(player, b.x)) interrupt();
				else player.changeHealth(-BULLET_DAMAGE);
				bullets.remove(i);
			}
			else if (!CanMoveHere(box.x, box.y, box.width, box.height, data)) bullets.remove(i); // wall / level edge
			else if (Math.abs(b.x - playerCenterX) > Game.GAME_WIDTH * 1.2f) bullets.remove(i); // off screen
		}
		for (int i = shots.size() - 1; i >= 0; i--) {
			Shot sh = shots.get(i);
			sh.age++;
			if (sh.age >= CANNON_WARNING_TICKS) {
				int impactIdx = 1 + (sh.age - CANNON_WARNING_TICKS) / IMPACT_FRAME_TICKS;
				if (impactIdx > 7) { shots.remove(i); continue; }
				if (!sh.hit && impactIdx >= IMPACT_DAMAGE_FROM && impactIdx <= IMPACT_DAMAGE_TO) {
					float w = IMPACT_HIT_WIDTH * Game.SCALE * IMPACT_SCALE, h = IMPACT_HIT_HEIGHT * Game.SCALE * IMPACT_SCALE;
					Rectangle2D.Float box = new Rectangle2D.Float(sh.x - w / 2, sh.floorY - h, w, h);
					if (box.intersects(player.getHitbox())) { player.changeHealth(-CANNON_DAMAGE); sh.hit = true; }
				}
			}
		}
	}

	// ============================== TRANSITION / DEATH ==============================
	private void startTransition() {
		transitionTriggered = true;
		transitioning = true;
		shakeFired = false;
		transitionTicks = 0;
		bossState = BossState.IDLE;
		attack = null;
		blocking = false;
		play("transition", false, TRANSITION_TICKS, -1);
	}

	private void updateTransition() {
		transitionTicks++;
		if (!shakeFired && anim.index >= TRANSITION_ROAR_FRAME) {
			shakeFired = true;
			screenShake();
			onPhase2Music(); // TODO: switch to phase-2 boss music if the project has a hook
		}
		if (anim.finished) {
			transitioning = false;
			phase = 2;
			bossState = BossState.IDLE;
			stateTicks = 0;
			sameCount = 0;
			previousAttack = null;
			cooldown = Math.round(ATTACK_COOLDOWN * PHASE2_COOLDOWN_MULT);
			play("p2idle", true, uni(IDLE_TICKS), -1);
		}
	}

	/** Single place to change if your shake call differs. */
	private void screenShake() { HitEffects.triggerAttackShake(); }
	/** TODO: boss-music hook (none found in the files provided). */
	private void onPhase2Music() { }  // Playing.updateMusic uses SoundManager.musicBossEngaged(boolean); no phase-switch call exists yet

	private void updateDeath() {
		if (anim.finished && ++deathTicks >= DEATH_HOLD_TICKS) active = false;
	}

	/**
	 * Cancels the current interruptible attack and starts the vulnerable stun.
	 * Player block checks call this directly because the boss's damaging attacks
	 * are resolved here, while EnemyManager only handles player-to-boss hits.
	 */
	public void interrupt() {
		if (!active || transitioning || state == DEAD || bossState == BossState.INTERRUPTED)
			return;
		bossState = BossState.INTERRUPTED;
		attack = null;
		stateTicks = 0;
		interruptTicks = 0;
		debugAttackBox = null;
		hitLanded = false;
		gunFired = false;
		shockwaveFired = false;
		blocking = false;
		blockReleased = false;
		lastWindow = 0;
		play(interruptKey(), false, uni(INTERRUPT_FRAME_TICKS), -1);
	}

	/** Called by EnemyManager for player hits; direction = direction of the hit (+1 right, -1 left). */
	public void receiveHit(int amount, int direction) {
		boolean frontal = (walkDir == RIGHT && direction < 0) || (walkDir == LEFT && direction > 0);
		if (blocking && frontal)
			return; // blocked: 0 damage (EnemyManager's DamageUI shows it as blocked)
		applyDamage(amount);
	}

	/** Other damage sources: frontal test uses the player's position. */
	@Override
	public void hurt(int amount) {
		if (blocking && (playerCenterX >= centerX()) == facingRight())
			return;
		applyDamage(amount);
	}

	private void applyDamage(int amount) {
		if (!active || amount <= 0 || state == DEAD || transitioning)
			return; // invulnerable in transition
		int floor = phase == 1 ? maxHealth / 2 : 0; // phase 1 can never drop below 50%
		int damage = bossState == BossState.INTERRUPTED
				? Math.max(1, Math.round(amount * INTERRUPT_DAMAGE_MULT)) : amount;
		currentHealth = Math.max(floor, currentHealth - damage);
		hitFlashTicks = FLASH_TICKS; // never interrupted: no hurt animation, only a flash
		if (phase == 2 && currentHealth <= 0) {
			state = DEAD; deathTicks = 0; blocking = false;
			shots.clear(); bullets.clear();
			play("death", false, uni(DEATH_FRAME_TICKS), -1);
		}
	}

	/** Player block handling is resolved at the boss attack source; shared parry/knockback remain ignored. */
	@Override public void parry() { }
	@Override public void applyKnockback(int amount, int direction) { }

	@Override
	public void resetEnemy() {
		super.resetEnemy();
		phase = 1;
		transitionTriggered = false;
		transitioning = false;
		blocking = false;
		interruptTicks = 0;
		shots.clear(); bullets.clear();
		previousAttack = null;
		attack = null;
		sameCount = 0;
		cooldown = 0;
		pendingCooldown = 0;
		hitFlashTicks = 0;
		deathTicks = 0;
		debugAttackBox = null;
		hitLanded = false;
		gunFired = false;
		shockwaveFired = false;
		blockReleased = false;
		lastWindow = 0;
		bossState = BossState.IDLE;
		lastBallX = Float.NaN;
		play("idle", true, uni(IDLE_TICKS), -1);
	}

	// ============================== ANIMATION ==============================
	private static int[] uni(int ticks) { return new int[] { Math.max(1, Math.round(ticks * ANIM_TIME_SCALE)) }; }

	private void play(String key, boolean loop, int[] dur, int pauseAt) { play(key, loop, dur, pauseAt, false); }

	/** keepIfSame = true: do not restart when this animation is already playing (idle/walk loops). */
	private void play(String key, boolean loop, int[] dur, int pauseAt, boolean keepIfSame) {
		if (keepIfSame && key.equals(anim.key)) return;
		BufferedImage[] f = SHEETS.get(key);
		if (f == null || f.length == 0) return;
		anim.set(key, f, loop, dur, pauseAt);
	}

	private static final class Anim {
		BufferedImage[] frames = new BufferedImage[0];
		int[] dur = { 8 };
		String key = "";
		boolean loop, finished;
		int index, ticks, pauseAt = -1;

		void set(String k, BufferedImage[] f, boolean l, int[] d, int p) {
			key = k; frames = f; loop = l; dur = d; pauseAt = p; index = 0; ticks = 0; finished = false;
		}
		void tick() {
			if (finished || frames.length == 0) return;
			if (pauseAt >= 0 && index == pauseAt) return;
			if (++ticks >= dur[Math.min(index, dur.length - 1)]) {
				ticks = 0;
				if (index + 1 < frames.length) index++;
				else if (loop) index = 0;
				else finished = true; // holds the last frame
			}
		}
		boolean atPause() { return pauseAt >= 0 && index == pauseAt; }
		void resume() { pauseAt = -1; ticks = 0; }
		BufferedImage frame() { return frames.length == 0 ? null : frames[Math.min(index, frames.length - 1)]; }
	}

	// ============================== DRAWING ==============================
	public void draw(Graphics g, int xOffset) {
		if (!active) return;
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		float s = Game.SCALE;
		int footX = Math.round(hitbox.x + hitbox.width / 2f - xOffset);
		int footY = Math.round(hitbox.y + hitbox.height) + 1; // landing leaves him 1 px above the tile top

		for (Shot sh : shots) if (sh.age < CANNON_WARNING_TICKS) drawWarning(g2, sh, xOffset, s);

		BufferedImage f = anim.frame();
		if (f != null) {
			if (hitFlashTicks > 0) f = whiteSilhouette(f);
			int w = Math.round(f.getWidth() * s), h = Math.round(f.getHeight() * s);
			// Feet sit at (frame center + per-sheet shift); flipping mirrors around that foot point, not the frame center.
			int fx = Math.round((f.getWidth() / 2f + FOOT_SHIFT.getOrDefault(anim.key, 0f)) * s);
			int top = footY - h + Math.round((FOOT_PAD.getOrDefault(anim.key, 0) + FOOT_NUDGE_Y) * s);
			if (facingRight()) g2.drawImage(f, footX - fx, top, w, h, null);
			else g2.drawImage(f, footX + fx, top, -w, h, null);
		}

		boolean holding = "hold".equals(anim.key) && bossState == BossState.ATTACK && attackStep == 0;
		int tipX = 0, tipY = 0;
		if (holding) {
			int t = Math.min(SWORD_TIP_OFFSETS.length - 1, anim.index);
			tipX = Math.round(footX + dir() * SWORD_TIP_OFFSETS[t][0] * s);
			tipY = Math.round(footY - SWORD_TIP_OFFSETS[t][1] * s);
			BufferedImage[] fl = SHEETS.get("sword");
			if (fl != null) {
				BufferedImage fr = fl[(flameTick / FLAME_FRAME_TICKS) % fl.length];
				int fw = Math.round(fr.getWidth() * s), fh = Math.round(fr.getHeight() * s);
				g2.drawImage(fr, tipX - fw / 2, tipY - fh, fw, fh, null); // bottom-center on the tip
			}
		}

		for (Shot sh : shots) drawShot(g2, sh, xOffset, s);
		for (Bullet b : bullets) drawBullet(g2, b, xOffset, s);

		if (DEBUG_DRAW) {
			g2.setColor(Color.YELLOW);
			g2.drawRect(Math.round(hitbox.x - xOffset), Math.round(hitbox.y), Math.round(hitbox.width), Math.round(hitbox.height)); // hurtbox/body
			g2.setColor(Color.GREEN); g2.fillOval(footX - 3, footY - 3, 6, 6); // anchor
			if (debugAttackBox != null) {
				g2.setColor(Color.RED);
				g2.drawRect(Math.round(debugAttackBox.x - xOffset), Math.round(debugAttackBox.y), Math.round(debugAttackBox.width), Math.round(debugAttackBox.height));
			}
			if (holding) { g2.setColor(Color.CYAN); g2.fillOval(tipX - 3, tipY - 3, 6, 6); } // sword tip
			g2.setColor(Color.RED);
			for (Bullet b : bullets) { // damage box
				Rectangle2D.Float hb = bulletHitBox(b, b.x - b.vx);
				g2.drawRect(Math.round(hb.x - xOffset), Math.round(hb.y), Math.round(hb.width), Math.round(hb.height));
			}
			for (Shot sh : shots) if (sh.age >= CANNON_WARNING_TICKS) {
				float w = IMPACT_HIT_WIDTH * s * IMPACT_SCALE, h = IMPACT_HIT_HEIGHT * s * IMPACT_SCALE;
				g2.drawRect(Math.round(sh.x - w / 2 - xOffset), Math.round(sh.floorY - h), Math.round(w), Math.round(h));
			}
			if (bossState == BossState.INTERRUPTED) {
				g2.setColor(Color.MAGENTA);
				g2.drawRect(Math.round(hitbox.x - xOffset) - 2, Math.round(hitbox.y) - 2,
						Math.round(hitbox.width) + 4, Math.round(hitbox.height) + 4);
				g2.drawString("INTERRUPTED " + Math.max(0, INTERRUPT_STUN_TICKS - interruptTicks),
						Math.round(hitbox.x - xOffset), Math.round(hitbox.y - 8 * s));
			}
		}
		g2.dispose();
	}

	private void drawWarning(Graphics2D g2, Shot sh, int xOffset, float s) {
		BufferedImage[] fs = SHEETS.get("warning");
		if (fs == null) return;
		BufferedImage im = fs[(sh.age / WARNING_FRAME_TICKS) % fs.length];
		int w = Math.round(im.getWidth() * s * WARNING_SCALE), h = Math.round(im.getHeight() * s * WARNING_SCALE);
		g2.drawImage(im, Math.round(sh.x - xOffset - w / 2f), Math.round(sh.floorY - h / 2f), w, h, null); // center anchor on floor
	}

	private void drawShot(Graphics2D g2, Shot sh, int xOffset, float s) {
		int fallStart = CANNON_WARNING_TICKS - BALL_FALL_TICKS;
		if (sh.age >= fallStart && sh.age < CANNON_WARNING_TICKS) {
			BufferedImage[] fs = SHEETS.get("falling");
			if (fs == null) return;
			BufferedImage im = fs[(sh.age / FALLING_FRAME_TICKS) % fs.length];
			float t = (sh.age - fallStart) / (float) BALL_FALL_TICKS; // 0 -> 1, bottom goes from y=0 (just off top) to floor
			float bottomY = sh.floorY * t;
			int w = Math.round(im.getWidth() * s * FALLING_SCALE), h = Math.round(im.getHeight() * s * FALLING_SCALE);
			g2.drawImage(im, Math.round(sh.x - xOffset - w / 2f), Math.round(bottomY - h), w, h, null);
		} else if (sh.age >= CANNON_WARNING_TICKS) {
			BufferedImage[] fs = SHEETS.get("impact");
			if (fs == null) return;
			int idx = Math.min(fs.length - 1, 1 + (sh.age - CANNON_WARNING_TICKS) / IMPACT_FRAME_TICKS); // frame 1 skipped
			BufferedImage im = fs[idx];
			int w = Math.round(im.getWidth() * s * IMPACT_SCALE), h = Math.round(im.getHeight() * s * IMPACT_SCALE);
			g2.drawImage(im, Math.round(sh.x - xOffset - w / 2f), Math.round(sh.floorY - h), w, h, null); // bottom-center on floor
		}
	}

	private void drawBullet(Graphics2D g2, Bullet b, int xOffset, float s) {
		BufferedImage[] fs = SHEETS.get("bullet");
		if (fs == null) return;
		BufferedImage im = fs[(b.age / BULLET_FRAME_TICKS) % fs.length];
		int w = Math.round(im.getWidth() * s * BULLET_SCALE), h = Math.round(im.getHeight() * s * BULLET_SCALE);
		int x0 = Math.round(b.x - xOffset - w / 2f), y0 = Math.round(b.y - h / 2f);
		if (b.vx >= 0) g2.drawImage(im, x0, y0, w, h, null);
		else g2.drawImage(im, x0 + w, y0, -w, h, null);
	}

	private static final Map<BufferedImage, BufferedImage> WHITE = new HashMap<>();
	private static BufferedImage whiteSilhouette(BufferedImage src) {
		return WHITE.computeIfAbsent(src, HitEffects::whiteSilhouette); // shared helper, cached per frame
	}

	// ============================== PROJECTILE DATA ==============================
	private static final class Bullet {
		float x, y, vx; int age;
		Bullet(float x, float y, float vx) { this.x = x; this.y = y; this.vx = vx; }
	}

	private static final class Shot {
		final float x, floorY; int age; boolean hit;
		Shot(float x, float floorY) { this.x = x; this.floorY = floorY; }
	}

	// ============================== ASSET LOADING ==============================
	private static final Map<String, BufferedImage[]> SHEETS = new HashMap<>();
	private static boolean loaded;

	private static synchronized void loadSheetsOnce() {
		if (loaded) return;
		Path root = LoadSave.GetProjectRoot().resolve("res").resolve("MAGELLAN(improved)");
		// tokens are matched case-insensitively against file names; the shortest match wins (so "gun" beats "gun_bullet")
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
		// Wider sheets can have the feet off-center. Align them to the idle pose's feet. Add other keys here if they drift.
		FOOT_SHIFT.put("block", footShift("block"));
		FOOT_SHIFT.put("slash", footShift("slash"));
		FOOT_SHIFT.put("thrust", footShift("thrust"));
		// Transparent rows under the boots make a sprite float. Measure them per sheet (frame 0 = standing/crouch pose).
		for (String k : BODY_SHEETS) FOOT_PAD.put(k, footPad(k));
		loaded = true;
	}

	/** Native-px offset of the feet from the frame center, per sheet key (right-facing). Default 0. */
	private static final Map<String, Float> FOOT_SHIFT = new HashMap<>();
	/** Transparent native-px rows below the boots in each body sheet (so feet land on the floor line). */
	private static final Map<String, Integer> FOOT_PAD = new HashMap<>();
	private static final String[] BODY_SHEETS = { "idle", "walk", "block", "thrust", "slash", "gun", "interrupt", "transition", "p2idle",
			"p2walk", "death", "p2interrupt", "dash", "raise", "hold", "down" };
	/** Manual vertical nudge in native px (+ = lower the sprite) if feet still look off after auto-measuring. */
	private static final float FOOT_NUDGE_Y = 0f;

	private static int footPad(String key) {
		BufferedImage f = SHEETS.get(key)[0];
		int low = -1;
		for (int y = f.getHeight() - 1; y >= 0 && low < 0; y--)
			for (int x = 0; x < f.getWidth(); x++)
				if ((f.getRGB(x, y) >>> 24) != 0) { low = y; break; }
		int pad = low < 0 ? 0 : f.getHeight() - 1 - low;
		System.out.println("Magellan(improved) foot pad for '" + key + "': " + pad + " px below boots");
		return pad;
	}

	/** Mean x of the lowest opaque rows = where the feet are in this frame. */
	private static float detectFootX(BufferedImage im) {
		int rows = 0; long sum = 0, n = 0;
		for (int y = im.getHeight() - 1; y >= 0 && rows < 4; y--) {
			boolean any = false;
			for (int x = 0; x < im.getWidth(); x++)
				if ((im.getRGB(x, y) >>> 24) != 0) { sum += x; n++; any = true; }
			if (any) rows++; else if (rows > 0) break;
		}
		return n == 0 ? im.getWidth() / 2f : sum / (float) n + 0.5f;
	}

	/** Feet offset of frame 0 of 'key' relative to the idle pose's feet offset (both measured from their frame centers). */
	private static float footShift(String key) {
		BufferedImage idle = SHEETS.get("idle")[0], f = SHEETS.get(key)[0];
		float shift = (detectFootX(f) - f.getWidth() / 2f) - (detectFootX(idle) - idle.getWidth() / 2f);
		System.out.println("Magellan(improved) foot shift for '" + key + "': " + shift + " px");
		return shift;
	}

	private static Path find(Path root, String... tokens) {
		try (Stream<Path> s = Files.list(root)) {
			return s.filter(Files::isRegularFile).filter(p -> {
				String n = p.getFileName().toString().toLowerCase();
				if (!n.endsWith(".png")) return false;
				for (String t : tokens) if (!n.contains(t)) return false;
				return true;
			}).min(Comparator.comparingInt(p -> p.getFileName().toString().length())).orElse(null);
		} catch (IOException e) {
			throw new IllegalStateException("Cannot list " + root, e);
		}
	}

	/** trimTrailing: drop empty cells after the last non-empty one (block / thrust / slash). Logs detected sizes/counts. */
	private static void sheet(Path root, String key, int cw, int ch, boolean trimTrailing, String... tokens) {
		Path p = find(root, tokens);
		if (p == null) throw new IllegalStateException("Magellan(improved): no png in " + root + " matching " + String.join("+", tokens));
		try {
			BufferedImage img = ImageIO.read(p.toFile());
			int cols = Math.max(1, img.getWidth() / cw), rows = Math.max(1, img.getHeight() / ch);
			int last = cols * rows - 1;
			boolean[] filled = new boolean[cols * rows];
			int used = 0;
			for (int i = 0; i < filled.length; i++) {
				filled[i] = cellHasPixels(img, (i % cols) * cw, (i / cols) * ch, cw, ch);
				if (filled[i]) { used++; }
			}
			if (trimTrailing) { while (last > 0 && !filled[last]) last--; }
			BufferedImage[] f = new BufferedImage[last + 1];
			for (int i = 0; i <= last; i++) f[i] = img.getSubimage((i % cols) * cw, (i / cols) * ch, cw, ch);
			SHEETS.put(key, f);
			System.out.println("Magellan(improved) sheet '" + key + "' " + p.getFileName() + ": image " + img.getWidth() + "x" + img.getHeight()
					+ ", cell " + cw + "x" + ch + ", grid " + cols + "x" + rows + ", non-empty cells " + used + ", frames used " + f.length);
			if (img.getWidth() % cw != 0 || img.getHeight() % ch != 0)
				System.out.println("  WARNING: image size is not a multiple of the cell size, check the grid for '" + key + "'");
		} catch (IOException e) {
			throw new IllegalStateException("Unable to load " + p, e);
		}
	}

	private static boolean cellHasPixels(BufferedImage img, int x0, int y0, int w, int h) {
		for (int y = y0; y < y0 + h && y < img.getHeight(); y++)
			for (int x = x0; x < x0 + w && x < img.getWidth(); x++)
				if ((img.getRGB(x, y) >>> 24) != 0) return true;
		return false;
	}
}
