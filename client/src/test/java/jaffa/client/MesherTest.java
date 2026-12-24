package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import org.junit.jupiter.api.*;

class MesherTest {
    /** Volume inside a surface; only right if it is closed and every triangle faces outwards. */
    private static double volume(float[] v) {
        double sum = 0; int f = Mesher.FLOATS;
        for (int q = 0; q < v.length; q += 4 * f) for (int[] t : new int[][]{{0, 1, 2}, {2, 3, 0}}) {
            double[] p = new double[9]; for (int i = 0; i < 3; i++) for (int k = 0; k < 3; k++) p[i * 3 + k] = v[q + t[i] * f + k];
            sum += (p[0] * (p[4] * p[8] - p[5] * p[7]) - p[1] * (p[3] * p[8] - p[5] * p[6]) + p[2] * (p[3] * p[7] - p[4] * p[6])) / 6;
        }
        return sum;
    }
    private static double exact(int s) {
        if (Shapes.octants(s)) return Integer.bitCount(Shapes.mask(s)) / 8.0;
        if (Shapes.post(s)) return Math.pow(Shapes.width(s) / 16.0, 2);
        if (Shapes.base(s) == Shapes.UPRIGHT) return .5;
        int a = Shapes.corner(s, 0) + Shapes.corner(s, 3), b = Shapes.corner(s, 1) + Shapes.corner(s, 2); return (Shapes.fold(s) ? 2 * a + b : 2 * b + a) / 12.0;
    }
    @Test void everyShapeIsAClosedSurface() {
        for (int s = 1; s < 0x4000; s++) if (Shapes.legal(s) && !Shapes.fence(s)) {
            float[] v = Mesher.cube(Block.STONE, s); assertEquals(exact(s), volume(v), 1e-5, Integer.toHexString(s));
            for (int i = 0; i < v.length; i += Mesher.FLOATS) for (int k = 3; k < 5; k++) assertTrue(v[i + k] >= 0 && v[i + k] <= 1);
        }
    }
    /** Every way a branch can run through a cell, end or bend is closed: its volume does not depend on where it is measured from. */
    @Test void branchesAreClosed() {
        for (int arms = 1; arms < 64; arms++) if (Integer.bitCount(arms) <= 2) for (int code = 1; code < 7; code++) {
            float[] v = Mesher.cube(Block.LOG, Shapes.NATURAL | Shapes.POST | code << 6 | arms), far = v.clone(); for (int i = 0; i < far.length; i += Mesher.FLOATS) { far[i] += 3; far[i + 1] += 5; far[i + 2] -= 4; }
            assertTrue(volume(v) > .003, arms + " " + code + ": " + volume(v)); assertEquals(volume(v), volume(far), 2e-4, "arms " + arms + " size " + code);
        }
    }
    /** Crowns get their shape from light alone: as many faces as before, bright on top and dark at the foot. */
    @Test void crownsAreLightAboveAndDarkBelow() {
        Chunk c = new Chunk(0, 0); for (int y = 50; y < 55; y++) c.set(8, y, 8, Block.LEAVES); float[] v = build(c); int f = Mesher.FLOATS; float[] low = new float[5], high = new float[5];
        for (int q = 0; q < v.length; q += 4 * f) { float bottom = 99, top = 0, dark = 9, light = 0; for (int i = q; i < q + 4 * f; i += f) { bottom = Math.min(bottom, v[i + 1]); top = Math.max(top, v[i + 1]); dark = Math.min(dark, v[i + 7]); light = Math.max(light, v[i + 7]); }
            if (bottom < top && Float.floatToRawIntBits(v[q + 9]) >>> 24 == 0x32) { low[(int) bottom - 50] = dark; high[(int) bottom - 50] = light; } }
        for (int i = 1; i < 5; i++) assertTrue(i == 1 ? high[1] == high[0] : high[i] > high[i - 1], "layer " + i); for (int i = 0; i < 5; i++) assertTrue(low[i] > .4 && low[i] < high[i] && high[i] < 1);
        c.set(8, 54, 8, Block.AIR); float[] cut = build(c); float most = 0; for (int i = 0; i < cut.length; i += f) most = Math.max(most, cut[i + 7]); assertEquals(1.2f, most, 1e-5, "the new top is light");
    }
    /** Corners of water that touch land, as "x z", by the note given. */
    private static Set<String> shore(Chunk c, int note) {
        byte[][] b = new byte[9][Chunk.VOLUME]; b[4] = c.blocks; int[][] s = new int[9][0]; s[4] = c.packed(); float[] v = Mesher.build(b, new byte[9][256], s).water(); Set<String> out = new TreeSet<>();
        for (int i = 0; i < v.length; i += Mesher.FLOATS) if (Float.floatToRawIntBits(v[i + 9]) >>> 24 == 0x30 + note) out.add((int) v[i] + " " + (int) v[i + 2]); return out;
    }
    @Test void surfRunsAlongTheLandAndFollowsIt() {
        Chunk c = new Chunk(0, 0); for (int x = 2; x < 12; x++) for (int z = 2; z < 12; z++) c.set(x, 50, z, Block.WATER); assertTrue(shore(c, Mesher.SHORE).isEmpty(), "open water");
        c.set(6, 50, 6, Block.SAND); assertEquals(Set.of("6 6", "6 7", "7 6", "7 7"), shore(c, Mesher.SHORE)); c.set(6, 50, 6, Block.WATER); assertTrue(shore(c, Mesher.SHORE).isEmpty(), "dug away");
        c = new Chunk(0, 0); for (int x = 4; x < 7; x++) for (int z = 4; z < 7; z++) c.set(x, 50, z, x == 5 && z == 5 ? Block.WATER : Block.SAND); assertTrue(shore(c, Mesher.SHORE).isEmpty()); assertEquals(4, shore(c, Mesher.NARROW).size(), "a hole of one block is not all foam");
    }
    @Test void theFistIsClosedAndSmall() {
        float[] v = Models.build(Models.Part.ARM); assertTrue(volume(v) > 0); assertTrue(v.length / Mesher.FLOATS / 4 <= 60);
        for (int i = 0; i < v.length; i += Mesher.FLOATS) { assertTrue(v[i + 2] > -.25 && v[i + 2] < 1, "along the arm " + v[i + 2]); assertTrue(Math.hypot(v[i], v[i + 1]) < .35); for (int k = 3; k < 5; k++) assertTrue(v[i + k] >= 0 && v[i + k] <= 1); }
    }
    private static float[] build(Chunk c) { byte[][] b = new byte[9][Chunk.VOLUME]; b[4] = c.blocks; int[][] s = new int[9][0]; s[4] = c.packed(); return Mesher.build(b, new byte[9][256], s).solid(); }
    @Test void twoHalvesHideTheFacesBetweenThem() {
        Chunk c = new Chunk(0, 0); c.set(8, 50, 8, Block.STONE, 0x0F); c.set(9, 50, 8, Block.STONE, 0x0F); assertEquals(10, build(c).length / Mesher.FLOATS / 4, "one long slab, no walls inside");
        c = new Chunk(0, 0); c.set(8, 50, 8, Block.STONE, 0xF0); c.set(8, 51, 8, Block.STONE); assertEquals(10, build(c).length / Mesher.FLOATS / 4);
    }
    @Test void postEndsShowUnlessTheNextOneCoversThem() {
        int lying = Shapes.pillar(0, 8);
        for (int[] c : new int[][]{{Shapes.pillar(1, 8), 1, 12}, {Shapes.pillar(0, 8), 0, 10}, {Shapes.pillar(0, 6), 1, 11}, {Shapes.pillar(2, 14), 1, 12}, {Shapes.POST | Shapes.FENCE, 1, 0}}) {
            Chunk k = new Chunk(0, 0); k.set(8, 50, 8, Block.STONE, lying); k.set(9, 50, 8, Block.STONE, c[0]); float[] v = build(k); boolean end = false; int f = Mesher.FLOATS;
            for (int q = 0; q < v.length; q += 4 * f) { boolean flat = true; float most = 0; for (int i = 0; i < 4; i++) { flat &= v[q + i * f] == 9; most = Math.max(most, v[q + i * f + 1]); } end |= flat && most == 50.75f; } assertEquals(c[1] == 1, end, Integer.toHexString(c[0]));
        }
    }
    /** Stone reaches over two by two blocks: neighbours show different quarters, and every second one the same, whether whole or cut. */
    @Test void widePicturesGoOnFromBlockToBlock() {
        assertTrue(Textures.layers() <= 230, "OpenGL 3.3 promises 256 layers, and other branches need some: " + Textures.layers());
        int first = Textures.layer(Block.STONE, 0);
        for (int face = 0; face < 6; face++) {
            int[] right = face < 4 ? new int[]{1, 0, 0} : new int[]{0, 0, 1}, up = face < 2 ? new int[]{0, 0, 1} : new int[]{0, 1, 0};
            for (int k = 0; k < 16; k++) { int r = k & 3, u = k >> 2; assertEquals(first + (r & 1) + 2 * (u & 1), Textures.field(first, face, 16 + r * right[0] + u * up[0], 50 + u * up[1], 16 + r * right[2] + u * up[2])); }
        }
        assertEquals(Textures.GRASS_FRINGE, Textures.field(Textures.GRASS_FRINGE, 2, 17, 51, 17));
        for (int shape : new int[]{0, 0x0F}) for (int x = 8; x < 10; x++) { Chunk c = new Chunk(0, 0); c.set(x, 50, 8, Block.STONE, shape); float[] v = build(c); Set<Integer> seen = new TreeSet<>(); for (int i = 0; i < v.length; i += Mesher.FLOATS) seen.add((int) v[i + 5] - first); assertEquals(x == 8 ? Set.of(0) : Set.of(0, 1), seen); }
    }
    @Test void smallerPicturesKeepTheirMean() {
        int[] px = new int[1024]; for (int i = 0; i < px.length; i++) px[i] = (i / 32 + i) % 2 == 0 ? 0xFF204060 : 0xFF604020; int[][] all = Textures.smaller(px);
        assertEquals(5, all.length); for (int l = 1; l < 5; l++) { assertEquals(1024 >> 2 * l, all[l].length); for (int c : all[l]) assertEquals(0xFF404040, c); }
    }
    /** Greatest daylight on the floor of the room. */
    private static float light(float[] v) { float most = 0; int seen = 0; for (int i = 0; i < v.length; i += Mesher.FLOATS) if (v[i] > 5 && v[i] < 10 && v[i + 2] > 5 && v[i + 2] < 10 && v[i + 1] == 50) { seen++; most = Math.max(most, v[i + 6]); } assertTrue(seen > 50); return most; }
    @Test void aRoomOfSlabsAndSlopesIsDark() {
        for (int roof : new int[]{0x0F, 0, Shapes.slope(0, 0, 2, 0, 2)}) {
            Chunk c = new Chunk(0, 0);
            for (int x = 4; x <= 11; x++) for (int z = 4; z <= 11; z++) { c.set(x, 49, z, Block.STONE); c.set(x, 53, z, Block.PLANKS, roof); }
            for (int i = 4; i <= 11; i++) for (int y = 50; y < 53; y++) { c.set(i, y, 4, Block.PLANKS, i == 4 || i == 11 ? 0 : 0x33); c.set(i, y, 11, Block.PLANKS, i == 4 || i == 11 ? 0 : 0xCC); c.set(4, y, i, Block.PLANKS, i == 4 || i == 11 ? 0 : 0x55); c.set(11, y, i, Block.PLANKS, i == 4 || i == 11 ? 0 : 0xAA); }
            // Upper slabs leave a slit above the walls.
            if (roof == 0x0F) { for (int x = 4; x <= 11; x++) for (int z = 4; z <= 11; z++) c.set(x, 53, z, Block.PLANKS, 0xF0); assertTrue(light(build(c)) > .3); for (int x = 4; x <= 11; x++) for (int z = 4; z <= 11; z++) c.set(x, 53, z, Block.PLANKS, roof); }
            assertEquals(0, light(build(c)), 1e-6, "roof " + Integer.toHexString(roof)); c.set(7, 53, 7, Block.PLANKS, 0x33); assertTrue(light(build(c)) > .5, "a gap lets light in");
        }
    }

