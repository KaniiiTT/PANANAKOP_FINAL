# Pananakop Implemented Flow Facts

All line numbers below refer to the current files in this repository. The line numbers are 1-based. This document describes the code as implemented; it does not infer intended behavior.

## 1. `Playing.update(float dt)`

Main method: [`Playing.update(float dt)`](src/gamestates/Playing.java:148).

1. If `endingScene.isActive()` is true, call `endingScene.update(dt)` and return immediately. No other update work runs in this tick. [`Playing.java:149-152`](src/gamestates/Playing.java:149)
2. Else if `introCutscene.isActive()` is true, call `introCutscene.update(dt)` and return immediately. No other update work runs in this tick. [`Playing.java:153-156`](src/gamestates/Playing.java:153)
3. Otherwise call `SoundManager.musicPaused(paused)`. [`Playing.java:157`](src/gamestates/Playing.java:157)
4. Update the always-maintained transient/UI effects in this exact order:
   1. `enemyManager.updateDamageUI(dt)`
   2. `hitEffects.update(dt)`
   3. `player.updateFlash(dt)`
   4. `enemyManager.updateFlash(dt)`
   5. `player.updateUltimateEffect(dt)`
   [`Playing.java:158-164`](src/gamestates/Playing.java:158)
5. If `hitEffects.isFrozen()` **or** `player.isUltimateWorldFrozen()` is true, return. This means the effect/flash work above runs, but none of the pause, overlay, player, enemy, object, level, or music branches below run. [`Playing.java:165-166`](src/gamestates/Playing.java:165)
6. Else if `paused` is true, call `pauseOverlay.update()` and stop this method through the branch chain. [`Playing.java:167-169`](src/gamestates/Playing.java:167)
7. Else if `lvlCompleted` is true, call `levelCompletedOverlay.update(dt)` and stop this branch chain. [`Playing.java:170-172`](src/gamestates/Playing.java:170)
8. Else if `gameOver` is true, call `gameOverOverlay.update()` and stop this branch chain. [`Playing.java:173-175`](src/gamestates/Playing.java:173)
9. Else if `playerDying` is true, call `player.update()` and stop this branch chain. [`Playing.java:176-178`](src/gamestates/Playing.java:176)
10. Else run the normal gameplay branch in this exact order:
    1. `areaTitle.update(dt)`.
    2. `parallaxBackground.setStage(levelManager.getLevelIndex())`.
    3. Set the parallax focus Y from the player's hitbox center.
    4. `parallaxBackground.update()`.
    5. `levelManager.update()`.
    6. `objectManager.update(currentLevel.levelData, player)`.
    7. `player.update()`.
    8. `groundLife.update(currentLevel, player.getHitbox())`.
    9. `enemyManager.update(currentLevel.levelData, player)`.
    [`Playing.java:179-195`](src/gamestates/Playing.java:179)
11. After `enemyManager.update`, if the current level index is the final level index **and** `enemyManager.isMagellanDefeated()` is true, call `startEndingScene()` and return. [`Playing.java:196-200`](src/gamestates/Playing.java:196)
12. Else, if `tutorialGuide != null`, call `tutorialGuide.update(player center X)`. [`Playing.java:202-203`](src/gamestates/Playing.java:202)
13. Then call `bossUI.update(player, enemyManager.getActiveBossEnemy(player))`, `updateMusic(dt)`, and `checkCloseToBorder()` in that order. [`Playing.java:205-208`](src/gamestates/Playing.java:205)

`Playing.update()` with no argument delegates to this method with `1f / 200f`. [`Playing.java:143-146`](src/gamestates/Playing.java:143)

## 2. Level completion

