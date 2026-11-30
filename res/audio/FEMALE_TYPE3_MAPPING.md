# Female Lapu-Lapu audio: RPG Voice Starter Pack, Type 3

Voice clips by Cici Fyre (https://cicifyre.itch.io/). Type 3 clips only. Converted from 32-bit float to 16-bit PCM,
mono, 44.1 kHz, level raised so the peak is -1.5 dBFS (the pack ships at -9 dBFS). Nothing else was edited.

Mapping is by clip name and measured properties (length, pitch, level); the clips were not listened to.
Fantasy / elemental clips (fire, ice, blizzard, tornado, cyclone, hellstorm, aqua, water, wind, twister, bubbles, burn,
freeze, corruption, curse, hex) were not used.

## Replaced (female only)
| Game event (PlayerSound) | Female sound id | Type 3 clip |
|---|---|---|
| JUMP | player_female_jump | jump1 |
| DOUBLE_JUMP | player_female_double_jump (new id, was sharing player_female_jump) | jump2 |
| ATTACK_1 | player_female_attack1 | attack1 |
| ATTACK_2 | player_female_attack2 | attack2 |
| ATTACK_3 | player_female_attack3 | attack3 |
| ATTACK_4 | player_female_attack4 | attack3 (only 3 attack clips exist for 4 swings) |
| HURT | player_female_hurt (new id, was using the male player_hurt) | damaged1 |
| HEAL | player_female_heal (new id, was using male player_heal, whose file does not exist) | healed1 |
| ULTIMATE (impact) | player_female_ultimate | attack3 (closest battle cry; same recording as attack 3/4) |

## No suitable Type 3 clip: left exactly as before
DASH (player_female_dash), BLOCK (player_female_block), SLASH_HIT (player_female_hit), DEATH (player_female_death),
VICTORY (player_female_victory): still the previous female files.
PARRY, LAND_SOFT, LAND_HARD, SPECIAL_CHARGE (ultimate charge): the game uses male ids whose WAV files do not exist,
so they are silent for both characters. SPECIAL_RELEASE is never triggered by the game.

Unused Type 3 clips: attack/jump/damaged/healed variants not mapped (damaged2, damaged3, healed2, healed3, jump3,
heal, cure) and all elemental/spell clips.
