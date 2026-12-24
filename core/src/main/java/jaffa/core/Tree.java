package jaffa.core;

import java.util.*;

/**
 * One tree before it is put into the world, in world coordinates. Its wood is a graph: two cells hold together only if both have an arm
 * towards the other, so trees that touch stay separate and a cut knows what it cuts off.
 */
final class Tree {
    private static final int[][] D = Funnels.SIDES;
    final int x, h, z; final Block log, leaf; private final Terrain t;
    /** Arms in bits 0-5, width in sixteenths above. */
    private final Map<Long, Integer> wood = new LinkedHashMap<>(); private Map<Long, Integer> settled;
    final Set<Long> leaves = new LinkedHashSet<>();
    /** Hanging and lying things, put last and only into air; and what must be there first. */
    final Map<Long, Block> soft = new LinkedHashMap<>(), first = new LinkedHashMap<>();
    boolean shimmer; int x0, x1, z0, z1;

    Tree(Terrain t, int x, int h, int z, Block log, Block leaf) { this.t = t; this.x = x0 = x1 = x; this.h = h; this.z = z0 = z1 = z; this.log = log; this.leaf = leaf; }
    static long key(int x, int y, int z) { return Gears.key(x, y, z); }
    static int kx(long k) { return (int) (k >> 38); }
    static int ky(long k) { return (int) (k << 52 >> 52); }
    static int kz(long k) { return (int) (k << 26 >> 38); }
    private void reach(int px, int pz) { x0 = Math.min(x0, px); x1 = Math.max(x1, px); z0 = Math.min(z0, pz); z1 = Math.max(z1, pz); }

    // ---- growing ----

    private void node(int px, int y, int pz, int width) { reach(px, pz); wood.merge(key(px, y, pz), width << 6, (a, b) -> Math.max(a >> 6, b >> 6) << 6 | a & 63); }
    private void arm(int px, int y, int pz, int d) { wood.computeIfPresent(key(px, y, pz), (k, v) -> v | 1 << d); }
    /** Joins a cell to the one on its side d. */
    private void join(int px, int y, int pz, int d) { arm(px, y, pz, d); arm(px + D[d][0], y + D[d][1], pz + D[d][2], d ^ 1); }
    private static int side(int dx, int dy, int dz) { return dy < 0 ? 0 : dy > 0 ? 1 : dx > 0 ? 2 : dx < 0 ? 3 : dz > 0 ? 4 : 5; }

