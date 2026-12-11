package audio;

/**
 * Every sound the player character can make, with the rules that keep them tidy. Only sounds for actions that
 * really exist in the game are listed (there is no wall sliding or wall jumping, so no sound for them).
 *
 * <p>A sound in an exclusive {@link Group} cuts off the previous sound of that group, so, for example, two attack
 * swings in quick succession never pile up. {@code cooldownMs} is the shortest time allowed between two plays of
 * the same sound, a second line of defence against an event that fires on consecutive frames.
 */
public enum PlayerSound {
	JUMP("player_jump", "player_female_jump", Group.JUMP, 60),
	DOUBLE_JUMP("player_double_jump", "player_female_double_jump", Group.JUMP, 60),
	LAND_SOFT("player_land_soft", Group.LAND, 120),
	LAND_HARD("player_land_hard", Group.LAND, 120),
	DASH("player_dash", "player_female_dash", Group.DASH, 150),
	ATTACK_1("player_attack_1", "player_female_attack1", Group.ATTACK, 60),
	ATTACK_2("player_attack_2", "player_female_attack2", Group.ATTACK, 60),
	ATTACK_3("player_attack_3", "player_female_attack3", Group.ATTACK, 60),
	ATTACK_4("player_attack_4", "player_female_attack4", Group.ATTACK, 60),
	SLASH_HIT("player_slash_hit", "player_female_hit", Group.SLASH_HIT, 70),
	BLOCK("player_block", "player_female_block", Group.GUARD, 250),
	PARRY("player_parry", Group.GUARD, 250),
	HURT("player_hurt", "player_female_hurt", Group.CONDITION, 150),
	DEATH("player_death", "player_female_death", Group.CONDITION, 1500),
	HEAL("player_heal", "player_female_heal", Group.HEAL, 300),
	SPECIAL_CHARGE("player_special_charge", Group.SPECIAL, 300),
	SPECIAL_RELEASE("player_special_release", Group.SPECIAL, 300),
	ULTIMATE("player_ultimate", "player_female_ultimate", Group.SPECIAL, 300),
	VICTORY("player_victory", "player_female_victory", Group.CONDITION, 1000);

	/** Sounds in the same group cut each other off. */
	public enum Group { JUMP, LAND, DASH, ATTACK, SLASH_HIT, GUARD, CONDITION, HEAL, SPECIAL }

	private final String id;
	private final String femaleId;
	private final Group group;
	private final int cooldownMs;

	// Initializes this object.
	PlayerSound(String id, Group group, int cooldownMs) {
		this(id, null, group, cooldownMs);
	}

	// Initializes this object.
	PlayerSound(String id, String femaleId, Group group, int cooldownMs) {
		this.id = id;
		this.femaleId = femaleId;
		this.group = group;
		this.cooldownMs = cooldownMs;
	}

	/** The id in audio_manifest.json (the file is res/audio/sfx/&lt;id&gt;.wav). */
	public String id() {
		return id;
	}

	// Performs the id operation.
	public String id(boolean female) {
		return female && femaleId != null ? femaleId : id;
	}

	// Performs the group operation.
	public Group group() {
		return group;
	}

	// Performs the cooldownMs operation.
	public int cooldownMs() {
		return cooldownMs;
	}
}
