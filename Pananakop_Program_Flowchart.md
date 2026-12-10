# Pananakop Program Flowchart

The diagram below follows the current Java implementation. The normal game loop targets 200 updates per second and 120 repaint requests per second in `Game.run()`.

```mermaid
flowchart TD
    A([MainClass.main(args)]) --> B{args[0] is --editor?}
    B -- Yes --> C[mapEditor.MapEditor.main(args)]
    C --> C1[Create MapEditor on Swing EDT]
    C1 --> C2[Edit tiles, markers, objects, backgrounds and decorations]
    C2 --> C3[Open/save map files and sidecar data]
    C3 --> C2

    B -- No --> D[SwingUtilities.invokeLater]
    D --> E[new Game()]
    E --> E1[Create Menu, Playing, GameOptions, CharacterSelect, LevelSelect]
    E1 --> E2[Load saved unlockedLevelCount from Preferences]
    E2 --> E3[Create GamePanel and GameWindow]
    E3 --> F[Start Game.run loop]

    F --> G{running?}
    G -- No --> Z([Exit])
    G -- Yes --> H[Accumulate update and frame timing]
    H --> I{deltaU >= 1?}
    I -- Yes --> J[Compute realDeltaTime, capped at 0.1 seconds]
    J --> K[Game.update(realDeltaTime)]
    K --> L{Gamestate.state}
    L -- MENU --> M[SoundManager.musicMenu; menu.update]
    L -- CHARACTER_SELECT --> N[SoundManager.musicMenu; characterSelect.update]
    L -- LEVEL_SELECT --> O[SoundManager.musicMenu; levelSelect.update]
    L -- OPTIONS --> P[SoundManager.musicMenu; gameOptions.update]
    L -- PLAYING --> Q[playing.update(dt)]
    L -- QUIT/default --> R[SoundManager.shutdown; close test window or System.exit]
    I -- No --> U[No update this loop pass]
    M --> V[Continue loop]
    N --> V
    O --> V
    P --> V
    Q --> V
    R --> Z
    U --> W

    H --> X{deltaF >= 1?}
    X -- Yes --> Y[GamePanel.repaint]
    X -- No --> W
    Y --> W
    W --> G

    M --> M1{Menu choice}
    M1 -- New game --> N
    M1 -- Continue --> O
    M1 -- Options --> P
    M1 -- Exit --> R

    N --> N1[Choose character]
    N1 --> N2[Game.chooseCharacter: Playing.startLevel(selectedLevelIndex)]
    N2 --> N3[Set sprite sheet and start intro cutscene]
    N3 --> Q

    O --> O1{LevelSelect keyboard/mouse event}
    O1 -- Previous --> O2[LevelList.prev; clamp at first node]
    O1 -- Next --> O3[LevelList.next only while next index is unlocked]
    O1 -- Enter/click unlocked --> O4[Game.startUnlockedLevel]
    O1 -- Escape/back --> M
    O4 --> O5[Playing.startLevel; state = PLAYING]
    O5 --> Q

    Q --> Q0{Ending scene active?}
    Q0 -- Yes --> Q1[endingScene.update(dt); return]
    Q0 -- No --> Q2{Intro cutscene active?}
    Q2 -- Yes --> Q3[introCutscene.update(dt); return]
    Q2 -- No --> Q4[Update music pause state, damage UI, hit effects, flashes and ultimate timers]
    Q4 --> Q5{hitEffects frozen OR ultimate world frozen?}
    Q5 -- Yes --> Q6[Return; gameplay simulation does not advance]
    Q5 -- No --> Q7{paused?}
    Q7 -- Yes --> Q8[pauseOverlay.update]
    Q7 -- No --> Q9{level completed?}
    Q9 -- Yes --> Q10[levelCompletedOverlay.update(dt)]
    Q9 -- No --> Q11{game over?}
    Q11 -- Yes --> Q12[gameOverOverlay.update]
    Q11 -- No --> Q13{player dying?}
    Q13 -- Yes --> Q14[player.update only]
    Q13 -- No --> Q15[Update title, parallax, LevelManager and objects]
    Q15 --> Q16[player.update]
    Q16 --> Q17[Update ground-life layer]
    Q17 --> Q18[enemyManager.update]
    Q18 --> Q19{Final level AND Magellan defeated?}
    Q19 -- Yes --> Q20[startEndingScene; return]
    Q19 -- No --> Q21[Update tutorial guide if present]
    Q21 --> Q22[Update BossUI, music and camera border]

    Q10 --> Cmp[Level-completion overlay]
    Cmp --> Cmp1{Continue pressed?}
    Cmp1 -- Yes --> Cmp2[Show ProgressMapUI and begin route transition]
    Cmp1 -- No --> Cmp
    Cmp2 --> Cmp3{Route transition complete?}
    Cmp3 -- No --> Cmp2
    Cmp3 -- Yes --> Cmp4[playing.loadNextLevel]
    Cmp4 --> Cmp5[resetAll; record completion; save unlock; load next level]
    Cmp5 --> Q
    Cmp --> Cmp6{Main Menu pressed?}
    Cmp6 -- Yes --> Cmp7[resetAll; state = MENU]
    Cmp7 --> M

    Q12 --> GO[Game-over overlay]
    GO --> GO1{Restart pressed?}
    GO1 -- Yes --> GO2[playing.resetAll; remain in PLAYING]
    GO1 -- No --> GO3{Main Menu or Escape?}
    GO3 -- Yes --> GO4[playing.resetAll; state = MENU]
    GO3 -- No --> GO
    GO2 --> Q
    GO4 --> M

    Q20 --> END[startEndingScene]
    END --> END1[endingScene.start with player and floor probe]
    END1 --> END2{Ending callback}
    END2 --> END3[resetAll; state = MENU]
    END3 --> M

    T[KeyboardInputs / MouseInputs] --> T1{Active state}
    T1 -- Menu/select/options --> T2[Forward event to active state]
    T1 -- Playing --> T3[Playing key/mouse handler]
    T3 --> T4[Move, jump, attack, block, dash, ultimate, pause or overlay action]
    T4 --> Q

    T3 --> AT[Left mouse attack]
    AT --> AT1[Player.setAttacking]
    AT1 --> AT2{Attack active?}
    AT2 -- No --> AT3[beginAttackPhase; horizontal unless chain grace selects vertical]
    AT2 -- Yes, late threshold --> AT4[Set existing attackQueued continuation]
    AT2 -- Yes, early threshold --> AT5[Queue timestamp in ArrayDeque; max 2; lifetime 50 update ticks]
    AT3 --> AT6[Animation hit frames call Playing.checkEnemyHit]
    AT4 --> AT6
    AT5 --> AT6
    AT6 --> AT7[EnemyManager.hitEnemy; receiveHit; damage UI/flash/effects]
    AT7 --> AT8{Swing finishes?}
    AT8 -- Yes --> AT9[Discard expired entries; poll buffered attack if valid]
    AT9 --> AT3

    BOSS[Boss update] --> BOSS1[Espinosa or MagellanImproved state machine]
    BOSS1 --> BOSS2[Refill ArrayDeque attack pattern when empty]
    BOSS2 --> BOSS3{Queued attack valid?}
    BOSS3 -- Yes --> BOSS4[Use queued attack]
    BOSS3 -- No --> BOSS5[Re-queue it and use existing fallback selection]
    BOSS4 --> BOSS6[Telegraph, attack, recover/interrupt]
    BOSS5 --> BOSS6
    BOSS6 --> BOSS7{Magellan phase 1 health <= half?}
    BOSS7 -- Yes --> BOSS8[Transition animation; clear/refill phase-2 queue]
    BOSS7 -- No --> BOSS1
```

## Current implementation notes

- The editor entry point is `mapEditor.MapEditor`, not `GameEditor`.
- `Playing.update(float dt)` checks ending scene, intro cutscene, effect freeze, pause, level completion, game over, and player-dying branches before normal gameplay simulation.
- Level selection uses the custom `levels.LevelList` and `levels.LevelNode`; locked levels remain unavailable through `Game.startUnlockedLevel`.
- Player attack buffering uses `Queue<Integer> bufferedAttackPresses` backed by `ArrayDeque`; entries expire after 50 update ticks and at most two are retained.
- Espinosa and MagellanImproved use `ArrayDeque` attack queues. Espinosa validates cooldown/range/repeat rules; Magellan validates configured range/repeat weight and is gated by its global cooldown before choice.
- `EnemyManager.hitEnemy()` dispatches through `Enemy.receiveHit()`; `MagellanImproved` overrides that method for directional block behavior.