    @Test void fittingsStayInTheirCellAndFireGetsOutAtTheFront() {
        for (Block b : Block.values()) for (int s = 0x3000; s < 0x4000; s++) if (Fittings.legal(b, s) && b != Block.FURNACE) {
            var quads = FittingModel.of(b, s); assertTrue(quads.size() >= 2, b + " is not drawn");
            for (var q : quads) for (int i = 0; i < 20; i++) assertTrue(q.p()[i] >= -.07 && q.p()[i] <= 1.07, b + " " + Integer.toHexString(s) + " sticks out: " + q.p()[i]);
        }
        // A closed-in furnace lights the cell before it and not the one behind.
        for (int lit : new int[]{0, Fittings.LIT}) {
            Chunk c = new Chunk(0, 0); for (int x = 2; x < 13; x++) for (int y = 2; y < 9; y++) for (int z = 2; z < 13; z++) c.set(x, y, z, x > 4 && x < 10 && y == 5 && z > 4 && z < 10 ? Block.AIR : Block.STONE);
            c.set(7, 5, 7, Block.FURNACE, Fittings.of(Block.FURNACE, 4) | lit); float[] v = build(c); float before = 0;
            for (int i = 0; i < v.length; i += Mesher.FLOATS) if (v[i + 2] > 8.5 && v[i + 2] < 9.5 && v[i + 1] > 4.5 && v[i + 1] < 6.5) before = Math.max(before, v[i + 8]);
            assertEquals(lit != 0, before > .5f, "glow in front " + before);
        }
        Chunk one = new Chunk(0, 0), two = new Chunk(0, 0); one.set(5, 60, 5, Block.GLASS); two.set(5, 60, 5, Block.GLASS); two.set(6, 60, 5, Block.GLASS);
        assertEquals(build(one).length / 6 * 10, build(two).length, "no panes between two blocks of glass");
    }

