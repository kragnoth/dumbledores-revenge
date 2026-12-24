package jaffa.client;

import jaffa.core.*;

/** One cut of the chisel in survival, worked off stroke by stroke in the time the server asks for. Looking away or a change of the block ends it. */
final class Cutting {
    /** What came of a moment: nothing, a stroke, or the stroke that takes the piece off. */
    enum Beat { NONE, STROKE, DONE }
    int x, y, z, before, after, tool; Block block; private int need, done; private double next = Double.NEGATIVE_INFINITY;

    boolean busy() { return block != null; }
    void stop() { block = null; }
    void start(int x, int y, int z, Block b, int before, int after, int tool, int strokes) { this.x = x; this.y = y; this.z = z; block = b; this.before = before; this.after = after; this.tool = tool; need = Math.max(1, strokes); done = 0; }
    /** @param sees whether the player still looks at this block with the chisel in hand */
    Beat beat(World w, boolean sees, double now) {
        if (!busy()) return Beat.NONE; if (!sees || w.get(x, y, z) != block || w.shape(x, y, z) != before) { stop(); return Beat.NONE; }
        if (now < next) return Beat.NONE; next = now + Digging.SWING; if (++done < need) return Beat.STROKE; return Beat.DONE;
    }
    /** Whether the stroke just made was the first of several. */
    boolean began() { return done == 1 && need > 1; }
    int cracks() { return !busy() || need == 1 || done == 0 ? 0 : Math.max(1, Math.min(Mining.STAGES, Math.round((float) done / need * Mining.STAGES))); }
}
