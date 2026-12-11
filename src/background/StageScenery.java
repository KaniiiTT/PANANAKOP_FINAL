package background;

import java.awt.image.BufferedImage;
import java.util.Random;

import background.TropicalScenery.Canvas;
import background.TropicalScenery.Palette;
import background.TropicalScenery.Wobble;

/**
 * Draws the scenery of every stage, in code, once, when the stage's backdrop is built.
 *
 * Stage 1 keeps the pictures {@link TropicalScenery} always made. The other stages are different compositions, drawn
 * with the same pixel helpers, 960x544 grid and small palettes, so they look like the same game:
 * <ul>
 * <li>Forest of Mactan: forest-covered mountains, canopy hills, a re-coloured far and near forest and a crowded middle
 * forest with a few giant trees;</li>
 * <li>Mactan Island: open land, low pale mountains, hills with distant camps (tents, palisades, a watchtower, flags),
 * scattered palms and a low shrub line;</li>
 * <li>Punta Engano: jagged rocky ranges, strata cliffs, bare hills with a distant outpost and standing stones, and
 * sparse scrub;</li>
 * <li>Mactan Liberty Shrine: a sea with a horizon, islands and ships, headlands, coastal cliffs and a few shore palms.</li>
 * </ul>
 * Every picture is periodic along x (it wraps through {@link Canvas#set}), so the layers never show a seam, and a fixed
 * seed makes each stage look the same on every start. Nothing here runs while playing.
 */
final class StageScenery {
    private static final int W = TropicalScenery.WIDTH;
    private static final int H = TropicalScenery.HEIGHT;

    /** The six pictures a stage's scenery layers scroll. */
    static final class Set {
        final BufferedImage farMountain;
        final BufferedImage nearMountain;
        final BufferedImage hills;
        final BufferedImage farForest;
        final BufferedImage midForest;
        final BufferedImage nearForest;

        Set(BufferedImage farMountain, BufferedImage nearMountain, BufferedImage hills, BufferedImage farForest,
                BufferedImage midForest, BufferedImage nearForest) {
            this.farMountain = farMountain;
            this.nearMountain = nearMountain;
            this.hills = hills;
            this.farForest = farForest;
            this.midForest = midForest;
            this.nearForest = nearForest;
        }
    }

    // ------------------------------------------------------------------ palettes (light, body, dark, deep, trunk, trunk dark)

    // Forest of Mactan: darker, richer, bluer-green than Stage 1
    private static final Palette F_FAR_MTN = new Palette(0x74988F, 0x62877F, 0x547870, 0x486A66, 0, 0);
    private static final Palette F_NEAR_MTN = new Palette(0x5F8B6E, 0x4F7A62, 0x426B58, 0x385E52, 0, 0);
    private static final Palette F_HILL = new Palette(0x5E9159, 0x4D7F4E, 0x3F6C47, 0x335C3F, 0, 0);
    private static final Palette F_MID = new Palette(0x5F9858, 0x4A804D, 0x3C6B45, 0x2F5A3C, 0x4F4338, 0x3C3229);
    private static final Palette F_NEAR = new Palette(0x72AA5C, 0x5A9250, 0x447744, 0x2F5A3A, 0x4A3F36, 0x3A3029);
    private static final int[] F_FAR_RAMP = { 0x24483E, 0x335F4C, 0x467A5C, 0x5E946C };
    private static final int[] F_NEAR_RAMP = { 0x1D4230, 0x2E5F38, 0x468046, 0x6CA85A };

    // Mactan Island: warm, pale, open
    private static final Palette I_FAR_MTN = new Palette(0xB0B4C6, 0xA0A6BE, 0x9098B4, 0x8890AC, 0, 0);
    private static final Palette I_NEAR_MTN = new Palette(0x9DB2A8, 0x8CA498, 0x7E9789, 0x728B80, 0, 0);
    private static final Palette I_HILL = new Palette(0xA9BA8E, 0x97AA82, 0x869A76, 0x768A6C, 0, 0);
    private static final Palette I_FAR_PALM = new Palette(0x92A08F, 0x879584, 0x7D8B7B, 0x748272, 0x7C7F78, 0x6E7169);
    private static final Palette I_MID = new Palette(0x9CB46E, 0x86A065, 0x728C58, 0x5F7A4B, 0x756650, 0x62543F);
    private static final Palette I_NEAR = new Palette(0xA8C070, 0x90AB66, 0x739158, 0x5D7A4A, 0x6A5B47, 0x574A38);
    private static final Palette I_SIL = new Palette(0x8A8CA2, 0x7C7F98, 0x6E728E, 0x62668A, 0, 0);

    // Punta Engano: cold greys, dark scrub, rust accents
    private static final Palette E_FAR_MTN = new Palette(0x9A92AA, 0x8A8299, 0x7C748B, 0x726A84, 0, 0);
    private static final Palette E_NEAR_MTN = new Palette(0x8A7F86, 0x7A6F78, 0x6C626C, 0x605766, 0, 0);
    private static final Palette E_HILL = new Palette(0x7E8672, 0x6F7765, 0x626A5A, 0x575E52, 0, 0);
    private static final Palette E_SCRUB = new Palette(0x7C8C66, 0x6A7A5A, 0x5A694E, 0x4C5A44, 0x5C5048, 0x4B4039);
    private static final Palette E_NEAR = new Palette(0x6F8A58, 0x5C7650, 0x4B6244, 0x3C5038, 0x54483E, 0x433830);
    private static final Palette E_SIL = new Palette(0x6C6474, 0x5E5768, 0x524C5E, 0x484254, 0, 0);

    // Mactan Liberty Shrine: sea blues, rock, sparse green
    private static final Palette C_ISLAND_FAR = new Palette(0xA9B8D2, 0x9AACC8, 0x8DA0BE, 0x8396B6, 0, 0);
    private static final Palette C_HEADLAND = new Palette(0x7F95AC, 0x6F869F, 0x617990, 0x566D86, 0x6A6670, 0x58545E);
    private static final Palette C_CLIFF = new Palette(0x8C8B94, 0x7C7B86, 0x6C6C78, 0x5E5E6C, 0, 0);
    private static final Palette C_PALM = new Palette(0x6F8A78, 0x627C6C, 0x566F61, 0x4A6256, 0x6A6256, 0x575045);
    private static final Palette C_MID = new Palette(0x7F9A74, 0x6D8964, 0x5D7856, 0x4E6849, 0x6C6052, 0x5A4F43);
    private static final Palette C_NEAR = new Palette(0x86A06C, 0x748E62, 0x607A54, 0x4D6646, 0x65584A, 0x52473B);

