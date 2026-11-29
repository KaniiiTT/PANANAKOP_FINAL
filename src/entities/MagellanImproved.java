package entities;

import static utilz.Constants.Directions.LEFT;
import static utilz.Constants.Directions.RIGHT;
import static utilz.Constants.EnemyConstants.DEAD;
import static utilz.Constants.EnemyConstants.MAGELLAN_IMPROVED;
import static utilz.HelpMethods.CanMoveHere;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import effects.HitEffects;
import main.Game;
import utilz.LoadSave;

/** The separate two-phase Magellan(improved) boss. The original Magellan is untouched. */
public class MagellanImproved extends Enemy {

	// All gameplay tuning lives here. Durations are update ticks (200 UPS).
	private static final int FLASH_TICKS = 16, TRANSITION_TICKS = 400;
	private static final int ATTACK_COOLDOWN = 180, PHASE2_COOLDOWN = 126;
	private static final int TELEGRAPH_TICKS = 100, RECOVER_TICKS = 70;
	private static final int WALK_SPEED = 1, DASH_SPEED = 8;
	private static final int RAPier_DAMAGE = 35, SLASH_DAMAGE = 30, BULLET_DAMAGE = 25;
	private static final int CANNON_DAMAGE = 45, CANNON_WARNING_TICKS = 200;
	private static final int CANNON_HOLD_TICKS = 2000, BALL_START_INTERVAL = 160, BALL_END_INTERVAL = 80;
	private static final int BALL_FALL_TICKS = 200, ARENA_SAFE_GAP = 100;
	private static final int BODY_WIDTH = 48, BODY_HEIGHT = 90;
	private static final boolean DEBUG_DRAW = false;
	private static final int[][] SWORD_TIP_OFFSETS = { { 74, 36 }, { 78, 34 }, { 82, 32 }, { 86, 30 }, { 90, 28 }, { 94, 26 } };

	private enum BossState { IDLE, CHOOSE_ATTACK, TELEGRAPH, ATTACK, RECOVER }
	private enum Attack { RAPier, SLASH, GUN, BLOCK, DASH, CANNON }
	private final Random random = new Random(17);
	private final AnimationHelper anim = new AnimationHelper();
	private BossState bossState = BossState.IDLE;
	private Attack attack, previousAttack;
	private int phase = 1, stateTicks, cooldown, consecutiveAttackCount;
	private int hitFlashTicks, transitionTicks, deathTicks;
	private boolean transitionStarted, gunSpawned;
	private float lastBallX = Float.NaN;
	private final List<CannonBall> balls = new ArrayList<>();

	public MagellanImproved(float x, float y) {
		super(x, y, BODY_WIDTH, BODY_HEIGHT, MAGELLAN_IMPROVED);
		initHitbox(BODY_WIDTH, BODY_HEIGHT);
		attackBox = new Rectangle2D.Float(x, y, 1, 1);
		anim.load();
		walkDir = LEFT;
	}

	public void update(int[][] levelData, Player player) {
		if (!active) return;
		if (hitFlashTicks > 0) hitFlashTicks--;
		if (cooldown > 0) cooldown--;
		updateBalls(player);
		if (phase == 1 && !transitionStarted && currentHealth <= maxHealth / 2) startTransition();
		if (transitionStarted) { updateTransition(); return; }
		if (state == DEAD) { updateDeath(); return; }
		if (bossState == BossState.IDLE) {
			if (Math.abs(player.getHitbox().x - hitbox.x) > Game.TILES_SIZE * 5) walkToward(player, levelData);
			else if (cooldown == 0) bossState = BossState.CHOOSE_ATTACK;
		}
		if (bossState == BossState.CHOOSE_ATTACK) chooseAttack(player);
		if (bossState == BossState.TELEGRAPH) updateTelegraph(player, levelData);
		if (bossState == BossState.ATTACK) updateAttack(player, levelData);
		if (bossState == BossState.RECOVER) { if (++stateTicks >= RECOVER_TICKS) { bossState = BossState.IDLE; cooldown = phase == 2 ? PHASE2_COOLDOWN : ATTACK_COOLDOWN; } }
		anim.tick();
	}

