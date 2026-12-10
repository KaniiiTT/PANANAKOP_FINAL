# PANANAKOP — code/asset fact sheet

**Scope:** read-only inspection of `D:\PANANAKOP_FINAL`. Facts below are from source, resources, Git metadata, and `PROJECT_CONTEXT_FOR_CLAUDE.md`; no playtest result is implied. Paths are project-relative unless stated otherwise.

## A. Project overview

- Java 2D desktop game using Swing/AWT (`JFrame`, `JPanel`, `Graphics/Graphics2D`, `BufferedImage`): `src/main/GameWindow.java`, `GamePanel.java`, `Game.java`.
- No `pom.xml`, `build.gradle`, `build.xml`, Maven/Gradle wrapper, or test framework files found. Build setup: **plain IDE/JDK is the only evidenced setup**. `PROJECT_CONTEXT_FOR_CLAUDE.md` also says no obvious Maven/Gradle build file is present.
- Java version: **NOT FOUND**. Source uses modern switch expressions/pattern matching (`Constants.java`; `EnemyManager.java`), so the exact required JDK must be confirmed by the team.
- Entry point: `src/main/MainClass.java:9`; `main(args)` recognizes `--editor` and otherwise calls `new Game()` on the Swing event thread.
- Running from source: compile/run with the IDE's Java launcher using main class `main.MainClass`; exact classpath/working-directory setup is **UNSURE** because no build file or launch configuration is present. Editor mode is `main.MainClass --editor`.
- External libraries: **NOT FOUND**. Imports are JDK Swing/AWT, Java Sound, `java.nio`, `java.util`, `java.util.prefs`, and image I/O. No third-party dependency declaration exists.
- Source count: **137 `.java` files**, approximately **21,469 source lines** (`Get-ChildItem src -Recurse -Filter *.java`; line counts include blank/comment lines).
- Top-level source packages/classes:
  - `main` (4): `MainClass` entry; `Game` loop/state coordinator; `GamePanel` input/render panel; `GameWindow` JFrame.
  - `gamestates` (8): `Gamestate` enum; `State`/`Statemethods` shared state API; `Menu`, `CharacterSelect`, `LevelSelect`, `GameOptions`, `Playing`.
  - `inputs` (2): `KeyboardInputs`, `MouseInputs` dispatch events by state.
  - `entities` (14): `Entity` base; `Player`; abstract `Enemy`; `EnemyManager`; `Alimango`, `Boar`, `Conquistador`, `Monkey`, `Gorilla`, `Espinosa`, `MagellanImproved`; `PlayerAnimationSet`, `UltAnimation`.
  - `objects` (11): `GameObject`, abstract `Trap`, `ObjectManager`, containers/potions/projectiles/cannon/spike and three concrete traps.
  - `levels` (3): `Level` converts level image/sidecars to collision/spawn/entity data; `LevelManager`; `LevelDecoration`.
  - `background` (46): parallax/background layer abstractions, stage scenery, day/night, terrain classification, and ambient wildlife.
  - `ui` (19): menus, character/level selection, HUD/boss UI, pause/game-over/completion overlays, tutorial, intro and ending scenes.
  - `audio` (24): Java Sound output/mixer, manifest/JSON-lite loader, music director, player/enemy sound enums and resource lookup.
  - `utilz` (4): `Constants`, collision/spawn helpers, asset/level loader, legacy sound manager.
  - `effects` (1): `HitEffects` screen shake, hit stop, flash/silhouette utility.
  - `GameEditor` (1): Swing level editor.
- Runtime dimensions/loop (`src/main/Game.java`): default tile `32`; logical map viewport `26 x 14` tiles; `SCALE` is calculated from usable screen bounds (`calculateScale()`), so runtime `GAME_WIDTH`/`GAME_HEIGHT` are scaled and not one fixed literal. `FPS_SET=120`, `UPS_SET=200`. `run()` uses `System.nanoTime()`, delta accumulators, `update(realDeltaTime)`, and `gamePanel.repaint()`; it caps passed `dt` at `0.1f`.
- Render path: `GamePanel.paintComponent()` -> `Game.render(Graphics)` -> state `draw()`. Playing render order is parallax, level/decorations, ground life, player, enemies, objects/traps, player UI, boss UI, then overlays (`Playing.draw()`).

## B. Story and theme shown in code/assets

