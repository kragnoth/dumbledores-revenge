package jaffa.client;

import jaffa.core.Block;

/** Decides when a press of the place button lays another block, so that building is exact at a base and quick in a hurry. */
final class Laying {
    enum Mode {
        AUTO("Placing by itself: a click lays one block, holding fills the row or wall, and in a hurry it goes fast."),
        PRECISE("Precise placing: one block for each click, with an outline."),
        QUICK("Quick placing: hold to pour blocks out.");
        final String says; Mode(String says) { this.says = says; }
    }
    /** Seconds: between blocks when quick and when filling, until holding fills, in which a second click is taken for a slip, and in which clicks count as a flurry. */
    static final double QUICK = .1, FILL = .14, HOLD = .35, SLIP = .15, FLURRY = .8;
    /** Faster than walking, in blocks a second. */
    static final double HURRY = 5.5;
    Mode mode = Mode.AUTO;
    private boolean down, fast, poured; private double since, last = -9; private int axis, plane, x, y, z;
    private final double[] clicks = {-9, -9};

    void next() { mode = Mode.values()[(mode.ordinal() + 1) % 3]; }
    /** The button is up. */
    void release() { down = false; poured = false; }
    /** Whether this press may still light, open or switch something. Once it has laid a block it only lays, or it would light the TNT it just put down. */
    boolean touches() { return !poured; }
    /** Whether a door, bed or furnace answers to this press; a funnel in hand goes onto the furnace instead. Ask {@link #touches} as well. */
    static boolean opens(Block at, Block mine) { return at == Block.DOOR || at == Block.BED || at == Block.COOKWARE || at == Block.FURNACE && mine != Block.FUNNEL_IN && mine != Block.FUNNEL_OUT; }
    /** Whether an outline helps now. */
    boolean outline() { return mode == Mode.PRECISE; }

    /**
     * Asked in every frame with the button down.
     * @param axis of the face pointed at, 0 to 2, and the cell that would be filled
     * @param speed of walking  @param air falling or jumping, not flying
     */
    boolean may(double now, int axis, int x, int y, int z, double speed, boolean air) {
        // Looked at anew each time, so that filling goes on calmly after a hop.
        boolean hurry = mode == Mode.QUICK || mode == Mode.AUTO && (air || speed > HURRY);
        if (!down) {
            down = true; since = now; this.axis = axis; plane = axis == 0 ? x : axis == 1 ? y : z;
            boolean flurry = now - clicks[0] < FLURRY; clicks[0] = clicks[1]; clicks[1] = now;
            fast = mode == Mode.AUTO && flurry;
            // A twitch of the finger must not put a second block onto the one just laid.
            if (!fast && !hurry && now - last < SLIP && Math.abs(x - this.x) + Math.abs(y - this.y) + Math.abs(z - this.z) == 1) return false;
        } else {
            if (mode == Mode.PRECISE) return false;
            if (now - last < (fast || hurry ? QUICK : FILL) || !fast && !hurry && now - since < HOLD) return false;
            if (!fast && !hurry && (axis == 0 ? x : axis == 1 ? y : z) != plane) return false;
        }
        return true;
    }
    /** A block was really laid there. */
    void laid(double now, int x, int y, int z) { last = now; poured = true; this.x = x; this.y = y; this.z = z; }
}