1. `EnemyManager.update(int[][], Player)` updates each active enemy collection. It sets `isAnyActive = true` for active regular enemies, active Magellan, active Gorilla, and active Monkey. For Espinosa, it sets the flag only when `!e.isDefeated()`. [`EnemyManager.java:65-100`](src/entities/EnemyManager.java:65)
2. If `isAnyActive` is false after all collections, call `playing.setLevelCompleted(true)`. There is no additional condition in this method. [`EnemyManager.java:101-103`](src/entities/EnemyManager.java:101)
3. `setLevelCompleted(boolean)` only assigns `this.lvlCompleted = levelCompleted`. [`Playing.java:571-573`](src/gamestates/Playing.java:571)
4. On subsequent `Playing.update(dt)`, if `paused` is false and `lvlCompleted` is true, the overlay branch calls `levelCompletedOverlay.update(dt)`; normal gameplay does not update. [`Playing.java:167-172`](src/gamestates/Playing.java:167)
5. On the completion overlay, the initial **Continue** button press/release changes `showingMap = true` and calls `progressMap.beginRouteTransition(current level index + 1)`. [`LevelCompletedOverlay.java:142-145`](src/ui/LevelCompletedOverlay.java:142)
6. While `showingMap` is true, the map continue button is accepted only when `progressMap.isRouteTransitionComplete()` is true. On a valid release it sets `showingMap = false` and calls `playing.loadNextLevel()`. [`LevelCompletedOverlay.java:123-140`](src/ui/LevelCompletedOverlay.java:123)
7. `Playing.loadNextLevel()` calls `resetAll()`, then calls `game.recordLevelCompletion(current level index + 1)`, then calls `levelManager.loadNextLevel()`. It updates the parallax stage, area title, player spawn, tutorial guide, level offset, and camera focus afterward. [`Playing.java:87-98`](src/gamestates/Playing.java:87)
8. `Game.recordLevelCompletion(levelNumber)` checks: if `levelNumber == unlockedLevelCount` **and** `unlockedLevelCount < amountOfLevels`, then increment `unlockedLevelCount` and save it with `PROGRESS.putInt("unlockedLevelCount", unlockedLevelCount)`. Else it does nothing. [`Game.java:236-242`](src/main/Game.java:236)
9. The Preferences object is `Preferences.userNodeForPackage(Game.class)`, and the key is `unlockedLevelCount`. Initial loading clamps the saved value to the available level count and at least 1. [`Game.java:18-19`](src/main/Game.java:18), [`Game.java:74-78`](src/main/Game.java:74)
10. Independently of the ordinary completion overlay flow, after enemy update `Playing.update(dt)` checks whether the current level is the final level **and** Magellan is defeated. If true, it calls `startEndingScene()` and returns. [`Playing.java:193-200`](src/gamestates/Playing.java:193)
11. `startEndingScene()` computes the camera/player position and floor probe, then calls `endingScene.start(...)`. The ending scene callback calls `resetAll()` and changes `Gamestate.state` to `Gamestate.MENU`. [`Playing.java:602-612`](src/gamestates/Playing.java:602)
12. The completion overlay **Main Menu** button calls `playing.resetAll()` and sets `Gamestate.state = Gamestate.MENU`. [`LevelCompletedOverlay.java:145-148`](src/ui/LevelCompletedOverlay.java:145)

## 3. Game over

1. `Player.update()` first checks `currentHealth <= 0`. It clears buffered attacks, resets the ultimate animation, and sets `usingUltimate = false`. [`Player.java:139-148`](src/entities/Player.java:139)
2. If `state != DEAD`, it sets `state = DEAD`, resets death animation counters, stops the special-charge sound, plays the death sound, and calls `playing.setPlayerDying(true)`. [`Player.java:149-155`](src/entities/Player.java:149)
3. `Playing.update(dt)` then uses the `playerDying` branch and calls `player.update()` while `playerDying` remains true. [`Playing.java:176-178`](src/gamestates/Playing.java:176)
4. If the player is already `DEAD` and the final death frame/tick condition is reached, `Player.update()` calls `playing.setGameOver(true)`. [`Player.java:156-160`](src/entities/Player.java:156)
5. `setGameOver(true)` calls `SoundManager.musicGameOver()` only when changing from false to true, then assigns `gameOver`. [`Playing.java:372-376`](src/gamestates/Playing.java:372)
6. On later ticks, if `paused` and `lvlCompleted` are false and `gameOver` is true, `Playing.update(dt)` calls `gameOverOverlay.update()`. [`Playing.java:167-175`](src/gamestates/Playing.java:167)
7. **Restart button:** a mouse release inside the restart bounds, after that button was pressed, calls `playing.resetAll()`. It does not explicitly change `Gamestate.state`; therefore it remains in the current Playing state. [`GameOverOverlay.java:103-112`](src/ui/GameOverOverlay.java:103)
8. **Main Menu button:** a mouse release inside the menu bounds, after that button was pressed, calls `playing.resetAll()` and sets `Gamestate.state = Gamestate.MENU`. [`GameOverOverlay.java:103-112`](src/ui/GameOverOverlay.java:103)
9. **Escape key:** `GameOverOverlay.keyPressed()` treats Escape like Main Menu: it calls `playing.resetAll()` and sets `Gamestate.state = Gamestate.MENU`. [`GameOverOverlay.java:87-92`](src/ui/GameOverOverlay.java:87)