- Intro script (`ui.IntroCutscene.buildScript()`): exact text includes:
  - “March 1521. Ferdinand Magellan, a Portuguese explorer sailing for the Spanish crown, reaches the islands that would one day be called the Philippines.”
  - “In Cebu, Rajah Humabon accepts baptism and an alliance with Spain. Eager to prove his power, Magellan promises to bring Humabon's rival, Lapulapu, the chieftain of Mactan, under the same banner.”
  - “By order of King Charles of Spain, every chief in these islands shall kneel before the Crown and the Cross!”
  - “But across the narrow strait, on the island of Mactan, one chieftain refuses to kneel.”
  - “I am Lapulapu, chief of Mactan. We have never knelt to any king, and we will not kneel to yours.”
  - “Then you leave me no choice. Submit, or I will burn your village to the ground!”
  - “We have only bamboo spears and stakes hardened in fire. But this is our home, and we know every trail and every reef.”
  - “Ready the boats, men. We land on Mactan before dawn.”
  - “On April 27, 1521, Magellan wades ashore with about fifty armored men, certain that Spanish steel will win the day. Some 1,500 warriors of Mactan are waiting.”
  - “Warriors of Mactan, stand with me! Today we defend our shores and our freedom. For Mactan!”
- Ending script (`ui.EndingScene.buildEndingScript()`):
  - “On the shore of Mactan, Ferdinand Magellan falls, struck down by the very people he came to subdue.”
  - “The captain is dead! Back to the boats, retreat!”
  - “Let the sea carry you home, strangers. Mactan is not yours to take.”
  - “April 27, 1521. The Battle of Mactan ends in victory for Lapulapu and his warriors, one of the earliest recorded acts of resistance against foreign conquest in the Philippines.”
  - “But the story is not over. In 1565, Spain returns with Miguel López de Legazpi, and the long years of conquest begin.”
  - “Let them return. We will stand again. This land will always be ours.”
  - Title cards: “LAPULAPU” / “Hero of Mactan · April 27, 1521”; “PANANAKOP” / “Thank you for playing”.
- `StageLook.java` names the five settings: `Barangay Mactan`, `Forest of Mactan`, `Mactan Island`, `Punta Engano`, `Mactan Liberty Shrine`. `MusicArea.java` independently labels locations `Village of Mactan`, `Forest`, `Enemy Tribal Village`, `Cave`, and `Shoreline and Sea`.
- Theme evidence is therefore a game retelling/reskin around Mactan, Lapulapu, Magellan, and resistance to foreign conquest; this is based on the literal scripts and names above, not an inferred school-history claim.

## C. Game states and flow

- Enum states (`gamestates.Gamestate`): `MENU`, `CHARACTER_SELECT`, `LEVEL_SELECT`, `OPTIONS`, `PLAYING`, `QUIT`. `QUIT` is declared but `Game.update/render` default branches do not draw/update a separate screen.
- State handlers: `Menu`, `CharacterSelect`, `LevelSelect`, `GameOptions`, `Playing`, each extends `State` and implements `Statemethods`. `Gamestate.state` is a `volatile` static field.
- Additional in-Playing screens/flags: intro cutscene (`IntroCutscene`), ending scene (`EndingScene`), pause (`paused`/`PauseOverlay`), game over (`gameOver`/`GameOverOverlay`), level complete (`lvlCompleted`/`LevelCompletedOverlay`), tutorial (`TutorialGuide`), area title, boss UI, ultimate impact scene.
- Startup/game flow, as implemented:
  1. `MainClass.main()` checks `--editor`; with it, calls `GameEditor.main(args)` and returns. Otherwise `SwingUtilities.invokeLater()` constructs `Game`.
  2. `Game()` calls `initClasses()` (creates `Playing`, reads level count/progress, creates `Menu`, `GameOptions`, `CharacterSelect`, `LevelSelect`), creates `GamePanel` and `GameWindow`, then starts `gameThread`.
  3. `Playing` constructs `LevelManager`, `EnemyManager`, `ObjectManager`, `Player`, backgrounds/overlays; normal startup loads level 1 and shows its area title.
  4. `MENU` updates/draws `Menu`. Mouse buttons are Play, Continue, Options, Exit; Enter starts new character selection.
  5. Play -> `Game.beginNewGameSelection()` -> `CHARACTER_SELECT`; selecting male/female -> `Game.chooseCharacter()` -> `Playing.startLevel(selectedLevelIndex)` and `PLAYING`. Continue -> `Game.openLevelSelect()`.
  6. Level select allows only `unlockedLevelCount`; selection calls `Game.startUnlockedLevel()` -> `Playing.startLevel()` -> `PLAYING`. Completion calls `Playing.loadNextLevel()`, `Game.recordLevelCompletion()`, and persists `unlockedLevelCount` using `java.util.prefs.Preferences`.
  7. First level starts `IntroCutscene`; its completion returns to normal gameplay. Final boss death starts `EndingScene`; completion returns to menu (implemented in `Playing.update()`/scene callbacks).
  8. Player death sets game-over flow; pause/completion/game-over overlays handle restart, resume, main-menu, or continue actions. Window close exits through JFrame default close operation.
