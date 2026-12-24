package jaffa.core;

import java.util.function.LongPredicate;

/**
 * Checks on the server that a player who may not fly does not, and that they do not walk through rock. Only what is certain counts, because jumps, falls,
 * blasts and whatever else throws people are honest: whoever goes up must come down again, and nobody gets from inside one block into the next and the next.
 * Time in the air is counted so that it can only come out too short: a client never moves more than a tenth of a second in one step.
 */
public final class Footing {
    /** Seconds in the air without getting lower, blocks that count as lower, and whole blocks one may go on through rock (for what the client does not know yet). */
    public static final double LONG = 5, LOWER = 4; public static final int THROUGH = 2;
    private static final double LONGEST_STEP = .1, /** more time in the air for each blast */ BLAST = 2, UNDERFOOT = .7, ASIDE = .75;
    private double mark, hung, last; private int deep; private long cell;
    /** The last place where they stood, swam or were put. */
    public double x, y, z;

    /** Starts afresh here, after a jump to another place or a change of mode. */
    public void reset(double x, double y, double z, double now) { stood(x, y, z); last = now; deep = 0; }
    private void stood(double x, double y, double z) { this.x = x; this.y = mark = y; this.z = z; hung = 0; }
    /** A blast nearby may throw them up, from wherever they are, and another one further. */
    public void blast() { hung = Math.min(0, hung) - BLAST; }

    public boolean allows(World w, double x, double y, double z, double now, boolean known, LongPredicate open) { return allows(w, x, y, z, now, known, false, open); }
    /**
     * @param known whether their client has the land there; until it does, it waits in the air
     * @param carried stands on something that moves and is not a block, as a raft
     * @param open blocks that they have dug away already, though not here yet
     */
    public boolean allows(World w, double x, double y, double z, double now, boolean known, boolean carried, LongPredicate open) {
        double gap = Math.max(0, now - last); last = now; int bx = (int) Math.floor(x), by = (int) Math.floor(y + Rules.PLAYER_HEIGHT / 2), bz = (int) Math.floor(z); long at = Gears.key(bx, by, bz);
        if (known && w.get(bx, by, bz).solid() && w.shape(bx, by, bz) == 0 && !open.test(at)) { if (deep == 0) deep = 1; else if (at != cell) deep++; cell = at; return deep <= 1 + THROUGH; }
        deep = 0; if (!known || carried || held(w, x, y, z)) { stood(x, y, z); return true; }
        if (y < mark - LOWER) { mark = y; hung = Math.min(0, hung); }
        hung += Math.min(LONGEST_STEP, gap); return hung <= LONG;
    }
    /** Something solid close under the feet, a ladder, a cloud, or a liquid to swim in. A ledge counts from a step away, because one may touch it and be off again within a frame; a wall beside them holds nobody. */
    static boolean held(World w, double x, double y, double z) {
        Body feet = new Body(Rules.PLAYER_WIDTH - 1e-4, UNDERFOOT); feet.x = x; feet.y = y - UNDERFOOT; feet.z = z; if (feet.collides(w)) return true;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z); for (double up : new double[]{-.7, 0, .7}) { Block b = w.get(bx, (int) Math.floor(y + up), bz); if (b.liquid() || b == Block.LADDER) return true; }
        // Whoever keeps hopping stays up on a cloud; a little wider, as they may just have let go of its edge.
        Body wide = new Body(Rules.PLAYER_WIDTH + .5, Rules.PLAYER_HEIGHT); wide.x = x; wide.z = z; for (double up : new double[]{-.9, 0}) { wide.y = y + up; if (Clouds.holds(w, wide)) return true; }
        double r = Rules.PLAYER_WIDTH / 2 + ASIDE;
        for (int cz = (int) Math.floor(z - r); cz <= (int) Math.floor(z + r); cz++) for (int cx = (int) Math.floor(x - r); cx <= (int) Math.floor(x + r); cx++) for (int cy = (int) Math.ceil(y - 1.9); cy <= (int) Math.floor(y); cy++)
            if (w.get(cx, cy, cz).solid() && !w.get(cx, cy + 1, cz).solid() && (cy + 1 <= y + .1 || w.shape(cx, cy, cz) != 0)) return true;
        return false;
    }
}
