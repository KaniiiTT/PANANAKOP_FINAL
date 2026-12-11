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
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Queue;

import effects.HitEffects;
import main.Game;
import ui.BossUI;
import audio.EnemySound;
import utilz.SoundManager;

/**
 * Magellan(improved): separate two-phase boss. The original Magellan is untouched.
 * All timers are update ticks (200 UPS). Distances/speeds named "native" are multiplied by Game.SCALE.
 *
 * File map: TUNING > FIELDS > UPDATE > ATTACK CHOICE > ATTACKS > CANNON STORM > PROJECTILES
 *           > INTERRUPT / TRANSITION / DEATH / DAMAGE > ANIMATION > DRAWING > PROJECTILE DATA > ASSET LOADING
 */
public class MagellanImproved extends Boss {

	// ===================== TUNING (everything lives here) =====================
	/** Global animation speed knob: 1.0 = values below, 1.5 = everything 50% slower. Transition timings are not affected. */
	private static final float ANIM_TIME_SCALE = 1.0f;
	// --- general
	private static final int FLASH_TICKS = 16;
	private static final int RECOVER_TICKS = 70;
	private static final int ATTACK_COOLDOWN = 180;
	private static final float PHASE2_COOLDOWN_MULT = 0.7f;
	private static final int CANNON_EXTRA_COOLDOWN = 120;
	private static final float WALK_SPEED = 0.6f; // native px / tick
	private static final float ENGAGE_RANGE_TILES = 8f; // farther than this -> walk toward player
	private static final int BODY_WIDTH = 48, BODY_HEIGHT = 90; // native, passed to initHitbox
	// --- interrupt (player blocked an attack)
	private static final int INTERRUPT_STUN_TICKS = 240; // vulnerable stun window, including the interrupt animation
	private static final int INTERRUPT_FRAME_TICKS = 14; // duration of each interrupt frame
	private static final float INTERRUPT_DAMAGE_MULT = 1.0f; // damage received while interrupted
	// --- attack weights / ranges
	private static final int W_RAPIER = 3, W_SLASH = 3, W_GUN = 2, W_DASH = 3, W_CANNON = 2;
	private static final float RAPIER_MAX_RANGE_TILES = 8f, SLASH_MAX_RANGE_TILES = 3f, ANY_RANGE = Float.POSITIVE_INFINITY;
	private static final int MAX_SAME_IN_ROW = 2; // never 3 in a row
	// --- idle / walk frame ticks
	private static final int IDLE_TICKS = 28, WALK_TICKS = 20;
	// --- rapier lunge (frame indices are 0-based; GUESSES, tune by eye)
	private static final int THRUST_FRAME_TICKS = 24, RAPIER_WINDUP_FRAME = 2;
	private static final int RAPIER_ACTIVE_FROM = 3, RAPIER_ACTIVE_TO = 6;
	private static final int RAPIER_ACTIVE_TICKS = Math.round((RAPIER_ACTIVE_TO - RAPIER_ACTIVE_FROM + 1) * THRUST_FRAME_TICKS * ANIM_TIME_SCALE);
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
	private static final int IMPACT_DAMAGE_FROM = 1, IMPACT_DAMAGE_TO = 3, IMPACT_LAST_FRAME = 7; // sheet idx 1..3 = frames 2..4
	private static final int IMPACT_HIT_WIDTH = 44, IMPACT_HIT_HEIGHT = 40; // native, GUESS
	private static final int CANNON_DAMAGE = 45, FLAME_FRAME_TICKS = 12;
	/** Cannon storm size multipliers on top of Game.SCALE (1.0 = old size). The impact damage box scales with IMPACT_SCALE. */
	private static final float WARNING_SCALE = 1.75f, FALLING_SCALE = 1.75f, IMPACT_SCALE = 1.75f;
	/** Per hold-frame sword tip: {forward from foot-center, height above feet} in native px. GUESSES: tune with debug dot. */
	private static final int[][] SWORD_TIP_OFFSETS = { { 74, 36 }, { 78, 34 }, { 82, 32 }, { 86, 30 }, { 90, 28 }, { 94, 26 } };
	// --- death
	private static final int DEATH_FRAME_TICKS = 24, DEATH_HOLD_TICKS = 60;
	private static final int DEATH_LOOP_FRAME_TICKS = 60;
	// Death sheet uses 1-based frame numbers: hold 4..6, then finish with 7..8.
	private static final int DEATH_LOOP_FIRST = 3, DEATH_LOOP_LAST = 4, DEATH_FINAL_FIRST = 6;

	/** Toggle with MagellanImproved.toggleDebug() (hook it to your existing debug key). */
	public static boolean DEBUG_DRAW = false;
	// Performs the toggleDebug operation.
	public static void toggleDebug() { DEBUG_DRAW = !DEBUG_DRAW; }
	// ==========================================================================

	// ================================ FIELDS ==================================
	private enum BossState { IDLE, CHOOSE_ATTACK, TELEGRAPH, ATTACK, RECOVER, INTERRUPTED }

