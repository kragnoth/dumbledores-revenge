package jaffa.core;

/**
 * Checks on the server that a player who may not fly does not. In the air nobody can be higher than a jump and a fall from the last foothold allow.
 * Time in the air is counted so that it can only come out too short: a client never moves more than a tenth of a second in one step.
 */
public final class Footing {
    private static final double LONGEST_STEP = .1, /** for late messages, and for ground that is gone here but not yet there */ LATE = .5, MARGIN = .6, UNDERFOOT = .7,
        /** The hardest a blast throws, on top of a jump. */ BLAST = 21, BLAST_SECONDS = 1.5;
    private double base, air, last, lift = Rules.JUMP_SPEED, blastUntil = Double.NEGATIVE_INFINITY;
    /** The last place where they surely stood. */
    public double x, y, z;

    /** Starts afresh here, after a jump to another place or a change of mode. */
    public void reset(double x, double y, double z, double now) { this.x = x; this.y = base = y; this.z = z; air = 0; last = now; lift = Rules.JUMP_SPEED; }
    /** A blast nearby may throw them up. */
    public void blast(double now) { lift = Rules.JUMP_SPEED + BLAST; blastUntil = now + BLAST_SECONDS; }

    /** @param known whether their client has the land there; until it does, it waits in the air */
    public boolean allows(World w, double x, double y, double z, double now, boolean known) {
        double gap = Math.max(0, now - last); last = now;
        if (!known || held(w, x, y, z)) { this.x = x; this.y = base = y; this.z = z; air = 0; if (now > blastUntil) lift = Rules.JUMP_SPEED; return true; }
        air += Math.min(LONGEST_STEP, gap);
        double t = Math.max(0, air - LATE), top = lift / Rules.GRAVITY, full = (lift + Rules.TOP_FALL) / Rules.GRAVITY;
        double high = t <= top ? lift * lift / 2 / Rules.GRAVITY : lift * Math.min(t, full) - Rules.GRAVITY * Math.min(t, full) * Math.min(t, full) / 2 - Rules.TOP_FALL * Math.max(0, t - full);
        return y <= base + high + MARGIN;
    }
    /** Something solid close under the feet, or a liquid to swim in. A wall beside them holds nobody. */
    static boolean held(World w, double x, double y, double z) {
        Body feet = new Body(Rules.PLAYER_WIDTH - 1e-4, UNDERFOOT); feet.x = x; feet.y = y - UNDERFOOT; feet.z = z; if (feet.collides(w)) return true;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z); for (double up : new double[]{-.7, 0, .7}) if (w.get(bx, (int) Math.floor(y + up), bz).liquid()) return true;
        return false;
    }
}
