
package gamestates;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Set;

import background.GroundLifeLayer;
import background.ParallaxBackground;
import entities.EnemyManager;
import entities.Enemy;
import entities.MagellanImproved;
import entities.Player;
import levels.LevelManager;
import main.Game;
import objects.ObjectManager;
import ui.BossUI;
import ui.AreaTitleOverlay;
import ui.EndingScene;
import ui.IntroCutscene;
import ui.TutorialGuide;
import effects.HitEffects;
import ui.GameOverOverlay;
import ui.LevelCompletedOverlay;
import ui.PauseOverlay;
import utilz.HelpMethods;
import static utilz.Constants.EnemyConstants.DEAD;
import utilz.SoundManager;

public class Playing extends State implements Statemethods {

    private Player player;
    private LevelManager levelManager;
    private EnemyManager enemyManager;
    private ObjectManager objectManager;

    private ParallaxBackground parallaxBackground;
    private GroundLifeLayer groundLife;
    private PauseOverlay pauseOverlay;
    private GameOverOverlay gameOverOverlay;
    private LevelCompletedOverlay levelCompletedOverlay;
    private BossUI bossUI;
    private final AreaTitleOverlay areaTitle = new AreaTitleOverlay();
    private TutorialGuide tutorialGuide;
    private final HitEffects hitEffects = new HitEffects();
    private final IntroCutscene introCutscene = new IntroCutscene();
    private final EndingScene endingScene = new EndingScene();
    private BufferedImage ultimateScene;

    private boolean paused = false;

    // Camera
    private float xLvlOffset;
    private int maxLvlOffsetX;

    // Lower value = slower camera catch-up.
    private float cameraFollowSpeed = 0.06f;

    private boolean gameOver;
    private static final int BOSS_MUSIC_RANGE_TILES = 8; // same distance as Magellan's introduction
    private static final int BOSS_MUSIC_LEAVE_TILES = 22; // far wider than the entry range: no flicker at the edge
    private Enemy musicBoss; // the boss whose fight the music is currently following
    private boolean lvlCompleted;
    private boolean playerDying;

    // Initializes this object.
    public Playing(Game game) {
        this(game, null);
    }

    // Initializes this object.
    public Playing(Game game, levels.Level testLevel) {
        super(game);
        initClasses(testLevel);
        parallaxBackground = new ParallaxBackground();
        groundLife = new GroundLifeLayer(parallaxBackground.getCycle(), 200.0); // 200 = Game.UPS_SET

        calcLvlOffset();
        loadStartLevel();
        parallaxBackground.setStage(levelManager.getLevelIndex());
        refreshTutorialGuide();
        areaTitle.showLevel(levelManager.getLevelIndex() + 1);
    }

    // Handles the loadNextLevel operation.
    public void loadNextLevel() {
        resetAll();
        game.recordLevelCompletion(levelManager.getLevelIndex() + 1);
        levelManager.loadNextLevel();
        parallaxBackground.setStage(levelManager.getLevelIndex());
        areaTitle.showLevel(levelManager.getLevelIndex() + 1);
        player.setSpawn(levelManager.getCurrentLevel().getPlayerSpawn());
        refreshTutorialGuide();

        calcLvlOffset();
        focusCameraOnPlayer();
    }

    // Handles the startLevel operation.
    public void startLevel(int levelIndex) {
        resetAll();
        levelManager.loadLevel(levelIndex);
        parallaxBackground.setStage(levelManager.getLevelIndex());
        refreshTutorialGuide();
        player.setSpawn(levelManager.getCurrentLevel().getPlayerSpawn());
        calcLvlOffset();
        focusCameraOnPlayer();
        areaTitle.showLevel(levelIndex + 1);
    }

    // Handles the loadStartLevel operation.
    private void loadStartLevel() {
        player.setSpawn(levelManager.getCurrentLevel().getPlayerSpawn());
        enemyManager.loadEnemies(levelManager.getCurrentLevel());
        objectManager.loadObjects(levelManager.getCurrentLevel());
        focusCameraOnPlayer();
    }

    // Performs the calcLvlOffset operation.
    private void calcLvlOffset() {
        maxLvlOffsetX = levelManager.getCurrentLevel().getLvlOffset();
    }