- One update tick (`Playing.update(float dt)`): scene updates first if ending/intro; sound pause, damage UI, hit effects, player/enemy flash and ultimate effect update; frozen/ultimate world may short-circuit world updates; then paused/completed/game-over branches update only their overlay/player state, otherwise update area title/background, level manager, objects/traps, player, ground life, enemies, tutorial, boss UI, music, and camera border follow.
- One render pass (`Playing.draw()`): camera offset -> parallax background -> level/decorations -> ground life -> player -> enemies -> objects/traps -> tutorial gates -> player HUD -> boss HUD -> area title -> pause/game-over/completion overlay. Ultimate rendering first builds a cached scene with world layers and applies the impact frame.

## D. Controls

- Gameplay keyboard (`Playing.keyPressed/keyReleased()`): `A` move left; `D` move right; `SPACE` jump/double jump; `SHIFT` sprint; `Q` dash; `R` ultimate; `V` victory pose; `ESC` toggles pause. Movement keys are cleared on release. Intro/ending scene: key events are delegated to scene handlers; comments/documented scene controls are `SPACE`/`ENTER` advance and `ESC` skip.
- Gameplay mouse (`Playing.mousePressed/mouseReleased()`): left press starts attack; right press starts block/parry and right release stops blocking; paused and completion overlays receive clicks; left click/scene handling advances intro/ending. `mouseClicked()` is intentionally empty for gameplay attack because attack begins on press.
- Menu (`Menu`): mouse select/release buttons; Enter starts Play; button names are `play`, `continue`, `options`, `exit`.
- Character select (`CharacterSelect`): Left/A male, Right/D female, Enter choose, Escape menu; mouse selects cards/buttons.
- Level select (`LevelSelect`): Up/Left previous; Down/Right next; Enter start; Escape/back menu; mouse selects unlocked level/back.
- Options (`GameOptions`): Escape menu; mouse controls back/audio/volume UI. Exact slider/button coordinates are UI-defined, not keyboard-defined.
- Editor: `GameEditor.EditorCanvas` left mouse paints/selects/places, right mouse erases, mouse wheel changes zoom; menu/buttons provide open/save, map resize, undo/redo, background/tile/decoration selection. Exact editor hotkeys: **NOT FOUND** in the inspected source.

## E. Gameplay mechanics

- Player (`Player` + `Constants.PlayerConstants`): max HP 100 but constructor initializes current HP to 35; base walk speed `1.0 * SCALE`; hitbox 20x27 native pixels; gravity `0.04 * SCALE`; jump speed `-2.5 * SCALE`; double jump uses `jumpsUsed`/air state. Dash speed `2.8*SCALE`, distance `175*SCALE`, cooldown 25 update ticks, one air dash per airtime. Sprint is a boolean movement mode.
- Basic attacks: horizontal/vertical attack definitions; normal damage 10/20, hitboxes 64x32 and 80x40, hit frames 2–4, knockback 3/7; male definitions use frames 0–5 and 6–12, female definitions 0–7 and 8–15. `ATTACK_CHAIN_GRACE_TICKS=80`; `attackChain` tracks consecutive swings and attack sounds cycle. `attackHitTargets` is an identity-backed set to avoid repeatedly damaging the same enemy during an attack.
- Ultimate: charge max 100; each confirmed ordinary hit adds 10. `R` starts it when allowed. `ULTIMATE_HITS` defines frames 7–12, base damage 10 for frames 7–11 and 20 on frame 12; each hitbox is 96x96; `ULT_DAMAGE_MULTIPLIER=3`, so the impact call applies 30 or 60. `UltAnimation.ULT_IMPACT_FRAME` gates one application, with knockback from `UltAnimation.KNOCKBACK`; world freeze/impact effect is visible in `Playing.draw()`.
- Health/block: `Player.changeHealth()`/damage handling and `Player.isBlocking()`/`onGuardHit()` implement damage, block/parry, death, hit flash and UI. Exact generic player invincibility-frame duration: **UNSURE**; `hitTicks` exists and `player.update()` decrements it, but source inspection does not establish one universal I-frame value for every damage source.
- Enemy hit detection: `EnemyManager.hitEnemy()` checks active/dead/duplicate target and `attackBox.intersects(enemy.getHitbox())`; calls `MagellanImproved.receiveHit()` specially or `enemy.hurt()`, then knockback, damage UI, flash, and `HitEffects.trigger(heavy)`. `checkEnemyHit()` stops after first hit; `checkAllEnemiesHit()` visits all enemy lists. Object collision is delegated to `ObjectManager.checkObjectHit()` and `checkObjectTouched()`.
- `HitEffects`: maintains a static `activeInstance`, random shake, hit-stop timer, screen shake, and white silhouette generation. It is invoked on enemy hit; exact timer constants are in `HitEffects.java` and should be quoted from that file if numeric tuning is required.
- Levels: exactly 5 PNG maps are present (`res/lvls/1.png` through `5.png`), with `.tiles` sidecars for all five, `.decorations` for all five, and `1.background` only. `LevelManager.buildAllLevels()` loads all PNGs; `Level` decodes pixel markers into `int[][] lvlData`, spawn point, enemy lists, objects, modern tile grid, and decorations. Progress unlocks one next level at a time in Preferences.
- Win/lose: a level completes when `Playing`'s completion checks determine the current wave/enemies are cleared; completion overlay/map then loads next level. Final-boss defeat starts ending scene; player HP <= 0 triggers game over. Exact completion predicate is in `Playing.update()`/`checkLevelCompleted()`-related code; no separate written rules file exists.
- Editor (`GameEditor.GameEditor`): opens/saves PNG maps; validates dimensions; paints classic tiles, erases, writes player/boss/object markers, loads/saves `.tiles`, `.background`, `.decorations`; places/removes/rotates decorations; chooses backgrounds; supports zoom, dynamic map resize, undo/redo snapshots, and stage picker. `--editor` is the entry route.
- Physics/camera: `HelpMethods.CanMoveHere`, `IsTileSolid`, `IsEntityOnFloor`, `IsFloor`, `GetEntityYPosUnderRoofOrAboveFloor`, and `IsAllTilesClear/Walkable` perform tile collision/line checks. `Playing.checkCloseToBorder()` follows the player with `cameraFollowSpeed=0.06f` and clamps to level max offset. `ParallaxBackground` receives camera offset; source/context says horizontal layers wrap.
- Items/objects: red potion heals 15; blue potion value is 10 (`Constants.ObjectConstants`); containers can spawn potions; spikes, cannons/projectiles, bounce pads, crumbling platforms, and volcanic fire jet traps are defined. `ObjectManager` updates/draws and applies damage (one direct object damage path is `-25` in `ObjectManager`).
- HUD/UI/audio: player health/power bar, damage numbers (`DamageUI`), boss bar/dialogue (`BossUI`), minimap/progress map, tutorial, title/overlays. `SoundManager`, `MusicDirector`, `AudioEngine`, `PlayerSound`, `EnemySound` play menu/player/enemy/stage/boss music and SFX. Audio uses WAV/MP3 resources and `audio_manifest.json`.

