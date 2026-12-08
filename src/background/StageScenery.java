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

    // Mactan Island: warm, hazy, open, with green slopes and an olive, sun-baked land
    private static final Palette I_FAR_MTN = new Palette(0xCDC0BE, 0xBEB1B6, 0xAEA2AE, 0xA096A8, 0, 0);
    private static final Palette I_FAR_VEG = new Palette(0x9DAF92, 0x8FA386, 0x83987B, 0x778C70, 0, 0);
    private static final Palette I_NEAR_MTN = new Palette(0xA6B6A4, 0x96A892, 0x889C84, 0x7C9078, 0, 0);
    private static final Palette I_NEAR_VEG = new Palette(0x86A678, 0x779869, 0x698A5E, 0x5D7D54, 0, 0);
    private static final Palette I_HILL = new Palette(0xB4BE88, 0xA2AE78, 0x90A06C, 0x7F9062, 0, 0);
    private static final Palette I_FIELD = new Palette(0xCBBB84, 0xBBAA72, 0xA89862, 0x978854, 0, 0);
    private static final Palette I_FAR_PALM = new Palette(0x92A08F, 0x879584, 0x7D8B7B, 0x748272, 0x7C7F78, 0x6E7169);
    private static final Palette I_MID = new Palette(0x9CB46E, 0x86A065, 0x728C58, 0x5F7A4B, 0x756650, 0x62543F);
    private static final Palette I_NEAR = new Palette(0xA8C070, 0x90AB66, 0x739158, 0x5D7A4A, 0x6A5B47, 0x574A38);

    // Punta Engano: cold greys, dark scrub, rust accents, grey stone
    private static final Palette E_FAR_MTN = new Palette(0xA29AB0, 0x9088A0, 0x827A94, 0x777089, 0, 0);
    private static final Palette E_NEAR_MTN = new Palette(0x92868E, 0x7F747E, 0x6F6570, 0x625A6A, 0, 0);
    private static final Palette E_BLUFF = new Palette(0x9A8E92, 0x857A82, 0x72697A, 0x625A6C, 0, 0);
    private static final Palette E_STONE = new Palette(0xA29CA8, 0x827C8C, 0x666072, 0x4C4658, 0, 0);
    private static final Palette E_HILL = new Palette(0x80886F, 0x6F7765, 0x626A5A, 0x575E52, 0, 0);
    private static final Palette E_SCRUB = new Palette(0x7C8C66, 0x6A7A5A, 0x5A694E, 0x4C5A44, 0x5C5048, 0x4B4039);
    private static final Palette E_NEAR = new Palette(0x6F8A58, 0x5C7650, 0x4B6244, 0x3C5038, 0x54483E, 0x433830);

    // Mactan Liberty Shrine: sea blues, rock, sand, sparse green
    private static final Palette C_LAND_FAR = new Palette(0xB6C2DA, 0xA9B8D2, 0x9CAECA, 0x92A5C4, 0, 0);
    private static final Palette C_LAND_NEAR = new Palette(0x9DAECB, 0x8EA1C0, 0x8094B6, 0x7589AD, 0, 0);
    private static final Palette C_HEADLAND = new Palette(0x8EA0B4, 0x7B8EA6, 0x6A7F98, 0x5D728C, 0, 0);
    private static final Palette C_SAND = new Palette(0xE4D6B0, 0xCDBB92, 0xB09C74, 0x8E7C5C, 0, 0);
    private static final Palette C_PALM = new Palette(0x6F8A78, 0x627C6C, 0x566F61, 0x4A6256, 0x6A6256, 0x575045);
    private static final Palette C_MID = new Palette(0x7F9A74, 0x6D8964, 0x5D7856, 0x4E6849, 0x6C6052, 0x5A4F43);
    private static final Palette C_NEAR = new Palette(0x86A06C, 0x748E62, 0x607A54, 0x4D6646, 0x65584A, 0x52473B);

    // small shared colours for the Spanish camps and outposts (RGB)
    private static final int WOOD = 0x7A6248, WOOD_D = 0x56402E, CANVAS = 0xDDD0B0, CANVAS_D = 0xB7A98A;
    private static final int RED = 0xB23A2E, GOLD = 0xE0B23A, STEEL = 0x4A4C60, STEEL_L = 0x9094A8;
    private static final int THATCH = 0x9A8458, THATCH_D = 0x7A6840, DOOR = 0x3A3040;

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
        rollingHills(hills, 233L, F_HILL, 384, 470, new int[] { 2, 3, 5, 9, 15 }, new double[] { 20, 14, 8, 4, 1.6 }, 150, 5, 9, null);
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
        BufferedImage farMountain = islandRange(311L, I_FAR_MTN, I_FAR_VEG, 4, 150, 240, 440, 0.38, 3);
        BufferedImage nearMountain = islandRange(317L, I_NEAR_MTN, I_NEAR_VEG, 5, 100, 175, 456, 0.32, 5);
        Canvas hills = new Canvas();
        // three raised, flat bluffs carry the camps
        int[][] bluffs = { { 300, 76, 30 }, { 600, 92, 38 }, { 860, 64, 26 } };
        int[] top = rollingHills(hills, 331L, I_HILL, 360, 474, new int[] { 2, 3, 4, 7, 12 },
                new double[] { 15, 10, 6, 3, 1.2 }, 14, 3, 6, bluffs);
        Random r = new Random(337L);
        field(hills, r, top, 450, 24, 54, 9);
        field(hills, r, top, 760, 22, 46, 8);
        spanishCamp(hills, r, top, 300, 80, 3, true, false);
        spanishCamp(hills, r, top, 600, 110, 4, true, true);
        spanishCamp(hills, r, top, 860, 66, 2, false, false);
        patrol(hills, top, 205, 5, 6);
        patrol(hills, top, 705, 4, 6);
        BufferedImage farForest = scatteredBand(341L, I_FAR_PALM, 392, 8, 3, 7);
        BufferedImage midForest = openMid(353L, I_MID, 410, new int[] { 3, 0, 4, 3, 4, 4, 0, 2 });
        BufferedImage nearForest = lowBand(363L, I_NEAR, 424, 26, 0, nearLift);
        return new Set(farMountain, nearMountain, hills.toImage(), farForest, midForest, nearForest);
    }

    /** A far island range: soft peaks with a green, tree-covered foot and bare, pale tops. */
    private static BufferedImage islandRange(long seed, Palette p, Palette veg, int count, int minHigh, int maxHigh,
            int baseY, double fogShare, int clumpsPer) {
        BufferedImage base = TropicalScenery.range(seed, p, count, minHigh, maxHigh, baseY, fogShare);
        Canvas c = new Canvas();
        c.over(base);
        int[] top = topOf(base);
        Random r = new Random(seed + 5);
        for (int i = 0; i < count * clumpsPer * 6; i++) {
            int x = r.nextInt(W);
            if (top[x] >= H)
                continue;
            int span = baseY - top[x];
            int y = top[x] + span / 3 + r.nextInt(Math.max(6, span / 3));
            blob(c, r, x, y, 3 + r.nextInt(4), veg, 0.5);
        }
        return c.toImage();
    }

    /** A cleared, ploughed plot on a hillside. */
    private static void field(Canvas c, Random r, int[] top, int cx, int dy, int w, int h) {
        int cy = top[Math.floorMod(cx, W)] + dy;
        for (int y = -h; y <= h; y++) {
            double half = w * Math.sqrt(Math.max(0, 1 - (y / (double) h) * (y / (double) h))) / 2;
            for (int x = (int) -half; x <= half; x++)
                c.set(cx + x, cy + y, I_FIELD.body);
        }
        for (int y = -h + 1; y < h; y += 3) {
            double half = w * Math.sqrt(Math.max(0, 1 - (y / (double) h) * (y / (double) h))) / 2;
            for (int x = (int) -half + 1; x < half; x++)
                c.set(cx + x, cy + y, (x + y) % 5 == 0 ? I_FIELD.light : I_FIELD.dark);
        }
    }

    /** A Spanish camp on a bluff: canvas tents behind a pointed-log palisade, a tower, flags, a cannon and a fire's smoke. */
    private static void spanishCamp(Canvas c, Random r, int[] top, int cx, int width, int tents, boolean tower,
            boolean cannons) {
        int x0 = cx - width / 2;
        int x1 = cx + width / 2;
        for (int i = 0; i < tents; i++) {
            int x = x0 + 12 + i * (width - 24) / Math.max(1, tents - 1);
            canvasTent(c, x, at(top, x) + 3, 24 + r.nextInt(6), 19 + r.nextInt(4), (i & 1) == 1);
        }
        palisade(c, top, x0, x1, 12, cx);
        if (tower)
            watchtower(c, x1 - 3, at(top, x1 - 3) + 3, 34);
        flag(c, x0 + 1, at(top, x0 + 1) - 3, 24);
        if (cannons) {
            cannon(c, x0 - 8, at(top, x0 - 8) + 2);
            cannon(c, x1 + 8, at(top, x1 + 8) + 2);
        }
        soldier(c, cx - 9, at(top, cx - 9) + 3);
        soldier(c, cx + 9, at(top, cx + 9) + 3);
        smoke(c, cx + width / 4, at(top, cx) - 12, 40);
    }

    private static int at(int[] top, int x) {
        return top[Math.floorMod(x, W)];
    }

    private static void rect(Canvas c, int x, int y, int w, int h, int rgb) {
        for (int j = 0; j < h; j++)
            for (int i = 0; i < w; i++)
                c.set(x + i, y + j, 0xFF000000 | rgb);
    }

    private static void canvasTent(Canvas c, int cx, int gy, int w, int h, boolean striped) {
        for (int y = 0; y < h; y++) {
            int half = (int) Math.round((w / 2.0) * y / (h - 1.0));
            for (int x = -half; x <= half; x++) {
                int col = x <= 0 ? CANVAS : CANVAS_D;
                if (striped && y >= h - 5 && y < h - 3)
                    col = RED;
                c.set(cx + x, gy - h + y, 0xFF000000 | col);
            }
        }
        for (int y = h - 6; y < h; y++) { // the doorway
            int half = (y - (h - 6)) / 3;
            for (int x = -half; x <= half; x++)
                c.set(cx + x, gy - h + y, 0xFF000000 | DOOR);
        }
        c.set(cx, gy - h - 1, 0xFF000000 | WOOD_D);
        c.set(cx, gy - h - 2, 0xFF000000 | WOOD_D);
        c.set(cx + 1, gy - h - 2, 0xFF000000 | RED);
        c.set(cx + 2, gy - h - 2, 0xFF000000 | RED);
        c.set(cx + 1, gy - h - 3, 0xFF000000 | RED);
    }

    /** A wall of pointed logs with a gap for a gate; the logs differ a little in height. */
    private static void palisade(Canvas c, int[] top, int x0, int x1, int height, int gateX) {
        for (int x = x0; x <= x1; x += 3) {
            int gy = at(top, x) + 3;
            if (Math.abs(x - gateX) < 5) {
                for (int y = 0; y < 9; y++) {
                    c.set(x, gy - y, 0xFF000000 | 0x2E2420);
                    c.set(x + 1, gy - y, 0xFF000000 | 0x2E2420);
                }
                continue;
            }
            int h = height - ((x / 3) % 4 == 0 ? 3 : (x / 3) % 4 == 2 ? 1 : 0);
            for (int y = 0; y < h; y++) {
                c.set(x, gy - y, 0xFF000000 | WOOD);
                c.set(x + 1, gy - y, 0xFF000000 | WOOD_D);
            }
            c.set(x, gy - h, 0xFF000000 | WOOD_D);
            c.set(x + 1, gy - 5, 0xFF000000 | 0x3E2E22);
            c.set(x, gy - 5, 0xFF000000 | 0x3E2E22);
        }
    }

    private static void watchtower(Canvas c, int cx, int gy, int height) {
        for (int y = 0; y < height; y++) {
            int lean = (int) Math.round(y * 0.1);
            c.set(cx - 5 + lean, gy - y, 0xFF000000 | WOOD_D);
            c.set(cx + 5 - lean, gy - y, 0xFF000000 | WOOD_D);
            if (y % 8 == 4)
                for (int x = -4 + lean; x <= 4 - lean; x++)
                    c.set(cx + x, gy - y, 0xFF000000 | WOOD);
        }
        rect(c, cx - 8, gy - height - 2, 17, 3, WOOD);
        rect(c, cx - 8, gy - height - 6, 1, 4, WOOD_D); // railing posts
        rect(c, cx + 8, gy - height - 6, 1, 4, WOOD_D);
        for (int y = 0; y < 8; y++)
            for (int x = -(10 - y); x <= 10 - y; x++)
                c.set(cx + x, gy - height - 6 - y, 0xFF000000 | (x > 1 ? THATCH_D : THATCH));
        flag(c, cx, gy - height - 14, 14);
    }

    /** A Spanish flag: a pole with red-gold-red stripes that wave a little. */
    private static void flag(Canvas c, int x, int baseY, int poleHeight) {
        for (int y = 0; y < poleHeight; y++)
            c.set(x, baseY - y, 0xFF000000 | WOOD_D);
        for (int i = 0; i < 9; i++)
            for (int j = 0; j < 6; j++)
                c.set(x + 1 + i, baseY - poleHeight + 1 + j + (i / 4), 0xFF000000 | (j < 2 || j > 3 ? RED : GOLD));
    }

    private static void cannon(Canvas c, int gx, int gy) {
        rect(c, gx - 3, gy - 2, 7, 2, WOOD_D);
        for (int i = 0; i < 8; i++)
            c.set(gx - 2 + i, gy - 3 - i / 3, 0xFF000000 | STEEL);
        for (int i = 0; i < 8; i++)
            c.set(gx - 2 + i, gy - 4 - i / 3, 0xFF000000 | STEEL_L);
        c.set(gx - 1, gy - 1, 0xFF000000 | STEEL);
        c.set(gx + 2, gy - 1, 0xFF000000 | STEEL);
    }

    /** A tiny soldier: a morion helmet, a steel breastplate, a red sash and a spear. */
    private static void soldier(Canvas c, int x, int gy) {
        for (int y = 0; y < 13; y++)
            c.set(x + 2, gy - y, 0xFF000000 | WOOD_D);
        c.set(x + 2, gy - 13, 0xFF000000 | STEEL_L);
        rect(c, x - 1, gy - 8, 3, 1, STEEL_L); // helmet
        c.set(x, gy - 9, 0xFF000000 | STEEL_L);
        rect(c, x - 1, gy - 7, 3, 1, 0xC9A27E); // face
        rect(c, x - 1, gy - 6, 3, 3, STEEL);
        c.set(x - 1, gy - 4, 0xFF000000 | RED);
        c.set(x, gy - 4, 0xFF000000 | RED);
        c.set(x + 1, gy - 4, 0xFF000000 | RED);
        c.set(x - 1, gy - 3, 0xFF000000 | 0x3A3A48);
        c.set(x + 1, gy - 3, 0xFF000000 | 0x3A3A48);
        c.set(x - 1, gy - 2, 0xFF000000 | 0x3A3A48);
        c.set(x + 1, gy - 2, 0xFF000000 | 0x3A3A48);
        c.set(x - 1, gy - 1, 0xFF000000 | 0x2A2A38);
        c.set(x + 1, gy - 1, 0xFF000000 | 0x2A2A38);
    }

    /** A short column of soldiers marching along a ridge. */
    private static void patrol(Canvas c, int[] top, int x, int count, int gap) {
        for (int i = 0; i < count; i++)
            soldier(c, x + i * (gap + 2), at(top, x + i * (gap + 2)) + 2);
    }

    /** A column of smoke that thins as it climbs, leaning with the wind; the holes are an ordered dither. */
    private static void smoke(Canvas c, int x, int y, int rise) {
        for (int k = 0; k < rise; k++) {
            double thick = 1 - k / (double) rise;
            double rad = 1.6 + k * 0.12;
            double cx = x + Math.sin(k * 0.16) * 2.5 + k * 0.28;
            int cy = y - k;
            int col = lerp(0x6E6A72, 0xB8B2B4, 1 - thick);
            for (int dx = (int) -rad; dx <= rad; dx++)
                if (thick * 16 + 2 > TropicalScenery.BAYER[cy & 3][(int) Math.floorMod((int) Math.round(cx + dx), 4)])
                    c.set((int) Math.round(cx + dx), cy, 0xFF000000 | col);
        }
    }

    // ================================================================== stage 4: Punta Engano

    private static Set rockyOutpost(int nearLift) {
        BufferedImage farMountain = crags(411L, E_FAR_MTN, E_SCRUB, 4, 180, 290, 440, false, 0);
        BufferedImage nearMountain = crags(421L, E_NEAR_MTN, E_SCRUB, 5, 120, 215, 458, true, 26);
        // low, bare hills with rock bluffs for the outpost and a lookout
        Canvas hills = new Canvas();
        int[] hillTop = rollingHills(hills, 431L, E_HILL, 378, 474, new int[] { 3, 5, 7, 11, 19, 29 },
                new double[] { 11, 9, 7, 4, 2.2, 1.3 }, 6, 2, 4, null);
        Random r = new Random(437L);
        int[] bx = { 480, 880 };
        int[] bh = { 100, 50 };
        int[] bf = { 62, 18 };
        double[] wl = { 0.55, 0.9 };
        double[] wr = { 0.7, 1.0 };
        int[] ridge = cragRidge(r, bx, bh, bf, wl, wr, 440);
        fillCrags(hills, r, ridge, 440, E_BLUFF, true, false);
        ridgeScrub(hills, r, ridge, 440, E_SCRUB, 10, 2, 4);
        int[] top = new int[W];
        for (int x = 0; x < W; x++)
            top[x] = Math.min(ridge[x], hillTop[x]);
        fortress(hills, r, top, 480);
        lookout(hills, r, top, 880);
        standingStone(hills, E_STONE, top, 150, 28);
        standingStone(hills, E_STONE, top, 170, 18);
        standingStone(hills, E_STONE, top, 650, 24);
        standingStone(hills, E_STONE, top, 60, 20);
        skullPole(hills, top, 395);
        skullPole(hills, top, 408);
        skullPole(hills, top, 565);
        skullPole(hills, top, 580);
        patrol(hills, top, 262, 3, 7);
        BufferedImage far = scatteredBand(441L, E_SCRUB, 402, 3, 1, 5);
        Canvas fc = new Canvas();
        fc.over(far);
        deadTree(fc, r, 70, 408, 15, Math.PI / 2 + 0.1, 5, 0xFF000000 | 0x4C4452);
        deadTree(fc, r, 590, 406, 18, Math.PI / 2 - 0.15, 5, 0xFF000000 | 0x4C4452);
        deadTree(fc, r, 840, 410, 13, Math.PI / 2 + 0.2, 5, 0xFF000000 | 0x4C4452);
        BufferedImage midForest = openMid(453L, E_SCRUB, 414, new int[] { 3, 4, 0, 4, 4, 2, 3, 4 });
        BufferedImage nearForest = lowBand(463L, E_NEAR, 426, 12, 14, nearLift);
        return new Set(farMountain, nearMountain, hills.toImage(), fc.toImage(), midForest, nearForest);
    }

    /**
     * Mountains of buttes and crags: flat tops, sheer, streaked faces on the lit side, a long scree skirt below, and
     * (optionally) ledges that run across the rock.
     */
    private static BufferedImage crags(long seed, Palette p, Palette veg, int count, int minHigh, int maxHigh,
            int baseY, boolean ledges, int scrub) {
        Random r = new Random(seed);
        int[] cx = new int[count];
        int[] hi = new int[count];
        int[] fl = new int[count];
        double[] wl = new double[count];
        double[] wr = new double[count];
        for (int i = 0; i < count; i++) {
            cx[i] = (int) ((i + 0.5) * W / count + (r.nextDouble() - 0.5) * W / count * 0.5);
            hi[i] = minHigh + r.nextInt(maxHigh - minHigh + 1);
            fl[i] = 4 + r.nextInt(18);
            wl[i] = 0.9 + r.nextDouble() * 0.5;
            wr[i] = 1.1 + r.nextDouble() * 0.7;
        }
        int[] ridge = cragRidge(r, cx, hi, fl, wl, wr, baseY);
        Canvas c = new Canvas();
        fillCrags(c, r, ridge, baseY, p, ledges, true);
        ridgeScrub(c, r, ridge, baseY, veg, scrub, 2, 4);
        return c.toImage();
    }

    /** The skyline of a set of buttes, one per slot; each has a flat top, a steep face and a longer gentle skirt. */
    private static int[] cragRidge(Random r, int[] centre, int[] high, int[] flat, double[] wl, double[] wr, int baseY) {
        Wobble rough = new Wobble(r, new int[] { 7, 13, 23, 41, 67 }, new double[] { 2.6, 2.0, 1.4, 1.0, 0.7 });
        int[] ridge = new int[W];
        for (int x = 0; x < W; x++) {
            double best = 0;
            for (int i = 0; i < centre.length; i++) {
                int d = Math.floorMod(x - centre[i] + W / 2, W) - W / 2;
                int ad = Math.abs(d);
                double h;
                if (ad <= flat[i]) {
                    h = high[i];
                } else {
                    double half = high[i] * (d < 0 ? wl[i] : wr[i]);
                    double t = (ad - flat[i]) / half;
                    if (t >= 1)
                        continue;
                    h = high[i] * (1 - Math.pow(t, d < 0 ? 0.55 : 0.7));
                }
                best = Math.max(best, h);
            }
            ridge[x] = best > 2 ? (int) Math.round(baseY - best + rough.at(x) * Math.min(1, best / 40.0)) : baseY;
        }
        return ridge;
    }

    /** Fills the rock under a skyline: lit and shadowed faces, vertical streaks on cliffs, ledges and a hazy foot. */
    private static void fillCrags(Canvas c, Random r, int[] ridge, int baseY, Palette p, boolean ledges, boolean fog) {
        int groups = W / 12;
        int[][] ledge = new int[groups][3];
        for (int g = 0; g < groups; g++) {
            ledge[g][0] = 10 + r.nextInt(30);
            ledge[g][1] = ledge[g][0] + 14 + r.nextInt(40);
            ledge[g][2] = ledge[g][1] + 14 + r.nextInt(50);
        }
        for (int x = 0; x < W; x++) {
            int top = ridge[x];
            if (top >= baseY)
                continue;
            int slope = ridge[(x + 4) % W] - ridge[Math.floorMod(x - 4, W)];
            boolean face = Math.abs(slope) > 6;
            int streak = (x * 7 + (x >> 2) * 13) % 9;
            for (int y = top; y <= baseY; y++) {
                int depth = y - top;
                int col = p.body;
                if (slope < -1)
                    col = depth < 30 ? TropicalScenery.dither(x, y, depth / 30.0, p.light, p.body, 0.4) : p.body;
                else if (slope > 1)
                    col = depth < 36 ? TropicalScenery.dither(x, y, depth / 36.0, p.dark, p.body, 0.4) : p.body;
                if (face && streak < 2 && depth < 90)
                    col = slope < 0 ? p.body : p.deep;
                if (ledges) {
                    int[] l = ledge[(x / 12) % groups];
                    for (int k = 0; k < 3; k++) {
                        if (depth == l[k])
                            col = slope <= 0 ? p.light : p.body;
                        else if (depth == l[k] + 1)
                            col = p.dark;
                    }
                }
                if (depth < 2)
                    col = p.light;
                if (fog) {
                    double span = baseY - top;
                    double fogStart = span * 0.7;
                    if (depth > fogStart) {
                        double f = Math.min(1, (depth - fogStart) / Math.max(1, span * 0.3));
                        if (f * 16 > TropicalScenery.BAYER[y & 3][x & 3])
                            col = p.deep;
                    }
                }
                c.set(x, y, col);
            }
        }
    }

    /** Bushes clinging to the gentler parts of a skyline. */
    private static void ridgeScrub(Canvas c, Random r, int[] ridge, int baseY, Palette veg, int count, int minR, int maxR) {
        for (int i = 0; i < count; i++) {
            int x = r.nextInt(W);
            if (ridge[x] >= baseY || Math.abs(ridge[(x + 6) % W] - ridge[Math.floorMod(x - 6, W)]) > 8)
                continue;
            blob(c, r, x, ridge[x] + 1, minR + r.nextInt(maxR - minR + 1), veg, 0.7);
        }
    }

    /** A Spanish stone outpost: a crenellated wall with a gate, two square towers, braziers, cannons and flags. */
    private static void fortress(Canvas c, Random r, int[] top, int cx) {
        int gy = at(top, cx) + 3;
        int half = 46;
        int wallH = 20;
        for (int x = cx - half; x <= cx + half; x++) {
            for (int y = 0; y < wallH; y++) {
                int col = E_STONE.body;
                if (y >= wallH - 2)
                    col = E_STONE.light;
                else if (y % 5 == 4 || (x + (y / 5) * 7) % 9 == 0)
                    col = E_STONE.dark;
                else if (x > cx + half - 6)
                    col = E_STONE.dark;
                c.set(x, gy - y, 0xFF000000 | col);
            }
            if (((x - cx + half) / 4) % 2 == 0)
                for (int y = wallH; y < wallH + 4; y++)
                    c.set(x, gy - y, 0xFF000000 | (y == wallH + 3 ? E_STONE.light : E_STONE.body));
        }
        for (int y = 0; y < 15; y++) { // arched gate
            int w = y > 11 ? 4 - (y - 11) : 5;
            for (int x = -w; x <= w; x++)
                c.set(cx + x, gy - y, 0xFF000000 | 0x2A2430);
        }
        stoneTower(c, cx - half - 4, gy, 44);
        stoneTower(c, cx + half + 4, gy, 36);
        for (int bx : new int[] { cx - 26, cx + 22 }) { // braziers on the wall
            rect(c, bx - 1, gy - wallH - 7, 3, 3, 0x3A3040);
            c.set(bx, gy - wallH - 8, 0xFF000000 | 0xFFA23C);
            c.set(bx - 1, gy - wallH - 8, 0xFF000000 | 0xE8742C);
            c.set(bx + 1, gy - wallH - 8, 0xFF000000 | 0xE8742C);
            c.set(bx, gy - wallH - 9, 0xFF000000 | 0xFFD27A);
        }
        smoke(c, cx - 26, gy - wallH - 12, 34);
        cannon(c, cx - 12, gy - wallH - 2);
        cannon(c, cx + 36, gy - wallH - 2);
        flag(c, cx, gy - wallH - 4, 26);
    }

    private static void stoneTower(Canvas c, int cx, int gy, int height) {
        for (int x = -9; x <= 9; x++) {
            for (int y = 0; y < height; y++) {
                int col = E_STONE.body;
                if (x > 5)
                    col = E_STONE.dark;
                else if (x < -6)
                    col = E_STONE.light;
                if (y % 5 == 4 || (x + (y / 5) * 5) % 8 == 0)
                    col = col == E_STONE.light ? E_STONE.body : E_STONE.dark;
                c.set(cx + x, gy - y, 0xFF000000 | col);
            }
            if (((x + 9) / 3) % 2 == 0)
                for (int y = height; y < height + 4; y++)
                    c.set(cx + x, gy - y, 0xFF000000 | (y == height + 3 ? E_STONE.light : E_STONE.body));
        }
        for (int y = 0; y < 6; y++) // an arrow slit that glows from a torch inside
            c.set(cx, gy - height + 12 + y, 0xFF000000 | (y == 3 ? 0xFFA23C : 0x2A2430));
        flag(c, cx, gy - height - 5, 16);
    }

    /** A lookout of piled stone with a watchtower and a lone flag. */
    private static void lookout(Canvas c, Random r, int[] top, int cx) {
        int gy = at(top, cx) + 3;
        watchtower(c, cx, gy, 26);
        for (int i = 0; i < 4; i++)
            boulder(c, r, E_STONE, cx - 24 + i * 6, gy + 2, 4 + r.nextInt(3));
    }

    /** A pole with a skull on top: a warning planted on the hillside. */
    private static void skullPole(Canvas c, int[] top, int x) {
        int gy = at(top, x) + 2;
        for (int y = 0; y < 12; y++)
            c.set(x, gy - y, 0xFF000000 | WOOD_D);
        rect(c, x - 1, gy - 15, 3, 3, 0xD8D0BE);
        c.set(x - 1, gy - 14, 0xFF000000 | 0x2A2430);
        c.set(x + 1, gy - 14, 0xFF000000 | 0x2A2430);
        c.set(x, gy - 12, 0xFF000000 | 0xB8B0A0);
    }

    /** A bare, wind-bent tree: a trunk that forks again and again into thinner branches. */
    private static void deadTree(Canvas c, Random r, double x, double y, double len, double ang, int depth, int argb) {
        if (depth == 0 || len < 3)
            return;
        double x2 = x + Math.cos(ang) * len;
        double y2 = y - Math.sin(ang) * len;
        c.line(x, y, x2, y2, argb);
        if (depth > 3)
            c.line(x + 1, y, x2 + 1, y2, argb);
        deadTree(c, r, x2, y2, len * (0.68 + r.nextDouble() * 0.15), ang + 0.5 + r.nextDouble() * 0.3, depth - 1, argb);
        deadTree(c, r, x2, y2, len * (0.62 + r.nextDouble() * 0.15), ang - 0.5 - r.nextDouble() * 0.3, depth - 1, argb);
    }

    // ================================================================== stage 5: Mactan Liberty Shrine

    private static Set coast(int nearLift) {
        BufferedImage sea = sea(511L);
        BufferedImage headlands = headlands(521L);
        BufferedImage shoreBase = shoreBase(531L);
        BufferedImage farForest = palmsOn(shoreBase, 541L, C_PALM, 5, 56, 96);
        BufferedImage shore = withShrine(shoreBase, 533L);
        BufferedImage midForest = openMid(553L, C_MID, 430, new int[] { 3, 4, 3, 4, 4, 3, 4, 4 });
        BufferedImage nearForest = lowBand(563L, C_NEAR, 432, 14, 10, nearLift);
        return new Set(sea, headlands, shore, farForest, midForest, nearForest);
    }

    /**
     * The sea: warm at the horizon where it reflects the glowing sky, deep blue in front, with a far coast on the
     * other side of the channel, hazy islands and Magellan's ships.
     */
    private static BufferedImage sea(long seed) {
        Random r = new Random(seed);
        Canvas c = new Canvas();
        int horizon = 236;
        int[] ramp = { 0x8FA8CC, 0x6E92BE, 0x557FAE, 0x426C9C, 0x335883, 0x28486E };
        for (int y = horizon; y < H; y++) {
            double t = (y - horizon) / (double) (H - horizon);
            double pos = Math.min(ramp.length - 1.001, Math.pow(t, 0.8) * (ramp.length - 1));
            int i = (int) pos;
            double f = pos - i;
            for (int x = 0; x < W; x++)
                c.set(x, y, 0xFF000000 | (f * 16 > TropicalScenery.BAYER[y & 3][x & 3] ? ramp[i + 1] : ramp[i]));
        }
        for (int y = horizon; y < horizon + 28; y++) { // the sunset's warm reflection near the horizon
            double t = (y - horizon) / 28.0;
            double amt = 0.6 * (1 - t) * (1 - t);
            for (int x = 0; x < W; x++)
                c.px[y * W + x] = 0xFF000000 | lerp(c.px[y * W + x] & 0xFFFFFF, 0xF2B48A, amt);
        }
        for (int y = horizon + 2; y < H; y++) { // wave dashes: short and dense far away, long and sparse close by
            double t = (y - horizon) / (double) (H - horizon);
            int dashes = (int) (6 + 22 * t);
            int len = (int) (3 + 12 * t);
            double warm = Math.max(0, 1 - t * 5);
            for (int k = 0; k < dashes; k++) {
                int x = r.nextInt(W);
                int l = len / 2 + r.nextInt(len / 2 + 1);
                int base = lerp(0xDCE8F6, 0xFFD9B0, warm);
                int light = lerp(ramp[Math.min(ramp.length - 1, 1 + (int) (t * 4))], base, 0.35 + 0.2 * r.nextDouble());
                for (int i = 0; i < l; i++)
                    c.set(x + i, y, 0xFF000000 | light);
                if (r.nextInt(3) == 0)
                    for (int i = 0; i < l - 2; i++)
                        c.set(x + 1 + i, y + 1, 0xFF000000 | lerp(ramp[Math.min(ramp.length - 1, 2 + (int) (t * 3))], 0x1F3256, 0.35));
            }
        }
        // the far coast across the channel: two layers of land, then small islets
        landmass(c, r, C_LAND_FAR, 230, 150, 30, horizon + 1);
        landmass(c, r, C_LAND_FAR, 740, 190, 44, horizon + 1);
        landmass(c, r, C_LAND_NEAR, 330, 70, 20, horizon + 3);
        landmass(c, r, C_LAND_NEAR, 640, 90, 28, horizon + 3);
        landmass(c, r, C_LAND_NEAR, 910, 40, 12, horizon + 2);
        galleon(c, 295, horizon + 22, 1.5);
        galleon(c, 655, horizon + 9, 1.0);
        galleon(c, 930, horizon + 6, 0.8);
        return c.toImage();
    }

    /** A hazy stretch of far land: a wobbling hill line over the water, lighter on top and darker below. */
    private static void landmass(Canvas c, Random r, Palette p, int cx, int half, int high, int baseY) {
        Wobble w = new Wobble(r, new int[] { 3, 7, 13, 29 }, new double[] { 0.5, 0.32, 0.2, 0.1 });
        for (int x = cx - half; x <= cx + half; x++) {
            double d = (x - cx) / (double) half;
            double env = Math.pow(Math.max(0, 1 - d * d), 0.8);
            int h = (int) Math.round(high * env * (0.72 + 0.4 * w.at(Math.floorMod(x, W))));
            for (int y = 0; y < h; y++) {
                int col = y > h - 2 ? p.light : y < h * 0.35 ? p.dark : p.body;
                if (y < h * 0.5 && y > h * 0.3 && TropicalScenery.BAYER[(baseY - y) & 3][Math.floorMod(x, 4)] < 6)
                    col = p.dark;
                c.set(x, baseY - y, col);
            }
        }
    }

    /** A carrack: a curved dark hull with a gold stripe, three masts, pale square sails with a red cross, and a wake. */
    private static void galleon(Canvas c, int cx, int waterY, double size) {
        int w = (int) Math.round(22 * size);
        for (int y = 0; y < Math.max(3, (int) (4 * size)); y++) {
            int half = w / 2 - y * (int) Math.max(1, size * 1.2);
            for (int x = -half; x <= half; x++) {
                int rgb = y == 1 ? 0xA8803A : (x > half / 2 ? 0x2E2B3C : 0x3E3A4C);
                c.set(cx + x, waterY - y, 0xFF000000 | rgb);
            }
        }
        for (int x = -w / 2 - 3; x < -w / 2 + 3; x++) // the raised stern
            for (int y = 3; y < 3 + (int) (3 * size); y++)
                c.set(cx + x + w - 4, waterY - y, 0xFF000000 | 0x3E3A4C);
        for (int m = -1; m <= 1; m++) {
            int mx = cx + m * (int) Math.round(6 * size);
            int mh = (int) Math.round((m == 0 ? 22 : 16) * size);
            for (int y = 2; y < mh + 3; y++)
                c.set(mx, waterY - y, 0xFF000000 | 0x3E3A4C);
            for (int y = 4; y < mh; y++)
                for (int x = -(int) Math.round(3 * size); x <= (int) Math.round(3 * size); x++)
                    c.set(mx + x, waterY - y, 0xFF000000 | (x > 0 ? 0xC9C2B0 : 0xE8E2D0));
            if (m == 0 && size >= 1.2) {
                for (int y = 9; y < 15; y++)
                    c.set(mx, waterY - y, 0xFF000000 | RED);
                for (int x = -1; x <= 1; x++)
                    c.set(mx + x, waterY - 12, 0xFF000000 | RED);
            }
            c.set(mx + 1, waterY - mh - 3, 0xFF000000 | RED);
            c.set(mx + 2, waterY - mh - 3, 0xFF000000 | GOLD);
        }
        for (int i = 0; i < w; i++) // wake: short foam dashes trailing behind
            if (i % 3 != 2)
                c.set(cx - w / 2 - 2 - i, waterY + 1, 0xFF000000 | 0xE4ECF6);
    }

    /** Rocky headlands standing in the sea: sheer streaked cliffs, palms and the Liberty Shrine monument on top. */
    private static BufferedImage headlands(long seed) {
        Random r = new Random(seed);
        Canvas c = new Canvas();
        int baseY = 376;
        int[] cx = { 130, 470, 810 };
        int[] hi = { 96, 132, 104 };
        int[] fl = { 16, 40, 18 };
        double[] wl = { 0.42, 0.36, 0.42 };
        double[] wr = { 0.7, 0.6, 0.7 };
        int[] ridge = cragRidge(r, cx, hi, fl, wl, wr, baseY);
        fillCrags(c, r, ridge, baseY, C_HEADLAND, true, false);
        ridgeScrub(c, r, ridge, baseY, C_PALM, 36, 2, 4);
        for (int x = 0; x < W; x++) { // the water's dark reflection and the surf at the foot of the rock
            if (ridge[x] >= baseY)
                continue;
            for (int k = 1; k <= 6; k++)
                if ((7 - k) * 2 > TropicalScenery.BAYER[(baseY + k) & 3][x & 3])
                    c.set(x, baseY + k, 0xFF000000 | 0x30507E);
        }
        foam(c, r, 0, W - 1, baseY);
        for (int x = 0; x < W; x++) // foam only where there is rock
            if (ridge[x] >= baseY)
                for (int k = 0; k <= 1; k++)
                    c.px[(baseY + k) * W + x] = 0;
        palmAt(c, r, ridge, cx[0] + 6, 40, -8);
        palmAt(c, r, ridge, cx[0] + 36, 30, 8);
        palmAt(c, r, ridge, cx[1] - 52, 36, -10);
        palmAt(c, r, ridge, cx[1] + 70, 34, 9);
        palmAt(c, r, ridge, cx[2] - 8, 38, -8);
        shrine(c, cx[1] + 6, ridge[cx[1] + 6] + 1);
        return c.toImage();
    }

    private static void palmAt(Canvas c, Random r, int[] ridge, int x, double height, double lean) {
        TropicalScenery.palm(c, r, C_PALM, x, at(ridge, x) + 3, height, lean);
    }

    /** The Mactan Liberty Shrine seen from far away: a stepped base, a tall pillar and a bronze figure with a raised kampilan. */
    private static void shrine(Canvas c, int cx, int gy) {
        final int stone = 0xD8D0C0;
        final int stoneD = 0xAFA797;
        final int bronze = 0x5C4E38;
        final int blade = 0xD6DAE2;
        rect(c, cx - 16, gy - 3, 32, 3, stoneD);
        rect(c, cx - 16, gy - 3, 32, 1, stone);
        rect(c, cx - 11, gy - 6, 22, 3, stoneD);
        rect(c, cx - 11, gy - 6, 22, 1, stone);
        rect(c, cx - 7, gy - 9, 14, 3, stoneD);
        rect(c, cx - 7, gy - 9, 14, 1, stone);
        rect(c, cx - 4, gy - 31, 9, 22, stone); // the pillar
        rect(c, cx + 2, gy - 31, 3, 22, stoneD);
        rect(c, cx - 5, gy - 33, 11, 2, stone);
        rect(c, cx - 2, gy - 41, 5, 8, bronze); // robe and legs
        rect(c, cx - 3, gy - 47, 7, 6, bronze); // torso
        rect(c, cx - 1, gy - 51, 3, 4, 0x7A6648); // head
        rect(c, cx - 7, gy - 46, 4, 6, 0x7A6648); // shield arm
        for (int i = 0; i < 10; i++) { // the raised arm and blade
            c.set(cx + 3 + i, gy - 46 - i, 0xFF000000 | (i < 3 ? bronze : blade));
            c.set(cx + 4 + i, gy - 46 - i, 0xFF000000 | (i < 3 ? bronze : blade));
        }
        rect(c, cx - 26, gy - 14, 3, 14, stone); // flanking pylons
        rect(c, cx + 24, gy - 14, 3, 14, stone);
        rect(c, cx - 34, gy - 9, 3, 9, stoneD);
        rect(c, cx + 32, gy - 9, 3, 9, stoneD);
    }

    /** A sandy shoreline: a pale beach with wet sand, foam along the water and rocks. */
    private static BufferedImage shoreBase(long seed) {
        Random r = new Random(seed);
        Canvas c = new Canvas();
        Wobble w = new Wobble(r, new int[] { 2, 5, 9 }, new double[] { 5, 3, 1.5 });
        int baseY = 398;
        int[] top = new int[W];
        for (int x = 0; x < W; x++)
            top[x] = (int) Math.round(baseY + w.at(x));
        for (int x = 0; x < W; x++)
            for (int y = top[x]; y <= 500; y++) {
                int depth = y - top[x];
                int col = C_SAND.body;
                if (depth < 2)
                    col = C_SAND.light;
                else if (depth < 5)
                    col = C_SAND.dark; // wet sand
                else if (depth > 16) {
                    double f = Math.min(1, (depth - 16) / 40.0);
                    col = f * 16 > TropicalScenery.BAYER[y & 3][x & 3] ? C_SAND.dark : C_SAND.body;
                    if (depth > 40 && f * 16 > TropicalScenery.BAYER[(y + 1) & 3][x & 3])
                        col = C_SAND.deep;
                }
                c.set(x, y, col);
            }
        for (int x = 0; x < W; x++) { // surf along the waterline
            if (r.nextInt(3) != 0)
                c.set(x, top[x] - 1, 0xFF000000 | 0xE4ECF6);
            if (r.nextInt(5) == 0)
                c.set(x, top[x] - 2, 0xFF000000 | 0xB9D4E8);
        }
        for (int i = 0; i < 9; i++) { // rocks washed by the waves
            int x = r.nextInt(W);
            boulder(c, r, C_HEADLAND, x, top[x] + 6, 5 + r.nextInt(6));
        }
        return c.toImage();
    }

    /** The shore with its stone monuments: tall pillars with caps, the way the shrine's grounds are marked. */
    private static BufferedImage withShrine(BufferedImage shore, long seed) {
        Canvas c = new Canvas();
        c.over(shore);
        int[] top = topOf(shore);
        int[] spots = { 150, 610, 800 };
        int[] heights = { 36, 32, 22 };
        for (int i = 0; i < spots.length; i++) {
            int x = spots[i];
            int gy = top[x] + 4;
            int h = heights[i];
            rect(c, x - 5, gy - 3, 11, 3, 0xA8A090);
            rect(c, x - 3, gy - h, 7, h - 3, 0xC8C0B0);
            rect(c, x + 2, gy - h, 2, h - 3, 0x9C9484);
            rect(c, x - 4, gy - h - 2, 9, 2, 0xD8D0C0);
            c.set(x, gy - h - 3, 0xFF000000 | 0xD8D0C0);
        }
        return c.toImage();
    }

    // ================================================================== shared pieces

    /** Rolling hills with their trees: fills {@code c} and returns the height of the skyline for every column. */
    private static int[] rollingHills(Canvas c, long seed, Palette p, int baseY, int bottom, int[] freq, double[] amp,
            int clumps, int clumpMin, int clumpMax, int[][] bluffs) {
        Random r = new Random(seed);
        Wobble w = new Wobble(r, freq, amp);
        int[] top = new int[W];
        for (int x = 0; x < W; x++)
            top[x] = (int) Math.round(baseY + w.at(x));
        if (bluffs != null) // raised bluffs with flat tops: {centre, half width, height}
            for (int[] b : bluffs)
                for (int x = 0; x < W; x++) {
                    double t = TropicalScenery.wrapDistance(x, b[0]) / (double) b[1];
                    if (t >= 1)
                        continue;
                    double s = t < 0.55 ? 1 : (1 - t) / 0.45;
                    top[x] -= (int) Math.round(b[2] * s * s * (3 - 2 * s));
                }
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

    /** A low line of shrubs, palms and small tree groups standing on a thin bank, with long empty stretches. */
    private static BufferedImage scatteredBand(long seed, Palette p, int baseY, int palms, int trees, int shrubs) {
        Random r = new Random(seed);
        Canvas c = new Canvas();
        Wobble bank = new Wobble(r, new int[] { 3, 7, 12 }, new double[] { 6, 3, 1.5 });
        for (int x = 0; x < W; x++)
            for (int y = (int) (baseY + bank.at(x)); y < H; y++)
                c.set(x, y, y > baseY + 30 ? p.dark : p.body);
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
        for (int x = 0; x < W; x++)
            for (int y = (int) (baseY + bank.at(x)); y < H; y++)
                c.set(x, y, y > baseY + 36 ? p.dark : p.body);
        for (int x = 0; x < W; x += 12)
            blob(c, r, x + r.nextInt(6), baseY + bank.at(x) + 3 + r.nextInt(4), 8 + r.nextInt(6), p, 0.8);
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
        Wobble bank = new Wobble(r, new int[] { 4, 9, 17 }, new double[] { 5, 3, 1.5 });
        for (int x = 0; x < W; x++)
            for (int y = (int) (baseY + bank.at(x)); y < H; y++)
                c.set(x, y, y > baseY + 28 ? p.deep : p.dark);
        for (int x = 0; x < W; x += 8)
            blob(c, r, x + r.nextInt(5), baseY + bank.at(x) + 4 + r.nextInt(4), 9 + r.nextInt(8), p, 0.9);
        for (int i = 0; i < rocks; i++) {
            int x = r.nextInt(W);
            boulder(c, r, p, x, (int) (baseY + bank.at(x)) + 12, 5 + r.nextInt(7));
        }
        for (int i = 0; i < plants; i++) {
            int x = (int) ((i + 0.5) * W / plants + (r.nextDouble() - 0.5) * 20);
            int rim = (int) (baseY + bank.at(x));
            if (i % 3 == 0)
                TropicalScenery.fern(c, r, x, rim + 9, 14 + r.nextInt(10), p);
            else
                TropicalScenery.tuft(c, r, x, rim + 6, 9 + r.nextInt(6), p);
        }
        return TropicalScenery.raised(c.toImage(), lift);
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

private static void standingStone(Canvas c, Palette sil, int[] top, int cx, int height) {
        for (int y = 0; y < height; y++) {
            double w = 3.5 + 2.2 * Math.sin(Math.PI * Math.min(1, (y + 3) / (double) height)) - y * 0.04;
            for (int x = (int) -w; x <= (int) w; x++)
                c.set(cx + x, top[Math.floorMod(cx, W)] + 2 - y, 0xFF000000 | (x > w * 0.35 ? sil.deep : sil.body));
        }
    }

private static void boulder(Canvas c, Random r, Palette p, int cx, int groundY, int rad) {
        for (int dy = 0; dy < rad; dy++) {
            double half = Math.sqrt(Math.max(0, rad * rad - (rad - dy) * (rad - dy))) * 1.3;
            for (int dx = (int) -half; dx <= (int) half; dx++) {
                double lit = (-dx / half) * 0.6 + (-(rad - dy) / (double) rad) * 0.4 + (r.nextDouble() - 0.5) * 0.3;
                c.set(cx + dx, groundY - rad + dy, 0xFF000000 | (lit > 0.25 ? p.light : lit > -0.3 ? p.body : p.dark));
            }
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

private static void blob(Canvas c, Random r, double cx, double cy, double rad, Palette p, double contrast) {
        TropicalScenery.blob(c, r, cx, cy, rad, p, contrast);
    }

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

private static int luma(int argb) {
        return (299 * ((argb >> 16) & 255) + 587 * ((argb >> 8) & 255) + 114 * (argb & 255)) / 1000;
    }
}