## 4. Player attack flow

### Mouse press to attack request

1. `Playing.mousePressed(MouseEvent)` first forwards to `endingScene` and returns if the ending scene is active; it does the same for `introCutscene`. [`Playing.java:503-510`](src/gamestates/Playing.java:503)
2. Else, if `gameOver` is false and the event is left mouse **and** `!paused && !lvlCompleted`, call `player.setAttacking(true)`. [`Playing.java:512-517`](src/gamestates/Playing.java:512)
3. If that condition is false and the event is right mouse with `!paused && !lvlCompleted`, call `player.setBlocking(true)`. If paused, forward to `pauseOverlay`; else if level-completed, forward to `levelCompletedOverlay`; else if game over, forward to `gameOverOverlay`. [`Playing.java:519-533`](src/gamestates/Playing.java:519)

### Start, combo, buffering, and finish

1. `Player.setAttacking(true)` returns immediately if the request is false or `usingUltimate` is true. [`Player.java:866-868`](src/entities/Player.java:866)
2. If the current phase is `HORIZONTAL`, then if the current animation index is at or after the horizontal hit-active end, set the existing internal `attackQueued = true`; else call `bufferAttackPress()`. [`Player.java:869-874`](src/entities/Player.java:869)
3. If the current phase is `VERTICAL`, then if the animation index is at least one frame before/at the end threshold, set `attackQueued = true`; else call `bufferAttackPress()`. [`Player.java:875-881`](src/entities/Player.java:875)
4. Else, no swing is active: call `beginAttackPhase(attackGraceTicks > 0 ? VERTICAL : HORIZONTAL)`. [`Player.java:882-884`](src/entities/Player.java:882)
5. `beginAttackPhase()` considers the combo continuing if an attack phase is active **or** chain grace remains. If continuing, increment `attackChain`; else reset the chain to 0. It plays the attack sound selected by `attackChain % 4`, sets the phase, clears the internal queue flag/grace, clears `attackHitTargets`, sets attacking state/lunge values, selects the current attack definition, and resets animation/hit-frame state. [`Player.java:465-494`](src/entities/Player.java:465)
6. During animation updates, a horizontal phase with `attackQueued` changes to vertical after the horizontal hit-active end. Otherwise, when the animation index passes the current attack end frame, call `finishAttackPhase()`. [`Player.java:382-400`](src/entities/Player.java:382)
7. `finishAttackPhase()` first preserves the existing internal two-phase combo: horizontal + `attackQueued` starts vertical; vertical + `attackQueued` starts horizontal. [`Player.java:496-504`](src/entities/Player.java:496)
8. Otherwise it ends the phase, clears the internal queue flag, sets `attacking = false`, gives a horizontal phase `ATTACK_CHAIN_GRACE_TICKS` (80 ticks) and a vertical phase 0 grace, clears hit targets/hit-frame state, stops lunge state, and resets animation index. [`Player.java:505-515`](src/entities/Player.java:505)
9. After those resets, `finishAttackPhase()` calls `startBufferedAttackIfAvailable()`. That method first calls `discardExpiredBufferedAttacks()`. If the queue is nonempty, the player is not using the ultimate, and health is positive, it polls one timestamp and starts a new `HORIZONTAL` phase through `beginAttackPhase()`. [`Player.java:515-530`](src/entities/Player.java:515)
10. `bufferAttackPress()` adds the current `updateTick` only if the queue size is below `MAX_BUFFERED_ATTACKS` (2). [`Player.java:886-889`](src/entities/Player.java:886)
11. At the beginning of every `Player.update()`, `updateTick` increments and expired entries are removed. An entry expires when `updateTick - queuedTick > BUFFERED_ATTACK_LIFETIME_TICKS` (50 update ticks). [`Player.java:139-142`](src/entities/Player.java:139), [`Player.java:518-522`](src/entities/Player.java:518), [`Constants.java:314-316`](src/utilz/Constants.java:314)
12. Buffered attacks are cleared on player death, attack cancellation paths, ultimate start, reset, and pause start. The pause clear is in `Playing.keyPressed()` when Escape changes `paused` to true. [`Player.java:145-147`](src/entities/Player.java:145), [`Player.java:532-540`](src/entities/Player.java:532), [`Player.java:935-951`](src/entities/Player.java:935), [`Player.java:1005-1015`](src/entities/Player.java:1005), [`Playing.java:461-465`](src/gamestates/Playing.java:461)

