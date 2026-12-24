package jaffa.core;

import jaffa.core.ruins.RuinSet;
import jaffa.core.ruins.RuinSet.*;
import java.util.*;

/**
 * Where ruins stand in the land and how each of them looks. Everything follows from the seed and the land without ruins, and a whole ruin is
 * settled before any chunk takes its part, so it does not matter which chunk is made first.
 */
public final class Ruins {
    /** The first {@link Terrain#VERSION} with ruins. Land saved before keeps clear of them. */
    static final int SINCE = 4;
    /** Chunks around a ruin that must not have been saved before there were ruins: trees that make room may have reached that far. */
    private static final int CLEAR = 2;
    private static final int[][] SIDES = Funnels.SIDES;
    private final Terrain t; private volatile Optional<Site> mill;
    Ruins(Terrain t) { this.t = t; }

    /** One ruin in its place, x and z at its north-west corner. */
    public final class Site {
        public final Ruin ruin; public final int x, z, y, wide, deep; private final int turn;
        /** The ground each column stands on, and what stands there from the lowest layer up; null leaves the land as it is. */
        private final int[] base; private final Block[] cells;

        private Site(Ruin ruin, int x, int z, int turn, int y, int[] heights) {
            this.ruin = ruin; this.x = x; this.z = z; this.turn = turn; this.y = y; wide = wide(ruin, turn); deep = wide(ruin, turn + 1); Biome land = t.biome(x + wide / 2, z + deep / 2);
            base = new int[wide * deep]; for (int i = 0; i < base.length; i++) base[i] = ruin.meets() == Meets.FOLLOW ? heights[i] : y;
            cells = new Block[base.length * (ruin.last() - ruin.first() + 1)];
            for (int l = ruin.first(); l <= ruin.last(); l++) for (int dz = 0; dz < deep; dz++) for (int dx = 0; dx < wide; dx++) cells[i(dx, l, dz)] = ruin.block(letter(dx, l, dz), land);
        }
        private int i(int dx, int layer, int dz) { return ((layer - ruin.first()) * deep + dz) * wide + dx; }
        private char letter(int dx, int layer, int dz) {
            int w = ruin.wide() - 1, d = ruin.deep() - 1;
            return switch (turn & 3) { case 0 -> ruin.at(dx, layer, dz); case 1 -> ruin.at(dz, layer, d - dx); case 2 -> ruin.at(w - dx, layer, d - dz); default -> ruin.at(w - dz, layer, dx); };
        }
        private Block cell(int dx, int layer, int dz) { return dx < 0 || dz < 0 || dx >= wide || dz >= deep || layer < ruin.first() || layer > ruin.last() ? null : cells[i(dx, layer, dz)]; }
        boolean near(int x0, int z0, int x1, int z1, int gap) { return x0 <= x + wide - 1 + gap && x1 >= x - gap && z0 <= z + deep - 1 + gap && z1 >= z - gap; }

        void draw(Canvas c, Terrain.Column[] cols) {
            for (int wz = Math.max(z, c.z0); wz <= Math.min(z + deep - 1, c.z0 + 15); wz++) for (int wx = Math.max(x, c.x0); wx <= Math.min(x + wide - 1, c.x0 + 15); wx++) {
                int dx = wx - x, dz = wz - z, g = base[dz * wide + dx], low = ruin.first(); Terrain.Column col = cols[wz - c.z0 << 4 | wx - c.x0];
                while (low <= ruin.last() && cell(dx, low, dz) == null) low++;
                if (low > ruin.last()) continue;
                int cut = Math.max(1, low); while (cut <= ruin.last() && cell(dx, cut, dz) == null) cut++;
                if (cut <= ruin.last() && col.height >= g + cut) {
                    for (int y = g + cut; y <= col.height; y++) c.put(wx, y, wz, Block.AIR);
                    if (cell(dx, cut - 1, dz) == null) c.put(wx, g + cut - 1, wz, col.top);
                }
                Block foot = cell(dx, low, dz); boolean down = ruin.meets() != Meets.SPAN || letter(dx, low, dz) == 'I' || (turn % 2 == 0 ? dz == 0 || dz == deep - 1 : dx == 0 || dx == wide - 1);
                if (low <= 1 && down && foot.solid()) for (int y = g + low - 1; y > g - 30 && !c.get(wx, y, wz).solid(); y--) c.put(wx, y, wz, foot.shape == Block.Shape.CUBE && foot != Block.CHEST ? foot : ruin.stone());
                for (int l = low; l <= ruin.last(); l++) { Block b = cell(dx, l, dz); if (b != null) c.put(wx, g + l, wz, b, RuinSet.shape(letter(dx, l, dz))); }
            }
        }
        /** Machine parts and chests in one chunk. */
        private void things(Block kind, int cx, int cz, java.util.function.Consumer<int[]> out) {
            for (int l = ruin.first(); l <= ruin.last(); l++) for (int dz = 0; dz < deep; dz++) for (int dx = 0; dx < wide; dx++) if (x + dx >> 4 == cx && z + dz >> 4 == cz) {
                Block b = cell(dx, l, dz); if (b != null && (kind == null ? b.machine() : b == kind)) out.accept(new int[]{dx, l, dz});
            }
        }
    }
    private static int wide(Ruin r, int turn) { return turn % 2 == 0 ? r.wide() : r.deep(); }

