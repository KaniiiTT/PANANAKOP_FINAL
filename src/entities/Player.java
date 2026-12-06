package entities;

import static utilz.Constants.PlayerConstants.*;
import static utilz.HelpMethods.*;
import static utilz.Constants.*;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import gamestates.Playing;
import main.Game;
import effects.HitEffects;
import ui.BossUI;
import utilz.LoadSave;
import audio.PlayerSound;
import utilz.SoundManager;

public class Player extends Entity {

	private BufferedImage[][] animations;
	private BufferedImage[][] whiteAnimations;
	private AnimationDefinition[] animationDefinitions;
	private boolean femaleSheet;
	private boolean moving = false, attacking = false, blocking = false;
	private boolean left, right, jump, running;
	private boolean jumpConsumed, dashing, usingUltimate, victory;
	private int jumpsUsed;
	private int landingTicks, hitTicks;
	private int[][] lvlData;

	// Jumping / Gravity
	private float jumpSpeed = -2.5f * Game.SCALE;
	private float fallSpeedAfterCollision = 0.5f * Game.SCALE;

	// Dash (Hollow Knight style: fixed distance, fixed direction, no gravity)
	// === DASH TUNING ===
	private float dashSpeed = 2.8f * Game.SCALE; // pixels per tick (lower = slower)
	private float dashDistance = 175f * Game.SCALE; // total travel distance
	private float dashRemaining = 0;
	private int dashDir = 1;
	private int dashCooldownTicks = 0;
	private static final int DASH_COOLDOWN = 25;
	private boolean airDashUsed = false; // one dash per airtime, reset on landing

	// StatusBarUI
	private BufferedImage statusBarImg;

	private int statusBarWidth = (int) (192 * Game.SCALE);
	private int statusBarHeight = (int) (58 * Game.SCALE);
	private int statusBarX = (int) (10 * Game.SCALE);
	private int statusBarY = (int) (10 * Game.SCALE);

	private int healthBarWidth = (int) (150 * Game.SCALE);
	private int healthBarHeight = (int) (4 * Game.SCALE);
	private int healthBarXStart = (int) (34 * Game.SCALE);
	private int healthBarYStart = (int) (14 * Game.SCALE);
	private int healthWidth = healthBarWidth;
	private static final int ULTIMATE_MAX_CHARGE = 100;
	private static final int ULTIMATE_HIT_CHARGE = 10;
	private int ultimateCharge;
	private int powerBarWidth = (int) (100 * Game.SCALE);
	private int powerBarHeight = (int) (4 * Game.SCALE);
	private int powerBarXStart = (int) (47 * Game.SCALE);
	private int powerBarYStart = (int) (33 * Game.SCALE);
	private int powerWidth;

	private int flipW = 1;

	private int attackCheckedFrame = -1;
	private AttackPhase attackPhase = AttackPhase.NONE;
	private boolean attackQueued;
	private int attackGraceTicks;
	private float attackLungeRemaining;
	private float lastAttackLungeStep;
	private float attackMovementStartX;
	private float horizontalMomentum;
	private boolean attackStartedInAir;
	private int attackChain; // how many swings in a row; picks attack sound 1, 2 or 3
	private float landingImpactSpeed; // downward speed at the moment of the last landing
	private boolean suppressNextLanding; // the settle-onto-the-ground after a spawn is not a landing
	/**
	 * Landing sound thresholds, as downward speed at impact. Soft: a fall of more than about half a tile. Hard: a
	 * fall longer than the highest double jump can reach (about 5 tiles), so ordinary jumping never thuds.
	 */
	private static final float SOFT_LANDING_SPEED = 1.2f * Game.SCALE;
	private static final float HARD_LANDING_SPEED = 3.7f * Game.SCALE;
	private static final int ATTACK_RECOIL = 17;
	private final Set<Enemy> attackHitTargets = Collections.newSetFromMap(new IdentityHashMap<>());
	private final UltAnimation ultAnimation = new UltAnimation();
	private boolean ultimateHitApplied;
	private static final int ULT_DAMAGE_MULTIPLIER = 3;
	private Playing playing;

	private int tileY = 0;
	private String spriteSheet = LoadSave.MALE_PLAYER_ATLAS;

	public Player(float x, float y, int width, int height, Playing playing) {
		super(x, y, width, height);
		this.playing = playing;
		this.state = IDLE;
		this.maxHealth = 100;
		this.currentHealth = 35;
		this.walkSpeed = Game.SCALE * 1.0f;
		loadAnimations();
		initHitbox(PLAYER_HITBOX_WIDTH, PLAYER_HITBOX_HEIGHT);
		initAttackBox();
	}

	public void setSpawn(Point spawn) {
		this.x = spawn.x;
		this.y = spawn.y;
		hitbox.x = x;
		hitbox.y = y;
		// Spawn markers are tile positions, not the final hitbox floor position.
		// Let gravity settle the player onto the first solid tile before walking.
		inAir = true;
		airSpeed = 0;
		jumpsUsed = 0;
		suppressNextLanding = true;
	}

	private void initAttackBox() {
		attackBox = new Rectangle2D.Float(x, y, (int) (20 * Game.SCALE), (int) (20 * Game.SCALE));
	}