    // Initializes this object.
    private StageScenery() {
    }

    /**
     * Builds the pictures of one stage.
     *
     * @param flora1   the existing far forest picture (Flora1)
     * @param flora2   the existing near forest picture (Flora2)
     * @param nearLift rows the near forest is raised, so its bushes stand on the ground line
     */
    static Set build(StageLook look, BufferedImage flora1, BufferedImage flora2, int nearLift) {
        switch (look.recipe) {
        case DENSE_FOREST:
            return denseForest(flora1, flora2, nearLift);
        case OPEN_ISLAND:
            return openIsland(nearLift);
        case ROCKY_OUTPOST:
            return rockyOutpost(nearLift);
        case COAST:
            return coast(nearLift);
        default:
            return new Set(TropicalScenery.farMountains(), TropicalScenery.nearMountains(), TropicalScenery.hills(),
                    TropicalScenery.withPalms(flora1), TropicalScenery.midForest(),
                    TropicalScenery.raised(TropicalScenery.withFerns(flora2), nearLift));
        }
    }

    // ================================================================== stage 2: Forest of Mactan

    private static Set denseForest(BufferedImage flora1, BufferedImage flora2, int nearLift) {
        BufferedImage farMountain = forestRange(211L, F_FAR_MTN, 6, 150, 250, 440, 0.30);
        BufferedImage nearMountain = forestRange(223L, F_NEAR_MTN, 8, 110, 190, 456, 0.28);
        Canvas hills = new Canvas();
        rollingHills(hills, 233L, F_HILL, 384, 470, new int[] { 2, 3, 5, 9, 15 }, new double[] { 20, 14, 8, 4, 1.6 }, 150, 5, 9);
        BufferedImage farForest = remap(flora1, F_FAR_RAMP);
        BufferedImage midForest = denseMid();
        BufferedImage nearForest = TropicalScenery.raised(
                TropicalScenery.withFerns(remap(flora2, F_NEAR_RAMP), F_NEAR, 331L, 72), nearLift);
        return new Set(farMountain, nearMountain, hills.toImage(), farForest, midForest, nearForest);
    }

    /** A range whose slopes are covered with trees: a bumpy canopy line along the ridge and clumps down the slopes. */
    private static BufferedImage forestRange(long seed, Palette p, int count, int minHigh, int maxHigh, int baseY,
            double fogShare) {
        BufferedImage base = TropicalScenery.range(seed, p, count, minHigh, maxHigh, baseY, fogShare);
        Canvas c = new Canvas();
        c.over(base);
        int[] top = topOf(base);
        Random r = new Random(seed + 5);
        for (int x = 0; x < W; x += 4) {
            if (top[x] >= H)
                continue;
            blob(c, r, x + r.nextInt(3), top[x] + 3 + r.nextInt(3), 3 + r.nextInt(4), p, 0.7);
        }
        for (int i = 0; i < count * 34; i++) {
            int x = r.nextInt(W);
            if (top[x] >= H)
                continue;
            int y = top[x] + 8 + r.nextInt(Math.max(6, (baseY - top[x]) / 2));
            blob(c, r, x, y, 2 + r.nextInt(4), p, 0.6);
        }
        return c.toImage();
    }

    /** The crowded middle forest: tall trees with wide crowns, banana plants and broad leaves, no open gaps. */
    private static BufferedImage denseMid() {
        Random r = new Random(241L);
        Canvas c = new Canvas();
        Wobble bank = new Wobble(r, new int[] { 3, 6, 11 }, new double[] { 8, 5, 2.5 });
        int baseY = 420;
        for (int x = 0; x < W; x++)
            for (int y = (int) (baseY + bank.at(x)); y < H; y++)
                c.set(x, y, y > baseY + 36 ? F_MID.dark : F_MID.body);
        for (int x = 0; x < W; x += 9)
            blob(c, r, x + r.nextInt(5), baseY + bank.at(x) + 2 + r.nextInt(5), 12 + r.nextInt(9), F_MID, 0.8);
        // giant trees first, so the rest of the forest grows in front of their trunks
        int[] giants = { 70, 250, 420, 620, 790 };
        for (int gx : giants)
            giantTree(c, r, F_MID, gx + r.nextInt(40) - 20, (int) (baseY + bank.at(gx)) + 10, 150 + r.nextInt(70));
        int groups = 14;
        int[] kinds = { 0, 1, 0, 2, 0, 1, 2, 0, 0, 1, 2, 0, 1, 0 }; // 0 trees, 1 bananas, 2 broad leaves
        for (int i = kinds.length - 1; i > 0; i--) {
            int j = r.nextInt(i + 1);
            int t = kinds[i];
            kinds[i] = kinds[j];
            kinds[j] = t;
        }
        for (int g = 0; g < groups; g++) {
            int centre = (int) ((g + 0.5) * W / groups + (r.nextDouble() - 0.5) * 24);
            int ground = (int) (baseY + bank.at(centre)) + 8;
            if (kinds[g] == 0)
                TropicalScenery.treeCluster(c, r, centre, ground, F_MID, 3, 64, 56);
            else if (kinds[g] == 1)
                TropicalScenery.bananaGrove(c, r, centre, ground, F_MID);
            else
                TropicalScenery.broadLeaves(c, r, centre, ground, F_MID);
        }
        for (int x = 0; x < W; x += 13)
            blob(c, r, x + r.nextInt(8), baseY + bank.at(x) + 10, 9 + r.nextInt(6), F_MID, 0.8);
        return c.toImage();
    }

    /** A very tall tree: a thick trunk that flares into roots, hanging vines and a huge, layered crown. */
    private static void giantTree(Canvas c, Random r, Palette p, int x, int ground, int height) {
        double lean = (r.nextDouble() - 0.5) * 16;
        for (int s = 0; s <= height; s++) {
            double t = s / (double) height;
            int tx = (int) Math.round(x + lean * t * t);
            int ty = ground - s;
            int half = (int) Math.round(2.6 + 1.2 * (1 - t) + (t < 0.12 ? (0.12 - t) * 55 : 0)); // flares at the foot
            for (int k = -half; k <= half; k++) {
                boolean shade = k > half - 2 || ((ty / 3 + k) % 5 == 0 && r.nextInt(3) == 0);
                c.set(tx + k, ty, shade ? p.trunkDark : p.trunk);
            }
        }
        double cx = x + lean;
        double top = ground - height;
        int clumps = 13 + r.nextInt(4);
        for (int k = 0; k < clumps; k++) {
            double a = r.nextDouble() * Math.PI * 2;
            double dist = Math.sqrt(r.nextDouble()) * 46;
            double ox = Math.cos(a) * dist * 1.25;
            double oy = Math.sin(a) * dist * 0.55;
            blob(c, r, cx + ox, top + 16 + oy, 17 + r.nextInt(12), p, 0.9);
        }
        for (int v = 0; v < 5; v++) { // vines hanging from the crown
            int vx = (int) (cx - 34 + r.nextInt(68));
            int len = 14 + r.nextInt(30);
            for (int k = 0; k < len; k++)
                c.set(vx + (int) Math.round(Math.sin(k * 0.3 + v) * 1.2), (int) top + 26 + k, k > len - 4 ? p.light : p.dark);
        }
    }