	private void walkToward(Player player, int[][] data) {
		walkDir = player.getHitbox().x >= hitbox.x ? RIGHT : LEFT;
		float dx = walkDir == RIGHT ? WALK_SPEED * Game.SCALE : -WALK_SPEED * Game.SCALE;
		if (CanMoveHere(hitbox.x + dx, hitbox.y, hitbox.width, hitbox.height, data)) hitbox.x += dx;
		anim.play(phase == 1 ? "walk" : "p2walk", true, 8);
	}

	private void chooseAttack(Player player) {
		walkDir = player.getHitbox().x >= hitbox.x ? RIGHT : LEFT; // turns only here
		Attack[] pool = phase == 1 ? new Attack[] { Attack.RAPier, Attack.SLASH, Attack.GUN, Attack.BLOCK } : new Attack[] { Attack.DASH, Attack.CANNON };
		if (phase == 1 && previousAttack == Attack.GUN) attack = Attack.BLOCK;
		else do attack = pool[random.nextInt(pool.length)]; while (attack == previousAttack && consecutiveAttackCount >= 2);
		if (attack == previousAttack) consecutiveAttackCount++; else consecutiveAttackCount = 1;
		previousAttack = attack; stateTicks = 0; gunSpawned = false;
		bossState = BossState.TELEGRAPH;
		anim.play(animationFor(attack), false, 8);
	}

	private void updateTelegraph(Player player, int[][] data) {
		stateTicks++;
		if (attack == Attack.GUN && stateTicks < TELEGRAPH_TICKS) { anim.play("gun", false, 10); return; }
		if (attack == Attack.CANNON && stateTicks < 45) { anim.play("raise", false, 8); return; }
		if (attack == Attack.DASH && stateTicks < 50) return;
		if (attack == Attack.RAPier && stateTicks < 45) { hitbox.x += walkDir == RIGHT ? -2 * Game.SCALE : 2 * Game.SCALE; return; }
		bossState = BossState.ATTACK; stateTicks = 0;
	}

	private void updateAttack(Player player, int[][] data) {
		stateTicks++;
		if (attack == Attack.RAPier) { if (stateTicks >= 10 && stateTicks <= 35) moveForward(data, 5); if (stateTicks == 20) damagePlayer(player, RAPier_DAMAGE, 70, 35); if (stateTicks >= 55) finishAttack(); }
		else if (attack == Attack.SLASH) { if (stateTicks == 18) damagePlayer(player, SLASH_DAMAGE, 45, 30); if (stateTicks == 42) damagePlayer(player, SLASH_DAMAGE, 45, 30); if (stateTicks >= 75) finishAttack(); }
		else if (attack == Attack.GUN) { if (!gunSpawned && stateTicks == 12) { balls.add(newBall(true, hitbox.x + (walkDir == RIGHT ? hitbox.width : 0), hitbox.y + 35 * Game.SCALE, walkDir, 0)); gunSpawned = true; } if (stateTicks >= 40) finishAttack(); }
		else if (attack == Attack.BLOCK) { if (stateTicks >= 260) finishAttack(); }
		else if (attack == Attack.DASH) { if (stateTicks <= 45) { moveForward(data, DASH_SPEED); if (stateTicks == 20) damagePlayer(player, SLASH_DAMAGE, 70, 35); } if (stateTicks >= 70) finishAttack(); }
		else if (attack == Attack.CANNON) { anim.play("hold", true, 8); if (stateTicks <= CANNON_HOLD_TICKS) { if (stateTicks % currentBallInterval() == 0) spawnCannonBall(data); if (stateTicks % 4 == 0) anim.tick(); } else { anim.play("down", false, 8); finishAttack(); } }
	}