    // Handles the initClasses operation.
    private void initClasses(levels.Level testLevel) {
        levelManager = new LevelManager(game, testLevel);
        enemyManager = new EnemyManager(this);
        objectManager = new ObjectManager(this);

        player = new Player(
                200, 200,
                (int) (64 * Game.SCALE),
                (int) (64 * Game.SCALE),
                this
        );

        player.loadLvlData(levelManager.getCurrentLevel().getLevelData());
        player.setSpawn(levelManager.getCurrentLevel().getPlayerSpawn());

        pauseOverlay = new PauseOverlay(this);
        gameOverOverlay = new GameOverOverlay(this);
        levelCompletedOverlay = new LevelCompletedOverlay(this);
        bossUI = new BossUI();
    }

    @Override
    // Handles the update operation.
    public void update() {
        update(1f / 200f);
    }

    // Handles the update operation.
    public void update(float dt) {
        if (endingScene.isActive()) {
            endingScene.update(dt);
            return;
        }
        if (introCutscene.isActive()) {
            introCutscene.update(dt);
            return;
        }
        SoundManager.musicPaused(paused);
        // Damage numbers own their lifetime; update them every tick, including while
        // gameplay is paused/frozen, so they can never remain on screen indefinitely.
        enemyManager.updateDamageUI(dt);
        hitEffects.update(dt);
        player.updateFlash(dt);
        enemyManager.updateFlash(dt);
        player.updateUltimateEffect(dt);
        if (hitEffects.isFrozen() || player.isUltimateWorldFrozen())
            return;
        if (paused) {
            pauseOverlay.update();

        } else if (lvlCompleted) {
            levelCompletedOverlay.update(dt);

        } else if (gameOver) {
            gameOverOverlay.update();

        } else if (playerDying) {
            player.update();

        } else {
            areaTitle.update(dt);
            parallaxBackground.setStage(levelManager.getLevelIndex()); // no-op unless the stage changed
            parallaxBackground.setFocusY(player.getHitbox().y + player.getHitbox().height / 2f);
            parallaxBackground.update();
            levelManager.update();

            objectManager.update(
                    levelManager.getCurrentLevel().getLevelData(), player
            );

            player.update();
            groundLife.update(levelManager.getCurrentLevel(), player.getHitbox());

            enemyManager.update(
                    levelManager.getCurrentLevel().getLevelData(), player
            );
            if (levelManager.getLevelIndex() == levelManager.getAmountOfLevels() - 1
                    && enemyManager.isMagellanDefeated()) {
                startEndingScene();
                return;
            }

            if (tutorialGuide != null)
                tutorialGuide.update(player.getHitbox().x + player.getHitbox().width / 2f);

            bossUI.update(player, enemyManager.getActiveBossEnemy(player));
            updateMusic(dt);

            checkCloseToBorder();
        }
    }

    // Tells the music system where the player is and whether a boss fight is on.
    private void updateMusic(float dt) {
        if (playerDying || gameOver)
            return; // the death just faded the music out; do not start it again this tick
        float centerX = player.getHitbox().x + player.getHitbox().width / 2f;
        SoundManager.musicWorldUpdate(levelManager.getLevelIndex(), (int) (centerX / Game.TILES_SIZE), dt);

        if (musicBoss == null) {
            musicBoss = enemyManager.findBossNear(player, BOSS_MUSIC_RANGE_TILES * Game.TILES_SIZE);
            if (musicBoss != null)
                SoundManager.musicBossEngaged(musicBoss instanceof MagellanImproved);
        } else if (!musicBoss.isActive() || musicBoss.getState() == DEAD
                || Math.abs(musicBoss.getHitbox().x - player.getHitbox().x) > BOSS_MUSIC_LEAVE_TILES * Game.TILES_SIZE) {
            musicBoss = null;
            SoundManager.musicBossEnded();
        }
    }

    // Smooth horizontal camera follow.
    private void checkCloseToBorder() {

        // Get the player's center in world coordinates.
        float playerCenterX =
                player.getHitbox().x + player.getHitbox().width / 2f;

        // Calculate the ideal camera position.
        float targetOffset =
                playerCenterX - Game.GAME_WIDTH / 2f;

        // Keep the camera inside the level.
        targetOffset = Math.max(
                0,
                Math.min(targetOffset, maxLvlOffsetX)
        );

        // Gradually catch up to the target position.
        xLvlOffset +=
                (targetOffset - xLvlOffset) * cameraFollowSpeed;

        // Snap to the target when extremely close.
        if (Math.abs(targetOffset - xLvlOffset) < 0.5f) {
            xLvlOffset = targetOffset;
        }
    }

    /** Places the camera on the player's spawn immediately when a level starts. */
    private void focusCameraOnPlayer() {
        float playerCenterX = player.getHitbox().x + player.getHitbox().width / 2f;
        float targetOffset = playerCenterX - Game.GAME_WIDTH / 2f;
        xLvlOffset = Math.max(0, Math.min(targetOffset, maxLvlOffsetX));
    }

