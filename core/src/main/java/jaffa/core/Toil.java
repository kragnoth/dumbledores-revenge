package jaffa.core;

/**
 * Checks on the server that digging takes its real time. It never says no, only when: a break that arrives too early waits until an honest arm
 * could have done it. So a slow or uneven connection costs nobody a block, and a lying client gains nothing.
 */
public final class Toil {
    /** Seconds that may be saved up, for messages that arrive late and then all at once. */
    public static final double BANK = .5;
    /** A first blow may be seen this much late: a long frame and a tick of the server. */
    public static final double SLACK = .15;
    private long cell = -1; private Block block; private double began, spent = Double.NEGATIVE_INFINITY;

    /** The first blow on a block has landed. */
    public void begin(long cell, Block b, double now) { this.cell = cell; block = b; began = now; }
    /** The last of so many blows is said to have landed now. Returns when that can be true, now or later. */
    public double due(long cell, Block b, int blows, double now) { return due(cell, b, blows, now, Digging.SWING); }
    /** @param swing seconds between two blows, shorter with a fine tool and after a good meal */
    public double due(long cell, Block b, int blows, double now, double swing) {
        double start = cell == this.cell && b == block ? began : now, work = blows * swing; this.cell = -1;
        // One arm: the blows on all blocks together take their time, too.
        spent = Math.max(spent, now - BANK - work) + work;
        return Math.max(now, Math.max(spent, start + (blows - 1) * swing - SLACK));
    }
    /** Forgets what was begun. The arm stays as tired as it was. */
    public void stop() { cell = -1; }
}