	public void update() {
		updateHealthBar();
		updatePowerBar();

		if (currentHealth <= 0) {
			ultAnimation.reset();
			usingUltimate = false;
			if (state != DEAD) {
				state = DEAD;
				aniTick = 0;
				aniIndex = 0;
				SoundManager.stopPlayerSound(PlayerSound.SPECIAL_CHARGE);
				SoundManager.playerSound(PlayerSound.DEATH);
				playing.setPlayerDying(true);
			} else if (aniIndex == getAnimationFrameCount(DEAD) - 1
					&& aniTick >= getAnimationSpeed(DEAD) - 1) {
				playing.setGameOver(true);
			} else
				updateAnimationTick();

			return;
		}

		updateAttackBox();

		boolean wasInAir = inAir;
		attackMovementStartX = hitbox.x;
		updatePos();
		if (wasInAir && !inAir) {
			landingTicks = ANI_SPEED;
			if (!suppressNextLanding)
				playLandingSound();
		}
		if (!inAir)
			suppressNextLanding = false;
		if (landingTicks > 0)
			landingTicks--;
		if (hitTicks > 0)
			hitTicks--;
		if (dashCooldownTicks > 0)
			dashCooldownTicks--;
		if (attackGraceTicks > 0 && attackPhase == AttackPhase.NONE)
			attackGraceTicks--;
		if (moving) {
			checkPotionTouched();
			checkSpikesTouched();
			tileY = (int) (hitbox.y / Game.TILES_SIZE);
		}
		if (attackPhase != AttackPhase.NONE || usingUltimate)
			checkAttack();

		if (usingUltimate)
			ultAnimation.update(aniIndex);
		updateAnimationTick();
		setAnimation();
	}

	private void checkSpikesTouched() {
		playing.checkSpikesTouched(this);

	}

	private void checkPotionTouched() {
		playing.checkPotionTouched(hitbox);
	}

	private void checkAttack() {
		if (usingUltimate) {
			UltimateHitDefinition hit = getUltimateHitDefinition(aniIndex);
			if (hit == null || aniIndex != UltAnimation.ULT_IMPACT_FRAME || ultimateHitApplied)
				return;
			playing.checkAllEnemiesHit(attackBox, hit.damage * ULT_DAMAGE_MULTIPLIER,
				(int) UltAnimation.KNOCKBACK, flipW,
				attackHitTargets, hit.heavy);
			playing.checkObjectHit(attackBox);
			ultimateHitApplied = true;
			SoundManager.stopPlayerSound(PlayerSound.SPECIAL_CHARGE);
			SoundManager.playerSound(PlayerSound.ULTIMATE);
			ultAnimation.onImpact(attackBox.x + attackBox.width / 2f, attackBox.y + attackBox.height / 2f);
			return;
		}
		if (attackPhase == AttackPhase.NONE) {
			int hitFrame = getAttackHitFrame(aniIndex);
			if (hitFrame < 0 || attackCheckedFrame == hitFrame)
				return;
			attackCheckedFrame = hitFrame;
			if (playing.checkEnemyHit(attackBox)) {
				addUltimateCharge(ULTIMATE_HIT_CHARGE);
				applyAttackRecoil();
			}
			playing.checkObjectHit(attackBox);
			return;
		}

		AttackDefinition attack = getCurrentAttackDefinition();
		int attackFrame = aniIndex - attack.startFrame;
		if (attackFrame < attack.hitActiveStart || attackFrame > attack.hitActiveEnd)
			return;
		if (playing.checkEnemyHit(attackBox, attack.damage, attack.knockback, flipW, attackHitTargets,
				attackPhase == AttackPhase.VERTICAL)) {
			addUltimateCharge(ULTIMATE_HIT_CHARGE);
			SoundManager.playerSound(PlayerSound.SLASH_HIT);
			applyAttackRecoil();
		}
		playing.checkObjectHit(attackBox);
	}

	/** Pushes the player away from an attack that was confirmed to hit an enemy. */
	public void applyRecoil(int amount, int direction) {
		if (amount == 0 || lvlData == null)
			return;
		float dx = amount * Game.SCALE * direction;
		if (CanMoveHere(hitbox.x + dx, hitbox.y, hitbox.width, hitbox.height, lvlData))
			hitbox.x += dx;
		else
			hitbox.x = GetEntityXPosNextToWall(hitbox, dx);
	}

	/** Cancels attack lunge movement on hit, then pushes the player backward. */
	private void applyAttackRecoil() {
		attackLungeRemaining = 0;
		if (lastAttackLungeStep != 0)
			hitbox.x = attackMovementStartX;
		applyRecoil(ATTACK_RECOIL, -flipW);
	}

	private void updateAttackBox() {
		if (attackPhase != AttackPhase.NONE) {
			AttackDefinition attack = getCurrentAttackDefinition();
			attackBox.width = attack.hitboxWidth * Game.SCALE;
			attackBox.height = attack.hitboxHeight * Game.SCALE;
			attackBox.x = flipW > 0
					? hitbox.x + hitbox.width + attack.hitboxOffsetX * Game.SCALE
					: hitbox.x - attackBox.width - attack.hitboxOffsetX * Game.SCALE;
			attackBox.y = hitbox.y + attack.hitboxOffsetY * Game.SCALE;
			return;
		}
		if (usingUltimate) {
			UltimateHitDefinition hit = getUltimateHitDefinition(aniIndex);
			AnimationDefinition animation = animationDefinitions[ULTIMATE];
			attackBox.width = (hit == null ? animation.frameWidth : hit.hitboxWidth) * Game.SCALE;
			attackBox.height = (hit == null ? animation.frameHeight : hit.hitboxHeight) * Game.SCALE;
			float offsetX = (hit == null ? 0 : hit.hitboxOffsetX) * Game.SCALE;
			attackBox.x = flipW > 0 ? hitbox.x + hitbox.width + offsetX
					: hitbox.x - attackBox.width - offsetX;
			float offsetY = (hit == null ? 0 : hit.hitboxOffsetY) * Game.SCALE;
			attackBox.y = hitbox.y + hitbox.height + PLAYER_SPRITE_OFFSET_Y * Game.SCALE
					- attackBox.height + offsetY;
			return;
		}
		if (dashing) {
			// Follow the dash direction rather than the held keys.
			if (dashDir > 0)
				attackBox.x = hitbox.x + hitbox.width + (int) (Game.SCALE * 10);
			else
				attackBox.x = hitbox.x - hitbox.width - (int) (Game.SCALE * 10);
		} else if (right)
			attackBox.x = hitbox.x + hitbox.width + (int) (Game.SCALE * 10);
		else if (left)
			attackBox.x = hitbox.x - hitbox.width - (int) (Game.SCALE * 10);

		attackBox.y = hitbox.y + (Game.SCALE * 10);
	}