    @Test void everythingThatCanBeHeldHasAPictureOrIsABlock() {
        for (int item : Items.all()) { int p = Textures.picture(item); Block b = Items.block(item); assertEquals(b == Block.AIR || b.shape == Block.Shape.FITTING, p >= 0, Items.name(item)); if (p >= 0) assertTrue(Models.thick(p).length > Models.card(p).length, Items.name(item) + " cannot be held"); }
        assertEquals(-1, Textures.picture(0)); assertEquals(-1, Textures.picture(Items.pieces(Block.STONE)));
    }
    @Test void everyCellRemembersItsLight() {
        Chunk c = new Chunk(0, 0); for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 30; y++) if (x < 2 || x > 13 || z < 2 || z > 13 || y < 5 || y > 9) c.set(x, y, z, Block.STONE); c.set(4, 5, 4, Block.TORCH, Fittings.of(Block.TORCH, 0));
        byte[][] b = new byte[9][Chunk.VOLUME]; b[4] = c.blocks; int[][] s = new int[9][0]; s[4] = c.packed(); byte[] l = Mesher.build(b, new byte[9][256], s).light();
        assertEquals(15 << 4, l[Chunk.index(4, 31, 4)] & 255, "open sky"); assertEquals(14, l[Chunk.index(4, 5, 4)] & 255); assertEquals(13, l[Chunk.index(5, 5, 4)] & 255); assertEquals(14 - 8, l[Chunk.index(8, 5, 8)] & 255); assertEquals(0, l[Chunk.index(4, 15, 4)] & 255, "in the rock");
    }
}