    // ================================================================== stage 3: Mactan Island

    private static Set openIsland(int nearLift) {
        BufferedImage farMountain = TropicalScenery.range(311L, I_FAR_MTN, 4, 190, 290, 440, 0.35);
        BufferedImage nearMountain = TropicalScenery.range(317L, I_NEAR_MTN, 5, 130, 210, 456, 0.30);
        Canvas hills = new Canvas();
        int[] top = rollingHills(hills, 331L, I_HILL, 352, 472, new int[] { 2, 3, 4, 7, 12 },
                new double[] { 16, 11, 7, 3, 1.2 }, 46, 4, 9);
        // distant Spanish camps on the hilltops: palisade, tents, a watchtower and flags
        Random r = new Random(337L);
        camp(hills, r, I_SIL, top, 150, 3, false, 70);
        camp(hills, r, I_SIL, top, 545, 2, true, 96);
        camp(hills, r, I_SIL, top, 835, 3, false, 52);
        BufferedImage farForest = scatteredBand(341L, I_FAR_PALM, 392, 8, 3, 7);
        BufferedImage midForest = openMid(353L, I_MID, 410, new int[] { 3, 0, 4, 3, 1, 4, 0, 2 });
        BufferedImage nearForest = lowBand(363L, I_NEAR, 424, 26, 0, nearLift);
        return new Set(farMountain, nearMountain, hills.toImage(), farForest, midForest, nearForest);
    }

    // ================================================================== stage 4: Punta Engano

    private static Set rockyOutpost(int nearLift) {
        BufferedImage farMountain = rockyRange(411L, E_FAR_MTN, 5, 200, 310, 440, false);
        BufferedImage nearMountain = rockyRange(421L, E_NEAR_MTN, 6, 140, 230, 458, true);
        Canvas hills = new Canvas();
        int[] top = rollingHills(hills, 431L, E_HILL, 368, 474, new int[] { 3, 5, 7, 11, 19, 29 },
                new double[] { 13, 11, 8, 5, 2.4, 1.4 }, 14, 3, 6);
        Random r = new Random(437L);
        standingStone(hills, E_SIL, top, 110, 26);
        outpost(hills, r, E_SIL, top, 330);
        standingStone(hills, E_SIL, top, 560, 20);
        camp(hills, r, E_SIL, top, 770, 2, true, 60);
        BufferedImage farForest = scatteredBand(441L, E_SCRUB, 402, 4, 1, 6);
        BufferedImage midForest = openMid(453L, E_SCRUB, 414, new int[] { 3, 4, 0, 4, 2, 4, 3, 4 });
        BufferedImage nearForest = lowBand(463L, E_NEAR, 426, 12, 14, nearLift);
        return new Set(farMountain, nearMountain, hills.toImage(), farForest, midForest, nearForest);
    }

    // ================================================================== stage 5: Mactan Liberty Shrine

    private static Set coast(int nearLift) {
        BufferedImage sea = sea(511L);
        BufferedImage islands = islandRange(521L, C_HEADLAND, 4, 56, 104, 340);
        BufferedImage islets = islandRange(527L, C_CLIFF, 3, 30, 62, 380);
        BufferedImage cliffs = seaCliffs(531L);
        BufferedImage midForest = openMid(553L, C_MID, 440, new int[] { 4, 2, 4, 4, 4, 3, 4, 4 });
        BufferedImage nearForest = lowBand(563L, C_NEAR, 462, 14, 10, nearLift);
        return new Set(sea, islands, islets, cliffs, midForest, nearForest);
    }

    /** Rocky islands standing in the water: jagged peaks, a little green on top and surf at the foot. */
    private static BufferedImage islandRange(long seed, Palette p, int count, int minHigh, int maxHigh, int waterY) {
        BufferedImage rock = rockyRange(seed, p, count, minHigh, maxHigh, waterY, false);
        Canvas c = new Canvas();
        c.over(rock);
        Random r = new Random(seed + 9);
        int[] top = topOf(rock);
        for (int x = 0; x < W; x += 3)
            if (top[x] < H && r.nextInt(3) == 0)
                blob(c, r, x, top[x] + 3, 2 + r.nextInt(3), C_PALM, 0.7);
        foam(c, r, 0, W - 1, waterY);
        return c.toImage();
    }

    /**
     * Tall sea cliffs: flat-topped blocks with sheer faces, ledges and cracks, separated by inlets of open sea. Grass
     * and a few palms on top, surf and fallen rocks at the foot, and a stone shrine monument on the middle cliff.
     */
    private static BufferedImage seaCliffs(long seed) {
        Random r = new Random(seed);
        Canvas c = new Canvas();
        int bottom = 486;
        int[][] blocks = { { 120, 105, 336 }, { 440, 150, 292 }, { 770, 115, 342 } }; // centre, half width, top
        for (int[] b : blocks) {
            int cx = b[0];
            int half = b[1];
            int topY = b[2];
            Wobble w = new Wobble(r, new int[] { 3, 6, 11 }, new double[] { 3, 2, 1 });
            int[] top = new int[2 * half + 1];
            int[] tone = new int[2 * half + 1];
            for (int k = 0, run = 0, t = 0; k < top.length; k++) {
                int e = Math.min(k, top.length - 1 - k);
                int xx = Math.floorMod(cx - half + k, W);
                top[k] = (int) Math.round(topY + w.at(xx) + (e < 12 ? (12 - e) * (12 - e) * 0.16 : 0));
                if (run-- <= 0) {
                    run = 5 + r.nextInt(13);
                    t = r.nextInt(3) - 1;
                }
                tone[k] = t;
            }
            for (int k = 0; k < top.length; k++) {
                int x = cx - half + k;
                boolean sunSide = k < top.length * 0.55;
                for (int y = top[k]; y <= bottom; y++) {
                    int depth = y - top[k];
                    int col;
                    int t = tone[k] + (sunSide ? 1 : -1);
                    col = t >= 1 ? C_CLIFF.light : t <= -1 ? C_CLIFF.dark : C_CLIFF.body;
                    if (depth > 8 && (y * 7 + (x / 23) * 13) % 41 < 2)
                        col = C_CLIFF.dark; // ledges
                    if (depth > 70) {
                        double f = Math.min(1, (depth - 70) / 90.0);
                        if (f * 16 > TropicalScenery.BAYER[y & 3][Math.floorMod(x, 4)])
                            col = C_CLIFF.deep;
                    }
                    if (depth < 4)
                        col = depth < 2 ? C_NEAR.light : C_NEAR.body; // the grass cap
                    c.set(x, y, col);
                }
            }
            for (int k = 6; k < top.length - 6; k += 4)
                if (r.nextInt(3) != 0)
                    blob(c, r, cx - half + k, top[k] - 1, 3 + r.nextInt(4), C_NEAR, 0.8);
            int palms = 1 + r.nextInt(2);
            for (int q = 0; q < palms; q++) {
                int k = 20 + r.nextInt(Math.max(1, top.length - 40));
                TropicalScenery.palm(c, r, C_PALM, cx - half + k, top[k] + 3, 46 + r.nextInt(30), (r.nextDouble() - 0.5) * 24);
            }
            for (int q = 0; q < 3; q++)
                boulder(c, r, C_CLIFF, cx - half + r.nextInt(top.length), bottom - 1, 5 + r.nextInt(6));
            foam(c, r, cx - half - 8, cx + half + 8, bottom);
            foam(c, r, cx - half - 4, cx + half + 4, bottom - 1);
            if (cx == 440)
                monument(c, cx + 24, top[24 + half] + 2);
        }
        return c.toImage();
    }

