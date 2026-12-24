package jaffa.core;

import java.util.*;

/**
 * Tall places seen from far beyond the land that is loaded. Their outlines come from the numbers that {@link Structures} builds with, so that a shape on the horizon
 * fits the thing itself when it comes into view; SkylineTest compares the two.
 */
public final class Skyline {
    /** How far they are seen, and how far the server looks for them, which allows for some walking between two lists. */
    public static final int RANGE = 600, LISTED = 660, MOVED = 48, CLIMBED = 24;
    /** @param ground height it stands on  @param size half widths of a slime island east to west and, times 256, north to south; else 0
     *  @param hill height of the land that hides most of it from where the list was made, and how far before it that lies; 0 if nothing does */
    public record Tall(Landmark.Kind kind, int x, int z, int ground, int size, int hill, int before) {
        public Tall(Landmark.Kind kind, int x, int z, int ground, int size) { this(kind, x, z, ground, size, 0, 0); }
        /** What is lower than this cannot be seen from there, because of the hill in between. */
        public double hidden(double px, double eye, double pz) { double d = distance(px, pz), way = d - before; return before == 0 || way < 16 ? Double.NEGATIVE_INFINITY : eye + (hill - eye) * d / way; }
        public double distance(double px, double pz) { return Math.hypot(x + .5 - px, z + .5 - pz); }
    }
    /** A piece of an outline: half as wide as said at its lower and at its upper edge. */
    public record Band(double y0, double y1, double low, double high) {}
    private static final int SEA = Terrain.SEA, STEP = 20;
    private Skyline() {}

    public static boolean tall(Landmark.Kind k) { return switch (k) { case OIL_GEYSER, SEA_PAGODA, GIANT_TREE_ISLAND, VOLCANO, SLIME_ISLAND -> true; default -> false; }; }
    public static boolean floats(Landmark.Kind k) { return k == Landmark.Kind.SLIME_ISLAND; }

    /** All tall places within {@link #LISTED}, nearest first. */
    public static List<Tall> around(Terrain t, double px, double pz) {
        Set<Landmark> found = new HashSet<>(); int r = LISTED + 60;
        // Every one covers a circle that no step of this size can miss.
        for (int z = Math.floorDiv((int) pz - r, STEP) * STEP; z <= pz + r; z += STEP) for (int x = Math.floorDiv((int) px - r, STEP) * STEP; x <= px + r; x += STEP) for (int y = SEA; y <= 100; y += 100 - SEA) {
            Landmark m = t.at(x, y, z); if (m != null && tall(m.kind()) && Math.hypot(m.x() + .5 - px, m.z() + .5 - pz) <= LISTED) found.add(m);
        }
        return found.stream().map(m -> of(t, m)).sorted(Comparator.comparingDouble(q -> q.distance(px, pz))).toList();
    }
    /** The same with the hills in the way. Only those further than the loaded land count, as the nearer ones are really there. */
    public static List<Tall> around(Terrain t, double px, double eye, double pz, int loaded) {
        return around(t, px, pz).stream().map(q -> {
            double d = q.distance(px, pz), dx = (q.x + .5 - px) / d, dz = (q.z + .5 - pz) / d, most = Double.NEGATIVE_INFINITY; int hill = 0, before = 0;
            for (double s = loaded; s < d - q.kind.radius - 8; s += HILLS) { int h = Math.max(SEA, t.height((int) Math.floor(px + dx * s), (int) Math.floor(pz + dz * s)) + 1); double steep = (h - eye) / s; if (steep > most) { most = steep; hill = h; before = (int) Math.round(d - s); } }
            // Flat land hides nothing worth telling.
            return before == 0 || eye + most * d <= SEA + 1 ? q : new Tall(q.kind, q.x, q.z, q.ground, q.size, hill, before);
        }).toList();
    }
    private static final int HILLS = 6;
    static Tall of(Terrain t, Landmark m) {
        int size = 0; if (m.kind() == Landmark.Kind.SLIME_ISLAND) { Random r = new Random(m.seed()); size = 11 + r.nextInt(6); size |= 11 + r.nextInt(6) << 8; }
        return new Tall(m.kind(), m.x(), m.z(), switch (m.kind()) { case GIANT_TREE_ISLAND -> t.height(m.x(), m.z()); case OIL_GEYSER, SEA_PAGODA -> SEA; default -> m.ground(); }, size);
    }