### Hit detection and ultimate charge

1. During `Player.update()`, if `attackPhase != NONE || usingUltimate`, call `checkAttack()`. [`Player.java:190-191`](src/entities/Player.java:190)
2. If `usingUltimate` is true, get the ultimate hit definition for the current animation index. If there is no definition, the index is not the impact frame, or an ultimate hit was already applied, return. Else call `playing.checkAllEnemiesHit(...)`, call `playing.checkObjectHit(attackBox)`, set `ultimateHitApplied = true`, stop the charge sound, play the ultimate sound, and create the impact effect. [`Player.java:208-221`](src/entities/Player.java:208)
3. Else if `attackPhase == NONE`, use the non-phase attack hit-frame path. If a valid new hit frame is reached, call `playing.checkEnemyHit(attackBox)`. If it returns true, add `ULTIMATE_HIT_CHARGE` (10) and apply recoil; then call `playing.checkObjectHit(attackBox)`. [`Player.java:223-233`](src/entities/Player.java:223)
4. Else calculate `attackFrame = aniIndex - attack.startFrame`. If it is outside the attack active window, return. If inside, call `playing.checkEnemyHit(attackBox, damage, knockback, flipW, attackHitTargets, vertical-heavy flag)`. If true, add 10 ultimate charge, play slash-hit sound, and apply recoil. [`Player.java:236-245`](src/entities/Player.java:236)
5. `Playing.checkEnemyHit(...)` delegates to `EnemyManager.checkEnemyHit(...)`. [`Playing.java:382-393`](src/gamestates/Playing.java:382)
6. `EnemyManager.checkEnemyHit(...)` tries enemies in this order: Alimango, Boar, Conquistador, MagellanImproved, Espinosa, Monkey, Gorilla. The first `hitEnemy(...)` returning true ends the method; `checkAllEnemiesHit(...)` calls all of them and ORs the results. [`EnemyManager.java:311-353`](src/entities/EnemyManager.java:311)
7. `hitEnemy(...)` returns false if the enemy is inactive, dead, already in `hitTargets`, or its hitbox does not intersect. Otherwise it adds the enemy to `hitTargets`, records health, calls `enemy.receiveHit(damage, direction)`, applies knockback, computes damage dealt, adds a damage UI entry, flashes the enemy, triggers hit effects, and returns true. [`EnemyManager.java:356-370`](src/entities/EnemyManager.java:356)
8. `MagellanImproved.receiveHit(...)` applies damage only when the directional block test allows it; other enemies use the inherited/default receive-hit behavior. [`MagellanImproved.java:615-625`](src/entities/MagellanImproved.java:615)
9. Ultimate charge is therefore added only in the non-ultimate player hit paths when the delegated enemy hit returns true. The ultimate impact path itself does not add charge. [`Player.java:208-245`](src/entities/Player.java:208)

## 5. Boss attack choice

### Espinosa