    /** The shrine: a tall pale stone pillar on a stepped base, with a small flag, standing on the cliff top. */
    private static void monument(Canvas c, int cx, int groundY) {
        int stone = 0xFF000000 | 0xD6D3DA;
        int shade = 0xFF000000 | 0xA6A3B2;
        int deep = 0xFF000000 | 0x7E7B8F;
        for (int step = 0; step < 3; step++) // three steps
            for (int x = -13 + step * 3; x <= 13 - step * 3; x++)
                for (int y = 0; y < 3; y++)
                    c.set(cx + x, groundY - step * 3 - y, x > 4 ? shade : stone);
        for (int y = 0; y < 44; y++) { // the pillar tapers to a point
            int half = y < 38 ? 4 - y / 14 : Math.max(0, 44 - y - 3);
            for (int x = -half; x <= half; x++)
                c.set(cx + x, groundY - 9 - y, x > 0 ? shade : stone);
        }
        for (int x = -5; x <= 5; x++) // base block
            for (int y = 0; y < 5; y++)
                c.set(cx + x, groundY - 9 - y, x > 1 ? deep : shade);
        for (int y = 0; y < 14; y++)
            c.set(cx, groundY - 55 - y, deep);
        for (int i = 0; i < 7; i++)
            for (int j = 0; j < 4 - i / 3; j++)
                c.set(cx + 1 + i, groundY - 67 + j + i / 4, 0xFF000000 | 0xC25A4E);
    }

    /** Sea from a horizon to the bottom, with hazy islands and two tiny ships on the horizon. */
    private static BufferedImage sea(long seed) {
        Random r = new Random(seed);
        Canvas c = new Canvas();
        int horizon = 236;
        int[] ramp = { 0x9DB4D2, 0x7C9CC4, 0x5F86B2, 0x48709E, 0x365A88, 0x2B4B74 };
        for (int y = horizon; y < H; y++) {
            double t = (y - horizon) / (double) (H - horizon);
            double pos = Math.min(ramp.length - 1.001, Math.pow(t, 0.8) * (ramp.length - 1));
            int i = (int) pos;
            double f = pos - i;
            for (int x = 0; x < W; x++)
                c.set(x, y, 0xFF000000 | (f * 16 > TropicalScenery.BAYER[y & 3][x & 3] ? ramp[i + 1] : ramp[i]));
        }
        // wave dashes: short and dense near the horizon, long and sparse close by
        for (int y = horizon + 2; y < H; y += 1) {
            double t = (y - horizon) / (double) (H - horizon);
            int dashes = (int) (6 + 22 * t);
            int len = (int) (3 + 12 * t);
            for (int k = 0; k < dashes; k++) {
                int x = r.nextInt(W);
                int l = len / 2 + r.nextInt(len / 2 + 1);
                int light = lerp(ramp[Math.min(ramp.length - 1, 1 + (int) (t * 4))], 0xDCE8F6, 0.35 + 0.2 * r.nextDouble());
                for (int i = 0; i < l; i++)
                    c.set(x + i, y, 0xFF000000 | light);
                if (r.nextInt(3) == 0)
                    for (int i = 0; i < l - 2; i++)
                        c.set(x + 1 + i, y + 1, 0xFF000000 | lerp(ramp[Math.min(ramp.length - 1, 2 + (int) (t * 3))], 0x1F3256, 0.35));
            }
        }
        for (int x = 0; x < W; x++)
            c.set(x, horizon, 0xFF000000 | 0xBBCBE0); // the horizon line
        // hazy islands standing on the horizon
        int[][] islands = { { 90, 70, 16 }, { 300, 120, 30 }, { 520, 60, 12 }, { 700, 100, 24 }, { 880, 50, 14 } };
        for (int[] isl : islands)
            hump(c, r, C_ISLAND_FAR, isl[0], horizon + 1, isl[1], isl[2], 0.9);
        ship(c, 215, horizon + 5, 1.0);
        ship(c, 612, horizon + 4, 0.8);
        return c.toImage();
    }

