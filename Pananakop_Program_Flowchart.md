# Pananakop Program Flowchart

```mermaid
flowchart TD
    A([Start]) --> B{--editor argument?}
    B -- Yes --> C[GameEditor.main]
    C --> C1[Edit and save level data]
    C1 --> C

    B -- No --> D[MainClass creates Game]
    D --> E[Initialize Menu, Options, CharacterSelect, LevelSelect and Playing]
    E --> F[Create GamePanel and GameWindow]
    F --> G[Start game loop]

    G --> H{Loop running?}
    H -- No --> Z([Exit])
    H -- Yes --> I[Calculate update and frame timing]
    I --> J[Game.update]
    I --> K[GamePanel.repaint]

    J --> L{Gamestate}
    L -- MENU --> M[Update Menu]
    L -- CHARACTER_SELECT --> N[Update CharacterSelect]
    L -- LEVEL_SELECT --> O[Update LevelSelect]
    L -- OPTIONS --> P[Update GameOptions]
    L -- PLAYING --> Q[Update Playing]
    L -- QUIT --> Z

    K --> R[Game.render]
    R --> S{Gamestate}
    S -- MENU --> S1[Draw menu]
    S -- CHARACTER_SELECT --> S2[Draw character selection]
    S -- LEVEL_SELECT --> S3[Draw level selection]
    S -- OPTIONS --> S4[Draw options]
    S -- PLAYING --> S5[Draw gameplay]

    M --> M1{Menu choice}
    M1 -- Play --> N
    M1 -- Continue --> O
    M1 -- Options --> P
    M1 -- Exit --> Z

    N --> N1[Choose character]
    N1 --> N2[Load selected level]
    N2 --> N3[Start intro cutscene]
    N3 --> Q

    O --> O1{Level unlocked?}
    O1 -- No --> O
    O1 -- Yes --> O2[Load selected level]
    O2 --> Q

    Q --> Q1{Ending or intro scene active?}
    Q1 -- Yes --> Q2[Update active scene]
    Q1 -- No --> Q3{Paused, completed, game over or dying?}
    Q3 -- Yes --> Q4[Update corresponding overlay/state]
    Q3 -- No --> Q5[Update background]
    Q5 --> Q6[Update level manager]
    Q6 --> Q7[Update objects and traps]
    Q7 --> Q8[Update player]
    Q8 --> Q9[Update enemies]
    Q9 --> Q10[Update effects, tutorial, boss UI and music]
    Q10 --> Q11{Final boss defeated?}
    Q11 -- No --> R
    Q11 -- Yes --> Q12[Play ending scene]
    Q12 --> Q13[Return to menu]
    Q13 --> M

    S5 --> T1[Draw parallax background]
    T1 --> T2[Draw level and decorations]
    T2 --> T3[Draw ground life]
    T3 --> T4[Draw player]
    T4 --> T5[Draw enemies]
    T5 --> T6[Draw objects and traps]
    T6 --> T7[Draw player and boss UI]
    T7 --> T8{Overlay active?}
    T8 -- Pause --> T9[Draw pause overlay]
    T8 -- Game over --> T10[Draw game-over overlay]
    T8 -- Level completed --> T11[Draw completion overlay]
    T8 -- None --> H
    T9 --> H
    T10 --> H
    T11 --> H

    U[KeyboardInputs and MouseInputs] --> V{Gamestate}
    V -- Menu/setup --> W[Send event to active menu state]
    V -- Playing --> X[Send event to Playing]
    X --> X1[Move, jump, attack, block, dash, ultimate or pause]
    X1 --> Q

    T11 --> Y[ProgressMapUI.drawFullMap]
    Y --> Y1[Reveal fog]
    Y1 --> Y2[Animate route flow]
    Y2 --> Y3{Continue selected?}
    Y3 -- No --> Y
    Y3 -- Yes --> Y4[Record completion and unlock next level]
    Y4 --> Y5[Load next level and reset gameplay]
    Y5 --> Q

    Q --> MM[ProgressMapUI.drawMiniMap during gameplay]
```
