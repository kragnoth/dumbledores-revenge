package jaffa.core;

import java.util.*;

/**
 * Everything that turns. Parts that touch in the right way form one train; the fastest engine in it sets the pace and the
 * ratios between the parts do the rest. The rules for what connects, and at which ratio, follow the Create mod (MIT, see NOTICES.md).
 */
public final class Gears {
    /** Revolutions per minute that break a part. */
    public static final float TOO_FAST = 256;
    public static final float WHEEL_SPEED = 8;

    /** Speed is in revolutions per minute, positive when turning from the first to the second of the other two axes (right-handed). */
    public static final class Part {
        public final int x, y, z, axis; public final Block kind;
        /** Speed this part wants by itself; 0 if it is not an engine. */
        public float drive;
        public float speed;
        /** The item in a crafter or the only one a funnel lets through, and how far a press or crafter is through its cycle (0 = idle). */
        public int item; public float work;
        public Part(int x, int y, int z, Block kind, int axis) { this.x = x; this.y = y; this.z = z; this.kind = kind; this.axis = axis; }
    }

    private final Map<Long, Part> parts = new HashMap<>();
    /** Parts whose speed changed since the last look; the server sends and clears them. */
    public final Set<Part> changed = new LinkedHashSet<>();

    public static long key(int x, int y, int z) { return (long) (x & 0x3FFFFFF) << 38 | (long) (z & 0x3FFFFFF) << 12 | y & 0xFFF; }
    public Part get(int x, int y, int z) { return parts.get(key(x, y, z)); }
    public Collection<Part> all() { return parts.values(); }

    /** Puts a part in and sets its train going. Returns false, leaving everything as it was, if the train would jam or fly apart. */
    public boolean add(Part p) {
        parts.put(key(p.x, p.y, p.z), p); changed.add(p);
        if (solve(p, new HashSet<>())) return true;
        remove(p.x, p.y, p.z);
        return false;
    }

    public void remove(int x, int y, int z) {
        Part gone = parts.get(key(x, y, z)); if (gone == null) return;
        List<Part> beside = new ArrayList<>(); links(gone, (p, ratio) -> beside.add(p));
        parts.remove(key(x, y, z)); changed.remove(gone);
        Set<Part> done = new HashSet<>();
        for (Part p : beside) if (!done.contains(p)) solve(p, done);
    }

    /** Changes an engine's own speed. Returns false, and changes nothing, if the train cannot take it. */
    public boolean drive(Part p, float speed) {
        if (p.drive == speed) return true;
        float before = p.drive; p.drive = speed;
        if (solve(p, new HashSet<>())) return true;
        p.drive = before; solve(p, new HashSet<>());
        return false;
    }

