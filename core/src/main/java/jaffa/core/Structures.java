package jaffa.core;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Builds the landmarks: first {@link #shape} bends the ground, then {@link #build} adds what stands on it. */
final class Structures {
    private static final int SEA = Terrain.SEA, RIM = 98;
    private Structures() {}

    static void shape(Terrain t, Terrain.Column c, int x, int z) {
        Landmark m = c.mark; double d = c.dist;
        switch (m.kind()) {
            case VOLCANO -> {
                double wob = d + t.rough.fractal(x / 14.0, z / 14.0, 2) * 7, k = 1 - Math.max(0, wob) / m.kind().radius;
                if (k <= 0) return;
                int cone = (int) (m.ground() - 2 + (RIM - m.ground()) * Math.pow(k, 1.25));
                if (d < 6.5) cone = RIM - 12;
                if (cone < c.height) return;
                c.height = cone;
                // Trees and grass creep up the foot of it.
                if (k < .3 + t.forest.at(x / 9.0, 1.5, z / 9.0) * .35 && cone > SEA + 1) { c.top = Block.GRASS; c.under = Block.DIRT; return; }
                c.top = c.under = Block.BASALT;
                double a = Math.atan2(z - m.z(), x - m.x()); int streams = 5;
                double off = Math.abs(Math.IEEEremainder(a + t.rough.at(d / 13, m.x(), .5) * .5 - m.seed() % 7, 2 * Math.PI / streams)) * Math.max(4, d);
                if (d < 3.6 || d > 6 && off < 1.1 && d < 24 + Math.floorMod((int) Math.round(a * 2) * 7 + (int) m.seed(), 18)) c.top = Block.LAVA;
            }
            case GIANT_TREE_ISLAND -> {
                double k = 1 - (d + t.rough.fractal(x / 10.0, z / 10.0, 2) * 5) / 31; if (k <= 0) return;
                int y = (int) (SEA - 7 + 24 * Math.pow(k, .85)); if (y < c.height) return;
                c.height = y; c.top = c.under = y <= SEA + 1 ? Block.SAND : Block.DIRT;
            }
            case CRATER_FIELD -> {
                Random r = new Random(m.seed()); double ax = m.x(), az = m.z(), size = 19, deep = 13;
                for (int i = 0; i < 6; i++) {
                    double e = Math.hypot(x - ax, z - az), k = e / size;
                    if (k < 1) { c.height = Math.max(8, c.height - (int) (deep * (1 - k * k))); c.top = c.under = Block.DIRT; c.dry = c.height >= SEA || !floods(t, m, i, ax, az, size); return; }
                    if (k < 1.22 && c.height > SEA) { c.height += (int) Math.round(2.2 * (1 - Math.abs(k - 1.1) / .12)); c.top = Block.SNOW; }
                    double a = i * 1.26 + r.nextDouble() * .5, far = 40 + r.nextInt(26); ax = m.x() + Math.cos(a) * far; az = m.z() + Math.sin(a) * far; size = 6 + r.nextInt(5); deep = 4 + r.nextInt(3);
                }
            }
            case OIL_POOL, OIL_SEEP -> { if (d < 8) c.height = m.ground() - (t.works != null && t.works.draws(m) && t.works.sunk(x, z) ? 1 : 0); }
            case OBSIDIAN_ALTAR, BLOOD_SHRINE -> { if (d < m.kind().radius - 1) c.height = m.ground(); }
            default -> { }
        }
    }

    private record Bowl(Landmark mark, int index) {}
    private static final Map<Bowl, Boolean> FLOODED = new ConcurrentHashMap<>();
    /** Whether the sea reaches the edge of a crater, so that it fills up to sea level. */
    private static boolean floods(Terrain t, Landmark m, int i, double ax, double az, double size) {
        Bowl b = new Bowl(m, i); Boolean known = FLOODED.get(b); if (known != null) return known;
        boolean wet = false; int n = (int) (size * 7);
        // Just outside the bowl, where the land is not dug away.
        for (int j = 0; j < n && !wet; j++) { double a = j * 2 * Math.PI / n, r = size + 1; wet = t.height((int) Math.round(ax + Math.cos(a) * r), (int) Math.round(az + Math.sin(a) * r)) < SEA; }
        FLOODED.put(b, wet); return wet;
    }

    static void build(Terrain t, Canvas c, Landmark m) {
        int x = m.x(), z = m.z(), g = m.ground(); Random r = new Random(m.seed());
        switch (m.kind()) {
            case OIL_GEYSER -> geyser(t, c, m, r);
            case SEA_PAGODA -> pagoda(c, x, z, g);
            case GIANT_TREE_ISLAND -> giantTree(t, c, x, z);
            case VOLCANO -> { for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) if (Math.hypot(dx, dz) < 3.6) for (int y = 9; y <= RIM - 12; y++) c.put(x + dx, y, z + dz, Block.LAVA); }
            case CRATER_FIELD -> {
                int floor = t.height(x, z);
                for (int dx = -20; dx <= 20; dx++) for (int dz = -20; dz <= 20; dz++) if (c.has(x + dx, 50, z + dz)) for (int y = floor - 3; y < g + 3; y++)
                    if (c.get(x + dx, y, z + dz) == Block.DIRT && t.chance(x + dx, y, z + dz) < .07) c.put(x + dx, y, z + dz, t.chance(x + dx, y + 200, z + dz) < .6 ? Block.IRON_ORE : Block.COAL_ORE);
                blob(t, c, x, floor + 1, z, 3.2, Block.METEOR);
            }
            case OIL_SEEP -> { if (t.works.draws(m)) return; for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) if (Math.abs(dx) + Math.abs(dz) <= 3) { c.put(x + dx, g, z + dz, Block.AIR); c.put(x + dx, g - 1, z + dz, Block.OIL); c.put(x + dx, g - 2, z + dz, Block.OIL); c.put(x + dx, g - 3, z + dz, Block.SANDSTONE); } }
            case OIL_POOL -> { for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) { double d = Math.hypot(dx, dz) + t.chance(x + dx, 3, z + dz); if (d < 5.3) { int n = d < 3 ? 3 : 1; for (int y = 0; y < n; y++) c.put(x + dx, g - y, z + dz, Block.OIL); c.put(x + dx, g - n, z + dz, Block.STONE); } } }
            case OBSIDIAN_ALTAR -> altar(t, c, x, g, z);
            case BLOOD_SHRINE -> shrine(t, c, x, g, z);
            case SLIME_ISLAND -> slime(t, c, m, r);
        }
    }

    private static void blob(Terrain t, Canvas c, int x, int y, int z, double r, Block b) {
        int n = (int) Math.ceil(r);
        for (int dx = -n; dx <= n; dx++) for (int dy = -n; dy <= n; dy++) for (int dz = -n; dz <= n; dz++)
            if (Math.sqrt(dx * dx + dy * dy + dz * dz) < r - t.chance(x + dx, y + dy, z + dz) * .8) c.put(x + dx, y + dy, z + dz, b);
    }

    /** Black column on the sea, wide foot and thin top, over a buried reservoir; arms of oil drift out on the water. */
    private static void geyser(Terrain t, Canvas c, Landmark m, Random r) {
        int x = m.x(), z = m.z(), top = SEA + 32, cy = 20;
        for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 8; dz++) for (int y = cy - 8; y <= cy + 8; y++) {
            double d = Math.sqrt(dx * dx + dz * dz + (y - cy) * (y - cy)); if (d < 8) c.put(x + dx, y, z + dz, d < 6.6 ? Block.OIL : Block.STONE);
        }
        for (int y = cy; y <= top; y++) {
            double w = y < m.ground() ? 1.3 : y <= SEA + 7 ? 3 : y <= SEA + 11 ? 2.3 : y <= SEA + 18 ? 1.5 : .6; int n = (int) Math.ceil(w);
            for (int dx = -n; dx <= n; dx++) for (int dz = -n; dz <= n; dz++) if (Math.hypot(dx, dz) <= w) c.put(x + dx, y, z + dz, Block.OIL);
        }
        for (int arm = 0; arm < 8; arm++) {
            double a = arm * Math.PI / 4 + r.nextDouble() * .6, px = x, pz = z; int n = 14 + r.nextInt(18);
            for (int i = 0; i < n; i++) {
                px += Math.cos(a); pz += Math.sin(a); a += (r.nextDouble() - .5) * .7;
                int ix = (int) Math.round(px), iz = (int) Math.round(pz);
                for (int e = 0; e < (i < 9 ? 2 : 1); e++) if (c.get(ix + e, SEA, iz) == Block.WATER) c.put(ix + e, SEA, iz, Block.OIL);
            }
        }
    }

    /** Three tiers, each smaller, on stilts in the sea: pale screens between dark posts, galleries, swept roofs, finials. */
    private static void pagoda(Canvas c, int x, int z, int seabed) {
        int y = SEA + 2; Block post = Block.REDWOOD_LOG;
        for (int dx = -9; dx <= 9; dx += 6) for (int dz = -9; dz <= 9; dz += 6) c.box(x + dx, seabed - 2, z + dz, x + dx, y - 1, z + dz, post);
        for (int half = 8; half >= 4; half -= 2, y += 8) {
            int deck = half + 2;
            c.box(x - deck, y, z - deck, x + deck, y, z + deck, Block.PLANKS);
            for (int i = -deck; i <= deck; i++) if (Math.abs(i) > 1) for (int s = -1; s <= 1; s += 2) { rail(c, x + i, y + 1, z + s * deck, i, deck); rail(c, x + s * deck, y + 1, z + i, i, deck); }
            for (int i = -half; i <= half; i++) for (int s = -1; s <= 1; s += 2) {
                Block b = Math.abs(i) == half || Math.floorMod(i, 4) == 2 ? post : Block.SCREEN_WALL;
                for (int h = 1; h <= 5; h++) { if (Math.abs(i) <= 1 && h <= 3) continue; c.put(x + i, y + h, z + s * half, b); c.put(x + s * half, y + h, z + i, b); }
            }
            // Roof: a skirt that steps down and out, with lifted corners.
            for (int k = 0; k < 4; k++) { int e = half + 3 - k; for (int i = -e; i <= e; i++) for (int s = -1; s <= 1; s += 2) { int lift = Math.abs(i) >= e - (k == 0 ? 1 : 0) ? 1 : 0;
                c.put(x + i, y + 5 + k / 2 + lift, z + s * e, Block.ROOF_TILE); c.put(x + s * e, y + 5 + k / 2 + lift, z + i, Block.ROOF_TILE); } }
            for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) c.box(x + sx * (half + 3), y + 7, z + sz * (half + 3), x + sx * (half + 3), y + 8, z + sz * (half + 3), post);
            c.box(x - half + 1, y + 6, z - half + 1, x + half - 1, y + 7, z + half - 1, Block.PLANKS);
            if (half > 4) stairs(c, x - half + 1, y, z + half - 4);
        }
        for (int k = 0; k < 4; k++) c.box(x - 4 + k, y - 1 + k, z - 4 + k, x + 4 - k, y - 1 + k, z + 4 - k, Block.ROOF_TILE);
        c.box(x, y + 3, z, x, y + 8, z, post);
        // Cut the stair wells last, through the floors above.
        c.box(x - 4, SEA + 2 + 6, z + 4, x + 1, SEA + 2 + 8, z + 4, Block.AIR); stairs(c, x - 7, SEA + 2, z + 4);
        c.box(x - 2, SEA + 10 + 6, z + 2, x + 3, SEA + 10 + 8, z + 2, Block.AIR); stairs(c, x - 5, SEA + 10, z + 2);
    }
    private static void rail(Canvas c, int x, int y, int z, int i, int deck) { c.put(x, y, z, Block.REDWOOD_LOG); if (Math.abs(i) == deck) c.put(x, y + 1, z, Block.REDWOOD_LOG); }
    private static void stairs(Canvas c, int x, int y, int z) { for (int i = 0; i < 8; i++) { c.put(x + i, y + 1 + i, z, Block.PLANKS); } }

    private static void giantTree(Terrain t, Canvas c, int x, int z) {
        int h = t.height(x, z);
        for (int[] b : new int[][]{{0, 26, 0, 9}, {6, 22, 3, 6}, {-6, 21, -2, 6}, {2, 20, -7, 6}, {-3, 22, 6, 6}}) for (int dy = -5; dy <= 5; dy++) {
            double r = b[3] * Math.sqrt(1 - dy * dy / 30.0); int n = (int) Math.ceil(r);
            for (int dx = -n; dx <= n; dx++) for (int dz = -n; dz <= n; dz++) { int px = x + b[0] + dx, py = h + b[1] + dy, pz = z + b[2] + dz; if (Math.hypot(dx, dz) < r - t.chance(px, py, pz) * 2) c.soft(px, py, pz, Block.LEAVES); }
        }
        for (int y = -3; y <= 24; y++) { double w = 2.3 + Math.max(0, 3 - y) * .5; for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) if (Math.hypot(dx, dz) <= w) c.put(x + dx, h + y, z + dz, Block.LOG); }
    }

    /** Four black pillars round a black floor, partly fallen. */
    private static void altar(Terrain t, Canvas c, int x, int g, int z) {
        c.box(x - 4, g, z - 4, x + 4, g, z + 4, Block.OBSIDIAN);
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) for (int far = 3; far <= 6; far += 3) {
            int n = 2 + (int) (t.chance(x + sx * far, 1, z + sz * far) * 5); c.box(x + sx * far, g + 1, z + sz * far, x + sx * far, g + n, z + sz * far, Block.OBSIDIAN);
        }
        c.box(x - 1, g + 1, z - 1, x + 1, g + 1, z + 1, Block.OBSIDIAN); c.put(x, g + 2, z, Block.RUNE);
        for (int[] s : new int[][]{{2, 0}, {-2, 0}, {0, 2}, {0, -2}}) c.put(x + s[0], g + 1, z + s[1], Block.AIR_CRYSTAL);
    }

    /** Stepped stone rings around a red pool, runes set in the steps, broken columns at the corners. */
    private static void shrine(Terrain t, Canvas c, int x, int g, int z) {
        for (int k = 0; k < 3; k++) { int e = 8 - 2 * k; for (int dx = -e; dx <= e; dx++) for (int dz = -e; dz <= e; dz++) if (t.chance(x + dx, 40 + k, z + dz) > .06) c.put(x + dx, g + k, z + dz, Math.max(Math.abs(dx), Math.abs(dz)) == e && Math.floorMod(dx + dz, 4) == 0 ? Block.RUNE : t.chance(x + dx, 50 + k, z + dz) < .3 ? Block.STONE : Block.COBBLESTONE); }
        c.box(x - 1, g + 3, z - 1, x + 1, g + 3, z + 1, Block.RUNE); c.box(x - 1, g + 2, z - 1, x + 1, g + 2, z + 1, Block.RUNE); c.put(x, g + 3, z, Block.BLOOD);
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) { int n = 3 + (int) (t.chance(x + sx * 7, 1, z + sz * 7) * 5); c.box(x + sx * 7, g + 1, z + sz * 7, x + sx * 7, g + n, z + sz * 7, Block.COBBLESTONE); if (n > 5) c.put(x + sx * 7, g + n + 1, z + sz * 7, Block.FIRE_CRYSTAL); }
    }

    /** Floating lime-green island on stepped teal earth, with drooping cyan trees and a pond. */
    private static void slime(Terrain t, Canvas c, Landmark m, Random r) {
        int x = m.x(), z = m.z(), y = m.ground(); double rx = 11 + r.nextInt(6), rz = 11 + r.nextInt(6);
        int px = r.nextInt(7) - 3, pz = r.nextInt(7) - 3;
        for (int dx = -17; dx <= 17; dx++) for (int dz = -17; dz <= 17; dz++) {
            double e = dx * dx / (rx * rx) + dz * dz / (rz * rz) + t.rough.at((x + dx) / 7.0, .5, (z + dz) / 7.0) * .25; if (e >= 1) continue;
            int deep = 2 + (int) ((1 - e) * 9), top = 0; boolean pond = Math.hypot(dx - px, dz - pz) < 3.2;
            if (e < .45 && !pond) top = 1; // the pond lies lower than its bank
            for (int k = -deep; k <= top; k++) c.put(x + dx, y + k, z + dz, k == top ? (pond ? Block.WATER : Block.SLIMY_GRASS) : Block.SLIME_DIRT);
            if (!pond && t.chance(x + dx, 9, z + dz) < .2) c.soft(x + dx, y + top + 1, z + dz, Block.SLIMY_TUFT);
        }
        for (int i = 0; i < 3; i++) {
            double a = i * 2.1 + r.nextDouble(); int tx = x + (int) (Math.cos(a) * rx * .62), tz = z + (int) (Math.sin(a) * rz * .62), tall = 6 + r.nextInt(3);
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) { double d = Math.hypot(dx, dz); if (d > 3.4) continue; int drop = d > 2.4 ? 1 + (int) (t.chance(tx + dx, 8, tz + dz) * 4) : 1; for (int k = 0; k < drop; k++) c.soft(tx + dx, y + tall - k + (d < 1.6 ? 1 : 0), tz + dz, Block.SLIMY_LEAVES); }
            c.box(tx, y + 1, tz, tx, y + tall, tz, Block.CONGEALED_SLIME);
        }
    }
}