## F. Characters and enemies

### Player

- `entities.Player` extends `Entity`; male default asset `res/male_spritesheet.png`; selectable female `res/female_spritesheet.png`; female Lapu-Lapu attack/ultimate assets are `res/fLapu_attack.png` and `res/fLapu_ult.png`; male ultimate `res/ULT_LAPULAPU.png`. Animation loading is in `Player.loadAnimations()`/`PlayerAnimationSet`; exact cell sizes are definition-driven in `PlayerAnimationSet`, not duplicated here. Documentation picture candidates: `res/charselect/hero_male.png` and `hero_female.png`.

### Alimango (regular enemy; source historically calls it Crabby)

- `entities.Alimango extends Enemy`; marker/type `CRABBY`. `maxHealth=10`, generic enemy damage 15, hitbox 22x19, attack box 82x19 with offset 30*SCALE. AI: sees player via tile-clear checks, turns, runs, attacks when close/cooldown available, checks attack at animation index 4. Asset `res/alimango_spritesheet.png`; `EnemyManager` slices 5 state rows with up to 9 frames. Picture: use the sprite sheet or `res/lvls` marker/map; no standalone portrait found.

### Boar

- `entities.Boar extends Enemy`; `maxHealth=20`, damage 20; hitbox 54x28; attack range constant 34 native pixels; patrol range is 3 tiles each side; attack box 72x35; attack resolves at animation index 4; generic attack cooldown is 320 ticks. Asset `res/boar_spritesheet.png` (960x256; code uses 10 frames in normal row and 9 for attack/hit/death). Picture: sprite sheet.

### Conquistador

- `entities.Conquistador extends Enemy`; `maxHealth=30`, damage 25; hitbox 54x28; attack distance 64, stop distance 84 native pixels; patrol 3 tiles each side; attack dash speed 2*SCALE for up to 150*SCALE, frames 4–8; attack hit at index 4; patrol idle 300 ticks; attack cooldown 320 ticks. Asset `res/conquistador_spritesheet.png`; code defines 8 idle/run, 9 attack, 4 hit, 8 death frames. Picture: sprite sheet.

### Monkey

- `entities.Monkey extends Enemy`; max HP 10, attack damage 15, cooldown 300 ticks; 64 cell sprites, hitbox 40x30; sight 300, vertical tolerance 64; leap speed starts 2.5*SCALE and caps at 5*SCALE, jump `-1.25*SCALE`; stationary until line-of-sight then leaps. Asset `res/monkey_spritesheet.png` (576x192 = 9x3 64-pixel cells; code uses 8 idle/attack and 9 death frames). Blocking from the front can parry; otherwise player loses 15. Picture: sprite sheet.

