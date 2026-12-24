package jaffa.core;

/** How cloud holds a body: softly, and not for long. One rule for players, animals and rafts; whatever lies about or falls goes straight through. */
public final class Clouds {
    /** Blocks per second: standing in it; once the feet are out below and only the body still hangs in it; while pushing up. */
    public static final double SINK = .6, LET_GO = 1.2, RISE = 2.6;
    /** The fastest anything still moves down inside, and how quickly it takes a speed (per second). */
    public static final double SOFTEST = 4, GRIP = 6;
    /** How much of a body, from the feet, cloud can hold. */
    private static final double HOLD = 1.2, EPS = 1e-6;
    private Clouds() {}

    private static boolean at(World w, Body b, double from, double to) {
        double r = b.width / 2 - EPS;
        for (int y = cell(from); y <= cell(to); y++) for (int z = cell(b.z - r); z <= cell(b.z + r); z++) for (int x = cell(b.x - r); x <= cell(b.x + r); x++) if (w.get(x, y, z) == Block.CLOUD) return true;
        return false;
    }
    /** Whether cloud has a hold of it. */
    public static boolean holds(World w, Body b) { return at(w, b, b.y + EPS, b.y + Math.min(HOLD, b.height)); }
    /** How fast it sinks here. */
    public static double sinks(World w, Body b) { return at(w, b, b.y + EPS, b.y + EPS) ? SINK : LET_GO; }
    /** Whether there is any between its head and where it is after a time, so that a long step has to be cut into short ones. */
    public static boolean near(World w, Body b, double dt) { return at(w, b, b.y + Math.min(0, b.vy) * dt - .5, b.y + b.height + Math.max(0, b.vy) * dt); }
    /** After a fall from this height to where it is now: puts it into the first cloud on the way, however fast it was. */
    public static boolean caught(World w, Body b, double from) {
        double r = b.width / 2 - EPS;
        for (int y = cell(from - EPS); y >= cell(b.y); y--) for (int z = cell(b.z - r); z <= cell(b.z + r); z++) for (int x = cell(b.x - r); x <= cell(b.x + r); x++)
            if (w.get(x, y, z) == Block.CLOUD) { if (y + 1 <= from) b.y = Math.max(b.y, y + 1 - EPS); b.vy = Math.max(b.vy, -SOFTEST); return true; }
        return false;
    }
    private static int cell(double v) { return (int) Math.floor(v); }
}