1. Each Espinosa update performs first-update spawn checks, decreases positive per-attack cooldowns, advances animation, and applies gravity. If the boss is not dead and `BossUI.isLocked(this)` is true, call `holdIdle(player)` and return. Otherwise dispatch by phase: `CHASE -> updateChase`, `COOLDOWN -> decrement timer and change to CHASE at zero`, `ATTACK -> updateAttack`, `STAGGER -> decrement timer and return to resume phase at zero`, `DEAD -> advance death hold and eventually set defeated/inactive`. [`Espinosa.java:203-245`](src/entities/Espinosa.java:203)
2. In `CHASE`, if the boss is grounded, call `pickAttack(player)`. If it returns a non-null attack, call `startAttack(choice, player)` and return; otherwise continue movement/idle logic. [`Espinosa.java:256-273`](src/entities/Espinosa.java:256)
3. `pickAttack()` refills `upcomingAttacks` from `ATTACK_PATTERN` only when the queue is empty, then polls its head. [`Espinosa.java:275-278`](src/entities/Espinosa.java:275), [`Espinosa.java:301-304`](src/entities/Espinosa.java:301)
4. A queued attack is valid only if it is non-null, its per-attack cooldown is `<= 0`, and `inRange(...)` is true. `inRange` requires horizontal distance between the attack minimum/maximum range and vertical feet difference within `VERTICAL_TOLERANCE`. [`Espinosa.java:306-321`](src/entities/Espinosa.java:306)
5. If the queued attack is valid **and** it is not the previous attack **or** there is no other valid alternative, return the queued attack. [`Espinosa.java:279-281`](src/entities/Espinosa.java:279)
6. Else re-queue the polled attack at the back and use the fallback candidate logic. The fallback collects all attacks whose cooldown is ready and whose range is valid. If there are no candidates, return null. If there is more than one candidate, remove the previous attack, preserving the no-same-attack-twice rule, then choose randomly among the remaining candidates. [`Espinosa.java:282-299`](src/entities/Espinosa.java:282)
7. If an attack is selected, `startAttack` locks facing, stores `currentAttack` and `lastAttack`, resets attack flags, changes phase to `ATTACK`, and selects its animation. [`Espinosa.java:324-330`](src/entities/Espinosa.java:324)
8. On reset, Espinosa clears and refills its attack queue after resetting cooldowns and attack state. On death, `die()` clears the attack state and the death path does not select another attack. [`Espinosa.java:650-660`](src/entities/Espinosa.java:650)

### MagellanImproved

1. `update(levelData, player)` returns if inactive, stores level data/player center, decrements flash/global cooldown values, clears the debug attack box, updates projectiles, and holds idle/returns if intro lock is active. Otherwise it calls `logic(player)`. [`MagellanImproved.java:180-195`](src/entities/MagellanImproved.java:180)
2. In `logic`, if dead call `updateDeath()`; else if transitioning call `updateTransition()`; else if phase 1, transition has not triggered, and health is `<= maxHealth / 2`, call `startTransition()` and return. Otherwise dispatch by `bossState`; `IDLE` calls `updateIdle`, `CHOOSE_ATTACK` calls `chooseAttack`, `TELEGRAPH` calls `updateTelegraph`, `ATTACK` calls `updateAttack`, `INTERRUPTED` calls `updateInterrupted`, and `RECOVER` loops idle animation and returns to IDLE after `RECOVER_TICKS`. [`MagellanImproved.java:197-214`](src/entities/MagellanImproved.java:197)
3. In `updateIdle`, if the player is farther than `ENGAGE_RANGE_TILES * Game.TILES_SIZE`, move toward the player. Else loop idle animation and, if the global `cooldown == 0`, set `bossState = CHOOSE_ATTACK`. [`MagellanImproved.java:239-250`](src/entities/MagellanImproved.java:239)
4. `chooseAttack()` faces the target, computes distance, refills the queue if empty, and polls one queued `Attack`. [`MagellanImproved.java:287-292`](src/entities/MagellanImproved.java:287)
5. If `weightOf(queued, distance) > 0`, use the queued attack. `weightOf` returns 0 when the attack violates the repeat rule (`sameCount >= MAX_SAME_IN_ROW`, or any repeated Cannon) or when distance exceeds that attack's maximum range; otherwise it returns the attack's configured weight. [`MagellanImproved.java:294-295`](src/entities/MagellanImproved.java:294), [`MagellanImproved.java:329-332`](src/entities/MagellanImproved.java:329)
6. The global attack cooldown is checked before entering `CHOOSE_ATTACK` in `updateIdle`; `weightOf` itself does not check a per-attack cooldown. **UNSURE:** there is no separate per-attack cooldown rule in the inspected Magellan choice method beyond the global `cooldown` gate and the later recover/attack cooldown values. [`MagellanImproved.java:239-250`](src/entities/MagellanImproved.java:239), [`MagellanImproved.java:329-332`](src/entities/MagellanImproved.java:329)
7. If the queued attack is invalid, re-queue it at the back and call the old `pickAttack(distance)` fallback. The fallback computes weighted selection from the current phase pool; if every weight is zero, it chooses the first pool entry different from `previousAttack`, or `pool[0]` if necessary. [`MagellanImproved.java:296-326`](src/entities/MagellanImproved.java:296)
8. After either queued or fallback selection, increment `sameCount` if the selected attack equals `previousAttack`, otherwise set it to 1; assign `previousAttack`, then call `startAttack(pick)`. [`MagellanImproved.java:302-304`](src/entities/MagellanImproved.java:302)
9. `startAttack` stores the attack, clears per-attack flags, sets `bossState = TELEGRAPH`, and starts the attack animation/telegraph. [`MagellanImproved.java:334-339`](src/entities/MagellanImproved.java:334)
10. Phase transition starts when phase 1 health reaches half and has not already triggered. `startTransition()` sets both transition flags, clears current attack/blocking state, and plays the transition animation. [`MagellanImproved.java:553-560`](src/entities/MagellanImproved.java:553)
11. When the transition animation finishes, `updateTransition()` sets `phase = 2`, clears and refills the queue using the phase-2 pattern, resets boss state/repeat tracking, sets the phase cooldown, and loops the phase-2 idle animation. [`MagellanImproved.java:562-577`](src/entities/MagellanImproved.java:562)
12. On reset, Magellan returns to phase 1, clears/refills the queue, resets transition and attack state, and starts idle animation. On phase-2 death, it clears the queue before entering the death state. [`MagellanImproved.java:656-670`](src/entities/MagellanImproved.java:656), [`MagellanImproved.java:627-649`](src/entities/MagellanImproved.java:627)

