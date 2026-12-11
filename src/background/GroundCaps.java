package background;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Reads the grass cap of a ground tile picture, so plants can grow on it without any list of tile names.
 *
 * <p>A tile has a grass cap when its top rows contain green pixels. The cap is described by the stretch of the
 * tile's width that carries grass (a rounded corner or the end of a mound has less grass than a flat piece) and by
 * the three main greens of the cap, which the plants copy so they match whatever ground art is used.
 *
 * <p>Every distinct tile picture is analysed once; the level loader hands out one shared image per tile file, so
 * the cache is keyed by the image object itself and a level costs a handful of analyses.
 */
final class GroundCaps {
    /** The grass of one tile picture: where along the tile it grows (fractions of the width) and its colours. */
    static final class Cap {
        final float from;
        final float to;
        final int dark;   // 0xRRGGBB, darkest of the three main greens
        final int mid;
        final int light;

        // Initializes this object.
        Cap(float from, float to, int dark, int mid, int light) {
            this.from = from;
            this.to = to;
            this.dark = dark;
            this.mid = mid;
            this.light = light;
        }
    }

    private static final float CAP_ROWS = 0.11f;     // the top 11% of the picture is where the cap line sits
    private static final float PALETTE_ROWS = 0.33f; // the whole grass band, for sampling colours
    private static final float MIN_RUN = 0.18f;      // less grass than this is not a place to stand plants

    private final Map<BufferedImage, Cap> cache = new IdentityHashMap<>();
    private final Cap none = new Cap(0, 0, 0, 0, 0);

    /** The cap of a tile picture, or null when its top edge is not grass (soil, stone, sand, a wall side). */
    Cap of(BufferedImage tile) {
        if (tile == null)
            return null;
        Cap cap = cache.get(tile);
        if (cap == null) {
            cap = analyse(tile);
            cache.put(tile, cap == null ? none : cap);
        }
        return cap == none ? null : cap;
    }

    // Returns or checks isGreen.
    private static boolean isGreen(int argb) {
        int a = argb >>> 24;
        int r = (argb >> 16) & 255;
        int g = (argb >> 8) & 255;
        int b = argb & 255;
        return a > 200 && g >= 32 && g > r * 1.1 && g > b * 1.3;
    }

    // Performs the analyse operation.
    private static Cap analyse(BufferedImage tile) {
        int w = tile.getWidth();
        int h = tile.getHeight();
        int capRows = Math.max(1, Math.round(h * CAP_ROWS));
        boolean[] grass = new boolean[w];
        for (int x = 0; x < w; x++)
            for (int y = 0; y < capRows; y++)
                if (isGreen(tile.getRGB(x, y))) {
                    grass[x] = true;
                    break;
                }
        // the longest unbroken stretch of grass along the top edge
        int bestStart = 0;
        int bestLength = 0;
        for (int x = 0; x < w; ) {
            if (!grass[x]) {
                x++;
                continue;
            }
            int start = x;
            while (x < w && grass[x])
                x++;
            if (x - start > bestLength) {
                bestStart = start;
                bestLength = x - start;
            }
        }
        if (bestLength < w * MIN_RUN)
            return null;

        // the three most common greens of the grass band, dark to light
        Map<Integer, Integer> counts = new HashMap<>();
        int bandRows = Math.max(1, Math.round(h * PALETTE_ROWS));
        for (int y = 0; y < bandRows; y++)
            for (int x = bestStart; x < bestStart + bestLength; x++) {
                int argb = tile.getRGB(x, y);
                if (isGreen(argb))
                    counts.merge(argb & 0xFFFFFF, 1, Integer::sum);
            }
        int[] top = new int[3];
        int found = 0;
        for (int i = 0; i < 3; i++) {
            int bestColour = -1;
            int bestCount = 0;
            for (Map.Entry<Integer, Integer> e : counts.entrySet())
                if (e.getValue() > bestCount) {
                    bestCount = e.getValue();
                    bestColour = e.getKey();
                }
            if (bestColour < 0)
                break;
            top[found++] = bestColour;
            counts.remove(bestColour);
        }
        if (found < 3)
            return null;
        int[] byLight = {top[0], top[1], top[2]};
        for (int i = 0; i < 3; i++)
            for (int j = i + 1; j < 3; j++)
                if (luma(byLight[j]) < luma(byLight[i])) {
                    int t = byLight[i];
                    byLight[i] = byLight[j];
                    byLight[j] = t;
                }
        return new Cap(bestStart / (float) w, (bestStart + bestLength) / (float) w, byLight[0], byLight[1], byLight[2]);
    }

    // Performs the luma operation.
    private static int luma(int rgb) {
        return 299 * ((rgb >> 16) & 255) + 587 * ((rgb >> 8) & 255) + 114 * (rgb & 255);
    }
}