    @Override
    // Handles the draw operation.
    public void draw(Graphics g) {
        if (endingScene.isActive()) {
            int cameraX = Math.round(xLvlOffset);
            parallaxBackground.draw(g, cameraX, levelManager.getCurrentLevel().getLevelData());
            levelManager.draw(g, cameraX);
            groundLife.draw((Graphics2D) g, cameraX);
            endingScene.draw(g);
            return;
        }
        if (introCutscene.isActive()) {
            int cameraX = Math.round(xLvlOffset);
            parallaxBackground.draw(g, cameraX, levelManager.getCurrentLevel().getLevelData());
            levelManager.draw(g, cameraX);
            groundLife.draw((Graphics2D) g, cameraX);
            introCutscene.draw(g);
            return;
        }

		int cameraX = Math.round(xLvlOffset);
		if (player.isUltimateEffectActive()) {
			BufferedImage scene = renderUltimateScene(cameraX);
			g.drawImage(player.applyUltimateImpactFrame(scene), 0, 0, null);
			player.renderUI(g);
			bossUI.draw(g, enemyManager.getActiveBossEnemy(player));
			return;
		}
		Graphics2D world = (Graphics2D) g.create();
		hitEffects.applyShake(world);

        parallaxBackground.draw(world, cameraX, levelManager.getCurrentLevel().getLevelData());

        levelManager.draw(world, cameraX);
        groundLife.draw(world, cameraX); // grass, ferns and small animals stand on the ground, behind the player
        player.render(world, cameraX);
        enemyManager.draw(world, cameraX);
        objectManager.draw(world, cameraX);
        if (tutorialGuide != null)
            tutorialGuide.drawGates(world, cameraX);
		hitEffects.removeShake(world);
		world.dispose();
		player.renderUI(g);

        bossUI.draw(g, enemyManager.getActiveBossEnemy(player));

        if (!paused && !gameOver && !lvlCompleted)
            areaTitle.draw(g);

        if (paused) {
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRect(0, 0, Game.GAME_WIDTH, Game.GAME_HEIGHT);
            pauseOverlay.draw(g);

        } else if (gameOver) {
            gameOverOverlay.draw(g);

        } else if (lvlCompleted) {
            levelCompletedOverlay.draw(g);
        }

        if (tutorialGuide != null && !paused && !gameOver && !lvlCompleted)
            tutorialGuide.drawPrompt(g, player.getHitbox().x + player.getHitbox().width / 2f);
	}

	// Handles the renderUltimateScene operation.
	private BufferedImage renderUltimateScene(int cameraX) {
		if (ultimateScene == null || ultimateScene.getWidth() != Game.GAME_WIDTH
				|| ultimateScene.getHeight() != Game.GAME_HEIGHT)
			ultimateScene = new BufferedImage(Game.GAME_WIDTH, Game.GAME_HEIGHT, BufferedImage.TYPE_INT_ARGB);
		Graphics2D scene = ultimateScene.createGraphics();
		scene.setComposite(java.awt.AlphaComposite.Clear);
		scene.fillRect(0, 0, ultimateScene.getWidth(), ultimateScene.getHeight());
		scene.setComposite(java.awt.AlphaComposite.SrcOver);
		hitEffects.applyShake(scene);
		parallaxBackground.draw(scene, cameraX, levelManager.getCurrentLevel().getLevelData());
		levelManager.draw(scene, cameraX);
		groundLife.draw(scene, cameraX);
		enemyManager.draw(scene, cameraX);
		objectManager.draw(scene, cameraX);
		player.render(scene, cameraX);
		if (tutorialGuide != null)
			tutorialGuide.drawGates(scene, cameraX);
		hitEffects.removeShake(scene);
		scene.dispose();
		return ultimateScene;
	}

    // Handles the resetAll operation.
    public void resetAll() {
        musicBoss = null;
        SoundManager.musicBossEnded();
        gameOver = false;
        paused = false;
        lvlCompleted = false;
        playerDying = false;

        player.resetAll();
        enemyManager.resetAllEnemies();
        objectManager.resetAllObjects();
        bossUI.reset();
        if (tutorialGuide != null)
            tutorialGuide.reset();
    }

    // Performs the refreshTutorialGuide operation.
    private void refreshTutorialGuide() {
        levels.Level level = levelManager.getCurrentLevel();
        tutorialGuide = levelManager.getLevelIndex() == 0 && TutorialGuide.supports(level)
                ? new TutorialGuide(level, enemyManager) : null;
    }