## 6. LevelSelect navigation with `LevelList` / `LevelNode`

Main class: [`LevelSelect`](src/gamestates/LevelSelect.java:13). The list is obtained from `game.getPlaying().getLevelManager().getLevelList()`.

1. On construction, `setSelectedLevel(game.getUnlockedLevelCount() - 1)` clamps the selected index between 0 and the last unlocked index. [`LevelSelect.java:19-26`](src/gamestates/LevelSelect.java:19)
2. On **Escape**, set `Gamestate.state = Gamestate.MENU`. [`LevelSelect.java:68-70`](src/gamestates/LevelSelect.java:68)
3. On **Up** or **Left**, get the node at `selectedLevel`. If `LevelList.hasPrev(node)` is true, set `selectedLevel` to `node.getPrev().getLevelIndex()`; else do nothing, so the first node clamps with no wrap-around. [`LevelSelect.java:71-75`](src/gamestates/LevelSelect.java:71)
4. On **Down** or **Right**, get the node at `selectedLevel`. If `LevelList.hasNext(node)` is true **and** the next node's index is less than `game.getUnlockedLevelCount()`, set `selectedLevel` to the next node's level index; else do nothing, so locked and final selectable positions clamp. [`LevelSelect.java:76-80`](src/gamestates/LevelSelect.java:76)
5. On **Enter**, call `game.startUnlockedLevel(selectedLevel + 1)`. [`LevelSelect.java:81-82`](src/gamestates/LevelSelect.java:81)
6. `Game.startUnlockedLevel` accepts the request only if the 1-based level number is at least 1, no greater than `unlockedLevelCount`, and no greater than the number of levels. If invalid, return false. Else convert to zero-based `selectedLevelIndex`, call `playing.startLevel(selectedLevelIndex)`, set `Gamestate.state = Gamestate.PLAYING`, and return true. [`Game.java:222-230`](src/main/Game.java:222)
7. The `LevelList` is a custom doubly linked list with `head`, `tail`, `size`, `addLast`, indexed `get`, `getFirst`, `getLast`, `hasNext`, `hasPrev`, and an iterator. Each `LevelNode` stores `levelIndex`, `stageName`, the existing `Level`, and `prev`/`next` links. [`LevelList.java:9-55`](src/levels/LevelList.java:9), [`LevelNode.java:4-21`](src/levels/LevelNode.java:4)