	private void moveForward(int[][] data, float speed) { float dx = (walkDir == RIGHT ? speed : -speed) * Game.SCALE; if (CanMoveHere(hitbox.x + dx, hitbox.y, hitbox.width, hitbox.height, data)) hitbox.x += dx; }
	private int currentBallInterval() { return stateTicks < CANNON_HOLD_TICKS - 600 ? BALL_START_INTERVAL : BALL_END_INTERVAL; }
	private void finishAttack() { bossState = BossState.RECOVER; stateTicks = 0; }
	private void damagePlayer(Player player, int amount, int knockback, int unused) { Rectangle2D.Float box = new Rectangle2D.Float(hitbox.x - 35 * Game.SCALE, hitbox.y, hitbox.width + 70 * Game.SCALE, hitbox.height); if (box.intersects(player.getHitbox())) player.changeHealth(-amount); }

	private void startTransition() { transitionStarted = true; transitionTicks = 0; bossState = BossState.IDLE; anim.play("transition", false, 20); }
	private void updateTransition() { if (++transitionTicks == 180) HitEffects.triggerAttackShake(); if (transitionTicks >= TRANSITION_TICKS) { phase = 2; transitionStarted = false; anim.play("p2idle", true, 8); cooldown = PHASE2_COOLDOWN; } }
	private void updateDeath() { if (++deathTicks >= 8 * 12) active = false; }

	private void spawnCannonBall(int[][] data) { float min = 0, max = Math.max(Game.GAME_WIDTH, data[0].length * Game.TILES_SIZE); float target; int tries = 0; do { target = min + random.nextFloat() * (max - min); } while (!Float.isNaN(lastBallX) && Math.abs(target - lastBallX) < ARENA_SAFE_GAP && ++tries < 20); lastBallX = target; balls.add(newBall(false, target, -64 * Game.SCALE, 0, CANNON_WARNING_TICKS)); }
	private void updateBalls(Player player) { for (int i = balls.size() - 1; i >= 0; i--) { CannonBall b = balls.get(i); b.tick(); if (b.bullet) { Rectangle2D.Float shot = new Rectangle2D.Float(b.x - 4 * Game.SCALE, b.y - 4 * Game.SCALE, 8 * Game.SCALE, 8 * Game.SCALE); if (shot.intersects(player.getHitbox())) { player.changeHealth(-BULLET_DAMAGE); balls.remove(i); continue; } if (b.x < -50 || b.x > Game.GAME_WIDTH + 50) { balls.remove(i); continue; } } if (b.warning && b.ticks <= 0) { b.warning = false; b.falling = true; b.ticks = BALL_FALL_TICKS; } else if (b.falling && b.ticks <= 0) { b.falling = false; b.impact = 8; } else if (b.impact > 0) { if (b.impact <= 6 && b.impact >= 4) { Rectangle2D.Float hit = new Rectangle2D.Float(b.x - 28 * Game.SCALE, Game.GAME_HEIGHT - 80 * Game.SCALE, 56 * Game.SCALE, 50 * Game.SCALE); if (hit.intersects(player.getHitbox())) player.changeHealth(-CANNON_DAMAGE); } b.impact--; if (b.impact == 0) balls.remove(i); } } }

	@Override public void hurt(int amount) { if (!active || transitionStarted || state == DEAD) return; if (attack == Attack.BLOCK && bossState == BossState.ATTACK) return; int threshold = maxHealth / 2; if (phase == 1 && currentHealth - amount < threshold) currentHealth = threshold; else currentHealth = Math.max(0, currentHealth - Math.max(0, amount)); hitFlashTicks = FLASH_TICKS; if (phase == 2 && currentHealth <= 0) { state = DEAD; deathTicks = 0; anim.play("death", false, 12); } }
	public void receiveHit(int amount, int direction) { if (attack == Attack.BLOCK && bossState == BossState.ATTACK && ((walkDir == RIGHT && direction < 0) || (walkDir == LEFT && direction > 0))) { HitEffects.triggerAttackShake(); return; } hurt(amount); }
	@Override public void resetEnemy() { super.resetEnemy(); phase = 1; transitionStarted = false; balls.clear(); previousAttack = null; bossState = BossState.IDLE; anim.play("idle", true, 8); }
	private String animationFor(Attack a) { return switch (a) { case RAPier -> "thrust"; case SLASH -> "slash"; case GUN -> "gun"; case BLOCK -> "block"; case DASH -> "dash"; case CANNON -> "raise"; }; }