### Gorilla (miniboss)

- `entities.Gorilla extends Enemy`; HP 250; slam damage 25; leap damage 20; cooldown 300 ticks; sight 450, slam range 96, leap range 220, vertical tolerance 64; walk `0.45*SCALE`; leap speed 1.25*SCALE capped 2.5*SCALE; attack hit frame 5. AI chases, slams at close range, leaps at far range, and locks stationary during `BossUI.isLocked(this)`. Asset `res/gorilla_spritesheet.png` (576x320, 64 cells; code slices idle 6, walk 8, slam 8, leap 8, death 9). Picture: sprite sheet.

### Espinosa (miniboss)

- `entities.Espinosa extends Enemy`; HP 300; hitbox 54x116; sprite cell 96, render scale 1.35; sheet `res/espinosa_spritesheet.png` (1056x576; 96 cells, rows for IDLE 6, WALKING 8, ATTACK_1 9, ATTACK_2 8, ATTACK_3 11, DEAD 8).
- AI phases: `CHASE`, `COOLDOWN`, `ATTACK`, `STAGGER`, `DEAD`; walks 60 px/sec; stops around 45 px; vertical tolerance 58; boss intro lock holds idle.
- Attacks: Attack 1 damage 15, range 84/reach 72, 2-sec cooldown; Attack 2 shield bash damage 20 each, range 120–276/reach 60, dashes 220 and runs twice with 0.25-sec gap, 4-sec cooldown; Attack 3 damage 25, range/reach 84, 5-sec cooldown. Hit windows are explicitly in constants (Attack 1 frames 3–6; Attack 2 frames 5–6 per bash; Attack 3 frames 5–6). Picture: sprite sheet.

### MagellanImproved (final boss)

- `entities.MagellanImproved extends Enemy`; generic type `MAGELLAN_IMPROVED`; code comment calls it a separate two-phase boss. `Constants.EnemyConstants.GetMaxHealth()` returns 600 and generic damage is 35; phase 1 has a health floor of 50% and phase 2 permits death (`applyDamage()`); transition starts when phase-1 threshold is reached, then `phase=2`.
- Boss states: `IDLE`, `CHOOSE_ATTACK`, `TELEGRAPH`, `ATTACK`, `RECOVER`, `INTERRUPTED`; attack selection weights prevent more than 2 same attacks in a row. Intro lock uses `BossUI.isLocked()`.
- Attacks/numbers: rapier damage 35/reach 70, slash 30/reach 55 with two hit frames, gun bullet damage 25 at 3.5 native px/tick, dash damage 30 with reach 40/slash reach 90, cannon impact damage 45. Block lasts 200–400 ticks; interrupt stun 240 ticks. Cannon storm warning/falling/impact are timed; falling shots are stored and impact only damages during impact frames 1–3 (0-based names in code). Gun bullets can be blocked; cannon storm cannot be blocked/interrupted according to source comments. `receiveHit()` applies damage and transition/interrupt/death logic.
- Assets are under `res/MAGELLAN(improved)/`: phase1 idle/walk/rapierThrust/slash/gun/block/interrupt; phase transition; phase2 idle/walk/dashSlash/raise/hold/down/death/interrupt; bullet, cannon warning/falling/impact, sword effect. `MagellanSprites` loads frame arrays; several tuning comments explicitly say “GUESSES”/“GUESS”, so exact visual alignment is uncertain. Picture: `res/MAGELLAN(improved)/magellan_phase1_idle.png` or phase2 artwork.

### Original `Magellan`

- **NOT FOUND as a current source class.** `PROJECT_CONTEXT_FOR_CLAUDE.md` mentions an older/original Magellan, but current `src/entities` contains only `MagellanImproved.java` and `MagellanSprites.java`; do not document a separate implemented `Magellan` class without historical evidence.

## G. OOP evidence

