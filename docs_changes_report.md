# Pananakop DSA/OOP Changes Report

## Task 1 — Queue: player attack input buffering — DONE

- **Files created:** None.
- **Files modified:** `src/entities/Player.java`, `src/gamestates/Playing.java`, `src/utilz/Constants.java`.
- **New names:** `Player.bufferAttackPress()`, `Player.getBufferedAttackCount()`, `Player.clearBufferedAttacks()`, `Player.discardExpiredBufferedAttacks()`, `Player.startBufferedAttackIfAvailable()`; constants `MAX_BUFFERED_ATTACKS` and `BUFFERED_ATTACK_LIFETIME_TICKS`.
- **Data structure:** `Queue<Integer> bufferedAttackPresses` using `ArrayDeque`, in `Player`.
- The queue stores the update tick for clicks that arrive during the active part of a swing and would previously be ignored.
- It keeps at most two clicks and discards entries older than 50 update ticks; pausing also clears the queue.
- When the swing finishes, a valid entry is polled and starts through `beginAttackPhase`, preserving combo sounds, hit-target reset, hit frames, and chain progression.
- The existing same-swing `attackQueued` behavior remains unchanged; block, dash, ultimate, death, and reset clear the new queue.
- **See it in game:** Start a level and click the left mouse button during an attack swing; the next swing starts automatically. `getBufferedAttackCount()` is available for debugging and adds no HUD.

## Task 2 — Queue: boss attack order — DONE

- **Files created:** None.
- **Files modified:** `src/entities/Espinosa.java`, `src/entities/MagellanImproved.java`.
- **New names:** `Espinosa.ATTACK_PATTERN`, `Espinosa.upcomingAttacks`, `Espinosa.refillAttackQueue()`; `MagellanImproved.PHASE1_PATTERN`, `MagellanImproved.PHASE2_PATTERN`, `MagellanImproved.upcomingAttacks`, and `MagellanImproved.refillAttackQueue()`.
- **Data structure:** Each boss owns a `Queue<Attack>` backed by `ArrayDeque`.
- Espinosa refills a readable six-attack pattern; Magellan refills separate phase 1 and more aggressive phase 2 patterns.
- At choice time, the next attack is polled. If it is invalid because of range, cooldown, or the existing repeat rule, it is re-queued and the old fallback selection logic handles that decision.
- Phase transition, reset, and death clear or refill queues as appropriate; damage, telegraph, hit, cooldown, interrupt, and animation rules remain in the existing code.
- **See it in game:** Progress through a level containing Espinosa or Magellan; observe their attacks follow the defined pattern when those attacks are valid, while normal range/cooldown behavior still applies.

## Task 3 — Linked List: level progression — DONE

- **Files created:** `src/levels/LevelNode.java`, `src/levels/LevelList.java`.
- **Files modified:** `src/levels/LevelManager.java`, `src/gamestates/LevelSelect.java`.
- **New names:** `LevelNode`; `LevelList.addLast()`, `get()`, `getFirst()`, `getLast()`, `size()`, `hasNext()`, `hasPrev()`, and `iterator()`; `LevelManager.getLevelList()`.
- **Data structure:** Hand-written doubly linked list with `head`, `tail`, `size`, and node `prev`/`next` references.
- `LevelManager.levels` remains the original `ArrayList`; the list mirrors the same level objects and keeps all existing index getters and loading behavior.
- Level-select keyboard navigation follows node links and still clamps at the first node and at the last unlocked level.
- Stage names come from the existing `StageLook` names; Preferences unlock persistence and selected level indexes are unchanged.
- **See it in game:** Open Level Select and use Up/Left or Down/Right; Enter and mouse selection still start the same level index, and locked stages remain unavailable.

## Task 4 — Abstraction/inheritance: `Boss` — DONE

- **Files created:** `src/entities/Boss.java`.
- **Files modified:** `src/entities/Enemy.java`, `src/entities/EnemyManager.java`, `src/entities/Gorilla.java`, `src/entities/Espinosa.java`, `src/entities/MagellanImproved.java`, `src/ui/BossUI.java`.
- **New names:** abstract `Boss`; `Boss.isBoss()`, `Boss.getBossName()`, and polymorphic `Enemy.receiveHit()` / `Boss.receiveHit()`.
- Gorilla, Espinosa, and MagellanImproved now extend `Boss`; their subclass-specific health, attacks, AI, animations, intro handling, and death handling remain in their classes.
- `EnemyManager.hitEnemy()` now calls `enemy.receiveHit()` without an `instanceof MagellanImproved`; Magellan’s override preserves its directional block and interrupt behavior.
- BossUI obtains the displayed boss name through `getBossName()` while retaining its existing class-specific dialogue and cinematic rules.
- **See it in game:** Enter any boss encounter to see the same boss bar, name, intro lock, damage, and attack behavior through the new shared abstraction.

## Commits

- Task 1: `f0fd7dd` — Add buffered player attack queue
- Task 1 follow-up: `e8d4ccb` — Clear buffered attacks when pausing
- Task 2: `7369228` — Add predictable boss attack queues
- Task 3: `84006a2` — Add linked list level navigation
- Task 4: `7c2751b` — Introduce shared Boss abstraction

## Verification and limitations

- After each task, all `.java` files under `src` were compiled with plain `javac -d out -sourcepath src ...`.
- All four task compile checks plus the final compile passed, and each temporary output directory was deleted.
- The game was not launched interactively in this environment, so live gameplay, sound, animation timing, and Preferences persistence were not manually exercised.
- No intentional gameplay-value changes were made. The only behavior additions are buffered player clicks, patterned boss choices when valid, linked-list-backed level-select navigation, and polymorphic boss hit dispatch.
- New classes are used by `LevelManager`/`LevelSelect` (`LevelList`, `LevelNode`) and by the boss classes/`EnemyManager`/`BossUI` (`Boss`).

## Undo commands

Run these commands from the project root if the presentation build needs to return to the original branch:

```powershell
git status
git switch main
git branch -D dsa-oop-upgrades
```

The commands leave `main` unchanged and remove only the upgrade branch and its commits. If you want to keep the branch for later, omit the final `git branch -D dsa-oop-upgrades` command.