    /** Rocky headlands standing in the sea, with a few palms on top and foam at their feet. */
    private static BufferedImage headlands(long seed) {
        Random r = new Random(seed);
        Canvas c = new Canvas();
        int baseY = 376;
        int[][] heads = { { 130, 120, 150 }, { 470, 150, 190 }, { 800, 105, 130 } }; // centre, half width, height
        for (int[] hd : heads) {
            int cx = hd[0];
            int half = hd[1];
            int high = hd[2];
            Wobble rough = new Wobble(r, new int[] { 5, 13, 29 }, new double[] { 2.5, 1.5, 0.8 });
            for (int x = cx - half; x <= cx + half; x++) {
                double d = (x - cx) / (double) half; // -1..1: steep on the left, sloping on the right
                double shape = d < 0 ? Math.pow(1 - Math.pow(-d, 3.2), 0.55) : Math.pow(1 - Math.pow(d, 2.2), 0.8); // steep seaward cliff, sloping back
                double hgt = high * shape;
                int topY = (int) Math.round(baseY - hgt + rough.at(Math.floorMod(x, W)));
                for (int y = topY; y <= baseY; y++) {
                    double depth = y - topY;
                    int col = C_HEADLAND.body;
                    if (d < 0.1 && depth < 12)
                        col = C_HEADLAND.light; // lit side faces the sun on the left
                    else if (d > 0.35 && depth < 20)
                        col = C_HEADLAND.dark;
                    if (depth > 6 && ((x * 31) ^ ((y / 14) * 17)) % 29 == 0)
                        col = C_HEADLAND.dark; // vertical rock faces and cracks
                    double fogStart = hgt * 0.62;
                    if (depth > fogStart) {
                        double f = Math.min(1, (depth - fogStart) / Math.max(1, hgt * 0.38));
                        if (f * 16 > TropicalScenery.BAYER[y & 3][Math.floorMod(x, 4)])
                            col = C_HEADLAND.deep;
                    }
                    c.set(x, y, 0xFF000000 | (col & 0xFFFFFF));
                }
                if (d > -0.9 && d < 0.8 && r.nextInt(3) == 0)
                    blob(c, r, x, topY + 2, 3 + r.nextInt(3), C_PALM, 0.7);
            }
            TropicalScenery.palm(c, r, C_PALM, cx - half * 0.2, baseY - high * 0.9, 40 + r.nextInt(14), -8);
            TropicalScenery.palm(c, r, C_PALM, cx + half * 0.25, baseY - high * 0.55, 30 + r.nextInt(10), 9);
            foam(c, r, cx - half - 6, cx + half + 6, baseY);
        }
        return c.toImage();
    }

    /** A band of low coastal cliffs: stepped rock with strata, foam at its foot and a few shrubs on top. */
    private static BufferedImage cliffs(long seed) {
        Random r = new Random(seed);
        Canvas c = new Canvas();
        Wobble w = new Wobble(r, new int[] { 2, 3, 5, 8 }, new double[] { 15, 11, 6, 3 });
        int baseY = 392;
        int bottom = 500;
        int[] top = new int[W];
        for (int x = 0; x < W; x++)
            top[x] = (int) (Math.round((baseY + w.at(x)) / 5.0) * 5); // stepped, so the cliffs look like layered rock
        for (int x = 0; x < W; x++) {
            int slope = top[(x + 6) % W] - top[(x - 6 + W) % W];
            for (int y = top[x]; y <= bottom; y++) {
                double depth = y - top[x];
                int col = C_CLIFF.body;
                if (depth < 3)
                    col = C_CLIFF.light;
                else if (slope > 4 && depth < 24)
                    col = C_CLIFF.dark;
                if (depth > 7 && (y + (x / 41) * 3) % 9 == 0)
                    col = C_CLIFF.dark;
                if (depth > 30) {
                    double f = Math.min(1, (depth - 30) / 44.0);
                    if (f * 16 > TropicalScenery.BAYER[y & 3][x & 3])
                        col = C_CLIFF.deep;
                }
                c.set(x, y, 0xFF000000 | (col & 0xFFFFFF));
            }
        }
        for (int i = 0; i < 30; i++) { // shrubs and grass tufts on the cliff tops
            int x = r.nextInt(W);
            blob(c, r, x, top[x] + 1, 3 + r.nextInt(4), C_PALM, 0.8);
        }
        for (int i = 0; i < 10; i++) { // boulders fallen at the foot
            int x = r.nextInt(W);
            boulder(c, r, C_CLIFF, x, bottom - 2, 5 + r.nextInt(6));
        }
        foam(c, r, 0, W, bottom - 2);
        return c.toImage();
    }

    // ================================================================== shared pieces

    /** Rolling hills with their trees: fills {@code c} and returns the height of the skyline for every column. */
    private static int[] rollingHills(Canvas c, long seed, Palette p, int baseY, int bottom, int[] freq, double[] amp,
            int clumps, int clumpMin, int clumpMax) {
        Random r = new Random(seed);
        Wobble w = new Wobble(r, freq, amp);
        int[] top = new int[W];
        for (int x = 0; x < W; x++)
            top[x] = (int) Math.round(baseY + w.at(x));
        for (int x = 0; x < W; x++) {
            int slope = top[(x + 5) % W] - top[(x - 5 + W) % W];
            for (int y = top[x]; y <= bottom; y++) {
                double depth = y - top[x];
                int col = p.body;
                if (depth < 3 && slope <= 1)
                    col = p.light;
                else if (depth < 14 && slope < -1)
                    col = TropicalScenery.dither(x, y, depth / 14.0, p.light, p.body, 0.5);
                else if (depth > 34) {
                    double f = Math.min(1, (depth - 34) / 36.0);
                    if (f * 16 > TropicalScenery.BAYER[y & 3][x & 3])
                        col = p.deep;
                    else if (depth > 22)
                        col = p.dark;
                }
                c.set(x, y, col);
            }
        }
        for (int i = 0; i < clumps; i++) {
            int x = r.nextInt(W);
            int rad = clumpMin + r.nextInt(Math.max(1, clumpMax - clumpMin + 1));
            blob(c, r, x, top[x] - rad / 2 + 2, rad, p, 0.6);
        }
        return top;
    }