    private interface Link { void to(Part p, float ratio); }
    private void links(Part a, Link out) {
        for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
            Part b = get(a.x + dx, a.y + dy, a.z + dz); if (b == null || b == a) continue;
            float r = ratio(a, b, dx, dy, dz); if (r != 0) out.to(b, r);
        }
    }

    private boolean solve(Part start, Set<Part> done) {
        Map<Part, Float> ratio = new LinkedHashMap<>(); Deque<Part> next = new ArrayDeque<>(); boolean[] jam = {false};
        ratio.put(start, 1f); next.add(start);
        for (Part a; (a = next.poll()) != null; ) {
            float ra = ratio.get(a);
            links(a, (b, r) -> {
                Float old = ratio.putIfAbsent(b, ra * r);
                if (old == null) next.add(b); else if (Math.abs(old - ra * r) > 1e-4f * Math.abs(old)) jam[0] = true;
            });
        }
        float pace = 0; boolean left = false, right = false;
        for (var e : ratio.entrySet()) { float v = e.getKey().drive / e.getValue(); if (v > 0) right = true; if (v < 0) left = true; if (Math.abs(v) > Math.abs(pace)) pace = v; }
        // A jam only matters once something pushes.
        if (pace != 0 && (jam[0] || left && right)) return false;
        for (float r : ratio.values()) if (Math.abs(pace * r) > TOO_FAST) return false;
        for (var e : ratio.entrySet()) { float v = pace * e.getValue() + 0f; if (e.getKey().speed != v) { e.getKey().speed = v; changed.add(e.getKey()); } }
        done.addAll(ratio.keySet());
        return true;
    }

    private static int on(int axis, int x, int y, int z) { return axis == 0 ? x : axis == 1 ? y : z; }

    /** How fast b turns when a turns once, or 0 if they do not touch properly. */
    static float ratio(Part a, Part b, int dx, int dy, int dz) {
        int far = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
        if (far == 1) {
            int along = dx != 0 ? 0 : dy != 0 ? 1 : 2, sign = dx + dy + dz;
            if (shaft(a, along) && shaft(b, along)) return side(a, along, sign) * side(b, along, -sign);
            if (a.axis != b.axis || along == a.axis) return 0;
            if (a.kind == Block.CHAIN_DRIVE && b.kind == Block.CHAIN_DRIVE || a.kind == Block.BELT && b.kind == Block.BELT && along != 1) return 1;
            return cog(a) && cog(b) ? -1 : 0;
        }
        if (far != 2) return 0;
        boolean la = a.kind == Block.LARGE_COG, lb = b.kind == Block.LARGE_COG;
        int da = on(a.axis, dx, dy, dz), db = on(b.axis, dx, dy, dz);
        if (a.axis == b.axis) return da != 0 ? 0 : la && cog(b) ? -2 : lb && cog(a) ? -.5f : 0;
        return la && lb && da != 0 && db != 0 ? da > 0 ^ db > 0 ? -1 : 1 : 0;
    }
    /** A crafter has a small cog inside, and no shaft. */
    private static boolean cog(Part p) { return p.kind == Block.COG || p.kind == Block.CRAFTER; }
    private static boolean shaft(Part p, int along) {
        return switch (p.kind) { case CRAFTER, FUNNEL_IN, FUNNEL_OUT, SPRING_PAD, CHIME -> false; case GEARBOX -> along != p.axis; default -> along == p.axis; };
    }
    /** Bevel gears inside a gearbox: opposite faces turn opposite ways, and so do neighbouring faces that point the same way along their axis. */
    public static int side(Part p, int along, int sign) { return p.kind != Block.GEARBOX ? 1 : along == (p.axis + 1) % 3 ? sign : -sign; }

    /** The other wheel of a crushing pair whose rims move down between them, or null. Looks only towards higher x or z. */
    public Part pairOf(Part p) {
        if (p.kind != Block.CRUSHING_WHEEL || p.speed == 0) return null;
        Part q = p.axis == 2 ? get(p.x + 2, p.y, p.z) : get(p.x, p.y, p.z + 2);
        if (q == null || q.kind != p.kind || q.axis != p.axis || q.speed * p.speed >= 0) return null;
        return p.axis == 2 == p.speed < 0 ? q : null;
    }
    /** All crafters joined to this one, side by side in one upright plane. */
    public List<Part> grid(Part start) {
        Set<Part> seen = new LinkedHashSet<>(List.of(start)); Deque<Part> next = new ArrayDeque<>(seen);
        for (Part p; (p = next.poll()) != null; ) {
            int sx = p.axis == 0 ? 0 : 1, sz = 1 - sx;
            for (Part q : new Part[]{get(p.x, p.y + 1, p.z), get(p.x, p.y - 1, p.z), get(p.x + sx, p.y, p.z + sz), get(p.x - sx, p.y, p.z - sz)}) if (q != null && q.kind == Block.CRAFTER && q.axis == start.axis && seen.add(q)) next.add(q);
        }
        return new ArrayList<>(seen);
    }
    /** What the grid is ready to make: every crafter in it must be full. Null if nothing. */
    public static Items.Result ready(List<Part> grid) {
        int left = Integer.MAX_VALUE, right = Integer.MIN_VALUE, low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (Part p : grid) { if (p.item == 0) return null; int c = p.axis == 0 ? p.z : p.x; left = Math.min(left, c); right = Math.max(right, c); low = Math.min(low, p.y); high = Math.max(high, p.y); }
        int[][] g = new int[high - low + 1][right - left + 1];
        for (Part p : grid) g[high - p.y][(p.axis == 0 ? p.z : p.x) - left] = p.item;
        return Items.craft(g);
    }

    /** Puts one item of the pattern into each crafter, if the grid has exactly that shape. */
    public static boolean lay(List<Part> grid, int[][] g) {
        int left = Integer.MAX_VALUE, high = Integer.MIN_VALUE, cells = 0;
        for (Part p : grid) { left = Math.min(left, p.axis == 0 ? p.z : p.x); high = Math.max(high, p.y); }
        for (int[] row : g) for (int i : row) if (i != 0) cells++;
        if (cells != grid.size()) return false;
        for (Part p : grid) { int c = (p.axis == 0 ? p.z : p.x) - left, r = high - p.y; if (r >= g.length || c >= g[0].length || g[r][c] == 0) return false; }
        for (Part p : grid) p.item = g[high - p.y][(p.axis == 0 ? p.z : p.x) - left];
        return true;
    }

    /** Water falling past one side pushes a wheel round; a stream under it does too. Water on both sides, or above and below, cancels out. */
    public static float flow(World w, int x, int y, int z, int axis) { return flow((a, b, c) -> w.get(a, b, c).fluid() == Block.WATER, x, y, z, axis); }
    interface Wet { boolean at(int x, int y, int z); }
    static float flow(Wet w, int x, int y, int z, int axis) {
        int push = 0;
        for (int side = -1; side <= 1; side += 2) for (int dy = -1; dy <= 1; dy++) if (w.at(x + (axis == 2 ? side : 0), y + dy, z + (axis == 0 ? side : 0))) push += side;
        if (w.at(x, y - 1, z)) push++;
        if (w.at(x, y + 1, z)) push--;
        return Integer.signum(push) * WHEEL_SPEED * (axis == 0 ? 1 : -1);
    }
}
