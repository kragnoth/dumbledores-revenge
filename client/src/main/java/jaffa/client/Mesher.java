package jaffa.client;

import jaffa.core.*;
import java.util.Arrays;

/** Builds the triangles for one chunk. Has no OpenGL in it, so it runs on worker threads. */
final class Mesher {
    /** x y z, u v layer, sky shade glow, tint (four bytes in one float) */
    static final int FLOATS = 10;
    private static final int W = 48, H = Chunk.HEIGHT, LAYER = W * W;
    private static final int[][] N = {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}};
    private static final float[] SHADE = {1, .5f, .8f, .8f, .64f, .64f}, AO = {.5f, .7f, .85f, 1};
    private static final boolean[] OPAQUE = new boolean[256], CLEAR = new boolean[256];
    static { for (Block b : Block.values()) { OPAQUE[b.ordinal()] = b.opaque(); CLEAR[b.ordinal()] = b.replaceable() && !b.liquid() || b.machine(); } }
    private static final ThreadLocal<Mesher> LOCAL = ThreadLocal.withInitial(Mesher::new);

    record Mesh(float[] solid, float[] water, java.util.Map<Integer, float[]> lit) {}
    /** Sky light and glow at each machine, by block index. */
    private java.util.Map<Integer, float[]> lights;

    private final byte[] blocks = new byte[LAYER * H], sky = new byte[LAYER * H], glow = new byte[LAYER * H];
    /** Which of the two lights is spreading now. */
    private byte[] light;
    private final int[][] tints = new int[4][256];
    private int[] queue = new int[1 << 16];
    private float[] solid = new float[1 << 16], water = new float[1 << 12];
    private int solidN, waterN;

    /** @param around the 3x3 block arrays centred on the chunk, row by row (z first) */
    static Mesh build(byte[][] around, byte[][] biomes) { return LOCAL.get().run(around, biomes); }

    private Mesh run(byte[][] around, byte[][] biomes) {
        for (int c = 0; c < 9; c++) for (int y = 0; y < H; y++) for (int z = 0; z < 16; z++)
            System.arraycopy(around[c], y << 8 | z << 4, blocks, y * LAYER + (c / 3 * 16 + z) * W + c % 3 * 16, 16);
        daylight(); blocklight(); mixTints(biomes);
        solidN = waterN = 0; lights = new java.util.HashMap<>();
        for (int y = 0; y < H; y++) for (int z = 16; z < 32; z++) for (int x = 16; x < 32; x++) {
            Block b = Block.of(blocks[y * LAYER + z * W + x]);
            switch (b.shape) {
                case CUBE, LIQUID -> { if (b != Block.AIR) for (int f = 0; f < 6; f++) {
                    Block next = at(x + N[f][0], y + N[f][1], z + N[f][2]);
                    if (next.opaque() || b.liquid() && next.fluid() == b.fluid() || b.fluid() == Block.WATER && next.liquid()) continue;
                    face(b, f, x, y, z, Textures.layer(b, f == 0 ? 0 : f == 1 ? 2 : 1), b == Block.GRASS && f != 0 ? NO_TINT : tint(b, x, z));
                    if (b == Block.GRASS && f > 1) face(b, f, x, y, z, Textures.GRASS_FRINGE, tint(b, x, z));
                } }
                case CROSS -> cross(b, x, y, z);
                case PAD -> { float t = y + .03f; card(b, x, y, z, 0, t, 1, 1, t, 1, 1, t, 0, 0, t, 0); }
                case VINE -> vine(b, x, y, z);
                case MACHINE -> lights.put(Chunk.index(x & 15, y, z & 15), new float[]{sky(x, y, z) / 15f, glow(x, y, z) / 15f});
            }
        }
        return new Mesh(Arrays.copyOf(solid, solidN), Arrays.copyOf(water, waterN), lights);
    }

    private Block at(int x, int y, int z) { return y < 0 ? Block.BEDROCK : y >= H ? Block.AIR : Block.of(blocks[y * LAYER + z * W + x]); }

    /** Plain white: half of the range, because the shader doubles it. The top byte keeps the bits a valid float. */
    static final float NO_TINT = pack(0x7F, 0x7F, 0x7F);
    private static float pack(int r, int g, int b) { return Float.intBitsToFloat(0x3F << 24 | b << 16 | g << 8 | r); }
    private float tint(Block b, int x, int z) { return b.tint == Block.Tint.NONE ? NO_TINT : Float.intBitsToFloat(tints[b.tint.ordinal()][(z & 15) << 4 | x & 15]); }

    /** Biome colours averaged over the 7x7 columns around, relative to the plains colours that the textures are drawn in. */
    private void mixTints(byte[][] biomes) {
        for (int z = 16; z < 32; z++) for (int x = 16; x < 32; x++) for (int k = 1; k < 4; k++) {
            int r = 0, g = 0, b = 0, base = colour(Biome.PLAINS, k);
            for (int dz = -3; dz <= 3; dz++) for (int dx = -3; dx <= 3; dx++) {
                int px = x + dx, pz = z + dz, c = colour(Biome.of(biomes[pz / 16 * 3 + px / 16][(pz & 15) << 4 | px & 15]), k); r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255;
            }
            tints[k][(z & 15) << 4 | x & 15] = Float.floatToRawIntBits(pack(Math.min(255, r * 127 / 49 / (base >> 16 & 255)), Math.min(255, g * 127 / 49 / (base >> 8 & 255)), Math.min(255, b * 127 / 49 / (base & 255))));
        }
    }
    private static int colour(Biome b, int kind) { return kind == 1 ? b.grass : kind == 2 ? b.leaves : b.water; }

    /** Daylight falls straight down for free and loses one level per block in every other direction (more in leaves and water). */
    private void daylight() {
        light = sky; Arrays.fill(light, (byte) 0);
        int tail = 0;
        for (int i = 0; i < LAYER; i++) {
            int open = 99;
            for (int y = H - 1; y >= 0; y--) {
                if (CLEAR[blocks[y * LAYER + i]]) { if (++open > 12) light[y * LAYER + i] = 15; }
                else if (y > 88) open = 0; // things floating this high only shade the air just below them
                else break;
            }
        }
        for (int i = 0; i < light.length; i++) if (light[i] == 15) {
            int x = i % W, z = i / W % W;
            if (i >= LAYER && dark(i - LAYER) || x > 0 && dark(i - 1) || x < W - 1 && dark(i + 1) || z > 0 && dark(i - W) || z < W - 1 && dark(i + W)) tail = push(i, tail);
        }
        spread(tail);
    }
    private void blocklight() {
        light = glow; Arrays.fill(light, (byte) 0);
        int tail = 0;
        for (int i = 0; i < light.length; i++) { int v = Block.of(blocks[i]).light; if (v > 0) { light[i] = (byte) v; tail = push(i, tail); } }
        spread(tail);
    }
    private void spread(int tail) {
        int head = 0;
        while (head < tail) {
            int i = queue[head++], x = i % W, z = i / W % W;
            if (i >= LAYER) tail = flow(i, i - LAYER, tail);
            if (i < light.length - LAYER) tail = flow(i, i + LAYER, tail);
            if (x > 0) tail = flow(i, i - 1, tail);
            if (x < W - 1) tail = flow(i, i + 1, tail);
            if (z > 0) tail = flow(i, i - W, tail);
            if (z < W - 1) tail = flow(i, i + W, tail);
        }
    }
    private boolean dark(int i) { return light[i] < 14 && !OPAQUE[blocks[i]]; }
    private int flow(int from, int to, int tail) {
        if (OPAQUE[blocks[to]]) return tail;
        int v = light[from] - (CLEAR[blocks[to]] ? 1 : 2);
        if (v <= light[to]) return tail;
        light[to] = (byte) v;
        return push(to, tail);
    }
    private int push(int i, int tail) { if (tail == queue.length) queue = Arrays.copyOf(queue, tail * 2); queue[tail] = i; return tail + 1; }

    private final float[] lit = new float[4], warm = new float[4], shade = new float[4];

    private void face(Block b, int f, int x, int y, int z, int layer, float tint) {
        int nx = N[f][0], ny = N[f][1], nz = N[f][2];
        // U is "up" on the texture as seen from outside, R is "right".
        int ux = 0, uy = ny == 0 ? 1 : 0, uz = -ny, rx = uy * nz - uz * ny, ry = uz * nx - ux * nz, rz = ux * ny - uy * nx;
        for (int c = 0; c < 4; c++) {
            int r = c == 1 || c == 2 ? 1 : -1, u = c >= 2 ? 1 : -1;
            int ox = x + nx, oy = y + ny, oz = z + nz;
            boolean s1 = at(ox + r * rx, oy + r * ry, oz + r * rz).opaque(), s2 = at(ox + u * ux, oy + u * uy, oz + u * uz).opaque();
            boolean s3 = at(ox + r * rx + u * ux, oy + r * ry + u * uy, oz + r * rz + u * uz).opaque();
            shade[c] = SHADE[f] * AO[s1 && s2 ? 0 : 3 - (s1 ? 1 : 0) - (s2 ? 1 : 0) - (s3 ? 1 : 0)];
            int sum = sky(ox, oy, oz), hot = glow(ox, oy, oz), n = 1;
            if (!s1) { sum += sky(ox + r * rx, oy + r * ry, oz + r * rz); hot += glow(ox + r * rx, oy + r * ry, oz + r * rz); n++; }
            if (!s2) { sum += sky(ox + u * ux, oy + u * uy, oz + u * uz); hot += glow(ox + u * ux, oy + u * uy, oz + u * uz); n++; }
            if (!s3 && !(s1 && s2)) { sum += sky(ox + r * rx + u * ux, oy + r * ry + u * uy, oz + r * rz + u * uz); hot += glow(ox + r * rx + u * ux, oy + r * ry + u * uy, oz + r * rz + u * uz); n++; }
            lit[c] = sum / (15f * n); warm[c] = Math.max(b.light, hot / (float) n) / 15f;
            if (b.light > 0) shade[c] = 1;
        }
        // Split the square along its brighter diagonal, or corners shade unevenly.
        int start = shade[0] + shade[2] < shade[1] + shade[3] ? 1 : 0;
        boolean w = b.fluid() == Block.WATER;
        // Sides of running liquid slide downwards; the fraction tells the shader how fast.
        float slide = !b.liquid() || b.source() || ny != 0 ? 0 : w ? .25f : .4f;
        for (int k = 0; k < 4; k++) {
            int c = k + start & 3; float r = c == 1 || c == 2 ? .5f : -.5f, u = c >= 2 ? .5f : -.5f;
            float py = y + .5f + ny * .5f + r * ry + u * uy;
            if (b.liquid() && py > y + .5f) py = y + surface(b, x, z, y, nx * .5f + r * rx + u * ux > 0 ? 1 : -1, nz * .5f + r * rz + u * uz > 0 ? 1 : -1);
            put(w, x - 16 + .5f + nx * .5f + r * rx + u * ux, py, z - 16 + .5f + nz * .5f + r * rz + u * uz, r + .5f, .5f - u, layer + slide, lit[c], shade[c], warm[c], tint);
        }
    }
    /** Height of a liquid's corner: the mean of the cells that meet there, so that streams slope. */
    private float surface(Block b, int x, int z, int y, int cx, int cz) {
        Block f = b.fluid(); float sum = 0; int n = 0;
        for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) {
            Block o = at(x + dx * cx, y, z + dz * cz);
            if (o.fluid() == f) { if (at(x + dx * cx, y + 1, z + dz * cz).fluid() == f) return 1; sum += o.surface(); n++; }
            else if (!o.solid() && !b.source()) n++;
        }
        return Math.max(.03f, sum / n);
    }
    private int sky(int x, int y, int z) { return y >= H ? 15 : y < 0 ? 0 : sky[y * LAYER + z * W + x]; }
    private int glow(int x, int y, int z) { return y >= H || y < 0 ? 0 : glow[y * LAYER + z * W + x]; }

    /** A flat picture seen from both sides. Corners run from bottom left, anticlockwise, relative to the block's column. */
    private void card(Block b, int x, int y, int z, float... p) {
        int layer = Textures.layer(b, 1); float l = sky(x, y, z) / 15f, g = glow(x, y, z) / 15f, t = tint(b, x, z);
        for (int side = 0; side < 2; side++) for (int k = 0; k < 4; k++) {
            int c = side == 0 ? k : 3 - k;
            put(false, x - 16 + p[c * 3], p[c * 3 + 1], z - 16 + p[c * 3 + 2], c == 1 || c == 2 ? 1 : 0, c >= 2 ? 0 : 1, layer, l, b.light > 0 ? 1 : .92f, g, t);
        }
    }
    private void cross(Block b, int x, int y, int z) {
        // Plants stand a little off centre, so meadows do not look like a grid.
        int h = (x * 73 ^ z * 151) * 2654435 >>> 7; float ox = b.light > 0 ? 0 : (h & 7) / 28f - .125f, oz = b.light > 0 ? 0 : (h >> 3 & 7) / 28f - .125f, a = .1f, e = .9f;
        card(b, x, y, z, a + ox, y, a + oz, e + ox, y, e + oz, e + ox, y + 1, e + oz, a + ox, y + 1, a + oz);
        card(b, x, y, z, a + ox, y, e + oz, e + ox, y, a + oz, e + ox, y + 1, a + oz, a + ox, y + 1, e + oz);
    }
    /** Lies against the walls beside it, or hangs in line with the walls beside the vines above. */
    private void vine(Block b, int x, int y, int z) {
        boolean any = false;
        for (int up = y; !any && up < H && at(x, up, z) == b; up++) for (int f = 2; f < 6; f++) {
            if (!at(x + N[f][0], up, z + N[f][2]).solid()) continue;
            any = true; float d = .04f, n = y, t = y + 1;
            switch (f) {
                case 2 -> card(b, x, y, z, 0, n, 1 - d, 1, n, 1 - d, 1, t, 1 - d, 0, t, 1 - d);
                case 3 -> card(b, x, y, z, 0, n, d, 1, n, d, 1, t, d, 0, t, d);
                case 4 -> card(b, x, y, z, 1 - d, n, 0, 1 - d, n, 1, 1 - d, t, 1, 1 - d, t, 0);
                default -> card(b, x, y, z, d, n, 0, d, n, 1, d, t, 1, d, t, 0);
            }
        }
        if (!any) cross(b, x, y, z);
    }

    private void put(boolean w, float... v) {
        if (w) { if (waterN + FLOATS > water.length) water = Arrays.copyOf(water, water.length * 2); System.arraycopy(v, 0, water, waterN, FLOATS); waterN += FLOATS; }
        else { if (solidN + FLOATS > solid.length) solid = Arrays.copyOf(solid, solid.length * 2); System.arraycopy(v, 0, solid, solidN, FLOATS); solidN += FLOATS; }
    }

    /** A lone block centred on its origin, for lit TNT and flying debris. */
    static float[] cube(Block b) {
        byte[][] around = new byte[9][Chunk.VOLUME];
        around[4][Chunk.index(8, 100, 8)] = b.id();
        Mesh m = build(around, new byte[9][256]); float[] v = b.fluid() == Block.WATER ? m.water() : m.solid();
        for (int i = 0; i < v.length; i += FLOATS) { v[i] -= 8.5f; v[i + 1] -= 100.5f; v[i + 2] -= 8.5f; }
        return v;
    }
}
