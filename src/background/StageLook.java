package background;

import java.awt.Color;

/**
 * The look of one stage's backdrop: its atmosphere (sky grading, haze, night colour, light beams) and which
 * scenery recipe {@link StageScenery} uses to draw its mountains, hills and forests.
 *
 * Each stage is one entry in {@link #ALL}, so a new stage is one more entry. The values for Stage 1 are exactly the
 * constants {@link ParallaxBackground} always used, so that stage looks the same as before.
 *
 * The stage number is the level index: 0 Barangay Mactan, 1 Forest of Mactan, 2 Mactan Island, 3 Punta Engano,
 * 4 Mactan Liberty Shrine.
 */
public final class StageLook {
    /** The scenery recipes; each one is a different composition, not a recolouring of another. */
    enum Recipe { VILLAGE, DENSE_FOREST, OPEN_ISLAND, ROCKY_OUTPOST, COAST }

    final String name;
    final Recipe recipe;

    // sky: the shared sky picture is graded once per stage (tint, brightness, warmer horizon)
    final Color skyTint;
    final float skyTintAmount;
    final float skyBrightness;
    final Color horizonTint;
    final float horizonAmount;

    // haze laid over the distant scenery, and how far the mountains sink into the night colour
    final Color hazeTint;
    final float hillHaze;
    final float farForestHaze;
    final float midForestHaze;
    final float farMountainNight;
    final float nearMountainNight;

    final float lightShaftAlpha;

    // Initializes this object.
    private StageLook(String name, Recipe recipe, Color skyTint, float skyTintAmount, float skyBrightness,
            Color horizonTint, float horizonAmount, Color hazeTint, float hillHaze, float farForestHaze,
            float midForestHaze, float farMountainNight, float nearMountainNight, float lightShaftAlpha) {
        this.name = name;
        this.recipe = recipe;
        this.skyTint = skyTint;
        this.skyTintAmount = skyTintAmount;
        this.skyBrightness = skyBrightness;
        this.horizonTint = horizonTint;
        this.horizonAmount = horizonAmount;
        this.hazeTint = hazeTint;
        this.hillHaze = hillHaze;
        this.farForestHaze = farForestHaze;
        this.midForestHaze = midForestHaze;
        this.farMountainNight = farMountainNight;
        this.nearMountainNight = nearMountainNight;
        this.lightShaftAlpha = lightShaftAlpha;
    }

    /** Stage 1 keeps the original values: no sky grading at all. */
    private static final StageLook BARANGAY = new StageLook("Barangay Mactan", Recipe.VILLAGE,
            Color.WHITE, 0f, 1f, Color.WHITE, 0f,
            new Color(185, 196, 230), 0.20f, 0.45f, 0.18f, 0.58f, 0.68f, 0.14f);

    /** Dark, rich greens under a greener, dimmer sky; haze stays thin so the forest feels close. */
    private static final StageLook FOREST = new StageLook("Forest of Mactan", Recipe.DENSE_FOREST,
            new Color(70, 110, 92), 0.26f, 0.86f, Color.WHITE, 0f,
            new Color(150, 178, 170), 0.16f, 0.34f, 0.14f, 0.62f, 0.72f, 0.22f);

    /** A bright, exposed, slightly dusty sky: warm horizon, wide haze, hardly any light beams. */
    private static final StageLook ISLAND = new StageLook("Mactan Island", Recipe.OPEN_ISLAND,
            new Color(232, 205, 160), 0.16f, 1.0f, new Color(246, 208, 160), 0.22f,
            new Color(222, 204, 178), 0.30f, 0.40f, 0.22f, 0.55f, 0.65f, 0.08f);

    /** Heavy, darker and a little red at the horizon: a hostile outpost. */
    private static final StageLook ENGANO = new StageLook("Punta Engano", Recipe.ROCKY_OUTPOST,
            new Color(150, 112, 120), 0.30f, 0.78f, new Color(196, 122, 92), 0.24f,
            new Color(176, 152, 164), 0.34f, 0.42f, 0.26f, 0.66f, 0.76f, 0.04f);

    /** A dramatic dusk-like sky over the sea, with a glowing horizon. */
    private static final StageLook SHRINE = new StageLook("Mactan Liberty Shrine", Recipe.COAST,
            new Color(96, 112, 196), 0.18f, 0.94f, new Color(255, 168, 118), 0.42f,
            new Color(206, 186, 210), 0.26f, 0.30f, 0.20f, 0.60f, 0.70f, 0.12f);

    private static final StageLook[] ALL = { BARANGAY, FOREST, ISLAND, ENGANO, SHRINE };

    public static final int STAGE_COUNT = ALL.length;

    /** The look for a level index; an index outside 0..4 is held to the nearest stage. */
    public static StageLook forStage(int levelIndex) {
        return ALL[Math.max(0, Math.min(ALL.length - 1, levelIndex))];
    }

    /** The stage number (0..4) a level index maps to. */
    public static int clampStage(int levelIndex) {
        return Math.max(0, Math.min(ALL.length - 1, levelIndex));
    }

    // Returns or checks getName.
    public String getName() {
        return name;
    }

    /** True when the sky picture needs grading (Stage 1 does not, so it keeps its original pixels). */
    boolean gradesSky() {
        return skyTintAmount > 0f || horizonAmount > 0f || skyBrightness != 1f;
    }
}