	/** One row per attack: animation sheet, frame ticks, frame to pause on while telegraphing, telegraph ticks, pick weight, max range. */
	private enum Attack {
		RAPIER("thrust", THRUST_FRAME_TICKS, RAPIER_WINDUP_FRAME, RAPIER_TELEGRAPH_TICKS, W_RAPIER, RAPIER_MAX_RANGE_TILES),
		SLASH("slash", SLASH_FRAME_TICKS, SLASH_WINDUP_FRAME, SLASH_TELEGRAPH_TICKS, W_SLASH, SLASH_MAX_RANGE_TILES),
		GUN("gun", GUN_FRAME_TICKS, GUN_AIM_FRAME, GUN_TELEGRAPH_TICKS, W_GUN, ANY_RANGE),
		BLOCK("block", BLOCK_FRAME_TICKS, BLOCK_HOLD_FRAME, 0, 0, ANY_RANGE), // only ever follows GUN, never picked
		DASH("dash", DASH_FRAME_TICKS, DASH_CROUCH_FRAME, DASH_TELEGRAPH_TICKS, W_DASH, ANY_RANGE),
		CANNON("raise", CANNON_FRAME_TICKS, -1, 0, W_CANNON, ANY_RANGE); // the raise animation itself is the telegraph

		final String sheet;
		final int frameTicks, pauseFrame, telegraphTicks, weight;
		final float maxRangeTiles;

		// Initializes this object.
		Attack(String sheet, int frameTicks, int pauseFrame, int telegraphTicks, int weight, float maxRangeTiles) {
			this.sheet = sheet; this.frameTicks = frameTicks; this.pauseFrame = pauseFrame;
			this.telegraphTicks = telegraphTicks; this.weight = weight; this.maxRangeTiles = maxRangeTiles;
		}
	}

	private static final Attack[] POOL_P1 = { Attack.RAPIER, Attack.SLASH, Attack.GUN };
	private static final Attack[] POOL_P2 = { Attack.DASH, Attack.CANNON };
	private static final Attack[] PHASE1_PATTERN = { Attack.RAPIER, Attack.SLASH, Attack.GUN, Attack.SLASH };
	private static final Attack[] PHASE2_PATTERN = { Attack.DASH, Attack.CANNON, Attack.DASH, Attack.CANNON, Attack.DASH };

	private final Random random = new Random();
	private final Anim anim = new Anim();
	private final List<Shot> shots = new ArrayList<>();
	private final List<Bullet> bullets = new ArrayList<>();
	private final Queue<Attack> upcomingAttacks = new ArrayDeque<>();
	private BossState bossState = BossState.IDLE;
	private Attack attack, previousAttack;
	private int phase = 1, sameCount, cooldown, pendingCooldown;
	private int stateTicks, interruptTicks, hitFlashTicks, deathTicks, deathFrameTicks;
	private int attackStep, holdTicks, flameTick, nextBallIn, blockDuration, lastWindow;
	private boolean transitionTriggered, transitioning, shakeFired, deathEnding, deathFallSoundPlayed;
	private int magellanWalkSoundIndex, lastMagellanWalkFrame = -1;
	private int deathFrameDirection = 1;
	private boolean hitLanded, gunFired, blocking, blockReleased;
	private float lastBallX = Float.NaN, playerCenterX;
	private int[][] data;
	private Rectangle2D.Float debugAttackBox;

	// Initializes this object.
	public MagellanImproved(float x, float y) {
		super(x, y, BODY_WIDTH, BODY_HEIGHT, MAGELLAN_IMPROVED);
		initHitbox(BODY_WIDTH, BODY_HEIGHT);
		// HP (600) comes from Constants.GetMaxHealth(MAGELLAN_IMPROVED) via Enemy's constructor
		attackBox = new Rectangle2D.Float(x, y, 1, 1);
		MagellanSprites.loadOnce();
		walkDir = LEFT;
		loop("idle", IDLE_TICKS);
	}

	@Override
	// Returns or checks getBossName.
	public String getBossName() {
		return "Ferdinand Magellan";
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
		if (state != DEAD && !transitioning && BossUI.isLocked(this)) {
			holdIdle();
			anim.tick();
			return;
		}
		logic(player);
		if (state != DEAD) anim.tick();
	}

	// Performs the logic operation.
	private void logic(Player player) {
		if (state == DEAD) { updateDeath(); return; }
		if (transitioning) { updateTransition(); return; }
		if (phase == 1 && !transitionTriggered && currentHealth <= maxHealth / 2) { startTransition(); return; }
		if (firstUpdate) firstUpdateCheck(data);
		if (inAir) { loop(idleKey(), IDLE_TICKS); updateBossInAir(); return; }
		switch (bossState) {
		case IDLE: updateIdle(); break;
		case CHOOSE_ATTACK: chooseAttack(); break;
		case TELEGRAPH: updateTelegraph(); break;
		case ATTACK: updateAttack(player); break;
		case INTERRUPTED: updateInterrupted(); break;
		case RECOVER:
			loop(idleKey(), IDLE_TICKS);
			if (++stateTicks >= RECOVER_TICKS) { bossState = BossState.IDLE; cooldown = pendingCooldown; }
			break;
		}
	}

	/** Boss intro / dialogue: cancel any attack and stand idle, facing the player. */
	private void holdIdle() {
		if (firstUpdate) firstUpdateCheck(data);
		if (bossState != BossState.IDLE || attack != null) {
			attack = null;
			clearAttackState();
			bossState = BossState.IDLE;
		}
		blocking = false;
		cooldown = Math.max(cooldown, 100); // do not attack the instant the dialogue ends
		faceTarget();
		if (inAir) updateBossInAir();
		loop(idleKey(), IDLE_TICKS);
	}