    // ---- places ----

    /** The mill that lacks one shaft, near the start of every world. Null only if land saved by an older version is in its way. */
    public Site mill() {
        Optional<Site> m = mill; if (m == null) mill = m = Optional.ofNullable(free(findMill())); return m.orElse(null);
    }
    private Site findMill() {
        Ruin r = RuinSet.standard().all().stream().filter(q -> q.name().equals("mill_still_turning")).findFirst().orElseThrow();
        for (int slope = r.slope(), far = 420; ; slope++, far += 100) {
            Site best = null; double least = Double.MAX_VALUE; List<int[]> spots = new ArrayList<>();
            for (int z = -far; z <= far; z += 10) for (int x = -far; x <= far; x += 10) if (Math.hypot(x, z) >= 110 && Math.hypot(x, z) <= far) spots.add(new int[]{x, z});
            spots.sort(Comparator.comparingDouble(p -> Math.hypot(p[0], p[1])));
            for (int[] p : spots) {
                double way = Math.hypot(p[0], p[1]); if (way >= least) break;
                way *= 1 + .5 * t.chance(p[0], 151, p[1]); if (t.biome(p[0], p[1]) == Biome.FOREST) way += 40; // not the same spot in every world
                for (int i = 0, n = (int) Math.hypot(p[0], p[1]) / 6; i < n && way < least; i++) if (t.height(p[0] * i / n, p[1] * i / n) < Terrain.SEA) way += 25; // rather not across water
                if (way >= least) continue;
                Site s = fit(r, p[0], p[1], 0, slope, 75); if (s == null || Math.abs(t.height(p[0] + 6, p[1] + 12) - s.y) > 1) continue; // the door is open
                best = s; least = way;
            }
            if (best != null) return best;
        }
    }

    /** Null if the land does not suit. @param gap room to the next landmark */
    private Site fit(Ruin r, int x, int z, int turn, int slope, int gap) {
        int w = wide(r, turn), d = wide(r, turn + 1), low = 999, high = 0; int[] h = new int[w * d];
        for (int i : new int[]{0, w - 1, (d - 1) * w, d * w - 1}) { int q = t.height(x + i % w, z + i / w); low = Math.min(low, q); high = Math.max(high, q); }
        if (high - low > slope) return null;
        for (int dz = 0; dz < d; dz++) for (int dx = 0; dx < w; dx++) {
            Terrain.Column c = t.column(x + dx, z + dz); int q = h[dz * w + dx] = c.height; low = Math.min(low, q); high = Math.max(high, q);
            if (c.mark != null || !r.lands().contains(c.biome) || high - low > slope || low <= Terrain.SEA + 1 || (dx + dz) % 4 == 0 && t.cave(x + dx, q, z + dz, c)) return null;
        }
        if (t.marked(x + w / 2, z + d / 2, gap)) return null;
        int[] in = h.clone(); Arrays.sort(in); return new Site(r, x, z, turn, in[in.length / 2], h);
    }
    /** Null if older land is in the way, so that no half ruin stands at a seam. */
    private Site free(Site s) {
        for (int cz = (s.z >> 4) - CLEAR; cz <= (s.z + s.deep - 1 >> 4) + CLEAR; cz++) for (int cx = (s.x >> 4) - CLEAR; cx <= (s.x + s.wide - 1 >> 4) + CLEAR; cx++) if (t.made.applyAsInt(Chunk.key(cx, cz)) < SINCE) return null;
        return s;
    }

    /** Every ruin that reaches into this piece of land. */
    public List<Site> in(int x0, int z0, int x1, int z1, int gap) {
        List<Site> out = new ArrayList<>(); Site m = mill(); if (m != null && m.near(x0, z0, x1, z1, gap)) out.add(m);
        return out;
    }
    private List<Site> in(int cx, int cz) { return in(cx * 16, cz * 16, cx * 16 + 15, cz * 16 + 15, 0); }
    void draw(Canvas c, Terrain.Column[] cols) { for (Site s : in(c.x0 >> 4, c.z0 >> 4)) s.draw(c, cols); }

    /** The machine parts that stand in the ruins of a chunk when it is new. A water wheel already has its drive. */
    public List<Gears.Part> parts(int cx, int cz) {
        List<Gears.Part> out = new ArrayList<>();
        for (Site s : in(cx, cz)) s.things(null, cx, cz, p -> {
            Block b = s.cell(p[0], p[1], p[2]); Gears.Part q = new Gears.Part(s.x + p[0], s.y + p[1], s.z + p[2], b, RuinSet.axis(s.letter(p[0], p[1], p[2])));
            if (b == Block.WATER_WHEEL) q.drive = Gears.flow((x, y, z) -> s.cell(x - s.x, y - s.y, z - s.z) == Block.WATER, q.x, q.y, q.z, q.axis);
            out.add(q);
        });
        return out;
    }
}
