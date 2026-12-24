package jaffa.core;

import java.util.*;

/** What a tall landmark looks like from far off: a few boxes with the proportions that {@link Structures} gives the real one. */
public final class FarShape {
    /** Shapes begin to show at this distance, and the server speaks of them a little earlier. */
    public static final int SEEN = 600, TOLD = 640, MOST = 8;
    private static final int SEA = Terrain.SEA, RIM = 98;
    private FarShape() {}

    /** Whether it stands out over the land around it. */
    public static boolean tall(Landmark.Kind k) { return switch (k) { case OIL_GEYSER, SEA_PAGODA, GIANT_TREE_ISLAND, VOLCANO, SLIME_ISLAND -> true; case CRATER_FIELD, OIL_SEEP, OIL_POOL, OBSIDIAN_ALTAR, BLOOD_SHRINE -> false; }; }
    /** The tall landmarks around a place, nearest first. Their ground is the height that they stand on now. */
    public static List<Landmark> around(Terrain t, int x, int z) {
        return t.landmarks(x, z, TOLD).stream().filter(m -> tall(m.kind())).sorted(Comparator.comparingDouble(m -> Math.hypot(m.x() - x, m.z() - z))).limit(MOST)
            .map(m -> m.kind() == Landmark.Kind.GIANT_TREE_ISLAND ? new Landmark(m.kind(), m.x(), m.z(), t.height(m.x(), m.z()), m.seed()) : m).toList();
    }
    /** Heights between which the foot melts into the haze, so that nobody sees it stand on nothing. The same twice for something that floats. */
    public static float[] foot(Landmark m) { return switch (m.kind()) { case SLIME_ISLAND -> new float[]{0, 0}; case VOLCANO -> new float[]{m.ground(), m.ground() + 14}; default -> new float[]{SEA, SEA + 5}; }; }

    /** Boxes as x0, y0, z0, x1, y1, z1 in blocks of the world. They may overlap. */
    public static List<float[]> boxes(Landmark m) {
        List<float[]> out = new ArrayList<>(); int g = m.ground();
        switch (m.kind()) {
            case OIL_GEYSER -> { around(out, m, 3, SEA, SEA + 8); around(out, m, 2, SEA + 8, SEA + 12); around(out, m, 1, SEA + 12, SEA + 19); around(out, m, 0, SEA + 19, SEA + 33); }
            case SEA_PAGODA -> {
                int y = SEA + 2;
                for (int half = 8; half >= 4; half -= 2, y += 8) { around(out, m, half + 2, y, y + 2); around(out, m, half, y + 2, y + 5); around(out, m, half + 3, y + 5, y + 6); around(out, m, half + 1, y + 6, y + 8); }
                around(out, m, 3, y, y + 1); around(out, m, 1, y + 1, y + 3); around(out, m, 0, y + 3, y + 9);
            }
            case GIANT_TREE_ISLAND -> {
                around(out, m, 20, SEA, Math.min(g, SEA + 4)); around(out, m, 13, SEA, Math.min(g, SEA + 8)); around(out, m, 7, SEA, Math.min(g, SEA + 13)); around(out, m, 2, SEA, g + 24);
                for (int[] b : new int[][]{{0, 26, 0, 9}, {6, 22, 3, 6}, {-6, 21, -2, 6}, {2, 20, -7, 6}, {-3, 22, 6, 6}}) { box(out, m, b[0], b[2], b[3] * .84, b[3] * .84, g + b[1] - 3, g + b[1] + 4); box(out, m, b[0], b[2], b[3] * .5, b[3] * .5, g + b[1] - 5, g + b[1] + 6); }
            }
            case VOLCANO -> { double under = 0; for (int d : new int[]{45, 37, 29, 22, 16, 11, 7}) { double top = g - 1 + (RIM - g) * Math.pow(1 - (d - 2) / 52.0, 1.25); box(out, m, 0, 0, d, d * .55, g - 4 + under, top); box(out, m, 0, 0, d * .55, d, g - 4 + under, top); under = Math.max(0, top - g); } }
            case SLIME_ISLAND -> {
                // The same dice in the same order as the real one.
                Random r = new Random(m.seed()); double rx = 11 + r.nextInt(6), rz = 11 + r.nextInt(6); r.nextInt(7); r.nextInt(7);
                box(out, m, 0, 0, rx * .92, rz * .55, g - 3, g + 1); box(out, m, 0, 0, rx * .55, rz * .92, g - 3, g + 1); box(out, m, 0, 0, rx * .68, rz * .68, g - 6, g + 2); box(out, m, 0, 0, rx * .4, rz * .4, g - 9, g);
                for (int i = 0; i < 3; i++) { double a = i * 2.1 + r.nextDouble(); int tx = (int) (Math.cos(a) * rx * .62), tz = (int) (Math.sin(a) * rz * .62), tall = 6 + r.nextInt(3); box(out, m, tx, tz, 0, 0, g, g + tall); box(out, m, tx, tz, 3, 3, g + tall - 2, g + tall + 1); box(out, m, tx, tz, 1, 1, g + tall, g + tall + 2); }
            }
            default -> { }
        }
        return out;
    }
    private static void around(List<float[]> out, Landmark m, int half, double y0, double y1) { box(out, m, 0, 0, half, half, y0, y1); }
    /** So many blocks to each side of the one in the middle. */
    private static void box(List<float[]> out, Landmark m, double dx, double dz, double hx, double hz, double y0, double y1) {
        y1 += out.size() * .03; // no two tops in one plane
        if (y1 > y0) out.add(new float[]{(float) (m.x() + dx - hx), (float) y0, (float) (m.z() + dz - hz), (float) (m.x() + dx + hx + 1), (float) y1, (float) (m.z() + dz + hz + 1)});
    }
}