	private void updateHealthBar() {
		healthWidth = (int) ((currentHealth / (float) maxHealth) * healthBarWidth);
	}

	public void render(Graphics g, int lvlOffset) {
		ultAnimation.setAnchor(hitbox.x + hitbox.width / 2f, hitbox.y + hitbox.height / 2f, lvlOffset);
		AnimationDefinition animation = animationDefinitions[state];
		int frameWidth = (int) (animation.frameWidth * Game.SCALE);
		int frameHeight = (int) (animation.frameHeight * Game.SCALE);
		int groundY = (int) (hitbox.y + hitbox.height + PLAYER_SPRITE_OFFSET_Y * Game.SCALE);
		int drawX;
		if (animation.leftAnchored) {
			drawX = (int) hitbox.x - lvlOffset;
			if (flipW == -1)
				drawX += frameWidth;
		} else {
			int anchorX = (int) (hitbox.x + hitbox.width / 2f) - lvlOffset;
			int drawOffsetX = (int) (animation.drawOffsetX * Game.SCALE);
			drawX = flipW == -1
					? anchorX + frameWidth / 2 - drawOffsetX
					: anchorX - frameWidth / 2 + drawOffsetX;
		}
		int drawY = groundY - frameHeight;
		if (state == ULTIMATE && !femaleSheet)
			drawY += (int) (4 * Game.SCALE);
		Graphics2D graphics = (Graphics2D) g.create();
		ultAnimation.renderBelowPlayer(graphics, Game.GAME_WIDTH, Game.GAME_HEIGHT);
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
				RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
		int frameIndex = Math.min(aniIndex, animations[state].length - 1);
		graphics.drawImage(animations[state][frameIndex], drawX, drawY, frameWidth * flipW, frameHeight, null);
		if (flashTimer > 0)
			graphics.drawImage(whiteAnimations[state][frameIndex], drawX, drawY, frameWidth * flipW, frameHeight, null);
		ultAnimation.renderAbovePlayer(graphics, Game.GAME_WIDTH, Game.GAME_HEIGHT);
		graphics.dispose();
//		drawHitbox(g, lvlOffset);
//		drawAttackBox(g, lvlOffset);
	}

	public int getPoseFrameCount(int pose) {
		if (pose < 0 || pose >= animations.length)
			throw new IllegalArgumentException("Invalid player pose: " + pose);
		return animations[pose].length;
	}

	public BufferedImage getPoseFrame(int pose, int frame) {
		if (pose < 0 || pose >= animations.length)
			throw new IllegalArgumentException("Invalid player pose: " + pose);
		if (frame < 0 || frame >= animations[pose].length)
			throw new IllegalArgumentException("Invalid frame " + frame + " for player pose " + pose);
		return animations[pose][frame];
	}

	public void renderPose(Graphics g, int pose, int frame, float centerX, float floorY, boolean faceRight) {
		BufferedImage image = getPoseFrame(pose, frame);
		AnimationDefinition animation = animationDefinitions[pose];
		int width = Math.round(animation.frameWidth * Game.SCALE);
		int height = Math.round(animation.frameHeight * Game.SCALE);
		int x = Math.round(centerX) - width / 2;
		if (!faceRight)
			x += width;
		int y = Math.round(floorY + PLAYER_SPRITE_OFFSET_Y * Game.SCALE) - height;
		g.drawImage(image, x, y, faceRight ? width : -width, height, null);
	}

	public void renderUI(Graphics g) {
		drawUI(g);
	}

	private void drawUI(Graphics g) {
		g.drawImage(statusBarImg, statusBarX, statusBarY, statusBarWidth, statusBarHeight, null);
		g.setColor(Color.red);
		g.fillRect(healthBarXStart + statusBarX, healthBarYStart + statusBarY, healthWidth, healthBarHeight);
		g.setColor(Color.YELLOW);
		g.fillRect(powerBarXStart + statusBarX, powerBarYStart + statusBarY, powerWidth, powerBarHeight);
	}

	private void updateAnimationTick() {
		aniTick++;
		int speed = attackPhase != AttackPhase.NONE ? getCurrentAttackDefinition().frameDuration
				: getAnimationSpeed(state);
		if (usingUltimate && ultAnimation.shouldHoldFrame())
			return;
		if (aniTick >= speed) {
			aniTick = 0;
			if (attackPhase != AttackPhase.NONE) {
				aniIndex++;
				AttackDefinition attack = getCurrentAttackDefinition();
				if (attackPhase == AttackPhase.HORIZONTAL && attackQueued
						&& aniIndex > attack.hitActiveEnd) {
					beginAttackPhase(AttackPhase.VERTICAL);
					return;
				}
				if (aniIndex > attack.endFrame)
					finishAttackPhase();
				return;
			}
			AnimationDefinition animation = animationDefinitions[state];
			if (animation.holdFinalFrame) {
				aniIndex = Math.min(aniIndex + 1, animation.frameCount - 1);
				return;
			}
			aniIndex++;
			if (animation.looping && aniIndex > animation.loopEndFrame) {
				aniIndex = animation.loopStartFrame;
			} else if (!animation.looping && aniIndex >= animation.frameCount) {
				aniIndex = animation.frameCount - 1;
				attacking = false;
				attackCheckedFrame = -1;
				// Dash now ends by distance (see updateDash), not by animation length.
				if (state == ULTIMATE) {
					usingUltimate = false;
					ultAnimation.finish();
				}
			}
		}
	}

