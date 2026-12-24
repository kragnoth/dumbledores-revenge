package jaffa.client;

import static org.lwjgl.opengl.GL33C.*;
import jaffa.core.*;
import java.nio.ByteBuffer;
import java.util.*;
import org.lwjgl.system.MemoryUtil;

/** Concept pictures only: a new mood and a few buildings that exist in the client alone. */
final class Trial {
    static final boolean MOOD = System.getenv("JAFFA_MOOD") != null, BARE = System.getenv("JAFFA_BARE") != null;
    static final String SCENE = System.getenv("JAFFA_SCENE");
    static final List<double[]> chimneys = new ArrayList<>();
    static ClientWorld cw; static int tex; static double texX, texZ;

    static int ground(int x, int z) { for (int y = Chunk.HEIGHT - 1; y > 0; y--) { Block b = cw.world.get(x, y, z); if (b.solid() && !b.leafy() && !b.name().endsWith("LOG") && cw.world.shape(x, y, z) == 0) return y; } return 0; }
    static void put(int x, int y, int z, Block b) { cw.set(x, y, z, b); }
    static void put(int x, int y, int z, Block b, int s) { cw.set(x, y, z, Block.AIR); cw.set(x, y, z, b, s); }
    static void box(int x0, int y0, int z0, int x1, int y1, int z1, Block b) { for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) put(x, y, z, b); }
    static void lamp(int x, int y, int z, int side) { put(x, y, z, Block.LANTERN, Fittings.of(Block.LANTERN, side)); }
    static void machine(int x, int y, int z, Block b, int axis, float speed) { put(x, y, z, b); cw.place(x, y, z, new ClientWorld.Machine(b, axis, speed, 0)); }

    static void build(ClientWorld w) {
        cw = w; if (SCENE == null) return; String[] a = SCENE.split(","); int x = Integer.parseInt(a[1]), z = Integer.parseInt(a[2]);
        if (a[0].equals("hall")) hall(x, z); else ship(x, z);
    }
    static void hall(int X, int Z) {
        int g = ground(X + 8, Z + 5); System.out.println("ground " + g); int top = Math.min(Chunk.HEIGHT - 1, g + 34); Block post = Block.GREATWOOD_LOG, wall = Block.PLANKS, base = Block.COBBLESTONE;
        box(X - 7, g + 1, Z - 5, X + 24, top, Z + 26, Block.AIR); for (int z = Z - 5; z <= Z + 26; z++) for (int x = X - 7; x <= X + 24; x++) { put(x, g, z, Block.GRASS); put(x, g - 1, z, Block.DIRT); put(x, g - 2, z, Block.DIRT); put(x, g - 3, z, Block.DIRT); }
        box(X - 6, g - 1, Z - 5, X - 1, g, Z + 26, Block.WATER); box(X - 1, g, Z - 1, X - 1, g + 1, Z + 11, base);
        box(X, g, Z, X + 16, g, Z + 10, base); box(X, g, Z + 11, X + 16, g, Z + 14, Block.GRAVEL);
        for (int x = X; x <= X + 16; x++) for (int y = g + 1; y <= g + 6; y++) for (int z : new int[]{Z, Z + 10}) {
            boolean p = (x - X) % 4 == 0; if (z == Z + 10 && !p && y < g + 6 && x > X + 4 && x < X + 12) continue; put(x, y, z, p ? post : y == g + 1 ? base : y >= g + 3 && y <= g + 4 ? Block.GLASS : wall); }
        for (int z = Z; z <= Z + 10; z++) for (int y = g + 1; y <= g + 6; y++) for (int x : new int[]{X, X + 16}) { boolean p = (z - Z) % 5 == 0; put(x, y, z, p ? post : y == g + 1 ? base : y >= g + 3 && y <= g + 4 ? Block.GLASS : wall); }
        for (int i = 0; i <= 6; i++) { box(X - 1, g + 7 + i, Z - 1 + i, X + 17, g + 7 + i, Z - 1 + i, Block.ROOF_TILE); box(X - 1, g + 7 + i, Z + 11 - i, X + 17, g + 7 + i, Z + 11 - i, Block.ROOF_TILE); if (i < 6) for (int x : new int[]{X, X + 16}) box(x, g + 7 + i, Z + i, x, g + 7 + i, Z + 10 - i, wall); }
        for (int[] c : new int[][]{{X + 3, Z + 3, 20}, {X + 12, Z + 3, 24}}) { box(c[0], g + 6, c[1], c[0] + 1, g + c[2], c[1] + 1, Block.BASALT); for (int y = g + 14; y < g + c[2]; y += 4) box(c[0], y, c[1], c[0] + 1, y, c[1] + 1, Block.OBSIDIAN); put(c[0], g + c[2], c[1], Block.AIR); put(c[0] + 1, g + c[2], c[1] + 1, Block.AIR); chimneys.add(new double[]{c[0] + 1, g + c[2] + .3, c[1] + 1}); }
        for (int x : new int[]{X + 5, X + 7, X + 9}) { put(x, g + 1, Z + 1, Block.FURNACE, Fittings.of(Block.FURNACE, 4) | Fittings.LIT); put(x, g + 2, Z + 1, base); put(x + 1, g + 1, Z + 1, base); put(x + 1, g + 2, Z + 1, base); }
        for (int x = X - 3; x <= X + 11; x++) machine(x, g + 3, Z + 6, Block.SHAFT, 0, 16); machine(X - 3, g + 3, Z + 6, Block.WATER_WHEEL, 0, 16); machine(X + 6, g + 3, Z + 6, Block.LARGE_COG, 0, 16); machine(X + 10, g + 3, Z + 6, Block.LARGE_COG, 0, 16); machine(X + 8, g + 3, Z + 6, Block.GEARBOX, 0, 16); machine(X + 8, g + 2, Z + 6, Block.CRUSHING_WHEEL, 0, 16);
        for (int x : new int[]{X + 5, X + 11}) lamp(x, g + 5, Z + 9, 1); for (int x : new int[]{X + 2, X + 14}) lamp(x, g + 4, Z + 5, 0);
        for (int[] p : new int[][]{{X + 3, Z + 15}, {X + 14, Z + 15}}) { box(p[0], g + 1, p[1], p[0], g + 3, p[1], post); lamp(p[0], g + 4, p[1], 0); }
        box(X + 14, g + 1, Z + 12, X + 15, g + 1, Z + 13, Block.LOG); put(X + 14, g + 2, Z + 12, Block.LOG); put(X + 2, g + 1, Z + 12, Block.CHEST);
    }
    static void ship(int X, int Z) {
        int sea = 62; while (!cw.world.get(X, sea, Z).liquid() && sea > 40) sea--; while (cw.world.get(X, sea + 1, Z).liquid()) sea++; System.out.println("sea " + sea); Random r = new Random(4);
        // Floes: patches round scattered points, with dark lanes between them, and firm ice round the hull.
        List<double[]> seeds = new ArrayList<>(); for (int i = 0; i < 420; i++) seeds.add(new double[]{X - 70 + r.nextDouble() * 150, Z - 70 + r.nextDouble() * 150});
        for (int z = Z - 70; z < Z + 80; z++) for (int x = X - 70; x < X + 80; x++) {
            if (!cw.world.get(x, sea, z).liquid()) continue; double a = 1e9, b = 1e9; for (double[] s : seeds) { double d = Math.hypot(s[0] - x, s[1] - z); if (d < a) { b = a; a = d; } else if (d < b) b = d; }
            double near = Math.hypot((x - X) / 30.0, (z - Z) / 13.0), shore = 0; for (int d = 1; d < 9; d++) if (cw.world.get(x, sea, z - d).solid() && !cw.world.get(x, sea, z - d).equals(Block.SNOW)) shore = 1;
            if (near < 1 || b - a > (near < 1.7 ? .5 : 1.7) + shore * -1) { put(x, sea, z, Block.SNOW); if (near < 1.25 && near > .72 && r.nextInt(9) == 0) { put(x, sea + 1, z, Block.SNOW); if (r.nextInt(3) == 0) put(x, sea + 2, z, Block.MARBLE); } }
        }
        int L = 21, deck = sea + 6; Block hull = Block.GREATWOOD_LOG, iron = Block.OBSIDIAN;
        for (int i = -L; i <= L; i++) { double t = i / (double) L, w = t > 0 ? 5.6 * Math.sqrt(Math.max(0, 1 - t * t * t)) : 5.6 - 1.6 * t * t; int rise = (int) Math.round(t > .2 ? (t - .2) * 3.2 : t < -.3 ? (-t - .3) * 5 : 0);
            for (int y = sea - 2; y <= deck + rise + 1; y++) { double k = Math.min(1, .45 + (y - sea + 3) / 9.0), half = w * k; int h = (int) Math.round(half); if (h < 1 && y < deck) h = 1;
                for (int s = -h; s <= h; s++) { boolean side = Math.abs(s) == h, floor = y == deck + rise; if (y > deck + rise && !side) continue;
                    put(X + i, y, Z + s, side || i == -L || i == L ? y == sea + 1 || y == sea + 2 || Math.abs(i) % 7 == 0 && y < deck ? iron : y == deck + rise + 1 ? Block.PLANKS : y == deck - 1 ? Block.PLANKS : Block.REDWOOD_LOG : floor ? Block.PLANKS : y < deck ? Block.AIR : Block.AIR); } } }
        for (int i = 0; i < 9; i++) put(X + L + 1 + i, deck + 4 + i / 3, Z, Block.LOG, Shapes.pillar(0, 8)); // bowsprit
        for (int[] m : new int[][]{{-12, 20}, {1, 27}, {12, 22}}) { for (int y = deck + 1; y <= deck + m[1]; y++) put(X + m[0], y, Z, Block.LOG, Shapes.pillar(1, y < deck + 12 ? 10 : 6));
            for (int k = 0; k < 3; k++) { int y = deck + 9 + k * 6, span = 7 - k * 2; if (y >= deck + m[1]) continue; for (int s = -span; s <= span; s++) if (s != 0) { put(X + m[0], y, Z + s, Block.LOG, Shapes.pillar(2, 6)); if (Math.abs(s) < span) put(X + m[0], y + 1, Z + s, Block.MARBLE, 0x0F); } }
            for (int s = -1; s <= 1; s += 2) for (int k = 1; k < 11; k++) if (k % 1 == 0) put(X + m[0] - 1, deck + k, Z + s * (5 - k / 3), Block.LADDER, Fittings.of(Block.LADDER, s > 0 ? 5 : 4)); }
        box(X - 7, deck + 1, Z - 1, X - 6, deck + 9, Z, Block.OBSIDIAN); put(X - 7, deck + 9, Z - 1, Block.AIR); chimneys.add(new double[]{X - 6, deck + 10, Z}); // steam funnel
        box(X - 19, deck + 4, Z - 3, X - 14, deck + 6, Z + 3, Block.PLANKS); box(X - 18, deck + 5, Z - 2, X - 15, deck + 5, Z + 2, Block.AIR); for (int k = -2; k <= 2; k += 2) { put(X - 14, deck + 5, Z + k, Block.GLASS); } for (int k = -18; k <= -15; k += 2) { put(X + k, deck + 5, Z + 3, Block.GLASS); put(X + k, deck + 5, Z - 3, Block.GLASS); } lamp(X - 17, deck + 5, Z, 0); lamp(X - 15, deck + 5, Z, 0); box(X - 20, deck + 7, Z - 3, X - 14, deck + 7, Z + 3, Block.SNOW);
        lamp(X + 5, deck + 1, Z + 3, 0); lamp(X - 10, deck + 1, Z + 4, 0); lamp(X + 14, deck + 3, Z, 0); lamp(X + L - 1, deck + 5, Z, 0);
        for (int[] c : new int[][]{{X + 8, Z + 11}, {X - 9, Z + 12}}) { put(c[0], sea + 1, c[1], Block.CHEST); box(c[0] + 1, sea + 1, c[1], c[0] + 1, sea + 2, c[1], Block.LOG); lamp(c[0] + 1, sea + 3, c[1], 0); }
    }

    /** For every column round the camera: top and underside of what is highest, and the ground below it. */
    static void heights(double ex, double ez) {
        int n = 256, x0 = (int) Math.floor(ex) - n / 2, z0 = (int) Math.floor(ez) - n / 2; texX = x0; texZ = z0; ByteBuffer b = MemoryUtil.memAlloc(n * n * 4);
        for (int z = 0; z < n; z++) for (int x = 0; x < n; x++) {
            int y = Chunk.HEIGHT - 1; Chunk c = cw.world.chunkAt(x0 + x, z0 + z); if (c == null) { b.putInt(0); continue; }
            while (y > 0 && !cw.world.get(x0 + x, y, z0 + z).solid()) y--; int top = y + 1; while (y > 0 && cw.world.get(x0 + x, y, z0 + z).solid()) y--; int under = y + 1; while (y > 0 && !cw.world.get(x0 + x, y, z0 + z).solid()) y--;
            b.put((byte) top).put((byte) under).put((byte) (y + 1)).put((byte) 0);
        }
        b.flip(); if (tex == 0) tex = glGenTextures(); glActiveTexture(GL_TEXTURE1); glBindTexture(GL_TEXTURE_2D, tex); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, n, n, 0, GL_RGBA, GL_UNSIGNED_BYTE, b);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST); glActiveTexture(GL_TEXTURE0); MemoryUtil.memFree(b);
    }
}