    /** From bottom to top, as seen from the side. */
    public static List<Band> outline(Tall t) {
        List<Band> out = new ArrayList<>(); int g = t.ground;
        switch (t.kind) {
            case OIL_GEYSER -> { band(out, SEA, SEA + 8, 3.5, 3.5); band(out, SEA + 8, SEA + 12, 2.5, 2.5); band(out, SEA + 12, SEA + 19, 1.5, 1.5); band(out, SEA + 19, SEA + 33, .5, .5); }
            case SEA_PAGODA -> {
                int y = SEA + 2; band(out, SEA, y, 9.5, 9.5);
                for (int half = 8; half >= 4; half -= 2, y += 8) { band(out, y, y + 1, half + 2.5, half + 2.5); band(out, y + 1, y + 5, half + .5, half + .5); band(out, y + 5, y + 8, half + 3.5, half + .5); }
                band(out, y, y + 3, 4.5, 1.5); band(out, y + 3, y + 9, .5, .5);
            }
            case GIANT_TREE_ISLAND -> { band(out, SEA, g, 24, 4); band(out, g, g + 15, 2.5, 2.5); band(out, g + 15, g + 19, 4, 11.5); band(out, g + 19, g + 24, 12, 11); band(out, g + 24, g + 29, 9.5, 6.5); band(out, g + 29, g + 31, 6.5, 3); }
            case VOLCANO -> { double before = 50; for (double r = 44; r > 6; r -= 6.25) { band(out, cone(g, before), cone(g, r), before, r); before = r; } }
            case SLIME_ISLAND -> {
                double w = ((t.size & 255) + (t.size >> 8)) / 2.0; band(out, g - 10, g - 5, 2, w * .62); band(out, g - 5, g - 1, w * .62, w * .95); band(out, g - 1, g + 2, w, w * .85);
                band(out, g + 2, g + 4, w * .62, w * .62); band(out, g + 4, g + 9, w * .62 + 3, w * .62 + 1.5);
            }
            default -> { }
        }
        return out;
    }
    private static void band(List<Band> out, double y0, double y1, double low, double high) { out.add(new Band(y0, y1, low, high)); }
    /** Height of a volcano's side this far from its middle. */
    private static double cone(int ground, double r) { return ground - 1 + (98 - ground) * Math.pow(1 - r / Landmark.Kind.VOLCANO.radius, 1.25); }

    /** Whether someone looks at it, going by the outline and a little more, as nobody holds quite still. */
    public static boolean pointed(Tall t, double px, double eye, double pz, double yaw, double pitch) {
        double dx = t.x + .5 - px, dz = t.z + .5 - pz, d = Math.hypot(dx, dz), a = Math.toRadians(yaw), p = Math.toRadians(pitch), lx = Math.sin(a), lz = -Math.cos(a), along = d < 1 ? 0 : (dx * lx + dz * lz) / d;
        if (along < .5 || Math.abs(p) > 1.4) return false;
        // Where the look meets the upright plane through it.
        double way = d / along, side = Math.abs(lx * dz - lz * dx) / along, y = eye - Math.tan(p) * way, slack = 1 + d * .012, hidden = t.hidden(px, eye, pz);
        for (Band b : outline(t)) if (b.y1 > hidden && y >= Math.max(hidden, b.y0) - slack && y <= b.y1 + slack && side <= Math.max(b.low, b.high) + slack) return true;
        return false;
    }

    public static final String[] WAYS = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
    /** From which side someone sees a place, as an index into {@link #WAYS}. */
    public static int side(int x, int z, double px, double pz) { return Math.floorMod((int) Math.round(Math.atan2(px - x, z - pz) / (Math.PI / 4)), 8); }
}
