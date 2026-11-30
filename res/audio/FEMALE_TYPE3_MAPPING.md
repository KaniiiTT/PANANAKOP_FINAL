# Female Lapu-Lapu audio: RPG Voice Starter Pack, Type 3

Voice clips by Cici Fyre (https://cicifyre.itch.io/). Type 3 clips only. Converted from 32-bit float to 16-bit PCM,
mono, 44.1 kHz, level raised so the peak is -1.5 dBFS (the pack ships at -9 dBFS). Nothing else was edited.

Mapping is by clip name and measured properties (length, pitch, level); the clips were not listened to.
Fantasy / elemental clips (fire, ice, blizzard, tornado, cyclone, hellstorm, aqua, water, wind, twister, bubbles, burn,
freeze, corruption, curse, hex) were not used.

## Replaced (female only)
| Game event (PlayerSound) | Female sound id | Type 3 clip |
|---|---|---|
| JUMP | player_female_jump / player_female_jump3 | jump1 / jump3 (alternates on normal female jumps) |
| DOUBLE_JUMP | player_female_double_jump (new id, was sharing player_female_jump) | jump2 |
| ATTACK_1 | player_female_attack1 | attack1 |
| ATTACK_2 | player_female_attack2 | attack2 |
| ATTACK_3 | player_female_attack3 | attack3 |
| ATTACK_4 | player_female_attack4 | attack3 (only 3 attack clips exist for 4 swings) |
| HURT | player_female_hurt / player_female_hurt2 / player_female_hurt3 | damaged1 / damaged2 / damaged3 (cycles on female hurt events) |
| HEAL | player_female_heal / player_female_heal2 / player_female_heal3 | healed1 / healed2 / healed3 (cycles on female heal events) |
| ULTIMATE (impact) | player_female_ultimate | attack3 (closest battle cry; same recording as attack 3/4) |

## No suitable Type 3 clip: left exactly as before
DASH (player_female_dash), BLOCK (player_female_block), SLASH_HIT (player_female_hit), DEATH (player_female_death),
VICTORY (player_female_victory): still the previous female files.
PARRY, LAND_SOFT, LAND_HARD, SPECIAL_CHARGE (ultimate charge): the game uses male ids whose WAV files do not exist,
so they are silent for both characters. SPECIAL_RELEASE is never triggered by the game.

Unused Type 3 clips: heal, cure, and all elemental/spell clips. Female normal jumps alternate between jump1 and jump3; double jump remains jump2. Female hurt and heal events cycle through their three matching recordings. Male playback is unchanged.


## Remaining voice-pack gaps
Type 3 has no dedicated dash, block, death, or victory voice recording. Those existing female sound files are left unchanged rather than assigning unrelated clips. The existing ultimate voice remains attack3 because the pack has no separate non-elemental ultimate vocalization.
