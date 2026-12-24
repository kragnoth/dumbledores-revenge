package jaffa.core;

import jaffa.core.history.*;
import jaffa.core.ruins.RuinSet;
import jaffa.core.ruins.RuinSet.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where ruins stand in the land and how each of them looks. Everything follows from the seed and the land without ruins, and a whole ruin is
 * settled before any chunk takes its part, so it does not matter which chunk is made first. Land is cut into plots with one ruin at most in each;
 * who lived there and how it ended decide which one, of what stone and how much of it still stands.
 */
public final class Ruins {
    /** The first {@link Terrain#VERSION} with ruins. Land saved before keeps clear of them. */
    static final int SINCE = 4;
    /** Chunks around a ruin that must not have been saved before there were ruins: trees that make room may have reached that far. */
    private static final int CLEAR = 2;
    /** What happened where a ruin stands, and how those built who lived there; null if nobody did. */
    private record Past(Annals.Place place, Way way) {}
    private Past past(int x, int z) { synchronized (book) { Annals.Place p = book.place(x, z); return new Past(p, p.lived() ? book.at(x, z).nations.get(p.builder()).way() : null); } }
    private static final int PLOT = 80, EDGE = 2;
    private static final int[][] SIDES = Funnels.SIDES;
    private final Terrain t; private final HistoryBook book; private volatile Optional<Site> mill;
    private final Map<Long, Optional<Site>> plots = new ConcurrentHashMap<>();
    Ruins(Terrain t) { this.t = t; book = new HistoryBook(t.seed, t::biome); }

    /** Stone and second stone of each way of building. */
    private static List<Block> stones(Way w) {
        return switch (w) {
            case FIELD -> List.of(Block.LIMESTONE, Block.ROOF_TILE); case WOOD -> List.of(Block.COBBLESTONE, Block.PLANKS); case FEN -> List.of(Block.CLAYSTONE, Block.SHALE); case DUNE -> List.of(Block.SANDSTONE, Block.MARBLE);
            case FROST -> List.of(Block.STONE, Block.BASALT); case GIANTWOOD -> List.of(Block.REDWOOD_LOG, Block.STONE); case VINE -> List.of(Block.COBBLESTONE, Block.AMBER_STONE); case GLIMMER -> List.of(Block.MARBLE, Block.SILVERWOOD_LOG);
        };
    }

    /** One ruin in its place, x and z at its north-west corner. */
    public final class Site {
        public final Ruin ruin; public final int x, z, y, wide, deep; private final int turn; private final Block stone;
        /** The ground each column stands on, and what stands there from the lowest layer up; null leaves the land as it is. */
        private final int[] base; private final Block[] cells;