	private void setAnimation() {
		int startAni = state;

		if (victory)
			state = VICTORY;
		else if (dashing)
			state = DASH;
		else if (usingUltimate)
			state = ULTIMATE;
		else if (blocking)
			state = BLOCK;
		else if (attacking)
			state = ATTACK;
		else if (hitTicks > 0)
			state = HIT;
		else if (landingTicks > ANI_SPEED / 2)
			state = GROUND;
		else if (landingTicks > 0)
			state = LANDING;
		else if (inAir && jumpsUsed >= 2 && airSpeed < 0)
			state = DOUBLE_JUMP;
		else if (inAir && airSpeed < 0)
			state = JUMP;
		else if (inAir)
			state = FALLING;
		else if (moving && running)
			state = RUNNING;
		else if (moving)
			state = WALKING;
		else
			state = IDLE;
		if (startAni != state)
			resetAniTick();
	}

	private void resetAniTick() {
		aniTick = 0;
		aniIndex = animationDefinitions[state].initialFrame;
		if (state == ATTACK)
			attackCheckedFrame = -1;
	}

	private void beginAttackPhase(AttackPhase phase) {
		// A swing that follows another one (queued, or inside the chain grace time) continues the chain.
		boolean continuingChain = attackPhase != AttackPhase.NONE || attackGraceTicks > 0;
		attackChain = continuingChain ? attackChain + 1 : 0;
		SoundManager.playerSound(switch (attackChain % 4) {
		case 0 -> PlayerSound.ATTACK_1;
		case 1 -> PlayerSound.ATTACK_2;
		case 2 -> PlayerSound.ATTACK_3;
		default -> PlayerSound.ATTACK_4;
		});
		attackPhase = phase;
		attackQueued = false;
		attackGraceTicks = 0;
		attackHitTargets.clear();
		attacking = true;
		attackStartedInAir = inAir;
		attackLungeRemaining = ATTACK_LUNGE_DISTANCE * Game.SCALE;
		if (inAir && (horizontalMomentum == 0 || left != right)) {
			float speed = running ? walkSpeed * 1.7f : walkSpeed;
			horizontalMomentum = getEffectiveHorizontalDirection() * speed;
		}
		if (right)
			flipW = 1;
		else if (left)
			flipW = -1;
		AttackDefinition attack = getCurrentAttackDefinition();
		aniIndex = attack.startFrame;
		aniTick = 0;
		attackCheckedFrame = -1;
	}

	private void finishAttackPhase() {
		if (attackPhase == AttackPhase.HORIZONTAL && attackQueued) {
			beginAttackPhase(AttackPhase.VERTICAL);
			return;
		}
		if (attackPhase == AttackPhase.VERTICAL && attackQueued) {
			beginAttackPhase(AttackPhase.HORIZONTAL);
			return;
		}
		boolean horizontal = attackPhase == AttackPhase.HORIZONTAL;
		attackPhase = AttackPhase.NONE;
		attackQueued = false;
		attacking = false;
		attackGraceTicks = horizontal ? ATTACK_CHAIN_GRACE_TICKS : 0;
		attackHitTargets.clear();
		attackCheckedFrame = -1;
		attackLungeRemaining = 0;
		attackStartedInAir = false;
		aniIndex = 0;
	}

	private void cancelAttackPhase() {
		attackPhase = AttackPhase.NONE;
		attackQueued = false;
		attacking = false;
		attackGraceTicks = 0;
		attackHitTargets.clear();
		attackCheckedFrame = -1;
		attackLungeRemaining = 0;
		attackStartedInAir = false;
	}

	private AttackDefinition getCurrentAttackDefinition() {
		if (femaleSheet)
			return attackPhase == AttackPhase.VERTICAL ? ATTACK_VERTICAL : ATTACK_HORIZONTAL;
		return attackPhase == AttackPhase.VERTICAL ? MALE_ATTACK_VERTICAL : MALE_ATTACK_HORIZONTAL;
	}

	private boolean canCancelAttack() {
		if (attackPhase == AttackPhase.NONE)
			return true;
		return aniIndex > getCurrentAttackDefinition().hitActiveEnd;
	}

	private void updatePos() {
		moving = false;
		lastAttackLungeStep = 0;
		boolean dialogueMovementLocked = BossUI.isDialogueActive();
		if (usingUltimate) {
			dashing = false;
			dashRemaining = 0;
			horizontalMomentum = 0;
			attackLungeRemaining = 0;
			jumpConsumed = jump;
		}

		// Dash overrides everything: fixed direction, fixed distance, no gravity.
		if (dashing && !dialogueMovementLocked) {
			updateDash();
			return;
		}
		if (dialogueMovementLocked) {
			dashing = false;
			dashRemaining = 0;
			attackLungeRemaining = 0;
			horizontalMomentum = 0;
			jumpConsumed = jump;
		}

		if (!dialogueMovementLocked && jump && !jumpConsumed) {
			jump();
			jumpConsumed = true;
		} else if (!jump)
			jumpConsumed = false;

		boolean attackMovementLocked = dialogueMovementLocked
				|| (LOCK_MOVEMENT_DURING_ATTACK && attackPhase != AttackPhase.NONE)
				|| blocking || usingUltimate;
		int horizontalDirection = getEffectiveHorizontalDirection();
		boolean hasHorizontalInput = horizontalDirection != 0;
		boolean attackLungeActive = !dialogueMovementLocked && attackPhase != AttackPhase.NONE && !attackStartedInAir
				&& attackLungeRemaining > 0;
		if (!inAir && !hasHorizontalInput)
			horizontalMomentum = 0;
		if (!inAir && !hasHorizontalInput && !attackLungeActive)
			return;

		float xSpeed = 0;
		float speed = running ? walkSpeed * 1.7f : walkSpeed;

		if (!attackMovementLocked && horizontalDirection != 0) {
			xSpeed += horizontalDirection * speed;
			horizontalMomentum = horizontalDirection * speed;
			if (left != right)
				flipW = horizontalDirection;
		}
		if (attackPhase != AttackPhase.NONE && inAir)
			xSpeed += horizontalMomentum;
		if (attackLungeActive) {
			float lungeStep = Math.min(ATTACK_LUNGE_SPEED * Game.SCALE, attackLungeRemaining);
			xSpeed += flipW * lungeStep;
			lastAttackLungeStep = flipW * lungeStep;
			attackLungeRemaining -= lungeStep;
		}

		if (!inAir)
			if (!IsEntityOnFloor(hitbox, lvlData) && !isOnCrumblingPlatform())
				inAir = true;

		if (inAir) {
			float platformTop = getCrumblingPlatformLandingY(hitbox.y + hitbox.height + airSpeed);
			if (platformTop >= 0 && airSpeed >= 0) {
				hitbox.y = platformTop - hitbox.height;
				resetInAir();
				updateXPos(xSpeed);
			} else if (CanMoveHere(hitbox.x, hitbox.y + airSpeed, hitbox.width, hitbox.height, lvlData)) {
				hitbox.y += airSpeed;
				airSpeed += GRAVITY;
				updateXPos(xSpeed);
			} else {
				hitbox.y = GetEntityYPosUnderRoofOrAboveFloor(hitbox, airSpeed);
				if (airSpeed > 0)
					resetInAir();
				else
					airSpeed = fallSpeedAfterCollision;
				updateXPos(xSpeed);
			}

		} else
			updateXPos(xSpeed);
		moving = !usingUltimate && !dialogueMovementLocked && hasHorizontalInput;
	}

