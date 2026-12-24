package jaffa.core;

import java.util.*;

/** Spring pads: how hard they throw, and the flight itself. Players are moved by the client and things by the server, but both through here, so they fly alike. */
public final class Springs {
    /** Which way a pad throws. The four sides throw up as steeply as forward. */
    public static final int UP = 0, DOWN = 1, EAST = 2, WEST = 3, SOUTH = 4, NORTH = 5;
    private static final String[] NAMES = {"up", "down", "east", "west", "south", "north"};
    /** Blocks from pad to pad on level ground, and how high a pad that points up throws, for each strength. */
    public static final int[] FAR = {6, 12, 24, 40}, HIGH = {3, 6, 12, 20};
    /** Nothing is carried further sideways than this, however deep the valley. */
    public static final double MOST = 42;
    /** Height of a pad to stand on. */
    public static final double TOP = .5;
    /** The flight goes in steps of this many seconds, never in frames or ticks, so it always ends at the same place. */
    private static final double SLICE = 1 / 120.0, SLIDE_IN = .12;

    /** What a pad is set to, in one number for the machine's item; never 0. */
    public static int item(int facing, int strength) { return 1 + facing * 4 + strength; }
    public static int facing(int item) { return Math.floorMod(item - 1, 24) / 4; }
    public static int strength(int item) { return Math.floorMod(item - 1, 4); }
    public static int stronger(int item) { return item(facing(item), strength(item) + 1 & 3); }
    /** Up, round the four sides, down. */
    public static int turned(int item) { int[] next = {NORTH, UP, SOUTH, NORTH, WEST, EAST}; int f = facing(item); return item(f == WEST ? DOWN : next[f], strength(item)); }
    public static String name(int facing) { return NAMES[facing]; }

    /** The speed something leaves a pad with. */
    static double[] speed(int item) {
        int f = facing(item), s = strength(item); double steep = Math.sqrt(2 * Rules.GRAVITY * HIGH[s]), v = Math.sqrt(FAR[s] * Rules.GRAVITY / 2);
        return switch (f) { case UP -> new double[]{0, steep, 0}; case DOWN -> new double[]{0, -steep, 0}; case EAST -> new double[]{v, v, 0}; case WEST -> new double[]{-v, v, 0}; case SOUTH -> new double[]{0, v, v}; default -> new double[]{0, v, -v}; };
    }

    /** What the pad at a place is set to, or 0 if there is none. */
    public interface Pads { int at(int x, int y, int z); }

    /** The flight that begins now, if this body stands on a pad, or bumped its head on one that points down. Null if not, or if there is no room. */
    public static Flight touch(World w, Body b, Pads pads) {
        int x = (int) Math.floor(b.x), z = (int) Math.floor(b.z), y = (int) Math.floor(b.y - .01);
        if (b.onGround && w.get(x, y, z) == Block.SPRING_PAD && Math.abs(b.y - y - TOP) < .02) { int item = pads.at(x, y, z); return item == 0 || facing(item) == DOWN ? null : Flight.begin(w, b, x, y, z, item); }
        y = (int) Math.floor(b.y + b.height + .02);
        if (!b.onGround && w.get(x, y, z) == Block.SPRING_PAD && Math.abs(b.y + b.height - y) < .03) { int item = pads.at(x, y, z); return item == 0 || facing(item) != DOWN ? null : Flight.begin(w, b, x, y, z, item); }
        return null;
    }

    /** The way a body of this size would take: a point for every tenth of a second, the last one where it ends. Empty if there is no room to start. */
    public static List<double[]> path(World w, int x, int y, int z, int item, double width, double height) {
        List<double[]> points = new ArrayList<>(); Body b = new Body(width, height); b.x = x + .5; b.z = z + .5; Flight f = Flight.begin(w, b, x, y, z, item); if (f == null) return points;
        points.add(new double[]{f.path.x, f.path.y, f.path.z});
        for (int i = 0; i < 120 && !f.over; i++) { for (int k = 0; k < 12 && !f.over; k++) f.slice(w); points.add(new double[]{f.path.x, f.path.y, f.path.z}); }
        return points;
    }

    /** One throw. It starts in the middle of the pad whatever part was touched, and nothing steers it. */
    public static final class Flight {
        /** The pad it came from. */
        public final int x, y, z, item;
        /** Speed downwards at the end. */
        public double impact;
        private final Body path; private double owed, age, offX, offZ; private boolean over; private final double[] last = new double[6];
        private Flight(Body b, int x, int y, int z, int item) {
            this.x = x; this.y = y; this.z = z; this.item = item; path = new Body(b.width, b.height); path.x = x + .5; path.z = z + .5; path.y = facing(item) == DOWN ? y - b.height - 1e-4 : y + TOP;
            double[] v = speed(item); path.vx = v[0]; path.vy = v[1]; path.vz = v[2];
        }
        private static Flight begin(World w, Body b, int x, int y, int z, int item) {
            Flight f = new Flight(b, x, y, z, item); if (f.path.collides(w)) return null;
            f.offX = b.x - f.path.x; f.offZ = b.z - f.path.z; b.onGround = false; f.write(w, b); return f;
        }

        /** Moves the body on. Returns false once the throw is over: it landed, fell into a liquid, or something else pushed or moved the body. */
        public boolean advance(World w, Body b, double dt) {
            double[] now = {b.x, b.y, b.z, b.vx, b.vy, b.vz}; if (!Arrays.equals(now, last)) return false;
            owed += dt; age += dt; while (owed >= SLICE - 1e-9 && !over) { slice(w); owed -= SLICE; }
            write(w, b); return !over;
        }
        /** Where it is now lies a little beyond the last whole step, and at first beside the middle of the pad. That is only for show and never changes the way. */
        private void write(World w, Body b) {
            double rest = over ? 0 : Math.max(0, owed), side = over ? 0 : Math.max(0, 1 - age / SLIDE_IN);
            b.x = path.x + path.vx * rest + offX * side; b.y = path.y + path.vy * rest; b.z = path.z + path.vz * rest + offZ * side; b.vx = path.vx; b.vy = path.vy; b.vz = path.vz; b.onGround = path.onGround;
            if ((rest > 0 || side > 0) && b.collides(w)) { b.x = path.x; b.y = path.y; b.z = path.z; }
            last[0] = b.x; last[1] = b.y; last[2] = b.z; last[3] = b.vx; last[4] = b.vy; last[5] = b.vz;
        }
        private void slice(World w) {
            // Land that is not there yet is a wall, and so is the longest throw.
            if (Math.hypot(path.x - x - .5, path.z - z - .5) >= MOST || !loaded(w)) path.vx = path.vz = 0;
            double fall = path.vy; path.glide(w, path.vx, Math.max(-Rules.TOP_FALL, path.vy - Rules.GRAVITY * SLICE), path.vz, SLICE);
            if (path.onGround) { impact = -fall; path.vx = path.vy = path.vz = 0; over = true; }
            else if (path.y < -20 || w.get((int) Math.floor(path.x), (int) Math.floor(path.y + path.height / 3), (int) Math.floor(path.z)).liquid()) over = true;
        }
        private boolean loaded(World w) {
            double r = path.width / 2 + Math.max(Math.abs(path.vx), Math.abs(path.vz)) * SLICE;
            for (int i = 0; i < 4; i++) if (w.chunkAt((int) Math.floor(path.x + (i % 2 == 0 ? -r : r)), (int) Math.floor(path.z + (i / 2 == 0 ? -r : r))) == null) return false;
            return true;
        }
    }
    private Springs() {}
}
