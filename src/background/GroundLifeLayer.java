package background;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Random;

import levels.Level;
import levels.LevelDecoration;
import main.Game;

/**
 * Life at ground level: tufts of grass, tall grass, ferns and small flowers that
 * grow on the grassy ground of the level and bend away when the player runs
 * past, and now and then a small animal (a bird by day, a frog by night).
 *
 * This layer lives in the WORLD, not in the backdrop: it is drawn right after the
 * level tiles and before the player, so the plants stand on the real ground.
 *
 * <b>Data structures.</b> All plants of the level are stored once, in parallel
 * arrays sorted by their x position (the level is scanned from left to right).
 * Both {@link #update} and {@link #draw} find the plants near the player or the
 * camera with a binary search and visit only those. Each plant is a small spring
 * (lean and speed) that is pushed by the wind and by the player. The pictures are
 * pre-built for nine lean steps, so bending costs one image draw. The animals are
 * a fixed pool in one {@code ArrayList} (no animal is created while playing).
 *
 * <b>Ground art.</b> The ground is made of 128-pixel "modern" tile pictures. {@link GroundCaps} reads each
 * picture's grass cap (where along the tile it has grass, and its greens), so plants grow only where the art has
 * grass, stay off rounded corners and bare soil, and copy the greens of the cap. A level's plant palette is taken from
 * its most common grass tile, so another region of the world with other ground art gets matching plants by itself.
 * Plants also keep clear of decorations (houses, carts, signs, bushes) that stand on the same ground.
 */
public class GroundLifeLayer {
    /** Greens of the classic tile atlas, used when a level has no modern grass tile: deep, dark, mid, light. */
    private static final int[] CLASSIC_GRASS = { 0xFF224224, 0xFF42742C, 0xFF70A830, 0xFFB0D440 };

    private static final int LEAN_STEPS = 9; // from fully bent left to fully bent right
    private static final int KINDS = 4; // tuft, tall grass, fern, flowering tuft
    private static final int ART_WIDTH = 46;
    private static final int ART_HEIGHT = 22;

    private static final double SPRING = 15.0; // how quickly a plant returns to rest (radians per second)
    private static final double DAMPING = 0.38;

    // plants per ground tile are chosen from a 0..255 roll: below NONE no plant, below ONE one plant, else two
    private static final int PLANT_NONE = 80;
    private static final int PLANT_ONE = 190;

    private static final int MAX_BIRDS = 2;
    private static final int MAX_FROGS = 1;

    private final DayNightCycle cycle;
    private final double secondsPerUpdate;
    private final int tile = Game.TILES_SIZE;
    private final Random random = new Random(5);
    private final GroundCaps caps = new GroundCaps();
    private int[] grass = CLASSIC_GRASS; // the greens of the plants of the current level

    private final BufferedImage[][] frames = new BufferedImage[KINDS][LEAN_STEPS];
    private final ArrayList<GroundCritter> critters = new ArrayList<>();

    // the plants of the level, sorted by x
    private int plantCount;
    private float[] plantX = new float[0];
    private int[] plantBase = new int[0];
    private byte[] plantKind = new byte[0];
    private float[] plantPhase = new float[0];
    private float[] lean = new float[0];
    private float[] leanSpeed = new float[0];

    private int[][] builtFrom;
    private boolean[][] surface = new boolean[0][0];
    private float[][] capFrom = new float[0][0]; // where the grass of a surface tile starts and ends (fractions of the tile)
    private float[][] capTo = new float[0][0];

    private double windClock;
    private double spawnTimer = 4;
    private double playerX;
    private double playerFeetY;
    private double playerSpeed; // 0..1, how fast the player is moving sideways
    private double previousPlayerX = Double.NaN;

    // Initializes this object.
    public GroundLifeLayer(DayNightCycle cycle, double updatesPerSecond) {
        this.cycle = cycle;
        this.secondsPerUpdate = 1.0 / updatesPerSecond;
        buildFrames();
        for (int i = 0; i < MAX_BIRDS; i++)
            critters.add(new GroundBird(this));
        for (int i = 0; i < MAX_FROGS; i++)
            critters.add(new Frog(this));
    }