	private int getEffectiveHorizontalDirection() {
		if (left != right)
			return left ? -1 : 1;
		return running ? flipW : 0;
	}

	private boolean isOnCrumblingPlatform() {
		return getCrumblingPlatformLandingY(hitbox.y + hitbox.height + 1) >= 0;
	}

	private float getCrumblingPlatformLandingY(float nextFeetY) {
		if (playing.getObjectManager() == null)
			return -1;
		float currentFeetY = hitbox.y + hitbox.height;
		for (objects.Trap trap : playing.getObjectManager().getTraps()) {
			if (!(trap instanceof objects.CrumblingPlatformTrap))
				continue;
			objects.CrumblingPlatformTrap platform = (objects.CrumblingPlatformTrap) trap;
			if (!platform.isPlatformSolid())
				continue;
			boolean horizontalOverlap = hitbox.x < platform.getPlatformRight()
					&& hitbox.x + hitbox.width > platform.getPlatformLeft();
			float platformTop = platform.getPlatformTop();
			if (horizontalOverlap && currentFeetY <= platformTop + 2 && nextFeetY >= platformTop)
				return platformTop;
		}
		return -1;
	}

	private void updateDash() {
		float step = Math.min(dashSpeed, dashRemaining);
		float xSpeed = step * dashDir;

		if (CanMoveHere(hitbox.x + xSpeed, hitbox.y, hitbox.width, hitbox.height, lvlData)) {
			hitbox.x += xSpeed;
			dashRemaining -= step;
		} else {
			// Hit a wall: snap next to it and end the dash early.
			hitbox.x = GetEntityXPosNextToWall(hitbox, xSpeed);
			dashRemaining = 0;
		}

		airSpeed = 0; // no gravity while dashing
		moving = true;

		if (dashRemaining <= 0)
			endDash();
	}

	private void endDash() {
		dashing = false;
		dashRemaining = 0;
		dashCooldownTicks = DASH_COOLDOWN;
		airSpeed = 0;

		// If the dash carried us off a ledge, start falling.
		if (!IsEntityOnFloor(hitbox, lvlData))
			inAir = true;
	}

	private void jump() {
		if (jumpsUsed >= 2)
			return;
		SoundManager.playerSound(jumpsUsed == 0 ? PlayerSound.JUMP : PlayerSound.DOUBLE_JUMP);
		inAir = true;
		airSpeed = jumpSpeed;
		jumpsUsed++;
	}

	public void bounceFromTrap() {
		if (inAir && airSpeed < 0)
			return;
		SoundManager.play(SoundManager.Effect.BOUNCE);
		inAir = true;
		airSpeed = jumpSpeed * 1.5f;
		jumpsUsed = 0;
	}

	private void resetInAir() {
		landingImpactSpeed = airSpeed;
		inAir = false;
		airSpeed = 0;
		jumpsUsed = 0;
		airDashUsed = false;
	}

	private void updateXPos(float xSpeed) {
		if (CanMoveHere(hitbox.x + xSpeed, hitbox.y, hitbox.width, hitbox.height, lvlData))
			hitbox.x += xSpeed;
		else
			hitbox.x = GetEntityXPosNextToWall(hitbox, xSpeed);
	}

	public void changeHealth(int value) {
		if (dashing && value < 0)
			return;
		if (blocking && value < 0) {
			onGuardHit(false); // damage from a source that is not an enemy swing (e.g. Magellan) is blocked
			return;
		}
		if (value < 0 && currentHealth + value > 0)
			SoundManager.playerSound(PlayerSound.HURT); // a lethal hit plays the death sound instead
		if (value > 0 && currentHealth < maxHealth)
			SoundManager.playerSound(PlayerSound.HEAL);
		if (value < 0) {
			setFlashTimer(playing.getHitEffects().flashSeconds());
			playing.getHitEffects().trigger(false);
		}
		currentHealth += value;
		if (value < 0)
			hitTicks = ANI_SPEED * 2;

		if (currentHealth <= 0)
			currentHealth = 0;
		else if (currentHealth >= maxHealth)
			currentHealth = maxHealth;
	}

	public void kill() {
		if (!blocking)
			currentHealth = 0;
	}

	public boolean isBlocking() {
		return blocking;
	}

	/**
	 * An attack ran into the player's guard. {@code parried} is true when the player was facing the attacker
	 * (the enemy is stunned or the projectile is sent back), false when the damage was simply blocked.
	 */
	public void onGuardHit(boolean parried) {
		SoundManager.playerSound(parried ? PlayerSound.PARRY : PlayerSound.BLOCK);
	}