	// Performs the idleKey operation.
	private String idleKey() { return phase == 2 ? "p2idle" : "idle"; }
	// Performs the interruptKey operation.
	private String interruptKey() { return phase == 2 ? "p2interrupt" : "interrupt"; }
	// Performs the centerX operation.
	private float centerX() { return hitbox.x + hitbox.width / 2f; }
	// Performs the facingRight operation.
	private boolean facingRight() { return walkDir == RIGHT; }
	// Performs the dir operation.
	private float dir() { return facingRight() ? 1f : -1f; }
	// Performs the faceTarget operation.
	private void faceTarget() { walkDir = playerCenterX >= centerX() ? RIGHT : LEFT; }
	// Handles the attackCooldown operation.
	private int attackCooldown() { return Math.round(ATTACK_COOLDOWN * (phase == 2 ? PHASE2_COOLDOWN_MULT : 1f)); }

	// Handles the updateIdle operation.
	private void updateIdle() {
		if (Math.abs(playerCenterX - centerX()) > ENGAGE_RANGE_TILES * Game.TILES_SIZE) {
			faceTarget(); // walking turns him; attacks only turn in CHOOSE_ATTACK
			moveForward(WALK_SPEED * Game.SCALE);
			loop(phase == 2 ? "p2walk" : "walk", WALK_TICKS);
			if (anim.index != lastMagellanWalkFrame && (anim.index == 1 || anim.index == 5))
				SoundManager.enemySound(magellanWalkSoundIndex++ % 2 == 0 ? EnemySound.MAG_WALK_1 : EnemySound.MAG_WALK_2);
			lastMagellanWalkFrame = anim.index;
		} else {
			loop(idleKey(), IDLE_TICKS);
			if (cooldown == 0) bossState = BossState.CHOOSE_ATTACK;
		}
	}

