package jaffa.core;

import java.util.*;

/** Works out what comes down when living wood is cut. Changes nothing itself, except for arms that lost their partner. */
public final class Felling {
    private static final int LIMIT = 4096, LEAF_REACH = 6;
    /** @param wood cells that fall  @param leaves and vines that go with it  @param trunk whether it was cut through below, and topples */
    public record Part(List<Long> wood, List<Long> leaves, boolean trunk) {}
    public interface Change { void set(int x, int y, int z, Block b, int shape); }
    private Felling() {}

    private static long side(long k, int d) { int[] s = Funnels.SIDES[d]; return Gears.key(x(k) + s[0], y(k) + s[1], z(k) + s[2]); }
    public static int x(long k) { return Tree.kx(k); }
    public static int y(long k) { return Tree.ky(k); }
    public static int z(long k) { return Tree.kz(k); }
    private static Block at(World w, long k) { return w.get(x(k), y(k), z(k)); }
    private static int shape(World w, long k) { return w.shape(x(k), y(k), z(k)); }
    private static boolean joined(World w, long a, int d) { long b = side(a, d); int s = shape(w, a), q = shape(w, b); return Shapes.grown(s) && Shapes.grown(q) && (s >> d & 1) != 0 && (q >> (d ^ 1) & 1) != 0 && at(w, a) == at(w, b); }

    /**
     * What falls after these cells of living wood have been taken out of the world.
     * @param gone the cells and the shapes they had
     */
    public static List<Part> cut(World w, Map<Long, Integer> gone, Change change) { return cut(w, gone, Set.of(), change); }
    /** @param undermined wood, cut or still there, that lost the earth it stood on in the same moment, as in a blast */
    public static List<Part> cut(World w, Map<Long, Integer> gone, Set<Long> undermined, Change change) {
        Map<Long, Boolean> starts = new LinkedHashMap<>(); for (long k : undermined) if (Shapes.grown(shape(w, k))) starts.put(k, true);
        for (var g : gone.entrySet()) for (int d = 0; d < 6; d++) {
            if ((g.getValue() >> d & 1) == 0) continue;
            long n = side(g.getKey(), d); int s = shape(w, n); if (!Shapes.grown(s) || (s >> (d ^ 1) & 1) == 0) continue;
            change.set(x(n), y(n), z(n), at(w, n), s & ~(1 << (d ^ 1))); starts.merge(n, d == 1, Boolean::logicalOr);
        }
        Set<Long> seen = new HashSet<>(); List<List<Long>> loose = new ArrayList<>(); List<Boolean> trunks = new ArrayList<>(); boolean anyHeld = false;
        for (var e : starts.entrySet()) {
            if (seen.contains(e.getKey())) continue;
            List<Long> part = new ArrayList<>(List.of(e.getKey())); seen.add(e.getKey()); boolean held = false, trunk = false;
            for (int i = 0; i < part.size() && part.size() < LIMIT; i++) {
                long k = part.get(i); trunk |= starts.getOrDefault(k, false); long under = side(k, 0);
                held |= (shape(w, k) & 1) != 0 && at(w, under).solid() && !Shapes.grown(shape(w, under));
                for (int d = 0; d < 6; d++) if (joined(w, k, d) && seen.add(side(k, d))) part.add(side(k, d));
            }
            if (held || part.size() >= LIMIT) anyHeld = true; else { loose.add(part); trunks.add(trunk); }
        }
        // The earth under the tree went earlier: then the bigger part keeps hanging, as before the cut.
        if (!anyHeld && !loose.isEmpty() && undermined.isEmpty()) { boolean footing = false; for (var g : gone.entrySet()) footing |= (g.getValue() & 1) != 0 && at(w, side(g.getKey(), 0)).solid() && !Shapes.grown(shape(w, side(g.getKey(), 0))); if (!footing) { int most = 0; for (int i = 1; i < loose.size(); i++) if (loose.get(i).size() > loose.get(most).size()) most = i; loose.remove(most); trunks.remove(most); } }
        List<Part> out = new ArrayList<>(); Set<Long> taken = new HashSet<>();
        for (int i = 0; i < loose.size(); i++) out.add(new Part(loose.get(i), leaves(w, loose.get(i), taken), trunks.get(i)));
        return out;
    }

    /** Leaves that are nearer to the falling wood than to any that stands, and the vines on them. */
    private static List<Long> leaves(World w, List<Long> wood, Set<Long> taken) {
        Set<Long> falling = new HashSet<>(wood); Map<Long, Integer> near = new HashMap<>(); Deque<Long> todo = new ArrayDeque<>(wood); for (long k : wood) near.put(k, 0);
        spread(w, near, todo);
        // The same from whatever wood stands around those leaves.
        Map<Long, Integer> other = new HashMap<>(); Deque<Long> from = new ArrayDeque<>(); Set<Long> looked = new HashSet<>();
        for (long k : List.copyOf(near.keySet())) for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) { long n = Gears.key(x(k) + dx, y(k) + dy, z(k) + dz); if (looked.add(n) && !falling.contains(n) && Shapes.grown(shape(w, n)) && other.putIfAbsent(n, 0) == null) from.add(n); }
        spread(w, other, from);
        List<Long> out = new ArrayList<>();
        for (var e : near.entrySet()) if (e.getValue() > 0 && e.getValue() < other.getOrDefault(e.getKey(), 99) && taken.add(e.getKey())) out.add(e.getKey());
        Set<Long> all = new HashSet<>(out); all.addAll(falling);
        for (long k : List.copyOf(all)) for (int d = 0; d < 6; d++) for (long v = side(k, d); at(w, v) == Block.VINES && !all.contains(v) && !clings(w, v, all); v = side(v, 0)) { all.add(v); out.add(v); }
        return out;
    }
    private static boolean clings(World w, long v, Set<Long> gone) {
        if (at(w, side(v, 1)) == Block.VINES && !gone.contains(side(v, 1))) return true;
        for (int d = 2; d < 6; d++) if (at(w, side(v, d)).solid() && !gone.contains(side(v, d))) return true;
        return false;
    }
    private static void spread(World w, Map<Long, Integer> dist, Deque<Long> todo) {
        while (!todo.isEmpty()) { long k = todo.poll(); int n = dist.get(k) + 1; if (n > LEAF_REACH) continue; for (int d = 0; d < 6; d++) { long o = side(k, d); if (at(w, o).leafy() && shape(w, o) == 0 && dist.putIfAbsent(o, n) == null) todo.add(o); } }
    }

    /** Something people build with, not grown and not natural ground. */
    public static boolean built(Block b, int shape) {
        if (Shapes.grown(shape) || b.leafy()) return false;
        return b.machine() || shape != 0 || switch (b) { case PLANKS, COBBLESTONE, ROOF_TILE, SCREEN_WALL, CHEST, LOG, REDWOOD_LOG, GREATWOOD_LOG, SILVERWOOD_LOG -> true; default -> false; };
    }
    /** Stone or earth with nothing below it, such as the floor of a tree house. */
    private static boolean hangs(World w, long k) { return !Shapes.grown(shape(w, k)) && !at(w, k).leafy() && !at(w, side(k, 0)).solid(); }
    /** How many built blocks lean on this part. */
    public static int carried(World w, Part p) { Set<Long> n = new HashSet<>(); for (long k : p.wood()) for (int d = 1; d < 6; d++) { long o = side(k, d); if (at(w, o).solid() && (built(at(w, o), shape(w, o)) || hangs(w, o))) n.add(o); } return n.size(); }
}