	public void draw(Graphics g, int xOffset) { Graphics2D gg = (Graphics2D) g.create(); gg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR); BufferedImage frame = anim.frame(); int w = Math.round(frame.getWidth() * Game.SCALE), h = Math.round(frame.getHeight() * Game.SCALE); int footX = Math.round(hitbox.x + hitbox.width / 2f - xOffset), footY = Math.round(hitbox.y + hitbox.height); int dx = walkDir == RIGHT ? footX - w / 2 : footX + w / 2; gg.drawImage(frame, dx, footY - h, walkDir == RIGHT ? w : -w, h, null); if (phase == 2 && attack == Attack.CANNON && bossState == BossState.ATTACK) { BufferedImage[] flames = SHEETS.get("sword"); int tip = Math.min(SWORD_TIP_OFFSETS.length - 1, anim.index); BufferedImage flame = flames[anim.index % flames.length]; int tx = footX + (walkDir == RIGHT ? SWORD_TIP_OFFSETS[tip][0] : -SWORD_TIP_OFFSETS[tip][0]) * Math.round(Game.SCALE); int ty = Math.round(hitbox.y) + SWORD_TIP_OFFSETS[tip][1] * Math.round(Game.SCALE); gg.drawImage(flame, tx - flame.getWidth() / 2, ty - flame.getHeight(), Math.round(flame.getWidth() * Game.SCALE), Math.round(flame.getHeight() * Game.SCALE), null); if (DEBUG_DRAW) { gg.setColor(java.awt.Color.CYAN); gg.fillOval(tx - 3, ty - 3, 6, 6); } } if (hitFlashTicks > 0) { gg.setColor(new java.awt.Color(255,255,255,120)); gg.fillRect(dx, footY-h, w, h); } for (CannonBall b : balls) b.draw(gg, xOffset); if (DEBUG_DRAW) { gg.setColor(java.awt.Color.YELLOW); gg.drawRect((int)hitbox.x-xOffset,(int)hitbox.y,(int)hitbox.width,(int)hitbox.height); gg.fillOval(footX-2,footY-2,4,4); } gg.dispose(); }

	private CannonBall newBall(boolean bullet, float x, float y, int direction, int timer) { CannonBall b = new CannonBall(); b.bullet = bullet; b.x=x; b.y=y; b.vx = (direction == RIGHT ? 3.5f : -3.5f) * Game.SCALE; b.warning = !bullet; b.falling = !bullet; b.ticks = bullet ? 0 : timer; return b; }
	private class AnimationHelper {
		private BufferedImage[] frames = new BufferedImage[0]; private int index, ticks, duration = 8; private boolean loop;
		void load() { loadSheets(); play("idle", true, 8); }
		void play(String name, boolean repeat, int perFrame) { BufferedImage[] found = SHEETS.get(name); if (found != null && found.length > 0) frames = found; loop = repeat; duration = perFrame; index = Math.min(index, frames.length-1); ticks = 0; }
		void tick() { if (++ticks >= duration) { ticks=0; if (index + 1 < frames.length) index++; else if (loop) index=0; } }
		BufferedImage frame() { return frames[Math.max(0, Math.min(index, frames.length-1))]; }
	}
	private final java.util.Map<String, BufferedImage[]> SHEETS = new java.util.HashMap<>();

	private void loadSheets() {
		Path root = LoadSave.GetProjectRoot().resolve("res").resolve("MAGELLAN(improved)");
		sheet(root, "idle", "magellan_phase1_idle.png", 96, 96, null); sheet(root, "walk", "magellan_phase1_walk.png", 96, 96, null);
		sheet(root, "block", "magellan_phase1_block.png", 128, 96, null); sheet(root, "thrust", "magellan_phase1_rapierThrust.png", 128, 96, null); sheet(root, "slash", "magellan_phase1_slash.png", 128, 96, new int[] {0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16}); sheet(root, "gun", "magellan_phase1_gun.png", 96, 96, null);
		sheet(root, "bullet", "magellan_phase1_gun_bullet.png", 16, 12, null); sheet(root, "transition", "magellan_phase_transition.png", 96, 96, null); sheet(root, "p2idle", "magellan_phase2_idle.png", 96, 96, null); sheet(root, "p2walk", "magellan_phase2_walk.png", 96, 96, null); sheet(root, "death", "magellan_phase2_death.png", 96, 96, null); sheet(root, "dash", "magellan_phase2_dashSlash.png", 128, 128, null);
		sheet(root, "raise", "magellan_phase2_cannonStorm_raise.png", 128, 128, null); sheet(root, "hold", "magellan_phase2_cannonStorm_hold.png", 128, 128, null); sheet(root, "down", "magellan_phase2_cannonStorm_down.png", 128, 128, null); sheet(root, "sword", "magellan_phase2_cannonStorm_swordEffect.png", 16, 32, null); sheet(root, "falling", "magellan_phase2_cannonStorm_cannonBall_falling.png", 32, 64, null); sheet(root, "warning", "magellan_phase2_cannonStorm_cannonBall_Warning.png", 32, 16, null); sheet(root, "impact", "magellan_phase2_cannonStorm_cannonBall_Impact.png", 48, 48, null);
		verifyGrid(root, "magellan_phase1_block.png", 3, 3); verifyGrid(root, "magellan_phase1_rapierThrust.png", 3, 3); verifyGrid(root, "magellan_phase1_slash.png", 5, 4);
	}
	private void sheet(Path root, String key, String filename, int cw, int ch, int[] used) { try { Path p=Files.list(root).filter(Files::isRegularFile).filter(x->x.getFileName().toString().equalsIgnoreCase(filename)).findFirst().orElseThrow(); BufferedImage a=javax.imageio.ImageIO.read(p.toFile()); int cols=a.getWidth()/cw, count=cols*(a.getHeight()/ch); int[] ids=used; if(ids==null){ids=new int[count];for(int i=0;i<count;i++)ids[i]=i;} BufferedImage[] f=new BufferedImage[ids.length];for(int i=0;i<ids.length;i++){int n=ids[i];f[i]=a.getSubimage((n%cols)*cw,(n/cols)*ch,cw,ch);}SHEETS.put(key,f);}catch(IOException e){throw new IllegalStateException("Unable to load improved Magellan asset "+filename,e);} }
	private void verifyGrid(Path root,String filename,int cols,int rows){try{Path p=Files.list(root).filter(x->x.getFileName().toString().equalsIgnoreCase(filename)).findFirst().orElseThrow();BufferedImage a=javax.imageio.ImageIO.read(p.toFile());int cw=a.getWidth()/cols,ch=a.getHeight()/rows,n=0;for(int r=0;r<rows;r++)for(int c=0;c<cols;c++){boolean used=false;for(int y=r*ch;y<(r+1)*ch&&!used;y++)for(int x=c*cw;x<(c+1)*cw;x++)if((a.getRGB(x,y)>>>24)!=0){used=true;break;}if(used)n++;}System.out.println("Magellan(improved) grid "+filename+": "+cw+"x"+ch+", "+n+" non-transparent frames");}catch(IOException e){throw new IllegalStateException(e);}}
	private class CannonBall { float x,y,vx; int ticks,impact; boolean bullet,warning,falling; void tick(){if(bullet){x+=vx;}else if(falling){y+=(Game.GAME_HEIGHT-16*Game.SCALE+64*Game.SCALE-y)/Math.max(1,ticks);ticks--;}} void draw(Graphics2D g,int o){String k=impact>0?"impact":warning?"warning":falling?"falling":bullet?"bullet":null;if(k==null)return;BufferedImage[] fs=SHEETS.get(k);BufferedImage im=fs[Math.min(fs.length-1,Math.max(0,impact>0?7-impact:(ticks/10)%fs.length))];int w=Math.round(im.getWidth()*Game.SCALE),h=Math.round(im.getHeight()*Game.SCALE);int xx=Math.round(x-o),yy=warning?Math.round(Game.GAME_HEIGHT-16*Game.SCALE):Math.round(y);g.drawImage(im,xx-w/2,yy-h,w,h,null);}}
}
