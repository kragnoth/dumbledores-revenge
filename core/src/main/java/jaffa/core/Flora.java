package jaffa.core;

import java.util.*;

/** Trees and ground plants. */
final class Flora {
    private Flora() {}

    private static final int KEPT = 4096;

    /** Puts the parts of all trees that reach into this chunk on the canvas. Wood goes first, so the result does not depend on the order of chunks. */
    static void trees(Terrain t, Canvas c, int cx, int cz) {
        List<Tree> here = new ArrayList<>(); int x1 = c.x0 + 15, z1 = c.z0 + 15;
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) for (Tree g : grown(t, cx + dx, cz + dz)) if (g.x0 <= x1 && g.x1 >= c.x0 && g.z0 <= z1 && g.z1 >= c.z0) here.add(g);
        for (Tree g : here) g.first.forEach((k, b) -> c.put(Tree.kx(k), Tree.ky(k), Tree.kz(k), b));
        for (Tree g : here) g.wood(earlier(t, g)).forEach((k, v) -> {
            Block on = c.get(Tree.kx(k), Tree.ky(k), Tree.kz(k)); if (on != null && !on.solid()) c.put(Tree.kx(k), Tree.ky(k), Tree.kz(k), g.log, g.shape(k, v));
        });
        for (Tree g : here) for (long k : g.leaves) c.soft(Tree.kx(k), Tree.ky(k), Tree.kz(k), g.leaf);
        for (Tree g : here) g.soft.forEach((k, b) -> { if (holds(c, k)) c.soft(Tree.kx(k), Tree.ky(k), Tree.kz(k), b); });
        for (Tree g : here) if (g.shimmer) for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) if (t.chance(g.x + dx, 77, g.z + dz) < .22)
            for (int y = g.h + 2; y >= g.h - 1; y--) if (c.get(g.x + dx, y, g.z + dz) == Block.AIR && c.get(g.x + dx, y - 1, g.z + dz) == Block.GRASS) { c.put(g.x + dx, y, g.z + dz, Block.SHIMMERLEAF); break; }
    }
    /** The next vine of a strand needs the one above; other things need nothing. */
    private static boolean holds(Canvas c, long k) { return c.get(Tree.kx(k), Tree.ky(k), Tree.kz(k)) == Block.AIR; }
    /** Trees that were there before this one and might touch it. */
    private static List<Tree> earlier(Terrain t, Tree g) {
        List<Tree> out = new ArrayList<>(); int ox = g.x >> 4, oz = g.z >> 4;
        for (int dz = -2; dz <= 2; dz++) for (int dx = -2; dx <= 2; dx++) for (Tree o : grown(t, ox + dx, oz + dz)) { if (o.x == g.x && o.z == g.z) return out; if (o.near(g)) out.add(o); }
        return out;
    }
    private static List<Tree> grown(Terrain t, int ox, int oz) {
        if (t.trees.size() > KEPT) t.trees.clear();
        long k = Chunk.key(ox, oz); List<Tree> l = t.trees.get(k); if (l != null) return l;
        l = grow(t, ox, oz); List<Tree> was = t.trees.putIfAbsent(k, l); return was == null ? l : was;
    }

    /** The trees rooted in one chunk. */
    private static List<Tree> grow(Terrain t, int ox, int oz) {
        List<Tree> out = new ArrayList<>(); Random r = new Random(t.mix(ox, 11, oz));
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
            if (h <= Terrain.SEA - (col.biome == Biome.SWAMP ? 1 : -1) || h > 98 || t.cave(x, h, z, col)) continue;
            if (col.mark != null && col.mark.kind() != Landmark.Kind.VOLCANO && col.dist < col.mark.kind().radius) continue;
            Random q = new Random(s);
            if (col.top == Block.SAND && col.biome == Biome.DESERT) { Tree c = new Tree(t, x, h, z, Block.CACTUS, Block.AIR); int n = 2 + q.nextInt(3); for (int y = 1; y <= n; y++) c.first.put(Tree.key(x, h + y, z), Block.CACTUS); out.add(c); continue; }
            if (col.top != Block.GRASS && col.top != Block.SNOWY_GRASS) continue;
            out.add(switch (col.biome) {
                case SNOWY -> pine(t, x, h, z, 8 + q.nextInt(5));
                case REDWOOD -> q.nextInt(4) == 0 ? oak(t, x, h, z, 5 + q.nextInt(2), q) : redwood(t, x, h, z, 20 + q.nextInt(9), q);
                case SWAMP -> swampOak(t, x, h, z, 5 + q.nextInt(2), q);
                case JUNGLE -> q.nextInt(3) == 0 ? bush(t, x, h, z) : jungle(t, x, h, z, 10 + q.nextInt(6), q);
                case MAGIC_FOREST -> { int k = q.nextInt(6); yield k == 0 ? silverwood(t, x, h, z, 9 + q.nextInt(3), q) : k < 4 ? greatwood(t, x, h, z, 9 + q.nextInt(4), q) : oak(t, x, h, z, 6, q); }
                default -> col.biome == Biome.FOREST && q.nextInt(60) == 0 ? silverwood(t, x, h, z, 9 + q.nextInt(3), q) : oak(t, x, h, z, 5 + q.nextInt(3), q);
            });
        }
        out.removeIf(g -> !t.ruins.in(g.x0, g.z0, g.x1, g.z1, 2).isEmpty() || t.works.near(g.x0, g.z0, g.x1, g.z1)); // no tree through a roof
        return out;
    }

    private static final int[][] SIDES = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

    private static Tree oak(Terrain t, int x, int h, int z, int tall, Random r) {
        Tree g = new Tree(t, x, h, z, Block.LOG, Block.LEAVES); g.trunk(tall, 1, y -> y == 1 ? 16 : y > tall - 2 ? 8 : 12);
        int n = 3 + r.nextInt(2), from = r.nextInt(8); int[] far = null;
        for (int i = 0; i < n; i++) { int[] tip = g.limb(x, h + Math.max(3, tall - 3 + i % 2), z, from + i * 8 / n, 2 + (i == 0 ? 1 : r.nextInt(2)), 0, 8, 6); if (i == 0) far = tip; g.dome(tip, 1.5, 1); }
        for (int y = tall; y <= tall + 2; y++) g.disc(x, h + y, z, y == tall + 2 ? 1.3 : 2.5, .6);
        g.dome(far, 2.3, 2);
        int roots = 2 + r.nextInt(2), a = r.nextInt(4); for (int i = 0; i < roots; i++) { int[] s = SIDES[a + i & 3]; g.root(x, z, s[0], s[1], 1, 8); }
        return g;
    }
    private static Tree swampOak(Terrain t, int x, int h, int z, int tall, Random r) {
        Tree g = new Tree(t, x, h, z, Block.LOG, Block.LEAVES); g.trunk(tall, 1, y -> y < 3 ? 16 : 12);
        int n = 4 + r.nextInt(2), from = r.nextInt(8);
        for (int i = 0; i < n; i++) g.dome(g.limb(x, h + tall - 2 + i % 2, z, from + i * 8 / n, 3 + r.nextInt(2), 1, 8, 6), 1.8, 1);
        g.disc(x, h + tall, z, 3.4, .8); g.disc(x, h + tall + 1, z, 2.4, .8);
        for (int[] s : SIDES) g.root(x, z, s[0], s[1], 1, 8);
        for (int y = tall - 1; y <= tall + 1; y++) g.fringe(h + y, 6, .35, 4);
        return g;
    }
    private static Tree pine(Terrain t, int x, int h, int z, int tall) {
        Tree g = new Tree(t, x, h, z, Block.LOG, Block.PINE_LEAVES); g.trunk(tall, 1, y -> y <= tall / 2 ? 12 : 8);
        for (int d = 0; d < 8; d += 2) g.limb(x, h + 4, z, d, 2, 2, 6, 6);
        // Tiers: each starts wide and draws in, the next a little narrower.
        for (int y = 4; y <= tall + 1; y++) { double k = (tall + 2 - y) / (double) tall; g.disc(x, h + y, z, Math.max(1, .8 + k * 3.4 - (y - 4) % 3 * .8), .4); }
        g.leaf(x, h + tall + 2, z); g.leaf(x, h + tall + 3, z);
        return g;
    }
    private static Tree redwood(Terrain t, int x, int h, int z, int tall, Random r) {
        int wide = tall > 24 ? 3 : 2, thick = tall * 3 / 5, m = wide / 2 - (wide == 2 ? 1 : 0), mx = x + m, mz = z + m; double mid = (wide - 1) / 2.0;
        Tree g = new Tree(t, x, h, z, Block.REDWOOD_LOG, Block.REDWOOD_LEAVES); g.trunk(thick, wide, y -> 16);
        for (int y = thick + 1; y <= tall; y++) g.stem(mx, h + y, mz, y > tall - 4 ? 8 : y > tall - 8 ? 12 : 16);
        for (int y = tall / 2; y <= tall + 2; y++) { double k = (tall + 3 - y) / (tall * .5); if (y % 6 != 5) g.disc(y > thick ? mx : x + mid, h + y, y > thick ? mz : z + mid, wide * .7 + (y % 3 == 0 ? 3 : 1.8) * Math.min(1, k * 1.6), .9); }
        for (int y = tall / 2 - 5; y < tall - 1; y += 3) for (int d = 0; d < 8; d += 2) {
            boolean upper = y > thick; int sx = upper ? mx : d == 0 ? x + wide - 1 : d == 4 ? x : mx, sz = upper ? mz : d == 2 ? z + wide - 1 : d == 6 ? z : mz; if (y < tall / 2 && r.nextInt(3) > 0) continue;
            g.limb(sx, h + y, sz, d, y < tall / 2 ? 1 : 2 + r.nextInt(2), 0, 8, 6);
        }
        for (int i = 0; i < 4; i++) { int[] s = SIDES[i]; g.root(s[0] > 0 ? x + wide - 1 : x + (s[0] == 0 ? r.nextInt(wide) : 0), s[1] > 0 ? z + wide - 1 : z + (s[1] == 0 ? r.nextInt(wide) : 0), s[0], s[1], 1 + r.nextInt(2), 12); }
        return g;
    }
    private static Tree jungle(Terrain t, int x, int h, int z, int tall, Random r) {
        Tree g = new Tree(t, x, h, z, Block.LOG, Block.LEAVES); g.trunk(tall, 1, y -> y > tall - 4 ? 12 : 16);
        int n = 5 + r.nextInt(2), from = r.nextInt(8); for (int i = 0; i < n; i++) g.limb(x, h + tall - 3 + i % 2, z, from + i * 8 / n, 4, 0, 8, 6);
        g.disc(x, h + tall, z, 4.8, 1); g.disc(x, h + tall + 1, z, 3.4, .8); g.dome(g.limb(x, h + tall - 6, z, from + 1, 2, 0, 8, 6), 2, 1);
        for (int[] s : SIDES) g.root(x, z, s[0], s[1], 2 + r.nextInt(2), 12);
        g.fringe(h + tall, 6, .3, 8);
        for (int[] s : SIDES) for (int y = 1; y < tall - 4; y++) if (t.chance(x + s[0], h + y / 3, z + s[1]) < .4) g.soft.putIfAbsent(Tree.key(x + s[0], h + y, z + s[1]), Block.VINES);
        return g;
    }
    private static Tree bush(Terrain t, int x, int h, int z) {
        Tree g = new Tree(t, x, h, z, Block.LOG, Block.LEAVES); g.trunk(1, 1, y -> 8); g.disc(x, h + 1, z, 2.6, .8); g.disc(x, h + 2, z, 1.6, .5); return g;
    }
    private static Tree greatwood(Terrain t, int x, int h, int z, int tall, Random r) {
        Tree g = new Tree(t, x, h, z, Block.GREATWOOD_LOG, Block.GREATWOOD_LEAVES); g.trunk(tall, 2, y -> 16); int from = r.nextInt(2);
        for (int i = 0; i < 7; i++) { int d = from + i & 7; int sx = d == 7 || d < 2 ? x + 1 : x, sz = d > 0 && d < 4 ? z + 1 : z; g.dome(g.limb(sx, h + tall - 3 - i % 2, sz, d, 4 + r.nextInt(2), 0, 12, 8), 2.6, 2); }
        g.dome(new int[]{x, h + tall, z}, 3.2, 3); g.dome(new int[]{x + 1, h + tall, z + 1}, 3.2, 3);
        for (int[] s : new int[][]{{0, 0, -1, 0}, {1, 1, 1, 0}, {0, 1, 0, 1}, {1, 0, 0, -1}}) g.root(x + s[0], z + s[1], s[2], s[3], 1 + r.nextInt(3), 12);
        return g;
    }
    private static Tree silverwood(Terrain t, int x, int h, int z, int tall, Random r) {
        Tree g = new Tree(t, x, h, z, Block.SILVERWOOD_LOG, Block.SILVERWOOD_LEAVES); g.trunk(tall, 1, y -> y > tall - 3 ? 12 : 16);
        for (int[] s : SIDES) { g.root(x, z, s[0], s[1], tall - 4, 12); g.root(x + s[0], z + s[1], s[0], s[1], 1, 12); }
        for (int i = 0; i < 6; i++) g.limb(x, h + tall - 3 + i % 2, z, i * 4 / 3 + r.nextInt(2), 3, 0, 6, 6);
        for (int y = 4; y <= tall + 2; y++) { double k = (y - tall * .62) / (tall * .52); g.disc(x, h + y, z, (y % 3 == 0 ? 4.2 : 3.2) * Math.sqrt(Math.max(.08, 1 - k * k)), .7); }
        g.shimmer = true; return g;
    }

    /** Grass tufts everywhere, flowers in drifts of one colour. */
    static void ground(Terrain t, Canvas c, Terrain.Column[] cols) {
        for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            Terrain.Column col = cols[z << 4 | x]; int wx = c.x0 + x, wz = c.z0 + z, h = col.height; double roll = t.chance(wx, 500, wz);
            if (col.biome == Biome.SWAMP && h < Terrain.SEA && h > Terrain.SEA - 4) { if (roll < .07) c.soft(wx, Terrain.SEA + 1, wz, Block.LILY_PAD); continue; }
            Block on = c.get(wx, h, wz);
            if (on == Block.SAND && col.biome == Biome.DESERT) { if (roll < .008) c.soft(wx, h + 1, wz, Block.DEAD_BUSH); continue; }
            if (on == Block.GRASS || on == Block.SNOWY_GRASS) { // wild grain in small, scattered patches
                double patch = t.strange.at(wx / 13.0, 27.5, wz / 13.0); Block grain = patch > (col.biome == Biome.PLAINS ? .46 : .54) && roll < .5 ? Farming.wild(col.biome, t.strange.at(wx / 120.0, 41.5, wz / 120.0)) : Block.AIR;
                if (grain != Block.AIR) { c.soft(wx, h + 1, wz, grain); continue; }
                Farming.Plant wild = null; for (Farming.Plant p : Farming.Plant.values()) if (roll < .4 && p.home.contains(col.biome) && t.strange.at(wx / 9.0, 61.5 + 17 * p.ordinal(), wz / 9.0) > .6) wild = p;
                if (wild != null && c.get(wx, h + 1, wz) == Block.AIR) { c.put(wx, h + 1, wz, Block.CROP, wild.note(0)); continue; }
            }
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