- Encapsulation: `Player` fields such as `currentHealth`, `attackPhase`, `dashRemaining`, and `ultimateCharge` are private; public methods (`changeHealth`, setters, `isBlocking`, `getHitbox`) mediate access. Evidence: `src/entities/Player.java`, constructor/update/health/input methods.
- Inheritance: `Player extends Entity`; `Enemy extends Entity`; all concrete enemies extend `Enemy`; concrete traps extend `Trap`; `Trap extends GameObject`; `Menu`, `Playing`, `CharacterSelect`, `LevelSelect`, `GameOptions` extend `State`.
- Abstraction: `Entity`, `Enemy`, `Trap`, `BackgroundLayer`, `AmbientCreature`, `FlyingCreature`, `WanderingCreature`, `AmbientLayer`, and `TiledBackgroundLayer` are abstract bases. Example: `Enemy` defines common health/hitbox/animation/AI hooks while concrete classes implement `update()`/animation behavior.
- Polymorphism: `EnemyManager.hitEnemy()` accepts `Enemy` and calls overridden behavior; `if (enemy instanceof MagellanImproved) improved.receiveHit(...) else enemy.hurt(...)`. `BackgroundLayer` references are implemented by multiple layer classes and drawn through common methods.
- Interfaces: `Statemethods` is implemented by all game states; `BackgroundLayer` is implemented by background layers; `AudioOutput` is implemented by `JavaSoundOutput` and `SilentOutput`; `Game implements Runnable`; keyboard/mouse implement AWT listener interfaces.
- Method overriding examples: `Boar.hurt()`, `Monkey.checkPlayerHit()`, `MagellanImproved.receiveHit()`, enemy `update()` methods, state `update/draw/key/mouse` methods, and `GamePanel.paintComponent()`.
- Overloading: `Playing.checkEnemyHit()` has overloads with default damage, explicit damage, hit-target set, and heavy flag; `Game` has normal/test constructors; `HitEffects.trigger()`/helper methods have variants.
- Class hierarchy (main relevant hierarchy):
  ```text
  Entity (abstract)
  ├─ Player
  └─ Enemy (abstract)
     ├─ Alimango
     ├─ Boar
     ├─ Conquistador
     ├─ Monkey
     ├─ Gorilla
     ├─ Espinosa
     └─ MagellanImproved
  GameObject
  └─ Trap (abstract)
     ├─ BambooBouncePad
     ├─ CrumblingPlatformTrap
     └─ VolcanicFireJetTrap
  State
  ├─ Menu
  ├─ CharacterSelect
  ├─ LevelSelect
  ├─ GameOptions
  └─ Playing
  BackgroundLayer (interface)
  ├─ TiledBackgroundLayer (abstract) -> SkyLayer, CloudLayer, ForestLayer -> MountainLayer/SwayingForestLayer
  ├─ ParallaxLayer
  ├─ MoodTintLayer
  ├─ LightShaftLayer
  ├─ NightSkyLayer
  └─ UndergroundLayer
  ```
- Actual pattern evidence: a state-based architecture is present (`Gamestate` + per-state handlers + `Game` switch). A singleton-like active reference exists in `HitEffects.activeInstance`, but it is not a full globally accessorized singleton. `EnemyManager`, `ObjectManager`, and `LevelManager` are manager/coordinator classes. No factory/observer implementation was established; do not claim those patterns.
- Pillar assessment: encapsulation, inheritance, abstraction, and interface use are concrete. Polymorphism is concrete but concentrated in enemies/layers/managers. The code also has many public constants and direct manager coupling, so encapsulation/abstraction are **present but uneven**, not proof of textbook-perfect OOP.

## H. Data-structure and algorithm evidence

- 1D arrays: animation frame arrays (`BufferedImage[]`), frame counts, stage/route arrays, and UI button arrays; examples `EnemyManager.loadEnemyImgs()`, `Constants.PlayerConstants.GetSpriteAmount()`, `ProgressMapUI`. Used for indexed frame stepping and fixed UI/stage lookup.
- 2D arrays: `int[][] lvlData` in `Level`/`Player`/`HelpMethods` for tile collision; `BufferedImage[][]` animation tables in `EnemyManager`; `String[][] modernTilePaths` in editor/loader. Operations are indexed lookup and nested iteration.
- `ArrayList`: levels (`LevelManager.levels`), enemy lists in `EnemyManager`, per-level lists in `Level` (Alimango, Boar, Conquistador, MagellanImproved, Espinosa, Monkey, Gorilla, potions, containers, spikes, traps, cannons), object projectiles, editor decorations/history-related lists. Operations: add/load, iterate/update/draw, remove dead/projectiles.
- `HashSet`: `EnemyManager` default hit target set; prevents duplicate enemy damage during an attack. `Player` uses `Collections.newSetFromMap(new IdentityHashMap<>())` (`attackHitTargets`) for identity-based per-attack hit tracking.
- `HashMap`: `LoadSave.GetModernLevelTiles()` caches image paths to loaded images; `MagellanImproved` caches white silhouettes by `BufferedImage`; `ObjectManager` maps trap type to frame arrays. `SoundManager` uses `EnumMap<Effect, Clip>` for effect lookup.
- `List`/`Map` interfaces: audio manifests, editor options/decorations, level decorations and modern asset paths; concrete structures are mainly `ArrayList`/`HashMap`.
- Queues/deques/stacks/linked lists/priority queues/custom tree/node classes: **NOT FOUND** in current `src` search. `GameEditor` calls its undo/redo collections `undoHistory`/`redoHistory`, but implementation is not a stack type in the inspected declarations; do not label it as `Stack` without checking its exact field declaration.
- Algorithms: tile collision and floor/line-of-sight scanning (`HelpMethods.CanMoveHere`, `IsFloor`, `IsAllTilesClear`, `IsSightClear`); image-pixel level decoding/spawn scanning (`GetLevelData`, `GetPlayerSpawn`, `Get*` entity/object scanners); frame stepping using `aniTick`/`aniIndex` and timed animation definitions; attack cooldown/timer state machines; camera clamping/interpolation; weighted/random attack selection in `MagellanImproved`; random candidate attack selection in `Espinosa`; no general-purpose sorting/searching/pathfinding algorithm found beyond linear scans and tile-clear checks.