        private Site(Ruin ruin, int x, int z, int turn, int y, int[] heights, Past was) {
            this.ruin = ruin; this.x = x; this.z = z; this.turn = turn; this.y = y; wide = wide(ruin, turn); deep = wide(ruin, turn + 1); Biome land = t.biome(x + wide / 2, z + deep / 2);
            base = new int[wide * deep]; for (int i = 0; i < base.length; i++) base[i] = ruin.meets() == Meets.FOLLOW ? heights[i] : y;
            cells = new Block[base.length * (ruin.last() - ruin.first() + 1)];
            for (int l = ruin.first(); l <= ruin.last(); l++) for (int dz = 0; dz < deep; dz++) for (int dx = 0; dx < wide; dx++) cells[i(dx, l, dz)] = ruin.block(letter(dx, l, dz), land);
            List<Block> own = was != null && was.way != null && ruin.when() == When.LIVED ? stones(was.way) : null; stone = own == null ? ruin.block('#', land) : own.get(0);
            if (own != null) for (int i = 0; i < cells.length; i++) { char c = letter(i % wide, ruin.first() + i / base.length, i / wide % deep); if (c == '#' || c == '?') cells[i] = own.get(0); else if (c == '+' || c == '%') cells[i] = own.get(1); }
            if (was != null) age(was.place, heights, land);
        }
        private double roll(int dx, int layer, int dz, int salt) { return t.chance(x + dx, salt * 1000 + y + layer, z + dz); }
        /** Time takes the top away, and the way it ended does the rest. What then hangs in the air is gone too. */
        private void age(Annals.Place was, int[] heights, Biome land) {
            Annals.What end = was.lived() && ruin.when() == When.LIVED ? was.end() : null; int years = book.today() - was.left(), last = ruin.last();
            double gone = land == Biome.OCEAN ? 0 : end == null ? .1 : years <= 60 ? 0 : years <= 200 ? .15 : years <= 600 ? .3 : .4;
            if (end == Annals.What.SACK || end == Annals.What.FIRE) gone += .12; if (end == Annals.What.STAR) gone += .25;
            for (int l = ruin.first(); l <= last; l++) for (int dz = 0; dz < deep; dz++) for (int dx = 0; dx < wide; dx++) {
                int i = i(dx, l, dz); Block b = cells[i]; char c = letter(dx, l, dz); if (b == null || !b.solid() || b == Block.CHEST || l < 1 || cell(dx, l + 1, dz) == Block.CHEST) continue;
                boolean fallen = (c == '?' || c == '%') && (roll(dx, l, dz, 1) > .6 || cell(dx, l - 1, dz) != null && !cell(dx, l - 1, dz).solid());
                if (l > 1 && l > last * (1 - gone) + 2.4 * roll(dx >> 1, 0, dz >> 1, 2) - 1.2 && gone > 0) fallen = true;
                if (end == Annals.What.SACK && l > 1 && (b == Block.PLANKS || b == Block.LOG || b == Block.REDWOOD_LOG && stone != b) && roll(dx, l, dz, 3) < .4) fallen = true;
                if (fallen) cells[i] = Block.AIR; else if (end == Annals.What.FIRE && l == 1 && b == stone && roll(dx, l, dz, 4) < .5) cells[i] = Block.BASALT;
            }
            if (gone > .2 && ruin.meets() == Meets.LEVEL) for (int dz = 0; dz < deep; dz++) for (int dx = 0; dx < wide; dx++) { // rubble on the floor, not in front of a chest
                Block on = cell(dx, 0, dz); boolean floor = on != null ? on.solid() : heights[dz * wide + dx] == y, chest = false; for (int[] d : SIDES) chest |= cell(dx + d[0], 1 + d[1], dz + d[2]) == Block.CHEST;
                double roll = roll(dx, 1, dz, 5); if (cell(dx, 1, dz) == Block.AIR && floor && !chest && roll < .12) cells[i(dx, 1, dz)] = end == Annals.What.STAR && roll < .04 ? Block.METEOR : roll < .07 ? Block.GRAVEL : stone;
            }
            settle();
        }
        private boolean held(int dx, int l, int dz) {
            if (ruin.meets() == Meets.SPAN && !end(dx, dz)) return letter(dx, l, dz) == 'I' && cell(dx, l - 1, dz) == null;
            return l < 1 || l == 1 && cell(dx, 0, dz) == null;
        }
        private boolean end(int dx, int dz) { return turn % 2 == 0 ? dz == 0 || dz == deep - 1 : dx == 0 || dx == wide - 1; }
        /** Takes away what neither stands nor hangs on anything. */
        private void settle() {
            boolean[] firm = new boolean[cells.length]; Deque<int[]> todo = new ArrayDeque<>();
            for (int l = ruin.first(); l <= ruin.last(); l++) for (int dz = 0; dz < deep; dz++) for (int dx = 0; dx < wide; dx++) { int i = i(dx, l, dz); if (cells[i] != null && cells[i].solid() && held(dx, l, dz)) { firm[i] = true; todo.add(new int[]{dx, l, dz}); } }
            for (int[] p; (p = todo.poll()) != null; ) for (int[] d : SIDES) {
                int dx = p[0] + d[0], dz = p[2] + d[2]; if (dx < 0 || dz < 0 || dx >= wide || dz >= deep) continue; int l = p[1] + d[1] + base[p[2] * wide + p[0]] - base[dz * wide + dx]; Block b = cell(dx, l, dz);
                if (b != null && b.solid() && !firm[i(dx, l, dz)]) { firm[i(dx, l, dz)] = true; todo.add(new int[]{dx, l, dz}); }
            }
            for (int i = 0; i < cells.length; i++) if (cells[i] != null && cells[i].solid() && !firm[i]) cells[i] = Block.AIR;
            for (int l = ruin.first(); l <= ruin.last(); l++) for (int dz = 0; dz < deep; dz++) for (int dx = 0; dx < wide; dx++) {
                Block b = cell(dx, l, dz), below = cell(dx, l - 1, dz); if (b == null) continue; boolean side = below != null && below.solid(); for (int[] d : SIDES) { Block n = cell(dx + d[0], l + d[1], dz + d[2]); side |= n != null && n.solid(); }
                if (b.shape == Block.Shape.CROSS && !(below == null ? l == 1 : b.standsOn(below)) || b == Block.VINES && !side) cells[i(dx, l, dz)] = Block.AIR;
            }
        }
        private int i(int dx, int layer, int dz) { return ((layer - ruin.first()) * deep + dz) * wide + dx; }
        private char letter(int dx, int layer, int dz) {
            int w = ruin.wide() - 1, d = ruin.deep() - 1;
            return switch (turn & 3) { case 0 -> ruin.at(dx, layer, dz); case 1 -> ruin.at(dz, layer, d - dx); case 2 -> ruin.at(w - dx, layer, d - dz); default -> ruin.at(w - dz, layer, dx); };
        }
        private Block cell(int dx, int layer, int dz) { return dx < 0 || dz < 0 || dx >= wide || dz >= deep || layer < ruin.first() || layer > ruin.last() ? null : cells[i(dx, layer, dz)]; }
        boolean within(int px, int pz) { return x >= px * PLOT + EDGE && z >= pz * PLOT + EDGE && x + wide <= px * PLOT + PLOT - EDGE && z + deep <= pz * PLOT + PLOT - EDGE; }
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
                Block foot = cell(dx, low, dz); boolean down = ruin.meets() != Meets.SPAN || letter(dx, low, dz) == 'I' || end(dx, dz);
                if (low <= 1 && down && foot.solid()) for (int y = g + low - 1; y > g - 30 && !c.get(wx, y, wz).solid(); y--) c.put(wx, y, wz, foot.shape == Block.Shape.CUBE && foot != Block.CHEST ? foot : stone);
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
                Site s = fit(r, p[0], p[1], 0, slope, 75, null); if (s == null || Math.abs(t.height(p[0] + 6, p[1] + 12) - s.y) > 1) continue; // the door is open
                best = s; least = way;
            }
            if (best != null) return best;
        }
    }

    /** The ruin of a plot, always wholly inside it, or null. */
    private Site plot(int px, int pz) { return plots.computeIfAbsent(Chunk.key(px, pz), k -> Optional.ofNullable(free(findPlot(px, pz)))).orElse(null); }
    private Site findPlot(int px, int pz) {
        Random r = new Random(t.mix(px, 157, pz)); double luck = r.nextDouble(); if (luck > .9) return null;
        // Bridges first, where a river is narrow enough and people lived beside it.
        Ruin bridge = RuinSet.standard().all().stream().filter(Ruins::crosses).findFirst().orElse(null);
        for (int i = 0; bridge != null && i < 24; i++) {
            int x = px * PLOT + 12 + r.nextInt(PLOT - 24), z = pz * PLOT + 12 + r.nextInt(PLOT - 24); Terrain.Column c = t.column(x, z); if (c.height >= Terrain.SEA || c.mark != null || !bridge.lands().contains(c.biome) || past(x, z).way == null) continue;
            for (int turn = 0; turn < 2; turn++) {
                int a = shore(x, z, turn, -1), b = shore(x, z, turn, 1), wide = bridge.wide(), deep = bridge.deep(); if (a + b > deep - 1) continue;
                int mid = (b - a - deep + 1) / 2; Site s = turn == 0 ? fit(bridge, x - wide / 2, z + mid, 0, bridge.slope(), 12, past(x, z)) : fit(bridge, x + mid, z - wide / 2, 1, bridge.slope(), 12, past(x, z)); if (s != null && s.within(px, pz) && clear(s)) return s;
            }
        }
        for (int i = 0; i < 9; i++) {
            int half = RuinSet.LARGEST / 2, x = px * PLOT + EDGE + r.nextInt(PLOT - 2 * EDGE - RuinSet.LARGEST), z = pz * PLOT + EDGE + r.nextInt(PLOT - 2 * EDGE - RuinSet.LARGEST), turn = r.nextInt(4); double pick = r.nextDouble();
            Terrain.Column c = t.column(x + half, z + half); 
            Past was = past(x + half, z + half); boolean lived = was.way != null; if (c.mark != null || luck > (c.biome == Biome.OCEAN ? .7 : lived ? .9 : .25)) continue;
            List<Ruin> fit = new ArrayList<>(), all = RuinSet.standard().all(); int sum = 0;
            for (Ruin q : RuinSet.standard().in(c.biome)) {
                if (Math.floorMod(px + 2 * pz + all.indexOf(q), 4) != 0) continue; // so the same one never stands in two plots side by side
                if (q.when() == When.ALONE || crosses(q) || q.when() == When.LIVED && (!lived || !q.ways().contains(was.way)) || q.when() == When.WILD && lived) continue;
                fit.add(q); sum += q.weight();
            }
            if (fit.isEmpty()) continue;
            double at = pick * sum; Ruin q = fit.getLast(); for (Ruin f : fit) if ((at -= f.weight()) < 0) { q = f; break; }
            Site s = fit(q, x, z, q.fixed() ? 0 : turn, q.slope(), 12, was);
            if (s != null && clear(s)) return s;
        }
        return null;
    }
    /** Steps to dry land along z, or along x when turned. */
    private int shore(int x, int z, int turn, int way) { int n = 0; while (n < 20 && t.height(x + (turn == 1 ? n * way : 0), z + (turn == 0 ? n * way : 0)) <= Terrain.SEA) n++; return n; }
    /** Not on the start or the mill. */
    private boolean clear(Site s) { return !s.near(0, 0, 0, 0, 40) && (mill() == null || !mill().near(s.x, s.z, s.x + s.wide - 1, s.z + s.deep - 1, 40)); }
    /** Its way across lies on the ground of both ends, so there must be something to cross. */
    private static boolean crosses(Ruin r) { return r.meets() == Meets.SPAN && r.first() == 0; }

    /** Null if the land does not suit. @param gap room to the next landmark @param was what happened here, null for a place that no time has touched */
    private Site fit(Ruin r, int x, int z, int turn, int slope, int gap, Past was) {
        int w = wide(r, turn), d = wide(r, turn + 1), low = 999, high = 0, top = 0; int[] h = new int[w * d]; boolean span = r.meets() == Meets.SPAN, sea = r.lands().contains(Biome.OCEAN);
        for (int i : new int[]{0, w - 1, (d - 1) * w, d * w - 1}) { int q = t.height(x + i % w, z + i / w); low = Math.min(low, q); high = Math.max(high, q); }
        if (high - low > slope) return null;
        for (int dz = 0; dz < d; dz++) for (int dx = 0; dx < w; dx++) {
            Terrain.Column c = t.column(x + dx, z + dz); int q = h[dz * w + dx] = c.height; low = Math.min(low, q); high = Math.max(high, q); if (c.mark != null || high - low > slope) return null;
            boolean bank = !span || (turn % 2 == 0 ? dz == 0 || dz == d - 1 : dx == 0 || dx == w - 1); if (!bank) continue; top = Math.max(top, q);
            if (!r.lands().contains(c.biome) || (dx + dz) % 4 == 0 && t.cave(x + dx, q, z + dz, c)) return null;
            if (sea ? q + r.last() >= Terrain.SEA : q < Terrain.SEA + (c.biome == Biome.SWAMP ? 0 : 1)) return null;
        }
        if (span && high > top + 2 || crosses(r) && low > top - 3 || t.marked(x + w / 2, z + d / 2, gap)) return null;
        int[] in = h.clone(); Arrays.sort(in); return new Site(r, x, z, turn, span ? top : in[in.length / 2], h, was);
    }
    /** Null if older land is in the way, so that no half ruin stands at a seam. */
    private Site free(Site s) {
        if (s != null) for (int cz = (s.z >> 4) - CLEAR; cz <= (s.z + s.deep - 1 >> 4) + CLEAR; cz++) for (int cx = (s.x >> 4) - CLEAR; cx <= (s.x + s.wide - 1 >> 4) + CLEAR; cx++) if (t.made.applyAsInt(Chunk.key(cx, cz)) < SINCE) return null;
        return s;
    }

    /** Every ruin that reaches into this piece of land. */
    public List<Site> in(int x0, int z0, int x1, int z1, int gap) {
        List<Site> out = new ArrayList<>(); Site m = mill(); if (m != null && m.near(x0, z0, x1, z1, gap)) out.add(m);
        for (int pz = Math.floorDiv(z0 - gap, PLOT); pz <= Math.floorDiv(z1 + gap, PLOT); pz++) for (int px = Math.floorDiv(x0 - gap, PLOT); px <= Math.floorDiv(x1 + gap, PLOT); px++) { Site s = plot(px, pz); if (s != null && s.near(x0, z0, x1, z1, gap)) out.add(s); }
        return out;
    }
    public static boolean known(String name) { return RuinSet.standard().all().stream().anyMatch(r -> r.name().equalsIgnoreCase(name)); }
    /** The nearest ruin with this name, in any case of letters, or null. */
    public Site find(String name, int x, int z) {
        if (!known(name)) return null;
        Site best = mill() != null && mill().ruin.name().equalsIgnoreCase(name) ? mill() : null; double near = Double.MAX_VALUE; if (best != null) return best;
        for (int ring = 0; ring < 40 && near > (ring - 1) * PLOT; ring++) for (int dz = -ring; dz <= ring; dz++) for (int dx = -ring; dx <= ring; dx++) if (Math.max(Math.abs(dx), Math.abs(dz)) == ring) {
            Site s = plot(Math.floorDiv(x, PLOT) + dx, Math.floorDiv(z, PLOT) + dz); if (s == null || !s.ruin.name().equalsIgnoreCase(name)) continue; double d = Math.hypot(s.x - x, s.z - z); if (d < near) { near = d; best = s; }
        }
        return best;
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

    /** A chest with what was left in it. */
    public record Find(int x, int y, int z, Map<Integer, Integer> items) {}
    /** The chests that stand in the ruins of a chunk when it is new. */
    public List<Find> finds(int cx, int cz) {
        List<Find> out = new ArrayList<>();
        for (Site s : in(cx, cz)) s.things(Block.CHEST, cx, cz, p -> {
            int x = s.x + p[0], y = s.y + p[1], z = s.z + p[2]; Random r = new Random(t.mix(x, 1000 + y, z)); Map<Integer, Integer> items = new LinkedHashMap<>(); List<Hold> holds = s.ruin.holds();
            for (Hold h : holds) if (r.nextInt(100) < h.percent()) items.merge(h.item(), h.least() + r.nextInt(h.most() - h.least() + 1), Integer::sum);
            if (items.isEmpty() && !holds.isEmpty()) items.put(holds.getFirst().item(), holds.getFirst().least()); // never for nothing
            out.add(new Find(x, y, z, items));
        });
        return out;
    }
}