    /** True when the point (x, y) lies on a decoration that stands on the ground, so no plant may grow there. */
    private boolean coveredByDecoration(java.util.List<LevelDecoration> decorations, double x, double groundY) {
        double scale = tile / (double) Game.TILES_DEFAULT_SIZE;
        for (LevelDecoration d : decorations) {
            double left = d.getX() * scale;
            double width = d.getWidth() * scale;
            double bottom = (d.getY() + d.getHeight()) * scale;
            if (bottom < groundY - tile * 0.15 || bottom > groundY + tile * 0.5)
                continue; // it hangs on a wall, floats, or belongs to ground at another height
            String name = d.getAssetPath() == null ? "" : d.getAssetPath().getFileName().toString();
            double margin = tile * 0.12; // a little clearance around the object
            if (name.contains("Tree")) { // only the trunk blocks the ground
                left += width * 0.35;
                width *= 0.3;
            }
            if (x >= left - margin && x <= left + width + margin)
                return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ access for the animals

    int getTileSize() {
        return tile;
    }

    // Performs the random operation.
    Random random() {
        return random;
    }

    // Returns or checks getCycle.
    DayNightCycle getCycle() {
        return cycle;
    }

    // Returns or checks getPlayerX.
    double getPlayerX() {
        return playerX;
    }

    // Returns or checks getPlayerFeetY.
    double getPlayerFeetY() {
        return playerFeetY;
    }

    // Returns or checks isSurface.
    boolean isSurface(int column, int row) {
        return row >= 0 && row < surface.length && column >= 0 && column < surface[row].length && surface[row][column];
    }

    // ------------------------------------------------------------------ building the level's plants

    // Handles the build operation.
    private void build(Level level) {
        int[][] data = level.getLevelData();
        builtFrom = data;
        int rows = data.length;
        int columns = data[0].length;
        surface = new boolean[rows][columns];
        capFrom = new float[rows][columns];
        capTo = new float[rows][columns];
        TileClassifier classifier = new TileClassifier();
        java.util.Map<GroundCaps.Cap, Integer> capUse = new java.util.IdentityHashMap<>();
        int surfaces = 0;
        for (int row = 0; row < rows; row++)
            for (int column = 0; column < columns; column++) {
                // a ground tile whose top is grass with open air above it: either a classic grass-topped atlas tile
                // or a modern tile picture whose top edge has a grass cap (soil, stone and sand have none)
                GroundCaps.Cap cap = caps.of(level.getModernTile(column, row));
                boolean classic = classifier.isWalkableSurface(level.getSpriteIndex(column, row));
                if ((classic || cap != null)
                        && classifier.isSolid(data, column, row)
                        && (row == 0 || !classifier.isSolid(data, column, row - 1))) {
                    surface[row][column] = true;
                    capFrom[row][column] = cap == null ? 0f : cap.from;
                    capTo[row][column] = cap == null ? 1f : cap.to;
                    if (cap != null)
                        capUse.merge(cap, 1, Integer::sum);
                    surfaces++;
                }
            }
        chooseGrass(capUse);
        java.util.List<LevelDecoration> decorations = level.getDecorations();
        int capacity = surfaces * 2;
        plantX = new float[capacity];
        plantBase = new int[capacity];
        plantKind = new byte[capacity];
        plantPhase = new float[capacity];
        lean = new float[capacity];
        leanSpeed = new float[capacity];
        plantCount = 0;
        int margin = Math.round(tile * 0.14f); // keeps roots off the rounded ends of a cap
        for (int column = 0; column < columns; column++)
            for (int row = 0; row < rows; row++) {
                if (!surface[row][column])
                    continue;
                int from = Math.round(capFrom[row][column] * tile) + margin;
                int to = Math.round(capTo[row][column] * tile) - margin;
                if (to - from < tile * 0.12f)
                    continue; // too little grass on this tile to hold a plant
                int h = hash(column, row);
                int roll = (h >>> 8) & 255;
                int plants = roll < PLANT_NONE ? 0 : roll < PLANT_ONE ? 1 : 2;
                for (int j = 0; j < plants; j++) {
                    int offset = from + ((h >>> (j * 9 + 3)) & 0x7F) % (to - from + 1);
                    int pick = (h >>> (j * 7 + 5)) & 63;
                    float x = column * tile + offset;
                    if (coveredByDecoration(decorations, x, row * tile))
                        continue;
                    plantX[plantCount] = x;
                    plantBase[plantCount] = row * tile;
                    plantKind[plantCount] = (byte) (pick < 28 ? 0 : pick < 44 ? 1 : pick < 55 ? 2 : 3);
                    plantPhase[plantCount] = (h & 1023) * 0.0061f;
                    plantCount++;
                }
            }
        sortPlantsByX();
        for (GroundCritter critter : critters)
            critter.active = false;
    }

    /**
     * Puts the plants in order of x. They are created column by column, but a tile can hold two plants and a column
     * can hold ground at several heights, so a few neighbours are out of order; the binary search needs them sorted.
     * The list is almost sorted already, so an insertion sort is a single quick pass.
     */
    private void sortPlantsByX() {
        for (int i = 1; i < plantCount; i++) {
            float x = plantX[i];
            int base = plantBase[i];
            byte kind = plantKind[i];
            float phase = plantPhase[i];
            int j = i - 1;
            while (j >= 0 && plantX[j] > x) {
                plantX[j + 1] = plantX[j];
                plantBase[j + 1] = plantBase[j];
                plantKind[j + 1] = plantKind[j];
                plantPhase[j + 1] = plantPhase[j];
                j--;
            }
            plantX[j + 1] = x;
            plantBase[j + 1] = base;
            plantKind[j + 1] = kind;
            plantPhase[j + 1] = phase;
        }
    }

    /** The plants take the greens of the level's most common grass tile (the classic palette if it has none). */
    private void chooseGrass(java.util.Map<GroundCaps.Cap, Integer> capUse) {
        GroundCaps.Cap best = null;
        int bestCount = 0;
        for (java.util.Map.Entry<GroundCaps.Cap, Integer> e : capUse.entrySet())
            if (e.getValue() > bestCount) {
                bestCount = e.getValue();
                best = e.getKey();
            }
        int[] palette = CLASSIC_GRASS;
        if (best != null)
            palette = new int[] { 0xFF000000 | best.dark, 0xFF000000 | best.mid,
                    0xFF000000 | mix(best.mid, best.light, 0.5f), 0xFF000000 | best.light };
        if (!java.util.Arrays.equals(palette, grass)) {
            grass = palette;
            buildFrames();
        }
    }

    // Performs the mix operation.
    private static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    // Returns or checks hash.
    private static int hash(int column, int row) {
        int h = column * 374761393 + row * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return h ^ (h >>> 16);
    }

    /** First plant whose x is not less than {@code x} (binary search; the plants are sorted by x). */
    private int firstPlantFrom(double x) {
        int low = 0;
        int high = plantCount;
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (plantX[mid] < x)
                low = mid + 1;
            else
                high = mid;
        }
        return low;
    }

    // ------------------------------------------------------------------ update

    // Handles the update operation.
    public void update(Level level, Rectangle2D.Float playerHitbox) {
        if (builtFrom != level.getLevelData())
            build(level);
        double centre = playerHitbox.x + playerHitbox.width / 2.0;
        playerFeetY = playerHitbox.y + playerHitbox.height;
        double speed = Double.isNaN(previousPlayerX) ? 0 : Math.abs(centre - previousPlayerX);
        previousPlayerX = centre;
        playerX = centre;
        // eased, so one stray frame does not make the grass jump
        playerSpeed += (Math.min(1, speed / (tile * 0.03)) - playerSpeed) * 0.25;

        double dt = secondsPerUpdate;
        windClock += dt;
        double gust = 0.55 + 0.45 * Math.sin(windClock * 0.31) * Math.sin(windClock * 0.113 + 1.0);

        double reach = tile * 0.95;
        int from = firstPlantFrom(centre - Game.GAME_WIDTH * 0.75 - 60);
        double to = centre + Game.GAME_WIDTH * 0.75 + 60;
        for (int i = from; i < plantCount && plantX[i] <= to; i++) {
            double target = 0.16 * gust * Math.sin(windClock * 1.6 + plantX[i] * 0.012 + plantPhase[i]);
            double distance = plantX[i] - centre;
            double above = plantBase[i] - playerFeetY; // > 0 when the player is above the plant
            if (Math.abs(distance) < reach && above > -tile * 0.6 && above < tile * 0.1) {
                // pushed away from the player: harder the closer and the faster the player is
                double push = (1 - Math.abs(distance) / reach) * (0.12 + 0.88 * playerSpeed);
                target += Math.signum(distance) * push * 1.4;
            }
            target = Math.max(-1, Math.min(1, target));
            double acceleration = -SPRING * SPRING * (lean[i] - target) - 2 * DAMPING * SPRING * leanSpeed[i];
            leanSpeed[i] += (float) (acceleration * dt);
            lean[i] += (float) (leanSpeed[i] * dt);
            lean[i] = Math.max(-1.2f, Math.min(1.2f, lean[i]));
        }

        for (GroundCritter critter : critters)
            critter.update(dt);
        spawnTimer -= dt;
        if (spawnTimer <= 0) {
            spawnTimer = 7 + random.nextDouble() * 9;
            trySpawn();
        }
    }

    // Performs the trySpawn operation.
    private void trySpawn() {
        GroundCritter candidate = null;
        int free = 0;
        for (GroundCritter critter : critters)
            if (!critter.isActive() && critter.livesNow(cycle) && random.nextInt(++free) == 0)
                candidate = critter; // a random one of the free animals that suit the time of day
        if (candidate == null || surface.length == 0)
            return;
        int playerColumn = (int) (playerX / tile);
        for (int attempt = 0; attempt < 14; attempt++) {
            int column = playerColumn + random.nextInt(19) - 9;
            if (Math.abs(column - playerColumn) < 4)
                continue;
            int row = surfaceRowNear(column, playerFeetY);
            if (row < 0 || runLength(column, row) < 3)
                continue;
            candidate.spawn(column, row);
            return;
        }
    }

    /** The surface row of a column that is nearest (vertically) to {@code y}; -1 when the column has none. */
    private int surfaceRowNear(int column, double y) {
        int best = -1;
        double bestDistance = Double.MAX_VALUE;
        for (int row = 0; row < surface.length; row++)
            if (column >= 0 && column < surface[row].length && surface[row][column]
                    && Math.abs(row * tile - y) < bestDistance) {
                bestDistance = Math.abs(row * tile - y);
                best = row;
            }
        return best;
    }

    // Handles the runLength operation.
    private int runLength(int column, int row) {
        int length = 1;
        for (int c = column - 1; isSurface(c, row); c--)
            length++;
        for (int c = column + 1; isSurface(c, row); c++)
            length++;
        return length;
    }

    // ------------------------------------------------------------------ draw

    // Handles the draw operation.
    public void draw(Graphics2D g, int cameraX) {
        int from = firstPlantFrom(cameraX - ART_WIDTH * 2);
        int right = cameraX + Game.GAME_WIDTH + ART_WIDTH * 2;
        for (int i = from; i < plantCount && plantX[i] <= right; i++) {
            int step = Math.round((lean[i] + 1f) * (LEAN_STEPS - 1) / 2f);
            step = Math.max(0, Math.min(LEAN_STEPS - 1, step));
            BufferedImage image = frames[plantKind[i]][step];
            int x = Math.round(plantX[i]) - cameraX - image.getWidth() / 2;
            int y = plantBase[i] - image.getHeight() + 3; // the roots sit in the grass cap
            g.drawImage(image, x, y, null);
        }
        for (GroundCritter critter : critters)
            critter.draw(g, cameraX);
    }

    // ------------------------------------------------------------------ the plant pictures

    /** A small raster of art pixels (one art pixel is one pixel of the 32-pixel ground tiles). */
    private static final class Raster {
        final int[] px = new int[ART_WIDTH * ART_HEIGHT];

        // Handles the set operation.
        void set(int x, int y, int argb) {
            if (x >= 0 && x < ART_WIDTH && y >= 0 && y < ART_HEIGHT)
                px[y * ART_WIDTH + x] = argb;
        }
    }

    // Handles the buildFrames operation.
    private void buildFrames() {
        double scale = tile / 32.0;
        for (int kind = 0; kind < KINDS; kind++) {
            Raster raster = new Raster();
            Random r = new Random(1000 + kind);
            paint(raster, kind, r, grass);
            int top = ART_HEIGHT;
            for (int y = 0; y < ART_HEIGHT && top == ART_HEIGHT; y++)
                for (int x = 0; x < ART_WIDTH; x++)
                    if (raster.px[y * ART_WIDTH + x] != 0) {
                        top = y;
                        break;
                    }
            int content = Math.max(1, ART_HEIGHT - 1 - top);
            for (int step = 0; step < LEAN_STEPS; step++) {
                double bend = (step - (LEAN_STEPS - 1) / 2.0) / ((LEAN_STEPS - 1) / 2.0); // -1..1
                BufferedImage art = new BufferedImage(ART_WIDTH, ART_HEIGHT, BufferedImage.TYPE_INT_ARGB);
                for (int y = top; y < ART_HEIGHT; y++) {
                    double up = (ART_HEIGHT - 1 - y) / (double) content; // 0 at the roots, 1 at the top
                    int shift = (int) Math.round(bend * content * 0.55 * Math.pow(up, 1.5));
                    for (int x = 0; x < ART_WIDTH; x++) {
                        int argb = raster.px[y * ART_WIDTH + x];
                        if (argb != 0 && x + shift >= 0 && x + shift < ART_WIDTH)
                            art.setRGB(x + shift, y, argb);
                    }
                }
                BufferedImage big = new BufferedImage((int) Math.round(ART_WIDTH * scale),
                        (int) Math.round(ART_HEIGHT * scale), BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = big.createGraphics();
                g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                        java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g.drawImage(art, 0, 0, big.getWidth(), big.getHeight(), null);
                g.dispose();
                frames[kind][step] = big;
            }
        }
    }

    // Performs the paint operation.
    private static void paint(Raster r, int kind, Random rnd, int[] grass) {
        int cx = ART_WIDTH / 2;
        int base = ART_HEIGHT - 1;
        switch (kind) {
        case 0: // a low tuft
            for (int i = 0; i < 7; i++)
                blade(r, grass, cx - 3 + i, base, 5 + rnd.nextInt(5), (i - 3) * 0.45 + (rnd.nextDouble() - 0.5));
            break;
        case 1: // tall grass
            for (int i = 0; i < 8; i++)
                blade(r, grass, cx - 4 + i, base, 9 + rnd.nextInt(7), (i - 3.5) * 0.7 + (rnd.nextDouble() - 0.5) * 1.2);
            break;
        case 2: // a fern: arching fronds with leaflets
            for (int i = 0; i < 9; i++) {
                double angle = Math.PI * (0.10 + 0.80 * i / 8.0); // from the right, over the top, to the left
                frond(r, grass, cx, base, angle, 11 + rnd.nextInt(4));
            }
            break;
        default: // a tuft with small flowers
            for (int i = 0; i < 6; i++)
                blade(r, grass, cx - 3 + i, base, 5 + rnd.nextInt(4), (i - 2.5) * 0.4);
            int[] petals = { 0xFFF4F0E0, 0xFFF0C8D8, 0xFFF0D860 };
            for (int f = 0; f < 3; f++) {
                int fx = cx - 4 + f * 4 + rnd.nextInt(2);
                int fy = base - 9 - rnd.nextInt(4);
                for (int y = fy + 1; y < base; y++)
                    r.set(fx, y, grass[1]);
                int petal = petals[rnd.nextInt(petals.length)];
                r.set(fx - 1, fy, petal);
                r.set(fx + 1, fy, petal);
                r.set(fx, fy - 1, petal);
                r.set(fx, fy + 1, petal);
                r.set(fx, fy, 0xFFE8A030);
            }
            break;
        }
    }

    // Performs the blade operation.
    private static void blade(Raster r, int[] grass, int x0, int base, int height, double curve) {
        for (int s = 0; s <= height; s++) {
            double t = s / (double) height;
            int x = (int) Math.round(x0 + curve * t * t * height * 0.45);
            int y = base - s;
            int colour = t < 0.30 ? grass[1] : t < 0.78 ? grass[2] : grass[3];
            r.set(x, y, colour);
            if (s > 0 && s < height - 1)
                r.set(x + 1, y, t < 0.5 ? grass[1] : grass[2]); // blades are two pixels wide
        }
    }

    // Performs the frond operation.
    private static void frond(Raster r, int[] grass, int cx, int base, double angle, int length) {
        double dx = Math.cos(angle);
        double dy = -Math.sin(angle);
        for (int s = 0; s <= length * 2; s++) {
            double t = s / (double) (length * 2);
            double x = cx + dx * length * t;
            double y = base + dy * length * t + 0.55 * length * t * t; // arches over and droops
            r.set((int) Math.round(x), (int) Math.round(y), grass[1]);
            if (s % 2 == 0 && t > 0.15) {
                int leaflet = Math.max(1, (int) Math.round(3 * Math.sin(Math.PI * Math.min(1, t * 1.05))));
                for (int k = 1; k <= leaflet; k++) {
                    r.set((int) Math.round(x) - k, (int) Math.round(y) + (k + 1) / 2, k == leaflet ? grass[3] : grass[2]);
                    r.set((int) Math.round(x) + k, (int) Math.round(y) + (k + 1) / 2, k == leaflet ? grass[3] : grass[2]);
                }
            }
        }
    }
}