    /** Jagged, angular mountains with flat tops, lit left faces and (for the nearer range) strata and cracks. */
    private static BufferedImage rockyRange(long seed, Palette p, int count, int minHigh, int maxHigh, int baseY,
            boolean strata) {
        Random r = new Random(seed);
        Wobble rough = new Wobble(r, new int[] { 7, 13, 23, 41, 67 }, new double[] { 9, 6, 4, 2.5, 1.4 });
        int[] centre = new int[count];
        int[] high = new int[count];
        int[] half = new int[count];
        for (int i = 0; i < count; i++) {
            centre[i] = (int) ((i + 0.5) * W / count + (r.nextDouble() - 0.5) * W / count * 0.6);
            high[i] = minHigh + r.nextInt(maxHigh - minHigh + 1);
            half[i] = (int) (high[i] * (1.1 + r.nextDouble() * 0.8));
        }
        int[] ridge = new int[W];
        for (int x = 0; x < W; x++) {
            double best = 0;
            for (int i = 0; i < count; i++) {
                int d = TropicalScenery.wrapDistance(x, centre[i]);
                if (d >= half[i])
                    continue;
                double t = 1 - d / (double) half[i];
                best = Math.max(best, high[i] * Math.pow(t, 0.8) * (0.9 + 0.1 * Math.min(1, t * 4)));
            }
            double rocky = best > 3 ? rough.at(x) * Math.min(1, best / 40.0) : 0;
            ridge[x] = (int) Math.round(baseY - best + rocky);
        }
        // facets: runs of columns with their own tone, so the faces look cut like rock planes
        int[] facet = new int[W];
        for (int x = 0; x < W;) {
            int run = 12 + r.nextInt(30);
            int tone = r.nextInt(3) - 1;
            for (int k = 0; k < run && x < W; k++, x++)
                facet[x] = tone;
        }
        Canvas c = new Canvas();
        for (int x = 0; x < W; x++) {
            int top = ridge[x];
            int slope = ridge[(x + 4) % W] - ridge[(x - 4 + W) % W];
            int lean = slope < -2 ? 1 : slope > 2 ? -1 : 0; // left faces catch the light
            int tone = Math.max(-1, Math.min(1, facet[x] + lean));
            for (int y = top; y <= baseY; y++) {
                double depth = y - top;
                int col = tone > 0 ? p.light : tone < 0 ? p.dark : p.body;
                if (depth < 2)
                    col = p.light;
                else if (depth < 26) // sky-lit upper slopes fade from the ridge colour into the face colour
                    col = TropicalScenery.dither(x, y, depth / 26.0, p.light, col, 0.5);
                if (strata && depth > 10 && (y + x / 9) % 11 == 0 && (x / 19) % 2 == 0)
                    col = p.dark; // a few broken ledges, never full-width bands
                double span = baseY - top;
                double fogStart = span * 0.55;
                if (depth > fogStart) {
                    double f = Math.min(1, (depth - fogStart) / Math.max(1, span * 0.45));
                    if (f * 16 > TropicalScenery.BAYER[y & 3][x & 3])
                        col = p.deep;
                }
                c.set(x, y, col);
            }
        }
        for (int i = 0; i < count * 14; i++) { // diagonal cracks and gullies running down the faces
            int x = r.nextInt(W);
            int len = 14 + r.nextInt(40);
            int dir = r.nextBoolean() ? 1 : -1;
            for (int k = 0; k < len; k++) {
                int yy = ridge[Math.floorMod(x, W)] + 6 + k;
                if (yy > baseY - 8)
                    break;
                c.set(x + dir * (k / 4), yy, p.dark);
                if (k % 5 == 0)
                    c.set(x + dir * (k / 4) + 1, yy, p.deep);
            }
        }
        return c.toImage();
    }

    /** A low line of shrubs, palms and small tree groups standing on a thin bank, with long empty stretches. */
    private static BufferedImage scatteredBand(long seed, Palette p, int baseY, int palms, int trees, int shrubs) {
        Random r = new Random(seed);
        Canvas c = new Canvas();
        Wobble bank = new Wobble(r, new int[] { 3, 7, 12 }, new double[] { 6, 3, 1.5 });
        bushMass(c, r, p, baseY, bank, 0.8);
        for (int i = 0; i < palms; i++) {
            int x = (int) ((i + 0.5) * W / palms + (r.nextDouble() - 0.5) * W / palms * 0.7);
            TropicalScenery.palm(c, r, p, x, baseY + bank.at(x) + 8, 70 + r.nextInt(55), (r.nextDouble() - 0.5) * 30);
        }
        for (int i = 0; i < trees; i++) {
            int x = r.nextInt(W);
            TropicalScenery.treeCluster(c, r, x, (int) (baseY + bank.at(x)) + 6, p, 1, 40, 34);
        }
        for (int i = 0; i < shrubs * 6; i++) {
            int x = r.nextInt(W);
            blob(c, r, x, baseY + bank.at(x) + 4, 5 + r.nextInt(6), p, 0.8);
        }
        return c.toImage();
    }

    /**
     * The middle layer of an open stage: a bank of low bushes with groups spread along it. {@code kinds} gives the
     * group at each of its slots: 0 trees, 1 bananas, 2 broad leaves, 3 palms, 4 open gap.
     */
    private static BufferedImage openMid(long seed, Palette p, int baseY, int[] kinds) {
        Random r = new Random(seed);
        Canvas c = new Canvas();
        Wobble bank = new Wobble(r, new int[] { 3, 6, 11 }, new double[] { 8, 4, 2 });
        bushMass(c, r, p, baseY, bank, 0.9);
        for (int g = 0; g < kinds.length; g++) {
            int centre = (int) ((g + 0.5) * W / kinds.length + (r.nextDouble() - 0.5) * 30);
            int ground = (int) (baseY + bank.at(centre)) + 8;
            switch (kinds[g]) {
            case 0:
                TropicalScenery.treeCluster(c, r, centre, ground, p, 1, 46, 40);
                break;
            case 1:
                TropicalScenery.bananaGrove(c, r, centre, ground, p);
                break;
            case 2:
                TropicalScenery.broadLeaves(c, r, centre, ground, p);
                break;
            case 3:
                TropicalScenery.palm(c, r, p, centre - 12, ground, 100 + r.nextInt(34), -12 - r.nextInt(10));
                TropicalScenery.palm(c, r, p, centre + 14, ground, 76 + r.nextInt(24), 10 + r.nextInt(10));
                break;
            default:
                break;
            }
        }
        for (int x = 0; x < W; x += 19)
            blob(c, r, x + r.nextInt(8), baseY + bank.at(x) + 10, 6 + r.nextInt(5), p, 0.8);
        return c.toImage();
    }

    /**
     * The nearest layer of an open stage: only a low line of bushes, ferns and grass (and rocks), so nothing tall
     * stands in front of the player. It is raised like the near forest so it sits on the ground line.
     */
    private static BufferedImage lowBand(long seed, Palette p, int baseY, int plants, int rocks, int lift) {
        Random r = new Random(seed);
        Canvas c = new Canvas();
        Wobble bank = new Wobble(r, new int[] { 4, 9, 17 }, new double[] { 6, 3.5, 1.5 });
        bushMass(c, r, p, baseY, bank, 1.0);
        for (int i = 0; i < rocks; i++) {
            int x = r.nextInt(W);
            boulder(c, r, p, x, (int) (baseY + bank.at(x)) + 14, 6 + r.nextInt(8));
        }
        for (int i = 0; i < plants; i++) {
            int x = (int) ((i + 0.5) * W / plants + (r.nextDouble() - 0.5) * 20);
            int rim = (int) (baseY + bank.at(x));
            if (i % 3 == 0)
                TropicalScenery.fern(c, r, x, rim + 9, 16 + r.nextInt(12), p);
            else
                TropicalScenery.tuft(c, r, x, rim + 6, 10 + r.nextInt(7), p);
        }
        return TropicalScenery.raised(c.toImage(), lift);
    }