## I. Development evidence

- Organization is modular by domain/package; names are mostly PascalCase classes and camelCase methods/fields. Comments range from Javadoc/config comments to tuning notes; some files are heavily commented (`MagellanImproved`, editor), others are terse.
- TODOs: `KeyboardInputs.keyTyped`, `MouseInputs.mouseEntered` contain generated “TODO Auto-generated method stub” comments. Search found no `FIXME` marker in source.
- Explicit tuning/workaround evidence: `MagellanImproved.java` labels several frame maps/impact sizes/sword offsets “GUESSES”/“GUESS”; comments in `Player` describe dash tuning and spawn landing suppression; `Playing` hard-codes boss music engagement ranges (8 and 22 tiles), `GroundLifeLayer` uses a `200.0` UPS argument, and many gameplay values are literal constants. These are magic/tuning numbers, not necessarily bugs.
- Disabled/reserved feature: `MusicPriority.CUTSCENE` comment says no cutscene exists in the music slot, although intro/ending visual scenes do exist. `MusicPriority` and `Encounter` are not proof that a sound track is used in every scene.
- Git exists. `git rev-list --count HEAD` = **162 commits**. First recorded commit: `cacb6a7` on 2026-11-13 (“Initial commit”); latest inspected commit: `696fbc2` on 2026-12-10 (“refactor: streamline EnemyManager and Monkey classes for improved readability and performance”). Milestones include “Add Magellan boss and related features”, “added espinosa miniboss”, “added gorilla”, “Add undo/redo functionality and map resizing feature to GameEditor”, “add story cutscence”, “add ending scene”, “Update level 1 image asset”, and “Update stage 1 to 4 maps”.
- Project notes: `PROJECT_CONTEXT_FOR_CLAUDE.md` documents 32px tiles, 26x14 viewport, source/modern asset split, generated/fallback scenery, boss intro locks, Magellan block/interruption distinctions, editor sidecar formats, and common pitfalls. It explicitly warns no obvious Maven/Gradle build file exists.
- Tests: **NOT FOUND**. No JUnit/TestNG tests, test source tree, or test config was found. `Game` has a test-level constructor/test-mode window path, but that is not an automated test suite.

## J. Hardware/software requirements

- Java runtime/JDK: required, exact version **NOT FOUND**; use a JDK supporting the source language constructs.
- OS: code assumes a desktop AWT/Swing environment and Java Sound device. No OS-specific API/configuration was found; exact supported OS **NOT FOUND**.
- Display: runtime scale is computed from screen usable bounds with 40px horizontal and 80px vertical margins; logical design is 26x14 tiles at 32px before scale. Exact minimum/maximum monitor resolution **NOT FOUND**.
- Input: keyboard and mouse required; gameplay uses A/D, Space, Shift, Q, R, V, Escape, left/right mouse. Audio device is optional in `AudioEngine` comments; gameplay can continue silently if audio loading/device startup fails.
- No PC CPU/GPU/RAM requirement is specified.

## K. Assets inventory

