package jaffa.client;

import jaffa.core.*;
import java.util.*;

/** Counts the blows on a block until it breaks. What was laid a moment ago comes off at once, like everything when building for free. */
final class Mining {
    /** Seconds after which a cracked block is whole again. */
    static final double HEALS = 5;
    static final int STAGES = 5;
    private long cell = -1; private Block block; private int blows, need; private double last;
    private long broken = -1; private double brokenAt;
    private record Laid(Block block, double at) {}
    private final LinkedHashMap<Long, Laid> laid = new LinkedHashMap<>();

    void laid(int x, int y, int z, Block b, double now) { laid.remove(Gears.key(x, y, z)); laid.put(Gears.key(x, y, z), new Laid(b, now)); if (laid.size() > Rules.TAKE_BACK_COUNT) laid.remove(laid.keySet().iterator().next()); }
    /** What has gone from its place, such as sand that fell, is no longer what was laid there. */
    void look(World w) { laid.entrySet().removeIf(e -> w.get(Felling.x(e.getKey()), Felling.y(e.getKey()), Felling.z(e.getKey())) != e.getValue().block); }
    /** Starts with a clear head, for another mode. */
    void forget() { laid.clear(); cell = broken = -1; blows = 0; }
    /** Whether the last blow was the first of several. */
    boolean began() { return blows == 1 && cell != -1; }
    /** How many blows in all, 0 if it never breaks. */
    int need(long k, Block b, int item, boolean free, double now) {
        if (!b.breakable()) return 0;
        laid.values().removeIf(l -> now - l.at > Rules.TAKE_BACK_SECONDS - 1);
        // A tree that asked before falling need not be cut through again.
        return free || laid.containsKey(k) || k == broken && now - brokenAt < 9 ? 1 : Digging.swings(b, Items.tool(item), Items.tier(item));
    }
    /** @return true if this blow breaks it */
    boolean blow(int x, int y, int z, Block b, int item, boolean free, double now) {
        long k = Gears.key(x, y, z); if (k != cell || b != block || now - last > HEALS) { cell = k; block = b; blows = 0; }
        need = need(k, b, item, free, now); if (need == 0) return false;
        last = now; if (++blows < need) return false;
        cell = -1; laid.remove(k); broken = b.name().endsWith("LOG") ? k : -1; brokenAt = now; return true;
    }
    int blows() { return need; }
    /** Which picture of cracks lies on this block, 0 for none, up to {@link #STAGES}. */
    int cracks(int x, int y, int z, Block b, double now) { return Gears.key(x, y, z) != cell || b != block || blows == 0 || now - last > HEALS ? 0 : Math.max(1, Math.min(STAGES, (int) Math.round((double) blows / need * STAGES))); }
}