    /** Fills from a bumpy bank line to the bottom with overlapping clumps of leaves: a textured mass, never a flat slab. */
    private static void bushMass(Canvas c, Random r, Palette p, int baseY, Wobble bank, double density) {
        Palette mid = new Palette(p.body & 0xFFFFFF, p.dark & 0xFFFFFF, p.deep & 0xFFFFFF, p.deep & 0xFFFFFF, 0, 0);
        int shade = darker(p.deep, 0.75);
        Palette low = new Palette(p.dark & 0xFFFFFF, p.deep & 0xFFFFFF, shade, shade, 0, 0);
        for (int x = 0; x < W; x++)
            for (int y = (int) (baseY + bank.at(x)); y < H; y++)
                c.set(x, y, shade | 0xFF000000);
        for (int y = H + 10; y >= baseY - 2; y -= 9) { // back (lower) rows first, so the top row overlaps them
            double depth = (y - baseY) / 60.0;
            Palette pal = depth > 1.6 ? low : depth > 0.6 ? mid : p;
            for (int x = -6; x < W; x += (int) (11 / density)) {
                int bx = x + r.nextInt(6);
                blob(c, r, bx, y + bank.at(Math.floorMod(bx, W)) + 4 + r.nextInt(4), 8 + r.nextInt(8), pal, 0.85);
            }
        }
        for (int i = 0; i < 26; i++) { // taller humps and shrubs break up the skyline of the bank
            int x = r.nextInt(W);
            blob(c, r, x, baseY + bank.at(x) - 2 - r.nextInt(8), 12 + r.nextInt(12), p, 0.9);
        }
    }

    // Performs the darker operation.
    private static int darker(int argb, double k) {
        int r = (int) (((argb >> 16) & 255) * k);
        int g = (int) (((argb >> 8) & 255) * k);
        int b = (int) ((argb & 255) * k);
        return (r << 16) | (g << 8) | b;
    }

    /** Coconut palms standing on the top edge of {@code ground}, with room between them. */
    private static BufferedImage palmsOn(BufferedImage ground, long seed, Palette p, int count, int minHeight, int maxHeight) {
        Random r = new Random(seed);
        Canvas c = new Canvas();
        int[] top = topOf(ground);
        int placed = 0;
        int lastX = -1000;
        for (int attempt = 0; attempt < 300 && placed < count; attempt++) {
            int x = r.nextInt(W);
            if (TropicalScenery.wrapDistance(x, lastX) < 120)
                continue;
            int rise = Math.abs(top[(x + 12) % W] - top[(x - 12 + W) % W]);
            if (rise > 6)
                continue; // flat ground only
            TropicalScenery.palm(c, r, p, x, top[x] + 5, minHeight + r.nextInt(maxHeight - minHeight + 1),
                    (r.nextDouble() - 0.5) * 28);
            lastX = x;
            placed++;
        }
        return c.toImage();
    }

    // ------------------------------------------------------------------ small silhouettes and details

    // Performs the topOf operation.
    private static int[] topOf(BufferedImage img) {
        int[] top = new int[W];
        for (int x = 0; x < W; x++) {
            top[x] = H;
            for (int y = 0; y < H; y++)
                if ((img.getRGB(x, y) >>> 24) != 0) {
                    top[x] = y;
                    break;
                }
        }
        return top;
    }

    /** A camp on a hilltop: a palisade, tents, an optional watchtower and flags, drawn as a hazy silhouette. */
    private static void camp(Canvas c, Random r, Palette sil, int[] top, int cx, int tents, boolean tower, int width) {
        palisade(c, sil, top, cx - width / 2, cx + width / 2, 9 + r.nextInt(3));
        for (int i = 0; i < tents; i++) {
            int x = cx - width / 2 + 10 + i * (width - 20) / Math.max(1, tents - 1 == 0 ? 1 : tents - 1) + r.nextInt(6);
            tent(c, sil, x, top[Math.floorMod(x, W)] + 2, 14 + r.nextInt(6), 11 + r.nextInt(5));
        }
        if (tower)
            watchtower(c, sil, cx + width / 2 - 6, top[Math.floorMod(cx + width / 2 - 6, W)] + 2, 30);
        flag(c, sil, cx - width / 2 + 3, top[Math.floorMod(cx - width / 2 + 3, W)], 22);
    }

    /** A rough outpost: a long palisade, two towers and flags, standing on a bluff. */
    private static void outpost(Canvas c, Random r, Palette sil, int[] top, int cx) {
        palisade(c, sil, top, cx - 44, cx + 44, 12);
        watchtower(c, sil, cx - 40, top[Math.floorMod(cx - 40, W)] + 2, 40);
        watchtower(c, sil, cx + 38, top[Math.floorMod(cx + 38, W)] + 2, 34);
        tent(c, sil, cx - 8, top[Math.floorMod(cx - 8, W)] + 2, 20, 15);
        tent(c, sil, cx + 12, top[Math.floorMod(cx + 12, W)] + 2, 16, 12);
        flag(c, sil, cx, top[Math.floorMod(cx, W)] - 6, 34);
    }

    // Performs the tent operation.
    private static void tent(Canvas c, Palette sil, int cx, int groundY, int w, int h) {
        for (int y = 0; y < h; y++) {
            double half = (w / 2.0) * (1 - y / (double) h);
            for (int x = (int) -half; x <= (int) half; x++)
                c.set(cx + x, groundY - h + y, 0xFF000000 | (x > half * 0.3 ? sil.dark : sil.body));
        }
        for (int y = 0; y < h / 3; y++)
            c.set(cx, groundY - y - 1, 0xFF000000 | sil.deep); // the door
        c.set(cx, groundY - h - 1, 0xFF000000 | sil.dark);
    }

    // Performs the palisade operation.
    private static void palisade(Canvas c, Palette sil, int[] top, int x0, int x1, int height) {
        for (int x = x0; x <= x1; x += 3) {
            int gy = top[Math.floorMod(x, W)] + 2;
            int h = height - ((x / 3) % 3 == 0 ? 2 : 0);
            for (int y = 0; y < h; y++) {
                c.set(x, gy - y, 0xFF000000 | sil.body);
                c.set(x + 1, gy - y, 0xFF000000 | sil.dark);
            }
            c.set(x, gy - h, 0xFF000000 | sil.dark); // the pointed tip
        }
    }