    /** A trunk from the ground up, square if wide, on dirt. Reaches down where the land falls away under it. */
    void trunk(int tall, int wide, java.util.function.IntUnaryOperator width) {
        for (int dx = 0; dx < wide; dx++) for (int dz = 0; dz < wide; dz++) {
            int px = x + dx, pz = z + dz, low = dx + dz == 0 ? h : Math.max(h - 4, Math.min(h, t.column(px, pz).height)); first.put(key(px, low, pz), Block.DIRT);
            for (int y = low + 1; y <= h + tall; y++) { node(px, y, pz, width.applyAsInt(y - h)); if (y > low + 1) join(px, y, pz, 0); if (dx > 0) join(px, y, pz, 3); if (dz > 0) join(px, y, pz, 5); }
            arm(px, low + 1, pz, 0);
        }
    }
    /** One more cell on top of the trunk. */
    void stem(int px, int y, int pz, int width) { node(px, y, pz, width); join(px, y, pz, 0); }
    /** Goes from a wood cell outwards and upwards by turns. Directions 0-7 run round the compass, the odd ones diagonally. Returns the last cell. */
    int[] limb(int px, int y, int pz, int dir, int out, int level, int thick, int thin) {
        int[] ds = {1, 1, 0, -1, -1, -1, 0, 1}; int dx = ds[dir & 7], dz = ds[(dir + 6) & 7]; int steps = 0, done = 0;
        while (done < out) {
            boolean up = steps > 0 && steps % 2 == 0 && done > level; int nx = px, ny = y, nz = pz; steps++;
            if (up) ny++; else { if (dx != 0 && (dz == 0 || done % 2 == 0)) nx += dx; else nz += dz; done++; }
            if (wood.containsKey(key(nx, ny, nz)) || ny <= t.column(nx, nz).height || ny >= Chunk.HEIGHT - 2) break;
            node(nx, ny, nz, done * 2 > out ? thin : thick); int d = side(nx - px, ny - y, nz - pz); join(px, y, pz, d); px = nx; y = ny; pz = nz;
        }
        return new int[]{px, y, pz};
    }
    /** A buttress beside the trunk: stands on the ground and leans in at its top. */
    void root(int px, int pz, int dx, int dz, int high, int width) {
        int nx = px + dx, nz = pz + dz, g = t.column(nx, nz).height; if (g > h || g < h - 3) return;
        for (int y = g + 1; y <= h + high; y++) { if (wood.containsKey(key(nx, y, nz))) return; }
        for (int y = g + 1; y <= h + high; y++) { node(nx, y, nz, width); if (y > g + 1) join(nx, y, nz, 0); }
        arm(nx, g + 1, nz, 0); join(nx, h + high, nz, side(-dx, 0, -dz));
    }
    void leaf(int px, int y, int pz) { if (y < Chunk.HEIGHT - 1) { reach(px, pz); leaves.add(key(px, y, pz)); } }
    /** A ragged round layer of leaves; the part next to the middle is always closed. */
    void disc(double mx, int y, double mz, double r, double ragged) {
        int n = (int) Math.ceil(r);
        for (int dx = -n; dx <= n + 1; dx++) for (int dz = -n; dz <= n + 1; dz++) { int px = (int) Math.floor(mx) + dx, pz = (int) Math.floor(mz) + dz; if (inDisc(mx, mz, r, ragged, px, y, pz)) leaf(px, y, pz); }
    }
    boolean inDisc(double mx, double mz, double r, double ragged, int px, int y, int pz) { double d = Math.hypot(px - mx, pz - mz); return d <= Math.min(r, 1.7) || d <= r - t.chance(px, y, pz) * ragged; }
    /** A dome of leaves over a limb's end. */
    void dome(int[] at, double r, int high) { for (int k = 0; k <= high; k++) disc(at[0], at[1] + k, at[2], r * Math.sqrt(1 - k * k / (high + 1.0) / (high + 1.0)), .8); }
    void hang(int px, int y, int pz, double odds, int most) {
        double roll = t.chance(px, 900, pz); if (roll > odds) return; reach(px, pz);
        for (int i = 0, n = 1 + (int) (roll / odds * most); i < n; i++) soft.putIfAbsent(key(px, y - i, pz), Block.VINES);
    }
    /** Lets vines fall from around the edge of the crown, wherever a leaf is there to hold them. */
    void fringe(int y, int r, double odds, int most) {
        for (int dz = -r; dz <= r; dz++) for (int dx = -r; dx <= r; dx++) {
            long k = key(x + dx, y, z + dz); if (leaves.contains(k) || wood.containsKey(k)) continue;
            for (int d = 2; d < 6; d++) if (leaves.contains(key(x + dx + D[d][0], y, z + dz + D[d][2]))) { hang(x + dx, y, z + dz, odds, most); break; }
        }
    }

    // ---- settling among the neighbours ----

    boolean near(Tree o) { return x0 <= o.x1 && o.x0 <= x1 && z0 <= o.z1 && o.z0 <= z1; }
    /** The wood that is really this tree's: cells wanted by an earlier tree are lost, and so is what they held. */
    synchronized Map<Long, Integer> wood(List<Tree> earlier) {
        if (settled != null) return settled;
        Map<Long, Integer> own = new LinkedHashMap<>(wood); for (Tree o : earlier) if (near(o)) for (Long k : o.wood.keySet()) own.remove(k);
        Set<Long> held = new HashSet<>(); Deque<Long> todo = new ArrayDeque<>();
        for (var e : own.entrySet()) { long k = e.getKey(); if ((e.getValue() & 1) != 0 && !wood.containsKey(key(kx(k), ky(k) - 1, kz(k)))) { held.add(k); todo.add(k); } }
        while (!todo.isEmpty()) { long k = todo.poll(); int v = own.get(k); for (int d = 0; d < 6; d++) if ((v >> d & 1) != 0) { long n = key(kx(k) + D[d][0], ky(k) + D[d][1], kz(k) + D[d][2]); if (own.containsKey(n) && held.add(n)) todo.add(n); } }
        own.keySet().retainAll(held);
        own.replaceAll((k, v) -> { for (int d = 0; d < 6; d++) if ((v >> d & 1) != 0 && !own.containsKey(key(kx(k) + D[d][0], ky(k) + D[d][1], kz(k) + D[d][2])) && !(d == 0 && !wood.containsKey(key(kx(k), ky(k) - 1, kz(k))))) v &= ~(1 << d); return v; });
        return settled = own;
    }
    /** The number that goes into the world for a piece of wood. */
    int shape(long k, int v) { int w = v >> 6; return Shapes.NATURAL | Shapes.POST | (w <= 8 && leaves.contains(k) ? leaf == Block.PINE_LEAVES ? Shapes.LEAFY_B : Shapes.LEAFY : 0) | w / 2 - 1 << 6 | v & 63; }
}