- `res/`: original runtime assets; subfolders `audio`, `buttons`, `charselect`, `continue_ui`, `damage ui`, `lvls`, `MAGELLAN(improved)`, `mapUI`, `menu`, `menuBg`, `mobhp`, `options` plus root atlases.
- Levels: `res/lvls/1.png`–`5.png` (all 5); `.tiles` and `.decorations` sidecars for each; `1.background` present. Level PNG dimensions should be read from the files when preparing layout screenshots; code accepts variable map widths/heights subject to editor limits.
- Character/enemy art: `male_spritesheet.png` (138,550 bytes), `male_spritesheet_continuation.png`, `female_spritesheet.png` (92,312 bytes), `female_lapulapu_spritesheet.png`, `fLapu_attack.png`, `fLapu_ult.png`, `ULT_LAPULAPU.png`; `alimango_spritesheet.png`, `boar_spritesheet.png` (960x256), `conquistador_spritesheet.png`, `monkey_spritesheet.png` (576x192), `gorilla_spritesheet.png` (576x320), `espinosa_spritesheet.png` (1056x576). These are character sprites, not menu art.
- Magellan art: `res/MAGELLAN(improved)/` contains phase 1/2 animation, transition, interrupt, gun bullet, cannon warning/falling/impact, and sword-effect images. Character picture candidates are phase idle/death files.
- Tiles/objects: `res/outside_sprites.png` (classic 32px tile atlas sliced 12x4 in `LevelManager`), `res/objects_sprites.png`, `res/potions_sprites.png`, `res/trap_atlas.png`, `res/cannon_atlas.png`, `res/ball.png`, `res/health_power_bar.png`, plus `pananakop_modern_assets/Platformer`, `Ground`, `Ground Beach`, `Building`, `Environment`, and `traps`.
- Background/menu art: `res/menu/menu_background.png`, `title_logo.png`, `area_title_1.png`–`area_title_5.png`, `res/options_background.png`, `res/menuBg/frames/frame_000.png`–`frame_059.png`, `res/mapUI/**`, and modern `pananakop_modern_assets/Background/**`. `res/Pananakop_Icon.png` is the window icon.
- Audio: `res/audio/music/` has menu, five stage, miniboss, and final-boss WAVs; `ambience/` has five ambience WAVs; `sfx/`, player/female sounds, Espinosa/Gorilla/Magellan/Monkey sound folders contain SFX; `audio_manifest.json` describes the audio catalog. Exact total asset count is **NOT summarized** here because the asset pack contains many decorative files.
- Modern assets inventory counts from the inspected folders: Background 27, Building 61, Environment 109, Ground 256, Ground Beach 256, Platformer 61, TILED_files 18, traps 45 files.

## L. Screenshot checklist

1. Main menu — launch `main.MainClass` and capture `MENU`.
2. Character select — Menu Play/Enter -> `CHARACTER_SELECT`; capture male/female selection.
3. Level select/progress map — Menu Continue -> `LEVEL_SELECT`; capture locked/unlocked nodes.
4. Options screen — Menu Options or the options button; capture volume/music controls.
5. Intro title/dialogue — start a new game and capture `IntroCutscene` title and a dialogue frame.
6. Stage 1 tutorial — reach the first skill gate; capture “WELCOME TO MACTAN” and tutorial HUD.
7. Ordinary combat — reach Alimango/boar/conquistador; capture attack hit/damage numbers.
8. Block/parry — right-click while a regular enemy attacks; capture block/parry feedback.
9. Gorilla miniboss — select/reach Stage 2 and capture boss intro and slam/leap fight.
10. Espinosa miniboss — reach Stage 4 and capture boss UI plus one attack/stagger state.
11. Ultimate — fill the yellow bar by hitting enemies, then press `R`; capture impact/freeze frame.
12. Pause — press `ESC` during gameplay; capture pause overlay.
13. Game over — let player HP reach zero; capture “YOU HAVE FALLEN” and restart/menu controls.
14. Level complete/progress map — clear a level; capture completion overlay, map reveal, and next-level unlock.
15. Final boss/ending — reach Stage 5, defeat MagellanImproved through both phases, capture phase transition, cannon storm, death, and ending title cards.
16. Editor — run `main.MainClass --editor`; capture tile painting, marker/decoration placement, and undo/redo/map resize UI.

## M. Gaps and uncertainty

- Exact Java/JDK version and IDE launch configuration: **NOT FOUND**.
- No Maven/Gradle/plain command-line build recipe is checked in; the exact classpath/working-directory launch command is **UNSURE**.
- No automated tests, test results, performance measurements, or playtest feedback found.
- Exact runtime pixel dimensions depend on the current monitor and `Game.calculateScale()`; no fixed window resolution is encoded.
- Exact invincibility-frame duration and all player damage-source timing need manual code review/playtest; `hitTicks` exists but a single universal I-frame rule was not established.
- Exact level-completion predicate and every overlay button route should be verified in `Playing`/overlay methods and by playtest.
- Editor keyboard shortcuts were not found; mouse UI behavior is evidenced, hotkeys are not.
- Current source has no `Magellan.java`; only `MagellanImproved.java` is implemented. Historical/removed Magellan behavior should not be described as current.
- Some Magellan animation/hitbox values are explicitly labeled “GUESSES”/“GUESS” in source; visual alignment and exact frame semantics need manual confirmation.
- Full per-file image dimensions for every asset, exact level map widths/heights, and exact sprite cell layouts for player/Conquistador were not exhaustively measured.
- Whether all listed asset files are actually reachable/used at runtime versus legacy/unused leftovers is not fully determinable from filenames alone.
- Team must supply human/process facts: author contributions, division of work, design decisions not encoded in source, target JDK/IDE, test cases and results, hardware used, playtest feedback, known bugs, and which screenshots were actually captured.
