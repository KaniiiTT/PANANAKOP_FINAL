package audio;

/** Sound cues used by the Espinosa miniboss. */
public enum EnemySound {
	ATTACK_1("espinosa_attack_1", Group.ATTACK, 80),
	ATTACK_2("espinosa_attack_2", Group.ATTACK, 80),
	ATTACK_3("espinosa_attack_3", Group.ATTACK, 80),
	DASH_1("espinosa_dash_1", Group.DASH, 100),
	DASH_2("espinosa_dash_2", Group.DASH, 100),
	DASH_3("espinosa_dash_3", Group.DASH, 100),
	HURT("espinosa_hurt", Group.CONDITION, 120),
	DEATH("espinosa_death", Group.CONDITION, 500),
	DEATH_FALL("espinosa_death_fall", Group.DEATH, 500),
	IDLE("espinosa_idle", Group.AMBIENCE, 1000),
	WALK_1("espinosa_walk_1", Group.FOOTSTEP, 80),
	WALK_2("espinosa_walk_2", Group.FOOTSTEP, 80),
	RUN_1("espinosa_run_1", Group.FOOTSTEP, 80),
	RUN_2("espinosa_run_2", Group.FOOTSTEP, 80),
	RUN_3("espinosa_run_3", Group.FOOTSTEP, 80),
	MAG_ATTACK_1("magellan_attack_1", Group.ATTACK, 80),
	MAG_ATTACK_2("magellan_attack_2", Group.ATTACK, 80),
	MAG_DASH_1("magellan_dash_1", Group.DASH, 100),
	MAG_DASH_2("magellan_dash_2", Group.DASH, 100),
	MAG_DASH_3("magellan_dash_3", Group.DASH, 100),
	MAG_HURT("magellan_hurt", Group.CONDITION, 120),
	MAG_DEATH("magellan_death", Group.CONDITION, 500),
	MAG_DEATH_FALL("magellan_death_fall", Group.DEATH, 500),
	MAG_IDLE("magellan_idle", Group.AMBIENCE, 1000),
	MAG_WALK_1("magellan_walk_1", Group.FOOTSTEP, 80),
	MAG_WALK_2("magellan_walk_2", Group.FOOTSTEP, 80),
	MAG_INTRO_LAUGH("magellan_intro_laugh", Group.AMBIENCE, 1000),
	MAG_ATTACK_SWING("magellan_attack_swing", Group.ATTACK, 80),
	MAG_GUNSHOT("magellan_gunshot", Group.ATTACK, 80),
	MAG_RAGEFIRE_BULLET("magellan_ragefire_bullet", Group.ATTACK, 80),
	MAG_CANNON_IMPACT("magellan_cannon_impact", Group.IMPACT, 80),
	VOLCANIC_FIRE_JET("volcanic_fire_jet", Group.TRAP, 80),
	GORILLA_ATTACK("gorilla_attack", Group.ATTACK, 80),
	GORILLA_STEP("gorilla_step", Group.FOOTSTEP, 80),
	GORILLA_DEATH("gorilla_death", Group.DEATH, 500),
	MONKEY_ATTACK("monkey_attack", Group.ATTACK, 100),
	CONQUISTADOR_ATTACK("conquistador_attack", Group.ATTACK, 100);

	public enum Group { ATTACK, IMPACT, TRAP, DASH, CONDITION, DEATH, AMBIENCE, FOOTSTEP }

	private final String id;
	private final Group group;
	private final int cooldownMs;

	// Initializes this object.
	EnemySound(String id, Group group, int cooldownMs) {
		this.id = id;
		this.group = group;
		this.cooldownMs = cooldownMs;
	}

	// Performs the id operation.
	public String id() { return id; }
	// Performs the group operation.
	public Group group() { return group; }
	// Performs the cooldownMs operation.
	public int cooldownMs() { return cooldownMs; }
}