	/** Standing still after an attack (or a stun) before the next one. */
	private void enterRecover(int cooldownAfter) {
		bossState = BossState.RECOVER;
		stateTicks = 0;
		blocking = false;
		pendingCooldown = cooldownAfter;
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
		int tile = (int) ((hitbox.y + hitbox.height) / Game.TILES_SIZE);
		while (tile < data.length && !IsTileSolid(leftTile, tile, data) && !IsTileSolid(rightTile, tile, data)) tile++;
		if (tile < data.length) {
			hitbox.y = tile * Game.TILES_SIZE - hitbox.height - 1;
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
		faceTarget(); // the ONLY place he turns for an attack
		float distance = Math.abs(playerCenterX - centerX());
		if (upcomingAttacks.isEmpty())
			refillAttackQueue();
		Attack queued = upcomingAttacks.poll();
		Attack pick;
		if (weightOf(queued, distance) > 0)
			pick = queued;
		else {
			// Invalid queued attacks are re-queued; this decision uses the old validity fallback.
			if (queued != null)
				upcomingAttacks.offer(queued);
			pick = pickAttack(distance);
		}
		sameCount = pick == previousAttack ? sameCount + 1 : 1;
		previousAttack = pick;
		startAttack(pick);
	}

	// Performs the refillAttackQueue operation.
	private void refillAttackQueue() {
		Attack[] pattern = phase == 1 ? PHASE1_PATTERN : PHASE2_PATTERN;
		for (Attack attack : pattern)
			upcomingAttacks.offer(attack);
	}

	/** Weighted random pick from this phase's pool. */
	private Attack pickAttack(float dist) {
		Attack[] pool = phase == 1 ? POOL_P1 : POOL_P2;
		int total = 0;
		for (Attack a : pool) total += weightOf(a, dist);
		if (total > 0) {
			int r = random.nextInt(total);
			for (Attack a : pool) {
				r -= weightOf(a, dist);
				if (r < 0) return a;
			}
		}
		for (Attack a : pool) if (a != previousAttack) return a; // everything filtered out: any entry that is not the previous one
		return pool[0];
	}

	// Performs the weightOf operation.
	private int weightOf(Attack a, float dist) {
		boolean tooManyInRow = a == previousAttack && (a == Attack.CANNON || sameCount >= MAX_SAME_IN_ROW);
		return tooManyInRow || dist > a.maxRangeTiles * Game.TILES_SIZE ? 0 : a.weight;
	}

	// Handles the startAttack operation.
	private void startAttack(Attack a) {
		attack = a;
		clearAttackState();
		bossState = BossState.TELEGRAPH;
		once(a.sheet, a.frameTicks, a.pauseFrame);
	}

	/** Clears every per-attack flag so the next attack (or the stun) starts clean. */
	private void clearAttackState() {
		stateTicks = attackStep = lastWindow = 0;
		hitLanded = gunFired = blocking = blockReleased = false;
		debugAttackBox = null;
	}

	// Handles the updateTelegraph operation.
	private void updateTelegraph() {
		stateTicks++;
		if (attack == Attack.RAPIER && stateTicks <= RAPIER_BACKSTEP_TICKS) moveForward(-RAPIER_BACKSTEP_SPEED * Game.SCALE);
		boolean animReady = attack == Attack.CANNON ? anim.finished : anim.atPause();
		if (stateTicks < attack.telegraphTicks || !animReady) return;
		bossState = BossState.ATTACK;
		stateTicks = 0;
		if (attack == Attack.CANNON) {
			loop("hold", CANNON_FRAME_TICKS);
			holdTicks = flameTick = 0;
			nextBallIn = randomBetween(BALL_START_MIN, BALL_START_MAX);
		} else if (attack == Attack.BLOCK) {
			blockDuration = randomBetween(BLOCK_MIN_TICKS, BLOCK_MAX_TICKS); // stays paused on its hold frame until released
		} else {
			anim.resume();
		}
	}

	// ============================== ATTACKS ==============================
	private void updateAttack(Player player) {
		stateTicks++;
		int idx = anim.index, window = 0, dmg = 0; // window: 0 = harmless, 1/2 = which hit of the attack (each can hit once)
		float reach = 0; // native px in front of the body
		boolean endsWithAnim = attack != Attack.BLOCK && attack != Attack.CANNON;
		switch (attack) {
		case RAPIER:
			if (between(idx, RAPIER_ACTIVE_FROM, RAPIER_ACTIVE_TO)) {
				window = 1; dmg = RAPIER_DAMAGE; reach = RAPIER_REACH;
				moveForward(Game.GAME_WIDTH * RAPIER_DISTANCE_FRAC / RAPIER_ACTIVE_TICKS);
			}
			break;
		case SLASH:
			window = between(idx, SLASH_HIT1_FROM, SLASH_HIT1_TO) ? 1 : between(idx, SLASH_HIT2_FROM, SLASH_HIT2_TO) ? 2 : 0;
			dmg = SLASH_DAMAGE; reach = SLASH_REACH;
			break;
		case GUN:
			if (!gunFired && idx >= GUN_FLASH_FRAME) { fireBullet(); gunFired = true; }
			break;
		case BLOCK:
			if (!blockReleased && stateTicks >= blockDuration) { blockReleased = true; anim.resume(); }
			blocking = !blockReleased;
			if (blockReleased && anim.finished) finishAttack();
			break;
		case DASH:
			if (between(idx, DASH_MOVE_FROM, DASH_MOVE_TO)) {
				window = 1; dmg = DASH_DAMAGE; reach = DASH_REACH;
				if (Math.abs(playerCenterX - centerX()) > DASH_STOP_DIST * Game.SCALE) moveForward(DASH_SPEED * Game.SCALE);
			} else if (between(idx, DASH_SLASH_FROM, DASH_SLASH_TO)) {
				window = 2; dmg = DASH_DAMAGE; reach = DASH_SLASH_REACH;
				moveForward(DASH_SPEED * 0.4f * Game.SCALE);
			} else if (idx > DASH_SLASH_TO) {
				moveForward(DASH_SPEED * 0.15f * Game.SCALE); // slide
			}
			break;
		case CANNON:
			updateCannon();
			break;
		}
		if (endsWithAnim && anim.finished) finishAttack();
		if (window != lastWindow) {
			hitLanded = false;
			lastWindow = window;
			if (window > 0)
				playAttackSound(attack, window);
		}
		if (window > 0) tryHit(player, frontBox(reach), dmg);
	}

	// Handles the playAttackSound operation.
	private void playAttackSound(Attack attack, int window) {
		if (attack == Attack.DASH) {
			EnemySound[] dash = { EnemySound.MAG_DASH_1, EnemySound.MAG_DASH_2, EnemySound.MAG_DASH_3 };
			SoundManager.enemySound(dash[(window - 1) % dash.length]);
		} else if (attack == Attack.RAPIER || attack == Attack.SLASH) {
			SoundManager.enemySound(window == 1 ? EnemySound.MAG_ATTACK_1 : EnemySound.MAG_ATTACK_2);
		}
	}

	/** A blocked hit deals no damage and interrupts him; Player's own block logic decides what counts as blocked. */
	private void tryHit(Player player, Rectangle2D.Float box, int dmg) {
		debugAttackBox = box;
		if (hitLanded || !box.intersects(player.getHitbox())) return;
		if (blockedBy(player, centerX())) interrupt();
		else { player.changeHealth(-dmg); hitLanded = true; }
	}

	// Performs the blockedBy operation.
	private static boolean blockedBy(Player player, float sourceX) {
		return player.isBlocking() && player.isFacingSource(sourceX);
	}

	// Performs the frontBox operation.
	private Rectangle2D.Float frontBox(float reachNative) {
		float reach = reachNative * Game.SCALE;
		return new Rectangle2D.Float(facingRight() ? hitbox.x : hitbox.x - reach, hitbox.y, hitbox.width + reach, hitbox.height);
	}

	// Performs the finishAttack operation.
	private void finishAttack() {
		if (attack == Attack.GUN) { startAttack(Attack.BLOCK); return; } // gun is always followed by a block
		enterRecover(attackCooldown() + (attack == Attack.CANNON ? CANNON_EXTRA_COOLDOWN : 0));
	}

	// Performs the between operation.
	private static boolean between(int v, int from, int to) { return v >= from && v <= to; }
	// Performs the randomBetween operation.
	private int randomBetween(int lo, int hi) { return lo + random.nextInt(hi - lo + 1); }

	// ============================== CANNON STORM ==============================
	private void updateCannon() {
		if (attackStep == 1) { // lowering the sword
			if (anim.finished) finishAttack();
			return;
		}
		holdTicks++;
		flameTick++;
		if (--nextBallIn <= 0) {
			spawnShot();
			float ramp = Math.max(0f, Math.min(1f, (holdTicks - (CANNON_HOLD_TICKS - CANNON_RAMP_TICKS)) / (float) CANNON_RAMP_TICKS));
			nextBallIn = randomBetween(lerp(BALL_START_MIN, BALL_END_MIN, ramp), lerp(BALL_START_MAX, BALL_END_MAX, ramp));
		}
		if (holdTicks >= CANNON_HOLD_TICKS) { attackStep = 1; once("down", CANNON_FRAME_TICKS, -1); }
	}

	// Performs the lerp operation.
	private static int lerp(int a, int b, float t) { return Math.round(a + (b - a) * t); }

	// Handles the spawnShot operation.
	private void spawnShot() {
		SoundManager.enemySound(EnemySound.MAG_RAGEFIRE_BULLET);
		float s = Game.SCALE, levelW = data[0].length * Game.TILES_SIZE, gap = ARENA_SAFE_GAP * s;
		float left = Math.max(0, playerCenterX - Game.GAME_WIDTH / 2f + 40 * s);
		float right = Math.min(levelW, playerCenterX + Game.GAME_WIDTH / 2f - 40 * s);
		if (right <= left) { left = 0; right = levelW; }
		float x = left;
		for (int i = 0; i < 30; i++) { // a few tries at a spot far enough from the previous ball
			x = left + random.nextFloat() * (right - left);
			if (farFromLastBall(x, gap)) break;
		}
		if (!farFromLastBall(x, gap)) { // fallback: push to whichever side has room
			x = lastBallX + gap <= right ? lastBallX + gap : lastBallX - gap;
			x = Math.max(left, Math.min(right, x));
		}
		lastBallX = x;
		shots.add(new Shot(x, hitbox.y + hitbox.height + 1));
	}

	// Performs the farFromLastBall operation.
	private boolean farFromLastBall(float x, float gap) { return Float.isNaN(lastBallX) || Math.abs(x - lastBallX) >= gap; }

	// ============================== PROJECTILES ==============================
	private void fireBullet() {
		SoundManager.enemySound(EnemySound.MAG_GUNSHOT);
		float s = Game.SCALE;
		float bx = centerX() + dir() * BARREL_X * s;
		float by = hitbox.y + hitbox.height + 1 - BARREL_Y_FROM_FEET * s; // +1: the sprite is drawn 1px below the hitbox bottom
		bullets.add(new Bullet(bx, by, dir() * BULLET_SPEED * s));
	}

	// Handles the updateProjectiles operation.
	private void updateProjectiles(Player player) {
		for (int i = bullets.size() - 1; i >= 0; i--) {
			Bullet b = bullets.get(i);
			b.x += b.vx;
			b.age++;
			Rectangle2D.Float wall = b.wallBox();
			if (b.hitBox().intersects(player.getHitbox())) {
				// Gun shots can be blocked, but blocking them must not interrupt Magellan.
				if (!blockedBy(player, b.x)) player.changeHealth(-BULLET_DAMAGE);
				bullets.remove(i);
			} else if (!CanMoveHere(wall.x, wall.y, wall.width, wall.height, data) // wall / level edge
					|| Math.abs(b.x - playerCenterX) > Game.GAME_WIDTH * 1.2f) { // off screen
				bullets.remove(i);
			}
		}
		for (int i = shots.size() - 1; i >= 0; i--) {
			Shot sh = shots.get(i);
			sh.age++;
			if (sh.age == CANNON_WARNING_TICKS) {
				SoundManager.enemySound(EnemySound.MAG_CANNON_IMPACT);
				screenShake();
			}
			if (!sh.isImpacting()) continue;
			int frame = sh.impactFrame();
			if (frame > IMPACT_LAST_FRAME) { shots.remove(i); continue; }
			if (!sh.hit && between(frame, IMPACT_DAMAGE_FROM, IMPACT_DAMAGE_TO) && sh.hitBox().intersects(player.getHitbox())) {
				player.changeHealth(-CANNON_DAMAGE); // cannon storm cannot be blocked / interrupted
				sh.hit = true;
			}
		}
	}

	// ============================== INTERRUPT / TRANSITION / DEATH / DAMAGE ==============================
	/**
	 * Cancels the current interruptible attack and starts the vulnerable stun.
	 * Called where his own attacks resolve (tryHit / updateProjectiles) because EnemyManager only handles player-to-boss hits.
	 */
	public void interrupt() {
		if (!active || transitioning || state == DEAD || bossState == BossState.INTERRUPTED) return;
		bossState = BossState.INTERRUPTED;
		attack = null;
		interruptTicks = 0;
		clearAttackState();
		once(interruptKey(), INTERRUPT_FRAME_TICKS, -1);
	}

	// Handles the updateInterrupted operation.
	private void updateInterrupted() {
		if (anim.finished) loop(idleKey(), IDLE_TICKS); // stagger animation done: hold the idle pose for the rest of the stun
		if (++interruptTicks >= INTERRUPT_STUN_TICKS) {
			previousAttack = null;
			sameCount = 0;
			enterRecover(attackCooldown());
		}
	}

	// Handles the startTransition operation.
	private void startTransition() {
		transitionTriggered = transitioning = true;
		shakeFired = false;
		bossState = BossState.IDLE;
		attack = null;
		blocking = false;
		play("transition", false, TRANSITION_TICKS, -1, false);
	}

	// Handles the updateTransition operation.
	private void updateTransition() {
		if (!shakeFired && anim.index >= TRANSITION_ROAR_FRAME) {
			shakeFired = true;
			screenShake();
		}
		if (anim.finished) {
			transitioning = false;
			phase = 2;
			upcomingAttacks.clear();
			refillAttackQueue();
			bossState = BossState.IDLE;
			stateTicks = sameCount = 0;
			previousAttack = null;
			cooldown = attackCooldown();
			loop(idleKey(), IDLE_TICKS);
		}
	}

	/** Single place to change if your shake call differs. */
	private void screenShake() { HitEffects.triggerAttackShake(); }

	// Handles the updateDeath operation.
	private void updateDeath() {
		if (BossUI.isDeathDialogueActive(this)) {
			if (++deathFrameTicks >= DEATH_LOOP_FRAME_TICKS) {
				deathFrameTicks = 0;
				anim.index += deathFrameDirection;
				if (anim.index >= DEATH_LOOP_LAST) {
					anim.index = DEATH_LOOP_LAST;
					deathFrameDirection = -1;
				} else if (anim.index <= DEATH_LOOP_FIRST) {
					anim.index = DEATH_LOOP_FIRST;
					deathFrameDirection = 1;
				}
			}
			return;
		}
		if (!deathEnding) {
			deathEnding = true;
			once("death", DEATH_FRAME_TICKS, -1);
			anim.index = DEATH_FINAL_FIRST;
			anim.ticks = 0;
		}
		if (!anim.finished) anim.tick();
		if (anim.finished && ++deathTicks >= DEATH_HOLD_TICKS) active = false;
		if (anim.finished && !deathFallSoundPlayed) {
			deathFallSoundPlayed = true;
			SoundManager.enemySound(EnemySound.MAG_DEATH_FALL);
		}
	}

	/** True when a block is up and the attacker is in front of him. */
	private boolean blocksHitFrom(boolean attackerOnRight) { return blocking && attackerOnRight == facingRight(); }

	/** Called by EnemyManager for player hits; direction = direction of the hit (+1 right, -1 left). */
	@Override
	// Performs the receiveHit operation.
	public void receiveHit(int amount, int direction) {
		if (direction == 0 || !blocksHitFrom(direction < 0)) applyDamage(amount); // blocked: 0 damage (DamageUI shows it as blocked)
	}

	/** Other damage sources: the frontal test uses the player's position. */
	@Override
	// Performs the hurt operation.
	public void hurt(int amount) {
		if (!blocksHitFrom(playerCenterX >= centerX())) applyDamage(amount);
	}

	// Handles the applyDamage operation.
	private void applyDamage(int amount) {
		if (!active || amount <= 0 || state == DEAD || transitioning) return; // invulnerable in transition
		int damage = bossState == BossState.INTERRUPTED ? Math.max(1, Math.round(amount * INTERRUPT_DAMAGE_MULT)) : amount;
		int floor = phase == 1 ? maxHealth / 2 : 0; // phase 1 can never drop below 50%
		currentHealth = Math.max(floor, currentHealth - damage);
		if (currentHealth > 0)
			SoundManager.enemySound(EnemySound.MAG_HURT);
		hitFlashTicks = FLASH_TICKS; // no hurt animation, only a flash
		if (phase == 2 && currentHealth <= 0) {
			upcomingAttacks.clear();
			state = DEAD;
			deathTicks = 0;
			blocking = false;
			shots.clear();
			bullets.clear();
			deathFrameTicks = 0;
			deathFrameDirection = 1;
			deathEnding = false;
			deathFallSoundPlayed = false;
			SoundManager.enemySound(EnemySound.MAG_DEATH);
			once("death", DEATH_FRAME_TICKS, -1);
			anim.index = DEATH_LOOP_FIRST;
		}
	}

	/** Player block handling is resolved at the boss attack source; shared parry/knockback stay ignored. */
	@Override public void parry() { }
	@Override public void applyKnockback(int amount, int direction) { }

	@Override
	// Handles the resetEnemy operation.
	public void resetEnemy() {
		super.resetEnemy();
		phase = 1;
		upcomingAttacks.clear();
		refillAttackQueue();
		transitionTriggered = transitioning = false;
		deathFallSoundPlayed = false;
		lastMagellanWalkFrame = -1;
		clearAttackState();
		attack = previousAttack = null;
		sameCount = cooldown = pendingCooldown = 0;
		hitFlashTicks = deathTicks = deathFrameTicks = interruptTicks = 0;
		deathEnding = false;
		deathFrameDirection = 1;
		shots.clear();
		bullets.clear();
		lastBallX = Float.NaN;
		bossState = BossState.IDLE;
		loop("idle", IDLE_TICKS);
	}

	// ============================== ANIMATION ==============================
	/** Per-frame tick list with the global animation speed knob applied. */
	private static int[] uni(int ticks) { return new int[] { Math.max(1, Math.round(ticks * ANIM_TIME_SCALE)) }; }

	/** Plays a sheet once (holding its last frame). pauseAt >= 0 freezes on that frame until anim.resume(). */
	private void once(String key, int frameTicks, int pauseAt) { play(key, false, uni(frameTicks), pauseAt, false); }

	/** Loops a sheet; does nothing if it is already the running animation (idle / walk). */
	private void loop(String key, int frameTicks) { play(key, true, uni(frameTicks), -1, true); }

	// Handles the play operation.
	private void play(String key, boolean loop, int[] dur, int pauseAt, boolean keepIfSame) {
		if (keepIfSame && key.equals(anim.key)) return;
		anim.set(key, MagellanSprites.frames(key), loop, dur, pauseAt);
	}

	private static final class Anim {
		BufferedImage[] frames = new BufferedImage[0];
		int[] dur = { 8 };
		String key = "";
		boolean loop, finished;
		int index, ticks, pauseAt = -1;

		// Handles the set operation.
		void set(String k, BufferedImage[] f, boolean l, int[] d, int p) {
			key = k; frames = f; loop = l; dur = d; pauseAt = p; index = 0; ticks = 0; finished = false;
		}
		// Performs the tick operation.
		void tick() {
			if (finished || frames.length == 0 || atPause()) return;
			if (++ticks < dur[Math.min(index, dur.length - 1)]) return;
			ticks = 0;
			if (index + 1 < frames.length) index++;
			else if (loop) index = 0;
			else finished = true; // holds the last frame
		}
		// Performs the atPause operation.
		boolean atPause() { return pauseAt >= 0 && index == pauseAt; }
		// Handles the resume operation.
		void resume() { pauseAt = -1; ticks = 0; }
		// Performs the frame operation.
		BufferedImage frame() { return frames.length == 0 ? null : frames[Math.min(index, frames.length - 1)]; }
	}

	// ============================== DRAWING ==============================
	public void draw(Graphics g, int xOffset) {
		if (!active) return;
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		int footX = Math.round(hitbox.x + hitbox.width / 2f - xOffset);
		int footY = Math.round(hitbox.y + hitbox.height) + 1; // landing leaves him 1 px above the tile top

		for (Shot sh : shots) if (sh.isWarning()) drawWarning(g2, sh, xOffset);
		drawBody(g2, footX, footY);
		int[] tip = swordTip(footX, footY);
		if (tip != null) drawSwordFlame(g2, tip);
		for (Shot sh : shots) drawShot(g2, sh, xOffset);
		for (Bullet b : bullets) drawBullet(g2, b, xOffset);
		if (DEBUG_DRAW) drawDebug(g2, xOffset, footX, footY, tip);
		g2.dispose();
	}

	/**
	 * Draws im scaled by Game.SCALE * scale with its fractional point (ax, ay) (0..1 of width/height) placed at (x, y).
	 * flip mirrors the sprite around that anchor point.
	 */
	private static void drawAt(Graphics2D g2, BufferedImage im, float scale, float x, float y, float ax, float ay, boolean flip) {
		int w = Math.round(im.getWidth() * Game.SCALE * scale), h = Math.round(im.getHeight() * Game.SCALE * scale);
		int x0 = Math.round(x - w * (flip ? 1 - ax : ax)), y0 = Math.round(y - h * ay);
		if (flip) g2.drawImage(im, x0 + w, y0, -w, h, null);
		else g2.drawImage(im, x0, y0, w, h, null);
	}

	/** Feet sit at (frame center + per-sheet shift); flipping mirrors around that foot point, not the frame center. */
	private void drawBody(Graphics2D g2, int footX, int footY) {
		BufferedImage f = anim.frame();
		if (f == null) return;
		if (hitFlashTicks > 0) f = whiteSilhouette(f);
		float footFrac = (f.getWidth() / 2f + MagellanSprites.footShift(anim.key)) / f.getWidth();
		int padPx = Math.round((MagellanSprites.footPad(anim.key) + MagellanSprites.FOOT_NUDGE_Y) * Game.SCALE); // lower the sprite so boots meet the floor
		drawAt(g2, f, 1f, footX, footY + padPx, footFrac, 1f, !facingRight());
	}

	/** Sword tip in screen px while he holds the cannon sword up, otherwise null. */
	private int[] swordTip(int footX, int footY) {
		if (!"hold".equals(anim.key) || bossState != BossState.ATTACK || attackStep != 0) return null;
		int[] off = SWORD_TIP_OFFSETS[Math.min(SWORD_TIP_OFFSETS.length - 1, anim.index)];
		return new int[] { Math.round(footX + dir() * off[0] * Game.SCALE), Math.round(footY - off[1] * Game.SCALE) };
	}

	// Handles the drawSwordFlame operation.
	private void drawSwordFlame(Graphics2D g2, int[] tip) {
		BufferedImage[] fl = MagellanSprites.frames("sword");
		drawAt(g2, fl[(flameTick / FLAME_FRAME_TICKS) % fl.length], 1f, tip[0], tip[1], 0.5f, 1f, false); // bottom-center on the tip
	}

	// Handles the drawWarning operation.
	private void drawWarning(Graphics2D g2, Shot sh, int xOffset) {
		BufferedImage[] fs = MagellanSprites.frames("warning");
		drawAt(g2, fs[(sh.age / WARNING_FRAME_TICKS) % fs.length], WARNING_SCALE, sh.x - xOffset, sh.floorY, 0.5f, 0.5f, false); // center on floor
	}

	// Handles the drawShot operation.
	private void drawShot(Graphics2D g2, Shot sh, int xOffset) {
		if (sh.isFalling()) {
			BufferedImage[] fs = MagellanSprites.frames("falling");
			float bottomY = sh.floorY * sh.fallProgress(); // ball bottom goes from just off the top edge down to the floor
			drawAt(g2, fs[(sh.age / FALLING_FRAME_TICKS) % fs.length], FALLING_SCALE, sh.x - xOffset, bottomY, 0.5f, 1f, false);
		} else if (sh.isImpacting()) {
			BufferedImage[] fs = MagellanSprites.frames("impact");
			drawAt(g2, fs[Math.min(fs.length - 1, sh.impactFrame())], IMPACT_SCALE, sh.x - xOffset, sh.floorY, 0.5f, 1f, false); // bottom-center on floor
		}
	}

	// Handles the drawBullet operation.
	private void drawBullet(Graphics2D g2, Bullet b, int xOffset) {
		BufferedImage[] fs = MagellanSprites.frames("bullet");
		drawAt(g2, fs[(b.age / BULLET_FRAME_TICKS) % fs.length], BULLET_SCALE, b.x - xOffset, b.y, 0.5f, 0.5f, b.vx < 0);
	}

	// Handles the drawDebug operation.
	private void drawDebug(Graphics2D g2, int xOffset, int footX, int footY, int[] tip) {
		g2.setColor(Color.YELLOW); outline(g2, hitbox, xOffset); // hurtbox / body
		g2.setColor(Color.GREEN); g2.fillOval(footX - 3, footY - 3, 6, 6); // anchor
		g2.setColor(Color.RED); // everything that can hurt the player
		if (debugAttackBox != null) outline(g2, debugAttackBox, xOffset);
		for (Bullet b : bullets) outline(g2, b.hitBox(), xOffset);
		for (Shot sh : shots) if (sh.isImpacting()) outline(g2, sh.hitBox(), xOffset);
		if (tip != null) { g2.setColor(Color.CYAN); g2.fillOval(tip[0] - 3, tip[1] - 3, 6, 6); } // sword tip
		if (bossState == BossState.INTERRUPTED) {
			g2.setColor(Color.MAGENTA);
			g2.drawRect(Math.round(hitbox.x - xOffset) - 2, Math.round(hitbox.y) - 2, Math.round(hitbox.width) + 4, Math.round(hitbox.height) + 4);
			g2.drawString("INTERRUPTED " + Math.max(0, INTERRUPT_STUN_TICKS - interruptTicks), Math.round(hitbox.x - xOffset), Math.round(hitbox.y - 8 * Game.SCALE));
		}
	}

	// Performs the outline operation.
	private static void outline(Graphics2D g2, Rectangle2D.Float r, int xOffset) {
		g2.drawRect(Math.round(r.x - xOffset), Math.round(r.y), Math.round(r.width), Math.round(r.height));
	}

	private static final Map<BufferedImage, BufferedImage> WHITE = new HashMap<>();
	// Performs the whiteSilhouette operation.
	private static BufferedImage whiteSilhouette(BufferedImage src) {
		return WHITE.computeIfAbsent(src, HitEffects::whiteSilhouette); // shared helper, cached per frame
	}

	// ============================== PROJECTILE DATA ==============================
	private static final class Bullet {
		float x, y, vx;
		int age;
		// Initializes this object.
		Bullet(float x, float y, float vx) { this.x = x; this.y = y; this.vx = vx; }

		/** Small square used only for wall collision. */
		Rectangle2D.Float wallBox() {
			float size = BULLET_WALL_SIZE * Game.SCALE;
			return new Rectangle2D.Float(x - size / 2, y - size / 2, size, size);
		}

		/** Damage box: swept from last tick's x to this tick's x, and extended downward so it can reach the player. */
		Rectangle2D.Float hitBox() {
			float s = Game.SCALE, hw = BULLET_HIT_W * s / 2f, hh = BULLET_HIT_H * s / 2f, prevX = x - vx;
			float left = Math.min(prevX, x) - hw, right = Math.max(prevX, x) + hw;
			return new Rectangle2D.Float(left, y - hh, right - left, hh * 2 + BULLET_HIT_DOWN * s);
		}
	}

	/** One falling cannonball. Life: warning marker (the last BALL_FALL_TICKS of it the ball falls) > impact explosion. */
	private static final class Shot {
		final float x, floorY;
		int age;
		boolean hit;
		// Initializes this object.
		Shot(float x, float floorY) { this.x = x; this.floorY = floorY; }

		// Returns or checks isWarning.
		boolean isWarning() { return age < CANNON_WARNING_TICKS; }
		// Returns or checks isFalling.
		boolean isFalling() { return isWarning() && age >= CANNON_WARNING_TICKS - BALL_FALL_TICKS; }
		// Returns or checks isImpacting.
		boolean isImpacting() { return age >= CANNON_WARNING_TICKS; }
		// Performs the fallProgress operation.
		float fallProgress() { return (age - (CANNON_WARNING_TICKS - BALL_FALL_TICKS)) / (float) BALL_FALL_TICKS; } // 0 -> 1
		// Performs the impactFrame operation.
		int impactFrame() { return 1 + (age - CANNON_WARNING_TICKS) / IMPACT_FRAME_TICKS; } // sheet frame 0 is skipped

		// Performs the hitBox operation.
		Rectangle2D.Float hitBox() {
			float w = IMPACT_HIT_WIDTH * Game.SCALE * IMPACT_SCALE, h = IMPACT_HIT_HEIGHT * Game.SCALE * IMPACT_SCALE;
			return new Rectangle2D.Float(x - w / 2, floorY - h, w, h);
		}
	}

}
