package jaffa.core;

import java.util.Random;

/** Trees and ground plants. */
final class Flora {
    private Flora() {}

    /** Grows the trees rooted in chunk (ox, oz), keeping only the parts that fall on the canvas. */
    static void trees(Terrain t, Canvas c, int ox, int oz) {
        Random r = new Random(t.mix(ox, 11, oz));
        double density = t.forest.at(ox / 7.0 + .5, 0, oz / 7.0 + .5);
        Biome here = t.biome(ox * 16 + 8, oz * 16 + 8);
        int tries = switch (here) {
            case PLAINS -> density > .15 ? 2 : r.nextInt(5) == 0 ? 1 : 0;
            case FOREST -> 6; case SWAMP -> 3; case DESERT -> 3; case SNOWY -> density > 0 ? 5 : 1; case REDWOOD -> 4; case JUNGLE -> 6; case MAGIC_FOREST -> 4; case OCEAN -> 0;
        };
        boolean big = here == Biome.REDWOOD || here == Biome.MAGIC_FOREST;
        for (int i = 0; i < tries; i++) {
            // One spot per cell of the chunk keeps trunks from touching.
            int x = ox * 16 + i % 2 * 8 + r.nextInt(big ? 4 : 6), z = oz * 16 + (big ? i / 2 * 8 + r.nextInt(4) : i / 2 * 5 + r.nextInt(3)); long s = r.nextLong();
            Terrain.Column col = t.column(x, z); int h = col.height;
            if (h <= Terrain.SEA - (col.biome == Biome.SWAMP ? 1 : -1) || h > 104 || t.cave(x, h, z, col)) continue;
            if (col.mark != null && col.mark.kind() != Landmark.Kind.VOLCANO && col.dist < col.mark.kind().radius) continue;
            Random q = new Random(s);
            if (col.top == Block.SAND && col.biome == Biome.DESERT) { int n = 2 + q.nextInt(3); for (int y = 1; y <= n; y++) c.put(x, h + y, z, Block.CACTUS); continue; }
            if (col.top != Block.GRASS && col.top != Block.SNOWY_GRASS) continue;
            switch (col.biome) {
                case SNOWY -> pine(t, c, x, h, z, 8 + q.nextInt(5));
                case REDWOOD -> { if (q.nextInt(4) == 0) oak(t, c, x, h, z, 4 + q.nextInt(2), 2, false); else redwood(t, c, x, h, z, 20 + q.nextInt(9)); }
                case SWAMP -> oak(t, c, x, h, z, 5 + q.nextInt(2), 3, true);
                case JUNGLE -> { if (q.nextInt(3) == 0) bush(t, c, x, h, z); else jungle(t, c, x, h, z, 10 + q.nextInt(6)); }
                case MAGIC_FOREST -> { int k = q.nextInt(6); if (k == 0) silverwood(t, c, x, h, z, 9 + q.nextInt(3)); else if (k < 4) greatwood(t, c, x, h, z, 9 + q.nextInt(4)); else oak(t, c, x, h, z, 5, 2, false); }
                default -> { if (col.biome == Biome.FOREST && q.nextInt(60) == 0) silverwood(t, c, x, h, z, 9 + q.nextInt(3)); else oak(t, c, x, h, z, 4 + q.nextInt(3), 2, false); }
            }
        }
    }

    /** Leaves push the vines of the next tree aside, or those would hang from nothing. */
    private static void leaf(Canvas c, int x, int y, int z, Block b) { if (c.get(x, y, z) == Block.VINES) c.put(x, y, z, b); else c.soft(x, y, z, b); }
    private static void root(Canvas c, int x, int h, int z) { c.put(x, h, z, Block.DIRT); }
    private static void trunk(Canvas c, int x, int h, int z, int tall, int wide, Block log) {
        for (int dx = 0; dx < wide; dx++) for (int dz = 0; dz < wide; dz++) {
            for (int y = 1; y <= tall; y++) c.put(x + dx, h + y, z + dz, log);
            root(c, x + dx, h, z + dz);
            if (wide > 1) for (int y = h - 1; y > h - 5 && c.get(x + dx, y, z + dz) == Block.AIR; y--) c.put(x + dx, y, z + dz, log); // wide trunks on a slope
        }
    }
    /** A ragged round layer of leaves. The part next to the trunk is always closed. */
    private static void disc(Terrain t, Canvas c, double x, int y, double z, double r, Block leaf, double ragged) {
        int n = (int) Math.ceil(r);
        for (int dx = -n; dx <= n + 1; dx++) for (int dz = -n; dz <= n + 1; dz++) {
            int px = (int) Math.floor(x) + dx, pz = (int) Math.floor(z) + dz;
            if (inDisc(t, x, z, r, ragged, px, y, pz)) leaf(c, px, y, pz, leaf);
        }
    }
    private static boolean inDisc(Terrain t, double x, double z, double r, double ragged, int px, int y, int pz) {
        double d = Math.hypot(px - x, pz - z); return d <= Math.min(r, 1.7) || d <= r - t.chance(px, y, pz) * ragged;
    }