	private void playLandingSound() {
		if (landingImpactSpeed >= HARD_LANDING_SPEED)
			SoundManager.playerSound(PlayerSound.LAND_HARD);
		else if (landingImpactSpeed >= SOFT_LANDING_SPEED)
			SoundManager.playerSound(PlayerSound.LAND_SOFT);
	}

	public boolean isFacingSource(float sourceX) {
		float playerCenterX = hitbox.x + hitbox.width / 2;
		return flipW > 0 ? sourceX >= playerCenterX : sourceX <= playerCenterX;
	}

	public void changePower(int value) {
		addUltimateCharge(value);
	}

	private void addUltimateCharge(int amount) {
		if (amount > 0)
			ultimateCharge = Math.min(ULTIMATE_MAX_CHARGE, ultimateCharge + amount);
	}

	private void updatePowerBar() {
		powerWidth = (int) ((ultimateCharge / (float) ULTIMATE_MAX_CHARGE) * powerBarWidth);
	}

	private void loadAnimations() {
		boolean splitMaleSheet = LoadSave.MALE_PLAYER_ATLAS.equals(spriteSheet);
		femaleSheet = LoadSave.FEMALE_PLAYER_ATLAS.equals(spriteSheet);
		animationDefinitions = splitMaleSheet ? createMaleAnimationDefinitions()
				: femaleSheet ? createFemaleAnimationDefinitions() : createLegacyAnimationDefinitions();
		animations = new BufferedImage[animationDefinitions.length][];
		whiteAnimations = new BufferedImage[animationDefinitions.length][];
		for (int state = 0; state < animationDefinitions.length; state++) {
			AnimationDefinition animation = animationDefinitions[state];
			BufferedImage sheet = LoadSave.GetSpriteAtlas(animation.sheet);
			validateSheet(animation, sheet);
			animations[state] = new BufferedImage[animation.frameCount];
			whiteAnimations[state] = new BufferedImage[animation.frameCount];
			for (int frame = 0; frame < animation.frameCount; frame++) {
				int sourceCell = animation.sourceStartCell + frame;
				int sourceX = animation.sourceColumns > 0 ? (sourceCell % animation.sourceColumns) * animation.frameWidth
						: frame * animation.frameWidth;
				int sourceY = animation.sourceColumns > 0 ? (sourceCell / animation.sourceColumns) * animation.frameHeight
						: animation.row * animation.frameHeight;
				animations[state][frame] = sheet.getSubimage(sourceX, sourceY, animation.frameWidth, animation.frameHeight);
			}
			for (int frame = 0; frame < animation.frameCount; frame++)
				whiteAnimations[state][frame] = HitEffects.whiteSilhouette(animations[state][frame]);
		}

		statusBarImg = LoadSave.GetSpriteAtlas(LoadSave.STATUS_BAR);
	}

	private AnimationDefinition[] createMaleAnimationDefinitions() {
		String main = LoadSave.MALE_PLAYER_ATLAS;
		String continuation = LoadSave.MALE_PLAYER_CONTINUATION_ATLAS;
		String ultimate = LoadSave.MALE_LAPULAPU_ULTIMATE_ATLAS;
		return new AnimationDefinition[] {
			new AnimationDefinition(main, 64, 64, 0, 9, 17, true, false),
			new AnimationDefinition(main, 64, 64, 1, 9, 17, true, false),
			new AnimationDefinition(continuation, 96, 64, 1, 9, continuationFrameTicks(RUNNING_FRAME_SECONDS),
					continuationFrameTicks(RUNNING_FRAME_SECONDS), 0, 1, 2, 8, true, false),
			new AnimationDefinition(continuation, 96, 64, 0, 13,
					continuationFrameTicks(ATTACK_HORIZONTAL_FRAME_SECONDS), false, false),
			new AnimationDefinition(main, 64, 64, 2, 5, 20, false, true),
			new AnimationDefinition(main, 64, 64, 3, 5, 20, false, false),
			new AnimationDefinition(main, 64, 64, 4, 9, 12, false, false),
			new AnimationDefinition(main, 64, 64, 5, 5, 20, false, false),
			new AnimationDefinition(main, 64, 64, 6, 9, 14, false, false),
			new AnimationDefinition(main, 64, 64, 7, 5, 20, true, false),
			new AnimationDefinition(main, 64, 64, 8, 5, 20, false, false),
			new AnimationDefinition(main, 64, 64, 9, 9, 18, false, true),
			new AnimationDefinition(main, 64, 64, 10, 9, 18, false, true),
			new AnimationDefinition(continuation, 96, 64, 2, 5, continuationFrameTicks(DASH_FRAME_SECONDS), false, true),
			new AnimationDefinition(ultimate, 96, 96, 1, 5, 16,
					continuationFrameTicks(ULTIMATE_FRAME_SECONDS), false, false, false, 23)
		};
	}

	private AnimationDefinition[] createLegacyAnimationDefinitions() {
		int[] frameCounts = { 6, 8, 7, 6, 4, 4, 6, 4, 6, 3, 4, 8, 6, 5, 8 };
		AnimationDefinition[] definitions = new AnimationDefinition[15];
		for (int state = 0; state < definitions.length; state++)
			definitions[state] = new AnimationDefinition(spriteSheet, 64, 64, state,
					frameCounts[state], ANI_SPEED, false, state == BLOCK || state == DASH);
		return definitions;
	}