    // Performs the watchtower operation.
    private static void watchtower(Canvas c, Palette sil, int cx, int groundY, int height) {
        for (int y = 0; y < height; y++) { // two legs that lean slightly inwards
            int lean = (int) Math.round(y * 0.12);
            c.set(cx - 5 + lean, groundY - y, 0xFF000000 | sil.dark);
            c.set(cx + 5 - lean, groundY - y, 0xFF000000 | sil.dark);
            if (y % 9 == 4)
                for (int x = -4 + lean; x <= 4 - lean; x++)
                    c.set(cx + x, groundY - y, 0xFF000000 | sil.body); // cross brace
        }
        for (int x = -8; x <= 8; x++) // platform
            for (int y = 0; y < 3; y++)
                c.set(cx + x, groundY - height - y, 0xFF000000 | sil.body);
        for (int y = 0; y < 7; y++) // roof
            for (int x = -(9 - y); x <= 9 - y; x++)
                c.set(cx + x, groundY - height - 3 - y, 0xFF000000 | (x > 2 ? sil.dark : sil.body));
        flag(c, sil, cx, groundY - height - 10, 12);
    }

    // Performs the flag operation.
    private static void flag(Canvas c, Palette sil, int x, int baseY, int poleHeight) {
        for (int y = 0; y < poleHeight; y++)
            c.set(x, baseY - y, 0xFF000000 | sil.dark);
        for (int i = 0; i < 6; i++)
            for (int j = 0; j < 4 - i / 2; j++)
                c.set(x + 1 + i, baseY - poleHeight + 1 + j + (i / 3), 0xFF000000 | lerp(sil.body, 0x9A5A5A, 0.55));
    }

    // Performs the standingStone operation.
    private static void standingStone(Canvas c, Palette sil, int[] top, int cx, int height) {
        for (int y = 0; y < height; y++) {
            double w = 3.5 + 2.2 * Math.sin(Math.PI * Math.min(1, (y + 3) / (double) height)) - y * 0.04;
            for (int x = (int) -w; x <= (int) w; x++)
                c.set(cx + x, top[Math.floorMod(cx, W)] + 2 - y, 0xFF000000 | (x > w * 0.35 ? sil.deep : sil.body));
        }
    }

    // Performs the boulder operation.
    private static void boulder(Canvas c, Random r, Palette p, int cx, int groundY, int rad) {
        for (int dy = 0; dy < rad; dy++) {
            double half = Math.sqrt(Math.max(0, rad * rad - (rad - dy) * (rad - dy))) * 1.3;
            for (int dx = (int) -half; dx <= (int) half; dx++) {
                double lit = (-dx / half) * 0.6 + (-(rad - dy) / (double) rad) * 0.4 + (r.nextDouble() - 0.5) * 0.3;
                c.set(cx + dx, groundY - rad + dy, 0xFF000000 | (lit > 0.25 ? p.light : lit > -0.3 ? p.body : p.dark));
            }
        }
    }

    /** A hazy island: a low rounded hump with a few tree bumps on it. */
    private static void hump(Canvas c, Random r, Palette p, int cx, int baseY, int halfWidth, int height, double power) {
        for (int x = cx - halfWidth; x <= cx + halfWidth; x++) {
            double d = (x - cx) / (double) halfWidth;
            int h = (int) Math.round(height * Math.pow(Math.max(0, 1 - d * d), power));
            for (int y = 0; y < h; y++)
                c.set(x, baseY - y, 0xFF000000 | (y > h - 2 ? p.light : y < h * 0.4 ? p.dark : p.body));
            if (h > 4 && r.nextInt(4) == 0)
                blob(c, r, x, baseY - h + 1, 2 + r.nextInt(2), p, 0.6);
        }
    }

    // Performs the ship operation.
    private static void ship(Canvas c, int cx, int waterY, double size) {
        int hullW = (int) (18 * size);
        for (int x = -hullW / 2; x <= hullW / 2; x++) {
            c.set(cx + x, waterY, 0xFF000000 | 0x4A4A66);
            if (Math.abs(x) < hullW / 2 - 1)
                c.set(cx + x, waterY - 1, 0xFF000000 | 0x5A5A78);
        }
        for (int m = -1; m <= 1; m++) { // three masts, each with a pale square sail
            int mx = cx + m * (int) (5 * size);
            int mh = (int) ((m == 0 ? 17 : 12) * size);
            for (int y = 0; y < mh; y++)
                c.set(mx, waterY - 2 - y, 0xFF000000 | 0x4A4A66);
            for (int y = 3; y < mh - 1; y++)
                for (int x = -2; x <= 2; x++)
                    c.set(mx + x, waterY - 2 - y, 0xFF000000 | (x > 0 ? 0xC4C8D8 : 0xD6D9E6));
        }
    }

    /** Surf at the foot of rocks: short white dashes in a thin band. */
    private static void foam(Canvas c, Random r, int x0, int x1, int y) {
        for (int x = x0; x <= x1; x++) {
            if (r.nextInt(3) == 0)
                continue;
            c.set(x, y, 0xFF000000 | 0xE4ECF6);
            if (r.nextInt(4) == 0)
                c.set(x, y + 1, 0xFF000000 | 0xB9CBE2);
        }
    }

    // Performs the blob operation.
    private static void blob(Canvas c, Random r, double cx, double cy, double rad, Palette p, double contrast) {
        TropicalScenery.blob(c, r, cx, cy, rad, p, contrast);
    }

    // Performs the lerp operation.
    private static int lerp(int a, int b, double t) {
        int r = (int) Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /**
     * The same picture with a new set of colours: each pixel's brightness picks a colour from {@code ramp} (dark to
     * light), so the shading, the shapes and the transparency of the artwork are kept.
     */
    static BufferedImage remap(BufferedImage src, int[] ramp) {
        int w = src.getWidth();
        int h = src.getHeight();
        int[] px = src.getRGB(0, 0, w, h, null, 0, w);
        int[] hist = new int[256];
        int count = 0;
        for (int argb : px)
            if ((argb >>> 24) != 0) {
                hist[luma(argb)]++;
                count++;
            }
        int lo = 0;
        int hi = 255;
        for (int acc = 0; lo < 255 && acc + hist[lo] < count * 0.02; lo++)
            acc += hist[lo];
        for (int acc = 0; hi > 0 && acc + hist[hi] < count * 0.02; hi--)
            acc += hist[hi];
        double span = Math.max(1, hi - lo);
        for (int i = 0; i < px.length; i++) {
            int argb = px[i];
            if ((argb >>> 24) == 0)
                continue;
            double t = Math.max(0, Math.min(1, (luma(argb) - lo) / span)) * (ramp.length - 1);
            int k = Math.min(ramp.length - 2, (int) t);
            px[i] = (argb & 0xFF000000) | lerp(ramp[k], ramp[k + 1], t - k);
        }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        out.setRGB(0, 0, w, h, px, 0, w);
        return out;
    }

    // Performs the luma operation.
    private static int luma(int argb) {
        return (299 * ((argb >> 16) & 255) + 587 * ((argb >> 8) & 255) + 114 * (argb & 255)) / 1000;
    }
}