    // Handles the setGameOver operation.
    public void setGameOver(boolean gameOver) {
        if (gameOver && !this.gameOver)
            SoundManager.musicGameOver();
        this.gameOver = gameOver;
    }

    // Handles the checkObjectHit operation.
    public void checkObjectHit(Rectangle2D.Float attackBox) {
        objectManager.checkObjectHit(attackBox);
    }

    // Handles the checkEnemyHit operation.
    public boolean checkEnemyHit(Rectangle2D.Float attackBox) {
        return enemyManager.checkEnemyHit(attackBox);
    }

    // Handles the checkEnemyHit operation.
    public boolean checkEnemyHit(Rectangle2D.Float attackBox, int damage, int knockback, int direction,
            Set<Enemy> hitTargets) {
        return enemyManager.checkEnemyHit(attackBox, damage, knockback, direction, hitTargets, false);
    }

    // Handles the checkEnemyHit operation.
    public boolean checkEnemyHit(Rectangle2D.Float attackBox, int damage, int knockback, int direction,
            Set<Enemy> hitTargets, boolean heavy) {
        return enemyManager.checkEnemyHit(attackBox, damage, knockback, direction, hitTargets, heavy);
    }

    // Handles the checkAllEnemiesHit operation.
    public boolean checkAllEnemiesHit(Rectangle2D.Float attackBox, int damage, int knockback, int direction,
            Set<Enemy> hitTargets, boolean heavy) {
        return enemyManager.checkAllEnemiesHit(attackBox, damage, knockback, direction, hitTargets, heavy);
    }

    // Returns or checks getHitEffects.
    public HitEffects getHitEffects() {
        return hitEffects;
    }

    // Handles the checkPotionTouched operation.
    public void checkPotionTouched(Rectangle2D.Float hitbox) {
        objectManager.checkObjectTouched(hitbox);
    }

    // Handles the checkSpikesTouched operation.
    public void checkSpikesTouched(Player p) {
        objectManager.checkSpikesTouched(p);
    }

    @Override
    // Performs the mouseClicked operation.
    public void mouseClicked(MouseEvent e) {
        // Attack is started on mousePressed.
    }

    @Override
    // Performs the keyPressed operation.
    public void keyPressed(KeyEvent e) {
        if (endingScene.isActive()) {
            endingScene.keyPressed(e);
            return;
        }
        if (introCutscene.isActive()) {
            introCutscene.keyPressed(e);
            return;
        }
        if (gameOver) {
            gameOverOverlay.keyPressed(e);
        } else {
            switch (e.getKeyCode()) {

            case KeyEvent.VK_A:
                player.setLeft(true);
                break;

            case KeyEvent.VK_D:
                player.setRight(true);
                break;

            case KeyEvent.VK_SPACE:
                player.setJump(true);
                break;

            case KeyEvent.VK_SHIFT:
                player.setRunning(true);
                break;

            case KeyEvent.VK_Q:
                player.setDash(true);
                break;

            case KeyEvent.VK_R:
                player.setUltimate(true);
                break;

            case KeyEvent.VK_V:
                player.setVictory(true);
                break;

            case KeyEvent.VK_ESCAPE:
                paused = !paused;
                if (paused)
                    player.clearBufferedAttacks();
                break;
            }
        }
    }

    @Override
    // Performs the keyReleased operation.
    public void keyReleased(KeyEvent e) {
        if (endingScene.isActive() || introCutscene.isActive())
            return;
        if (!gameOver) {
            switch (e.getKeyCode()) {

            case KeyEvent.VK_A:
                player.setLeft(false);
                break;

            case KeyEvent.VK_D:
                player.setRight(false);
                break;

            case KeyEvent.VK_SPACE:
                player.setJump(false);
                break;

            case KeyEvent.VK_SHIFT:
                player.setRunning(false);
                break;
            }
        }
    }

    // Performs the mouseDragged operation.
    public void mouseDragged(MouseEvent e) {
        if (!gameOver && paused) {
            pauseOverlay.mouseDragged(e);
        }
    }