	private AnimationDefinition[] createFemaleAnimationDefinitions() {
		String main = LoadSave.FEMALE_LAPULAPU_ATLAS;
		String attack = LoadSave.FEMALE_LAPULAPU_ATTACK_ATLAS;
		String ultimate = LoadSave.FEMALE_LAPULAPU_ULTIMATE_ATLAS;
		return new AnimationDefinition[] {
			new AnimationDefinition(main, 64, 64, 0, 8, 8, 30, true, false, false, 7),
			new AnimationDefinition(main, 64, 64, 8, 8, 8, 20, true, false, false, 7),
			new AnimationDefinition(main, 64, 64, 16, 8, 8, 14, true, false, false, 7),
			new AnimationDefinition(attack, 96, 64, 1, 5, 16, 11, false, false, false, 21.5f),
			new AnimationDefinition(main, 64, 64, 40, 8, 8, 20, false, true, false, 7),
			new AnimationDefinition(main, 64, 64, 48, 8, 8, 12, false, false, false, 7),
			new AnimationDefinition(main, 64, 64, 32, 8, 8, 18, false, false, false, 7),
			new AnimationDefinition(main, 64, 64, 0, 8, 20, 20, 3, -1, 3, 7, false, true,
					24, 8, false, 7),
			new AnimationDefinition(main, 64, 64, 24, 8, 8, 20, false, true, false, 7),
			new AnimationDefinition(main, 64, 64, 32, 8, 8, 18, true, false, false, 7),
			new AnimationDefinition(main, 64, 64, 24, 8, 8, 20, false, false, false, 7),
			new AnimationDefinition(main, 64, 64, 56, 8, 8, 24, false, true, false, 7),
			new AnimationDefinition(main, 64, 64, 56, 8, 8, 24, false, true, false, 7),
			// Female dash: row 8 of the new 9-row sheet. Eight ticks per frame
			// keeps the 8-frame animation aligned with the existing dash duration;
			// the final frame is held if the dash has a fractional remainder.
			new AnimationDefinition(main, 64, 64, 64, 8, 8, 8, false, true, false, 7),
			new AnimationDefinition(ultimate, 96, 96, 1, 5, 16, 14, false, false, false, 22)
		};
	}

	private void validateSheet(AnimationDefinition animation, BufferedImage sheet) {
		int requiredWidth;
		int requiredHeight;
		if (animation.sourceColumns > 0) {
			int lastCell = animation.sourceStartCell + animation.frameCount - 1;
			requiredWidth = animation.sourceColumns * animation.frameWidth;
			requiredHeight = (lastCell / animation.sourceColumns + 1) * animation.frameHeight;
		} else {
			requiredWidth = animation.frameWidth * animation.frameCount;
			requiredHeight = animation.frameHeight * (animation.row + 1);
		}
		if (sheet.getWidth() < requiredWidth || sheet.getHeight() < requiredHeight)
			throw new IllegalStateException("Sprite sheet '" + animation.sheet + "' is too small for player animation row "
					+ animation.row + ". Expected at least " + requiredWidth + "x" + requiredHeight + ".");
	}

	private int getAnimationFrameCount(int state) {
		return animationDefinitions[state].frameCount;
	}

	private int getAnimationSpeed(int state) {
		AnimationDefinition animation = animationDefinitions[state];
		return animation.hasIntro() && aniIndex <= animation.introEndFrame
				? animation.introFrameDelay : animation.frameDelay;
	}

	private int getAttackHitFrame(int frame) {
		return -1;
	}

	private UltimateHitDefinition getUltimateHitDefinition(int frame) {
		for (UltimateHitDefinition hit : ULTIMATE_HITS)
			if (hit.frame == frame)
				return hit;
		return null;
	}

	private static class AnimationDefinition {
		private final String sheet;
		private final int frameWidth, frameHeight, row, frameCount;
		private final int sourceStartCell, sourceColumns;
		private final int introFrameDelay, frameDelay, initialFrame, introEndFrame;
		private final int loopStartFrame, loopEndFrame;
		private final boolean looping, holdFinalFrame;
		private final boolean leftAnchored;
		private final float drawOffsetX;

		private AnimationDefinition(String sheet, int frameWidth, int frameHeight, int row, int frameCount,
				int frameDelay, boolean looping, boolean holdFinalFrame) {
			this(sheet, frameWidth, frameHeight, row, frameCount, frameDelay, frameDelay, looping ? RUN_START_FRAME : 0,
					-1, looping ? RUN_START_FRAME : 0, looping ? frameCount - 1 : -1, looping, holdFinalFrame,
					0, 0, false, 0);
		}

		private AnimationDefinition(String sheet, int frameWidth, int frameHeight, int sourceStartCell,
				int sourceColumns, int frameCount, int frameDelay, boolean looping, boolean holdFinalFrame,
				boolean leftAnchored) {
			this(sheet, frameWidth, frameHeight, sourceStartCell, sourceColumns, frameCount, frameDelay, looping,
					holdFinalFrame, leftAnchored, 0);
		}

		private AnimationDefinition(String sheet, int frameWidth, int frameHeight, int sourceStartCell,
				int sourceColumns, int frameCount, int frameDelay, boolean looping, boolean holdFinalFrame,
				boolean leftAnchored, float drawOffsetX) {
			this(sheet, frameWidth, frameHeight, 0, frameCount, frameDelay, frameDelay, 0, -1,
					looping ? RUN_START_FRAME : 0, looping ? frameCount - 1 : -1, looping, holdFinalFrame,
					sourceStartCell, sourceColumns, leftAnchored, drawOffsetX);
		}

		private AnimationDefinition(String sheet, int frameWidth, int frameHeight, int row, int frameCount,
				int introFrameDelay, int frameDelay, int initialFrame, int introEndFrame, int loopStartFrame,
				int loopEndFrame, boolean looping, boolean holdFinalFrame) {
			this(sheet, frameWidth, frameHeight, row, frameCount, introFrameDelay, frameDelay, initialFrame,
					introEndFrame, loopStartFrame, loopEndFrame, looping, holdFinalFrame, 0, 0, false, 0);
		}