    private static void oak(Terrain t, Canvas c, int x, int h, int z, int tall, int reach, boolean vines) {
        for (int y = tall - 1; y <= tall + 2; y++) {
            int r = y <= tall ? reach : 1;
            for (int dz = -r; dz <= r; dz++) for (int dx = -r; dx <= r; dx++) {
                boolean corner = Math.abs(dx) == r && Math.abs(dz) == r;
                if (corner && (y == tall + 2 || r == 3 || (t.mix(x + dx, y, z + dz) & 1) == 0)) continue;
                leaf(c, x + dx, h + y, z + dz, Block.LEAVES);
            }
        }
        if (vines) for (int dz = -reach - 1; dz <= reach + 1; dz++) for (int dx = -reach - 1; dx <= reach + 1; dx++)
            if (Math.max(Math.abs(dx), Math.abs(dz)) == reach + 1 && Math.min(Math.abs(dx), Math.abs(dz)) < reach) hang(t, c, x + dx, h + tall, z + dz, .45, 5);
        trunk(c, x, h, z, tall, 1, Block.LOG);
    }
    private static void hang(Terrain t, Canvas c, int x, int y, int z, double odds, int most) {
        double roll = t.chance(x, 900, z); if (roll > odds) return;
        for (int i = 0, n = 1 + (int) (roll / odds * most); i < n; i++) c.soft(x, y - i, z, Block.VINES);
    }
    private static void pine(Terrain t, Canvas c, int x, int h, int z, int tall) {
        for (int y = 3; y <= tall + 1; y++) { double k = (tall + 2 - y) / (double) tall; disc(t, c, x, h + y, z, y > tall - 1 ? 1 : (y % 2 == 1 ? 1.4 : 1) + k * 3, Block.PINE_LEAVES, .5); }
        trunk(c, x, h, z, tall, 1, Block.LOG); c.soft(x, h + tall + 2, z, Block.PINE_LEAVES);
    }
    private static void redwood(Terrain t, Canvas c, int x, int h, int z, int tall) {
        int wide = tall > 24 ? 3 : 2; double mid = (wide - 1) / 2.0;
        for (int y = tall / 2; y <= tall + 2; y++) { double k = (tall + 3 - y) / (tall * .5); disc(t, c, x + mid, h + y, z + mid, wide * .8 + (y % 3 == 0 ? 3.4 : 1.9) * Math.min(1, k * 1.6), Block.REDWOOD_LEAVES, .9); }
        trunk(c, x, h, z, tall, wide, Block.REDWOOD_LOG);
    }
    private static void jungle(Terrain t, Canvas c, int x, int h, int z, int tall) {
        disc(t, c, x, h + tall - 1, z, 3.2, Block.LEAVES, .8); disc(t, c, x, h + tall, z, 4.8, Block.LEAVES, 1); disc(t, c, x, h + tall + 1, z, 3.4, Block.LEAVES, .8);
        disc(t, c, x + 1, h + tall - 5, z - 1, 2.2, Block.LEAVES, .8);
        for (int dz = -6; dz <= 6; dz++) for (int dx = -6; dx <= 6; dx++) { double d = Math.hypot(dx, dz); if (d > 4.4 && d < 5.8 && crown(t, x, h + tall, z, dx, dz)) hang(t, c, x + dx, h + tall, z + dz, .3, 8); }
        for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) for (int y = 1; y < tall - 1; y++) if (t.chance(x + s[0], h + y / 3, z + s[1]) < .4) c.soft(x + s[0], h + y, z + s[1], Block.VINES);
        trunk(c, x, h, z, tall, 1, Block.LOG);
    }
    /** Whether the ragged edge of a jungle crown reaches a neighbour of this spot, so that a vine has something to hang on. */
    private static boolean crown(Terrain t, int x, int y, int z, int dx, int dz) {
        for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (inDisc(t, x, z, 4.8, 1, x + dx + s[0], y, z + dz + s[1])) return true;
        return false;
    }
    private static void bush(Terrain t, Canvas c, int x, int h, int z) {
        disc(t, c, x, h + 1, z, 2.6, Block.LEAVES, .8); disc(t, c, x, h + 2, z, 1.6, Block.LEAVES, .5); c.put(x, h + 1, z, Block.LOG); root(c, x, h, z);
    }
    private static void greatwood(Terrain t, Canvas c, int x, int h, int z, int tall) {
        for (int y = tall - 4; y <= tall + 2; y++) { double k = (y - tall + 1) / 3.6; disc(t, c, x + .5, h + y, z + .5, 6.2 * Math.sqrt(Math.max(.05, 1 - k * k)), Block.GREATWOOD_LEAVES, 1.6); }
        for (int[] s : new int[][]{{-1, 0}, {2, 1}, {0, 2}, {1, -1}}) { int n = 1 + (int) (t.chance(x + s[0], 5, z + s[1]) * 3); for (int y = 1; y <= n; y++) c.put(x + s[0], h + y, z + s[1], Block.GREATWOOD_LOG); }
        trunk(c, x, h, z, tall, 2, Block.GREATWOOD_LOG);
    }
    private static void silverwood(Terrain t, Canvas c, int x, int h, int z, int tall) {
        for (int y = 4; y <= tall + 2; y++) { double k = (y - tall * .62) / (tall * .52); disc(t, c, x, h + y, z, (y % 3 == 0 ? 4.4 : 3.2) * Math.sqrt(Math.max(.08, 1 - k * k)), Block.SILVERWOOD_LEAVES, .7); }
        for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) for (int y = 1; y <= tall - 3; y++) c.put(x + s[0], h + y, z + s[1], Block.SILVERWOOD_LOG);
        for (int[] s : new int[][]{{2, 0}, {-2, 0}, {0, 2}, {0, -2}}) c.put(x + s[0], h + 1, z + s[1], Block.SILVERWOOD_LOG);
        trunk(c, x, h, z, tall, 1, Block.SILVERWOOD_LOG);
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) if (t.chance(x + dx, 77, z + dz) < .22)
            for (int y = h + 2; y >= h - 1; y--) if (c.get(x + dx, y, z + dz) == Block.AIR && c.get(x + dx, y - 1, z + dz) == Block.GRASS) { c.put(x + dx, y, z + dz, Block.SHIMMERLEAF); break; }
    }

    /** Grass tufts everywhere, flowers in drifts of one colour. */
    static void ground(Terrain t, Canvas c, Terrain.Column[] cols) {
        for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            Terrain.Column col = cols[z << 4 | x]; int wx = c.x0 + x, wz = c.z0 + z, h = col.height; double roll = t.chance(wx, 500, wz);
            if (col.biome == Biome.SWAMP && h < Terrain.SEA && h > Terrain.SEA - 4) { if (roll < .07) c.soft(wx, Terrain.SEA + 1, wz, Block.LILY_PAD); continue; }
            Block on = c.get(wx, h, wz);
            if (on == Block.SAND && col.biome == Biome.DESERT) { if (roll < .008) c.soft(wx, h + 1, wz, Block.DEAD_BUSH); continue; }
            if (on != Block.GRASS) continue;
            double drift = t.strange.at(wx / 11.0, 3.5, wz / 11.0);
            if (drift > .28 && roll < (col.biome == Biome.PLAINS ? .3 : .1)) {
                double hue = t.strange.at(wx / 40.0, 9.5, wz / 40.0); c.soft(wx, h + 1, wz, hue < -.08 ? Block.DANDELION : hue < .1 ? Block.INDIGO : Block.ROSE); continue;
            }
            double thick = switch (col.biome) { case PLAINS -> .26; case JUNGLE -> .4; case SWAMP, MAGIC_FOREST -> .2; default -> .12; };
            if (roll > 1 - thick) c.soft(wx, h + 1, wz, Block.TALL_GRASS);
        }
    }
}