    @Override
    // Performs the mousePressed operation.
    public void mousePressed(MouseEvent e) {
        if (endingScene.isActive()) {
            endingScene.mousePressed(e);
            return;
        }
        if (introCutscene.isActive()) {
            introCutscene.mousePressed(e);
            return;
        }
        if (!gameOver) {

            if (e.getButton() == MouseEvent.BUTTON1
                    && !paused && !lvlCompleted) {

                player.setAttacking(true);

            } else if (e.getButton() == MouseEvent.BUTTON3
                    && !paused && !lvlCompleted) {

                player.setBlocking(true);

            } else if (paused) {
                pauseOverlay.mousePressed(e);

            } else if (lvlCompleted) {
                levelCompletedOverlay.mousePressed(e);
            }

        } else {
            gameOverOverlay.mousePressed(e);
        }
    }

    @Override
    // Performs the mouseReleased operation.
    public void mouseReleased(MouseEvent e) {
        if (!gameOver) {

            if (e.getButton() == MouseEvent.BUTTON3) {
                player.setBlocking(false);

            } else if (paused) {
                pauseOverlay.mouseReleased(e);

            } else if (lvlCompleted) {
                levelCompletedOverlay.mouseReleased(e);
            }

        } else {
            gameOverOverlay.mouseReleased(e);
        }
    }

    @Override
    // Performs the mouseMoved operation.
    public void mouseMoved(MouseEvent e) {
        if (!gameOver) {

            if (paused) {
                pauseOverlay.mouseMoved(e);

            } else if (lvlCompleted) {
                levelCompletedOverlay.mouseMoved(e);
            }

        } else {
            gameOverOverlay.mouseMoved(e);
        }
    }

    // Handles the setLevelCompleted operation.
    public void setLevelCompleted(boolean levelCompleted) {
        this.lvlCompleted = levelCompleted;
    }

    // Handles the setMaxLvlOffset operation.
    public void setMaxLvlOffset(int lvlOffset) {
        this.maxLvlOffsetX = lvlOffset;
    }

    // Performs the unpauseGame operation.
    public void unpauseGame() {
        paused = false;
    }

    // Performs the windowFocusLost operation.
    public void windowFocusLost() {
        player.resetDirBooleans();
    }

    // Handles the startIntroCutscene operation.
    public void startIntroCutscene() {
        int[][] levelData = levelManager.getCurrentLevel().getLevelData();
        int worldX = Math.round(xLvlOffset + Game.GAME_WIDTH * 0.72f);
        int tileX = Math.max(0, Math.min(levelData[0].length - 1, worldX / Game.TILES_SIZE));
        int floorRow = -1;
        for (int row = 0; row < levelData.length; row++)
            if (HelpMethods.IsTileSolid(tileX, row, levelData)) {
                floorRow = row;
                break;
            }
        float floorY = floorRow >= 0 ? floorRow * Game.TILES_SIZE
                : player.getHitbox().y + player.getHitbox().height;
        introCutscene.start(player, floorY, null);
    }

    // Handles the startEndingScene operation.
    private void startEndingScene() {
        int cameraX = Math.round(xLvlOffset);
        float heroScreenX = (player.getHitbox().x + player.getHitbox().width / 2f - cameraX)
                / Game.GAME_WIDTH;
        java.util.function.IntUnaryOperator floorProbe = screenX -> floorYAtWorldX(cameraX + screenX);
        endingScene.setFloorProbe(floorProbe);
        endingScene.start(player, floorProbe.applyAsInt(Math.round(heroScreenX * Game.GAME_WIDTH)), heroScreenX, () -> {
            resetAll();
            Gamestate.state = Gamestate.MENU;
        });
    }

    // Performs the floorYAtWorldX operation.
    private int floorYAtWorldX(int worldX) {
        int[][] levelData = levelManager.getCurrentLevel().getLevelData();
        int tileX = Math.max(0, Math.min(levelData[0].length - 1, worldX / Game.TILES_SIZE));
        for (int row = 0; row < levelData.length; row++)
            if (HelpMethods.IsTileSolid(tileX, row, levelData))
                return row * Game.TILES_SIZE;
        return Math.round(player.getHitbox().y + player.getHitbox().height);
    }

    // Returns or checks getPlayer.
    public Player getPlayer() {
        return player;
    }

    // Returns or checks getEnemyManager.
    public EnemyManager getEnemyManager() {
        return enemyManager;
    }

    // Returns or checks getObjectManager.
    public ObjectManager getObjectManager() {
        return objectManager;
    }

    // Returns or checks getLevelManager.
    public LevelManager getLevelManager() {
        return levelManager;
    }

    // Handles the setPlayerDying operation.
    public void setPlayerDying(boolean playerDying) {
        if (playerDying)
            SoundManager.musicGameOver(); // the music starts fading as the death animation begins
        this.playerDying = playerDying;
    }
}
