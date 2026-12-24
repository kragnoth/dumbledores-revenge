package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Nothing that can be seen may be left out. Lines are shot from many eyes in many directions, and every slice they pass or hit must be drawn. */
class SightTest {
    private static final int R = 4;
    private final World w = new World(); private final Map<Long, Sight.Openings> openings = new HashMap<>();

    private static boolean closed(World w, int x, int y, int z) { int s = w.shape(x, y, z); return w.get(x, y, z).opaque() && (s == 0 || Shapes.whole(s)); }
    static long[] mask(Chunk c) { long[] open = new long[Chunk.VOLUME / 64]; for (int i = 0; i < Chunk.VOLUME; i++) { int s = c.shape(i & 15, i >> 8, i >> 4 & 15); if (!Block.of(c.blocks[i]).opaque() || s != 0 && !Shapes.whole(s)) open[i >> 6] |= 1L << i; } return open; }
    private static int top(Chunk c) { int i = Chunk.VOLUME - 1; while (i >= 0 && c.blocks[i] == 0) i--; return i < 0 ? -1 : (i >> 8) / Sight.TALL; }
    private void refresh() { openings.clear(); for (var e : w.chunks.entrySet()) openings.put(e.getKey(), Sight.openings(mask(e.getValue()), top(e.getValue()), 0)); }
    private void land(long seed, int cx, int cz) { w.chunks.clear(); Terrain t = new Terrain(seed); for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) w.put(t.generate(cx + x, cz + z)); }

    /** Follows a line like the drawing would, and checks every slice on the way. Returns how many it passed. */
    private void shoot(Sight s, double ex, double ey, double ez, double dx, double dy, double dz) {
        int x = (int) Math.floor(ex), y = (int) Math.floor(ey), z = (int) Math.floor(ez), cx = x >> 4, cz = z >> 4, sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1;
        double tx = dx == 0 ? 1e18 : (x + (sx > 0 ? 1 : 0) - ex) / dx, ty = dy == 0 ? 1e18 : (y + (sy > 0 ? 1 : 0) - ey) / dy, tz = dz == 0 ? 1e18 : (z + (sz > 0 ? 1 : 0) - ez) / dz;
        while (true) {
            if (y < 0 || y >= Chunk.HEIGHT && sy > 0 || Math.abs((x >> 4) - cx) > R || Math.abs((z >> 4) - cz) > R) return;
            if (y < Chunk.HEIGHT) { if ((s.visible(x >> 4, z >> 4) >> y / Sight.TALL & 1) == 0) fail("hidden though in sight: " + x + " " + y + " " + z + " from " + ex + " " + ey + " " + ez + " towards " + dx + " " + dy + " " + dz); if (w.chunkAt(x, z) != null && closed(w, x, y, z)) return; }
            if (tx <= ty && tx <= tz) { x += sx; tx += Math.abs(1 / dx); } else if (ty <= tz) { y += sy; ty += Math.abs(1 / dy); } else { z += sz; tz += Math.abs(1 / dz); }
        }
    }
    private double shown; private int looks;
    private void lookFrom(Sight s, Random r, double x, double y, double z, int lines) {
        s.look(openings, R, x, y, z, 255, null); for (int i = 0; i < lines; i++) { double a = r.nextGaussian(), b = r.nextGaussian() * (i % 3 == 0 ? .3 : 1), c = r.nextGaussian(); if (i % 50 == 0) a = 0; if (i % 70 == 0) c = 0; if (a == 0 && b == 0 && c == 0) continue; shoot(s, x, y, z, a, b, c); }
        int n = 0; for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) n += Integer.bitCount(s.visible(((int) Math.floor(x) >> 4) + dx, ((int) Math.floor(z) >> 4) + dz) & (1 << Sight.SLICES) - 1); shown += n / (double) ((2 * R + 1) * (2 * R + 1) * Sight.SLICES); looks++;
    }
    private void fromEverywhere(Random r, int cx, int cz, int eyes, int lines) {
        Sight s = new Sight();
        for (int i = 0; i < eyes; i++) {
            double x = cx * 16 + r.nextDouble() * 16, z = cz * 16 + r.nextDouble() * 16, y; int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
            switch (i % 4) { case 0 -> { int g = 127; while (g > 0 && !w.get(bx, g, bz).solid()) g--; y = g + 2.62; } case 1 -> y = 60 + r.nextDouble() * 90; case 2 -> y = 128 + r.nextDouble() * 60; default -> { int g = 5 + r.nextInt(50); while (g < 127 && closed(w, bx, g, bz)) g++; y = g + r.nextDouble(); } }
            if (i % 9 == 0) x = bx; if (i % 11 == 0) y = Math.floor(y); if (i % 13 == 0) z = bz & ~15; lookFrom(s, r, x, y, z, lines);
        }
    }
    private void carve(double x, double y, double z, double r) { for (int i = (int) (x - r); i <= x + r; i++) for (int j = Math.max(1, (int) (y - r)); j <= Math.min(127, y + r); j++) for (int k = (int) (z - r); k <= z + r; k++) if ((i + .5 - x) * (i + .5 - x) + (j + .5 - y) * (j + .5 - y) + (k + .5 - z) * (k + .5 - z) < r * r) w.set(i, j, k, Block.AIR); }

    @Test void nothingInSightIsLeftOutInRealLand() {
        Random r = new Random(1); int[][] places = { { 0, 0 }, { 40, -20 }, { -60, 35 }, { 15, 18 }, { 120, 80 } };
        for (int p = 0; p < places.length; p++) { land(42 + p % 2, places[p][0], places[p][1]); refresh(); fromEverywhere(r, places[p][0], places[p][1], 60, 500); }
        assertTrue(shown / looks < .75, "leaves something out: " + shown / looks);
    }
    @Test void norAfterDiggingAndBlasting() {
        Random r = new Random(2); land(42, 0, 0);
        for (int round = 0; round < 6; round++) {
            for (int n = 0; n < 5; n++) { double x = r.nextInt(90) - 40, z = r.nextInt(90) - 40, y = 60;
                switch (n) { case 0 -> { for (int j = 2; j < 100; j++) w.set((int) x, j, (int) z, Block.AIR); } case 1 -> { double a = r.nextDouble() * 6.3; for (int i = 0; i < 45; i++) carve(x + Math.cos(a) * i, 58 - i, z + Math.sin(a) * i, 1.6); } case 2 -> carve(x, 48, z, 9); case 3 -> { for (int i = 0; i < 60; i++) for (int j = 0; j < 2; j++) w.set((int) x - 30 + i, 30 + j, (int) z, Block.AIR); } default -> { for (int i = 0; i < 25; i++) for (int k = 0; k < 25; k++) w.set((int) x + i - 12, 70, (int) z + k - 12, Block.STONE); } } }
            refresh(); fromEverywhere(r, 0, 0, 50, 500);
        }
    }
    @Test void onlyThePictureIsAskedForAndAllOfItIsThere() {
        Random r = new Random(6); land(42, 0, 0); refresh(); Sight s = new Sight();
        for (int i = 0; i < 160; i++) { double x = r.nextDouble() * 16, y = 40 + r.nextDouble() * 60, z = r.nextDouble() * 16; s.look(openings, R, x, y, z, 1 << i % 8, null); for (int k = 0; k < 200; k++) shoot(s, x, y, z, Math.abs(r.nextGaussian()) * ((i & 1) == 0 ? 1 : -1), Math.abs(r.nextGaussian()) * ((i & 2) == 0 ? 1 : -1), Math.abs(r.nextGaussian()) * ((i & 4) == 0 ? 1 : -1)); }
    }
    @Test void nothingInThePictureIsMissing() {
        Random r = new Random(8); land(42, 0, 0); for (int i = 0; i < 25; i++) carve(r.nextInt(80) - 40, 20 + r.nextInt(45), r.nextInt(80) - 40, 2 + r.nextInt(5)); refresh(); Sight s = new Sight();
        for (int i = 0; i < 700; i++) {
            var view = new org.joml.Matrix4f().perspective((float) Math.toRadians(70), 16 / 9f, .05f, 170).rotateX((float) Math.toRadians(r.nextInt(181) - 90)).rotateY((float) Math.toRadians(r.nextInt(360))); var back = new org.joml.Matrix4f(view).invert();
            double x = r.nextDouble() * 16, y = 12 + r.nextDouble() * 90, z = r.nextDouble() * 16; s.look(openings, R, x, y, z, Sight.leans(view), new org.joml.FrustumIntersection(view));
            for (int k = 0; k < 150; k++) { var d = back.transformProject(new org.joml.Vector3f(k < 4 ? (k & 1) * 2 - 1 : r.nextFloat() * 2 - 1, k < 4 ? k - (k & 1) - 1 : r.nextFloat() * 2 - 1, .9f)); shoot(s, x, y, z, d.x, d.y, d.z); }
        }
    }
    @Test void theWaysOfLeaningCoverThePicture() {
        Random r = new Random(7); int asked = 0;
        for (int i = 0; i < 4000; i++) {
            var view = new org.joml.Matrix4f().perspective((float) Math.toRadians(30 + r.nextInt(80)), .6f + r.nextFloat() * 2, .05f, 170).rotateZ((float) (r.nextDouble() * .04 - .02)).rotateX((float) Math.toRadians(r.nextInt(181) - 90)).rotateY((float) Math.toRadians(r.nextInt(8) == 0 ? r.nextInt(8) * 45 : r.nextInt(360))); int leans = Sight.leans(view); asked += Integer.bitCount(leans); var back = new org.joml.Matrix4f(view).invert();
            for (int k = 0; k < 40; k++) { var d = back.transformProject(new org.joml.Vector3f(r.nextFloat() * 2 - 1, r.nextFloat() * 2 - 1, .9f)); int way = (d.x < 0 ? 1 : 0) | (d.y < 0 ? 2 : 0) | (d.z < 0 ? 4 : 0); assertNotEquals(0, leans >> way & 1, "a corner of the picture is missing"); }
        }
        assertTrue(asked < 4000 * 5.5, "" + asked / 4000.0);
    }
    @Test void norInAMazeOfHoles() { // one cell in some is open, so lines slip through single gaps and along edges
        Random r = new Random(3);
        for (int round = 0; round < 6; round++) {
            w.chunks.clear(); double share = .3 + .1 * round; for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) { Chunk c = new Chunk(x, z); for (int i = 0; i < Chunk.VOLUME; i++) if (r.nextDouble() > share) c.blocks[i] = Block.STONE.id(); w.put(c); }
            if (round % 2 == 1) w.chunks.remove(Chunk.key(1, 0)); refresh(); fromEverywhere(r, 0, 0, 30, 800);
        }
    }
    @Test void aCaveIsHiddenUntilItIsOpened() {
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) { Chunk c = new Chunk(x, z); Arrays.fill(c.blocks, 0, 64 * 256, Block.STONE.id()); w.put(c); }
        for (int x = -60; x < 60; x++) for (int z = -60; z < 60; z++) for (int y = 20; y < 24; y++) w.set(x, y, z, Block.AIR); refresh(); Sight s = new Sight(); int cave = 1 << 20 / Sight.TALL;
        s.look(openings, R, .5, 65.6, .5, 255, null); for (int x = -3; x <= 3; x++) assertEquals(0, s.visible(x, 0) & cave); assertNotEquals(0, s.visible(0, 0) >> 63 / Sight.TALL & 1);
        s.look(openings, R, .5, 21.6, .5, 255, null); assertNotEquals(0, s.visible(3, 3) & cave, "from inside"); assertEquals(0, s.visible(0, 0) >> 63 / Sight.TALL & 1, "and the land above is hidden");
        for (int y = 24; y < 64; y++) w.set(3, y, 3, Block.AIR); refresh(); s.look(openings, R, 3.5, 66, 3.5, 255, null); assertNotEquals(0, s.visible(0, 0) & cave, "down the shaft"); assertEquals(0, s.visible(3, 3) & cave, "but not far into the cave"); s.look(openings, R, 40, 66, 40, 255, null); assertEquals(0, s.visible(0, 0) & cave, "nor from the side");
        s.on = false; s.look(openings, R, 40, 66, 40, 255, null); assertEquals(-1, s.visible(0, 0)); s.on = true; s.look(openings, R, .5, 65.6, .5, 255, null); assertEquals(0, s.visible(0, 0) & cave); s.look(openings, R, .5, 64.05, .5, 255, null); assertEquals(-1, s.visible(0, 0), "so close to the ground that the picture cuts it open"); s.look(openings, R, .5, 40.5, .5, 255, null); assertEquals(-1, s.visible(0, 0), "in doubt everything");
    }
    @Test void cloudHidesNothing() {
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) { Chunk c = new Chunk(x, z); Arrays.fill(c.blocks, 0, 64 * 256, Block.STONE.id()); w.put(c); }
        for (int y = 20; y < 64; y++) for (int x = 2; x < 6; x++) for (int z = 2; z < 6; z++) w.set(x, y, z, y > 40 && y < 63 ? Block.AIR : Block.CLOUD); int deep = 1 << 24 / Sight.TALL; Sight s = new Sight();
        refresh(); s.look(openings, R, 4, 66, 4, 255, null); assertNotEquals(0, s.visible(0, 0) & deep, "through a lid of cloud, down to the bottom"); lookFrom(s, new Random(9), 4, 66, 4, 3000);
        s.look(openings, R, 4.3, 30.4, 4.2, 255, null); assertNotEquals(-1, s.visible(0, 0), "in a cloud nothing is in doubt"); assertNotEquals(0, s.visible(0, 0) >> 66 / Sight.TALL & 1, "and up again"); lookFrom(s, new Random(10), 4.3, 30.4, 4.2, 3000);
        w.set(3, 50, 3, Block.STONE); for (int x = 2; x < 6; x++) for (int z = 2; z < 6; z++) for (int y = 48; y < 56; y++) w.set(x, y, z, Block.STONE); refresh(); s.look(openings, R, 4, 66, 4, 255, null); assertEquals(0, s.visible(0, 0) & deep, "stone still does");
    }
    @Test void whatReachesDownIsDrawnWithTheSliceBelow() {
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) { Chunk c = new Chunk(x, z); Arrays.fill(c.blocks, 0, 100 * 256, Block.STONE.id()); w.put(c); }
        for (int x = -20; x < 20; x++) for (int z = -20; z < 20; z++) for (int y = 56; y < 62; y++) w.set(x, y, z, Block.AIR); refresh(); Sight s = new Sight(); int above = 1 << 64 / Sight.TALL; s.look(openings, R, .5, 58.5, .5, 255, null); assertEquals(0, s.visible(0, 0) & above);
        long home = Chunk.key(0, 0); openings.put(home, Sight.openings(mask(w.chunk(0, 0)), top(w.chunk(0, 0)), above)); s.look(openings, R, .5, 58.5, .5, 255, null); assertNotEquals(0, s.visible(0, 0) & above); assertEquals(0, s.visible(1, 0) & above);
    }
    @Test void theSlicesOfAMeshHoldAllItsFacesAndFitItsOpenings() {
        land(7, 30, 30); int quads = 0; w.set(485, 103, 485, Block.SAND, Shapes.NATURAL | Shapes.slope(0, 0, 2, 0, 2)); w.set(485, 104, 485, Block.TALL_GRASS); boolean low = false;
        for (int cx = 29; cx <= 31; cx++) {
            byte[][] around = new byte[9][], biomes = new byte[9][]; int[][] shapes = new int[9][]; for (int i = 0; i < 9; i++) { Chunk c = w.chunk(cx + i % 3 - 1, 30 + i / 3 - 1); around[i] = c.blocks; biomes[i] = c.biomes; shapes[i] = c.packed(); }
            Mesher.Mesh m = Mesher.build(around, biomes, shapes); assertArrayEquals(mask(w.chunk(cx, 30)), m.openings().open()); assertEquals(top(w.chunk(cx, 30)), m.openings().top()); int at = 0;
            for (float[] v : new float[][] { m.solid(), m.water() }) { assertEquals(0, m.slices()[at]); assertEquals(v.length / Mesher.FLOATS / 4, m.slices()[at + Sight.SLICES]);
                for (int j = 0; j < Sight.SLICES; j++) for (int q = m.slices()[at + j]; q < m.slices()[at + j + 1]; q++, quads++) for (int k = 0; k < 4; k++) { float y = v[(q * 4 + k) * Mesher.FLOATS + 1]; boolean sunk = (m.openings().sunk() >> j & 1) != 0; low |= sunk && y < j * Sight.TALL - .3; assertTrue(y >= j * Sight.TALL - (sunk ? .51 : .031) && y <= (j + 1) * Sight.TALL + .01, "y " + y + " in slice " + j); float x = v[(q * 4 + k) * Mesher.FLOATS], z = v[(q * 4 + k) * Mesher.FLOATS + 2]; assertTrue(Math.min(x, z) > -.031 && Math.max(x, z) < 16.031, x + " " + z); } at = Sight.SLICES + 1; }
        }
        assertTrue(quads > 3000); assertTrue(low, "the grass on the slope stands in the slice below");
    }
}