		private AnimationDefinition(String sheet, int frameWidth, int frameHeight, int row, int frameCount,
				int introFrameDelay, int frameDelay, int initialFrame, int introEndFrame, int loopStartFrame,
				int loopEndFrame, boolean looping, boolean holdFinalFrame, int sourceStartCell, int sourceColumns,
				boolean leftAnchored, float drawOffsetX) {
			this.sheet = sheet;
			this.frameWidth = frameWidth;
			this.frameHeight = frameHeight;
			this.row = row;
			this.frameCount = frameCount;
			this.sourceStartCell = sourceStartCell;
			this.sourceColumns = sourceColumns;
			this.introFrameDelay = introFrameDelay;
			this.frameDelay = frameDelay;
			this.initialFrame = initialFrame;
			this.introEndFrame = introEndFrame;
			this.loopStartFrame = loopStartFrame;
			this.loopEndFrame = loopEndFrame;
			this.looping = looping;
			this.holdFinalFrame = holdFinalFrame;
			this.leftAnchored = leftAnchored;
			this.drawOffsetX = drawOffsetX;
		}

		private boolean hasIntro() {
			return introEndFrame >= initialFrame;
		}
	}

	private enum AttackPhase {
		NONE,
		HORIZONTAL,
		VERTICAL
	}

	// This changes the hero without creating a second Player class.
	public void setSpriteSheet(String spriteSheet) {
		this.spriteSheet = spriteSheet;
		loadAnimations();
		SoundManager.setFemalePlayer(femaleSheet);
		state = IDLE;
		aniTick = 0;
		aniIndex = 0;
	}

	public void loadLvlData(int[][] lvlData) {
		this.lvlData = lvlData;
		if (!IsEntityOnFloor(hitbox, lvlData)) {
			inAir = true;
			suppressNextLanding = true;
		}
	}

	public void resetDirBooleans() {
		left = false;
		right = false;
		running = false;
		blocking = false;
	}

	public void setAttacking(boolean attacking) {
		if (!attacking || usingUltimate)
			return;
		if (attackPhase == AttackPhase.HORIZONTAL) {
			if (aniIndex >= getCurrentAttackDefinition().hitActiveEnd)
				attackQueued = true;
			return;
		}
		if (attackPhase == AttackPhase.VERTICAL) {
			if (aniIndex >= getCurrentAttackDefinition().endFrame - 1)
				attackQueued = true;
			return;
		}
		beginAttackPhase(attackGraceTicks > 0 ? AttackPhase.VERTICAL : AttackPhase.HORIZONTAL);
	}

	public void setBlocking(boolean blocking) {
		if (usingUltimate && blocking)
			return;
		if (blocking && !canCancelAttack())
			return;
		if (blocking)
			cancelAttackPhase();
		if (blocking && !this.blocking)
			SoundManager.playerSound(PlayerSound.BLOCK);
		this.blocking = blocking;
	}

	public void setRunning(boolean running) {
		this.running = running;
	}

	// Call this once per key press. The direction is locked to where the
	// player is facing when the dash starts, no matter what keys are held.
	public void setDash(boolean dash) {
		if (!dash || usingUltimate || dashing || dashCooldownTicks > 0 || !canCancelAttack())
			return;
		if (inAir && airDashUsed)
			return;

		dashing = true;
		SoundManager.playerSound(PlayerSound.DASH);
		dashDir = flipW;
		dashRemaining = dashDistance;
		if (inAir)
			airDashUsed = true;
		cancelAttackPhase();
		attackCheckedFrame = -1;
		aniTick = 0;
		aniIndex = 0;
	}

	public void setUltimate(boolean ultimate) {
		if (ultimate && !usingUltimate && ultimateCharge >= ULTIMATE_MAX_CHARGE) {
			if (femaleSheet) {
				cancelAttackPhase();
			} else {
				cancelAttackPhase();
				blocking = false;
				dashing = false;
				horizontalMomentum = 0;
			}
			usingUltimate = true;
			ultimateCharge = 0;
			SoundManager.playerSound(PlayerSound.SPECIAL_CHARGE);
			ultimateHitApplied = false;
			attackHitTargets.clear();
			ultAnimation.start(flipW > 0);
			aniTick = 0;
			aniIndex = 0;
		}
	}

	public void updateUltimateEffect(float dt) {
		ultAnimation.updateTimers(dt);
	}

	public boolean isUltimateWorldFrozen() {
		return ultAnimation.isWorldFrozen();
	}

	public boolean isUltimateEffectActive() {
		return usingUltimate || ultAnimation.isActive();
	}

	public BufferedImage applyUltimateImpactFrame(BufferedImage scene) {
		return ultAnimation.applyImpactFrame(scene);
	}

	public void setVictory(boolean victory) {
		if (victory && !this.victory)
			SoundManager.playerSound(PlayerSound.VICTORY);
		this.victory = victory;
	}

	public boolean isLeft() {
		return left;
	}

	public void setLeft(boolean left) {
		this.left = left;
	}

	public boolean isRight() {
		return right;
	}

	public void setRight(boolean right) {
		this.right = right;
	}

	public void setJump(boolean jump) {
		if (usingUltimate && jump)
			return;
		if (jump && !canCancelAttack())
			return;
		if (jump)
			cancelAttackPhase();
		this.jump = jump;
	}

	public void resetAll() {
		SoundManager.stopPlayerSound(PlayerSound.SPECIAL_CHARGE);
		attackChain = 0;
		resetDirBooleans();
		inAir = false;
		attacking = false;
		attackPhase = AttackPhase.NONE;
		attackQueued = false;
		attackGraceTicks = 0;
		attackHitTargets.clear();
		attackCheckedFrame = -1;
		blocking = false;
		dashing = false;
		dashRemaining = 0;
		dashCooldownTicks = 0;
		airDashUsed = false;
		usingUltimate = false;
		ultimateHitApplied = false;
		ultimateCharge = 0;
		ultAnimation.reset();
		victory = false;
		moving = false;
		jumpsUsed = 0;
		landingTicks = 0;
		hitTicks = 0;
		state = IDLE;
		currentHealth = maxHealth;

		hitbox.x = x;
		hitbox.y = y;

		if (!IsEntityOnFloor(hitbox, lvlData)) {
			inAir = true;
			suppressNextLanding = true;
		}
	}

	public int getTileY() {
		return tileY;
	}

}
