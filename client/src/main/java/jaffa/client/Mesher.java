package jaffa.client;

import jaffa.core.*;
import java.util.Arrays;

/** Builds the triangles for one chunk. Has no OpenGL in it, so it runs on worker threads. */
final class Mesher {
    /** x y z, u v layer, sky shade glow, tint (four bytes in one float) */
    static final int FLOATS = 10;
    private static final int W = 48, H = Chunk.HEIGHT, LAYER = W * W;
    private static final int[][] N = {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}};
    /** Shade of each face as it is baked in; {@link Heaven} moves it with the sun. */
    static final float[] SHADE = {1, .5f, .8f, .8f, .64f, .64f};
    private static final float[] AO = {.5f, .7f, .85f, 1};
    private static final boolean[] OPAQUE = new boolean[256], CLEAR = new boolean[256];
    static { for (Block b : Block.values()) { OPAQUE[b.ordinal()] = b.opaque(); CLEAR[b.ordinal()] = b.replaceable() && !b.liquid() || b.machine() || b.shape == Block.Shape.FITTING || b == Block.GLASS || b == Block.TRELLIS || b == Block.COOKWARE; } }
    private static final ThreadLocal<Mesher> LOCAL = ThreadLocal.withInitial(Mesher::new);

    /** @param slices for each {@link Sight} slice where its faces begin, solid ones then water, with the ends last: faces are built from the bottom up */
    record Mesh(float[] solid, float[] water, byte[] light, int[] slices, Sight.Openings openings) {}

    private final byte[] blocks = new byte[LAYER * H], sky = new byte[LAYER * H], glow = new byte[LAYER * H];
    /** {@link Shapes} of each cell; mostly 0. */
    private final short[] shape = new short[LAYER * H]; private boolean shaped;
    /** What crops and trellises remember, by cell; no entry for 0. */
    private final java.util.Map<Integer, Integer> notes = new java.util.HashMap<>();
    /** Which of the two lights is spreading now. */
    private byte[] light;
    private final int[][] tints = new int[4][256];
    private int[] queue = new int[1 << 16];
    private float[] solid = new float[1 << 16], water = new float[1 << 12];
    private int solidN, waterN;

    /** @param around the 3x3 block arrays centred on the chunk, row by row (z first)  @param shapes the same of {@link Chunk#packed} */
    static Mesh build(byte[][] around, byte[][] biomes, int[][] shapes) { return LOCAL.get().run(around, biomes, shapes); }

    private Mesh run(byte[][] around, byte[][] biomes, int[][] shapes) {
        if (shaped) { Arrays.fill(shape, (short) 0); shaped = false; }
        for (int c = 0; c < 9; c++) for (int p : shapes[c]) { int i = p >>> 16; if (!Shapes.whole(p & 0xFFFF) || Block.of(around[c][i]).noted()) { shape[(i >> 8) * LAYER + (c / 3 * 16 + (i >> 4 & 15)) * W + c % 3 * 16 + (i & 15)] = (short) p; shaped = true; } }
        for (int c = 0; c < 9; c++) for (int y = 0; y < H; y++) for (int z = 0; z < 16; z++)
            System.arraycopy(around[c], y << 8 | z << 4, blocks, y * LAYER + (c / 3 * 16 + z) * W + c % 3 * 16, 16);
        // A twig in the leaves counts as leaves for everything but its own picture.
        notes.clear();
        if (shaped) for (int i = 0; i < shape.length; i++) if (shape[i] != 0) { if (Block.of(blocks[i]).noted()) { notes.put(i, shape[i] & 0xFFFF); shape[i] = 0; } else if (Shapes.leafy(shape[i])) blocks[i] = Shapes.leaves(Block.of(blocks[i]), shape[i]).id(); }
        daylight(); blocklight(); mixTints(biomes);
        solidN = waterN = 0;
        int[] slices = new int[2 * (Sight.SLICES + 1)]; long[] open = new long[Chunk.VOLUME / 64]; int top = -1; sunk = 0;
        for (int y = 0; y < H; y++) for (int z = 16; z < 32; z++) for (int x = 16; x < 32; x++) {
            if (y % Sight.TALL == 0 && z == 16 && x == 16) { from = y; slices[y / Sight.TALL] = solidN / FLOATS / 4; slices[Sight.SLICES + 1 + y / Sight.TALL] = waterN / FLOATS / 4; }
            int cell = y * LAYER + z * W + x; if (!OPAQUE[blocks[cell]] || shape[cell] != 0) { int i = Chunk.index(x & 15, y, z & 15); open[i >> 6] |= 1L << i; }
            Block b = Block.of(blocks[cell]); if (b != Block.AIR) top = y / Sight.TALL;
            int s = shaped ? shape[cell] : 0; if (Shapes.fitting(s)) { fitting(b, s, x, y, z); continue; } if (s != 0 && !b.leafy()) { shaped(b, s, x, y, z); continue; }
            if (b.leafy()) { if (buried(x, y, z)) continue; if (s != 0 && (air(x, y - 1, z) || air(x + 1, y, z) || air(x - 1, y, z) || air(x, y, z + 1) || air(x, y, z - 1))) branch(wood(b), s, x, y, z); }
            if (b == Block.TRELLIS) { trellis(x, y, z); continue; } if (b == Block.COOKWARE) { cookware(x, y, z); continue; }
            switch (b.shape) {
                case CUBE, LIQUID, CLOUD -> { if (b != Block.AIR) for (int f = 0; f < 6; f++) {
                    Block next = at(x + N[f][0], y + N[f][1], z + N[f][2]);
                    if (cover(x + N[f][0], y + N[f][1], z + N[f][2], SIDE[f] ^ 1) == 15 || b == Block.GLASS && next == b || b.liquid() && next.fluid() == b.fluid() || b.fluid() == Block.WATER && next.liquid() || b == Block.CLOUD && next == b) continue;
                    face(b, f, x, y, z, Textures.field(Textures.layer(b, f == 0 ? 0 : f == 1 ? 2 : 1), f, x, y, z), b == Block.GRASS && f != 0 ? NO_TINT : tint(b, x, z));
                    if (b == Block.GRASS && f > 1) face(b, f, x, y, z, Textures.GRASS_FRINGE, tint(b, x, z));
                } }
                case CROSS -> cross(b, x, y, z);
                case PAD -> { float t = y + .03f; card(b, x, y, z, 0, t, 1, 1, t, 1, 1, t, 0, 0, t, 0); }
                case VINE -> vine(b, x, y, z);
                case FITTING -> { }
                case MACHINE -> { } // drawn as a model
            }
        }
        slices[Sight.SLICES] = solidN / FLOATS / 4; slices[2 * Sight.SLICES + 1] = waterN / FLOATS / 4;
        return new Mesh(Arrays.copyOf(solid, solidN), Arrays.copyOf(water, waterN), lights(), slices, Sight.openings(open, top, sunk));
    }

    /** Light in each cell of the chunk, by block index: from the sky in the upper four bits, from fire in the lower. For all that is not part of the mesh. */
    private byte[] lights() {
        byte[] l = new byte[Chunk.VOLUME]; for (int y = 0; y < H; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) { int i = y * LAYER + (z + 16) * W + x + 16; l[y << 8 | z << 4 | x] = (byte) (sky[i] << 4 | glow[i]); }
        return l;
    }
    private Block at(int x, int y, int z) { return y < 0 ? Block.BEDROCK : y >= H ? Block.AIR : Block.of(blocks[y * LAYER + z * W + x]); }

    /** Plain white: half of the range, because the shader doubles it. The top byte keeps the bits a valid float. */
    static final float NO_TINT = pack(0x7F, 0x7F, 0x7F);
    /** Notes in the top byte of a tint which way a face looks, so that the shader can follow the sun: a face, or 8 to 11 for ground that leans to the face 2 to 5. Without it the baked shade stays. */
    static float look(float tint, int way) { return Float.intBitsToFloat(Float.floatToRawIntBits(tint) & 0xFFFFFF | 0x30 + way << 24); }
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
        for (int i = 0; i < light.length; i++) { int v = shape[i] == 0 ? Block.of(blocks[i]).light : Fittings.light(Block.of(blocks[i]), shape[i] & 0xFFFF); if (v > 0) { light[i] = (byte) v; tail = push(i, tail); } }
        spread(tail);
    }
    private void spread(int tail) {
        int head = 0;
        while (head < tail) {
            int i = queue[head++], x = i % W, z = i / W % W;
            if (i >= LAYER) tail = flow(i, i - LAYER, 0, tail);
            if (i < light.length - LAYER) tail = flow(i, i + LAYER, 1, tail);
            if (x > 0) tail = flow(i, i - 1, 3, tail);
            if (x < W - 1) tail = flow(i, i + 1, 2, tail);
            if (z > 0) tail = flow(i, i - W, 5, tail);
            if (z < W - 1) tail = flow(i, i + W, 4, tail);
        }
    }
    private boolean dark(int i) { return light[i] < 14 && (!OPAQUE[blocks[i]] || shape[i] != 0); }
    private int flow(int from, int to, int side, int tail) {
        if (OPAQUE[blocks[to]] && shape[to] == 0 || (shape[from] | shape[to]) != 0 && (cover(from, side) | cover(to, side ^ 1)) == 15) return tail;
        int v = light[from] - (CLEAR[blocks[to]] || shape[to] != 0 && OPAQUE[blocks[to]] ? 1 : 2);
        if (v <= light[to]) return tail;
        light[to] = (byte) v;
        return push(to, tail);
    }
    private int push(int i, int tail) { if (tail == queue.length) queue = Arrays.copyOf(queue, tail * 2); queue[tail] = i; return tail + 1; }

    /** What of a cell's side is filled, see {@link Shapes#cover}. */
    private int cover(int i, int side) { return !OPAQUE[blocks[i]] ? 0 : shape[i] == 0 ? 15 : Shapes.cover(shape[i], side); }
    private int cover(int x, int y, int z, int side) { return y < 0 ? 15 : y >= H ? 0 : cover(y * LAYER + z * W + x, side); }
    /** Whether light gets from a cell to the next one. */
    private boolean open(int x, int y, int z, int dx, int dy, int dz) {
        int side = dy < 0 ? 0 : dy > 0 ? 1 : dx > 0 ? 2 : dx < 0 ? 3 : dz > 0 ? 4 : 5; return (cover(x, y, z, side) | cover(x + dx, y + dy, z + dz, side ^ 1)) != 15;
    }
    /** The numbering of {@link Funnels#SIDES} for each face. */
    private static final int[] SIDE = {1, 0, 4, 5, 2, 3};

    private final float[] lit = new float[4], warm = new float[4], shade = new float[4];

    /** Works out light and shade at the four corners of a face that looks into the cell given. */
    private void corners(Block b, int f, int ox, int oy, int oz) {
        int nx = N[f][0], ny = N[f][1], nz = N[f][2];
        // U is "up" on the texture as seen from outside, R is "right".
        int ux = 0, uy = ny == 0 ? 1 : 0, uz = -ny, rx = uy * nz - uz * ny, ry = uz * nx - ux * nz, rz = ux * ny - uy * nx;
        for (int c = 0; c < 4; c++) {
            int r = c == 1 || c == 2 ? 1 : -1, u = c >= 2 ? 1 : -1, ax = ox + r * rx, ay = oy + r * ry, az = oz + r * rz, bx = ox + u * ux, by = oy + u * uy, bz = oz + u * uz, dx = ax + u * ux, dy = ay + u * uy, dz = az + u * uz;
            boolean s1, s2, s3, beyond;
            if (shaped) {
                s1 = !open(ox, oy, oz, r * rx, r * ry, r * rz); s2 = !open(ox, oy, oz, u * ux, u * uy, u * uz); s3 = cover(dx, dy, dz, 0) == 15 && cover(dx, dy, dz, 1) == 15;
                beyond = !s3 && (!s1 && open(ax, ay, az, u * ux, u * uy, u * uz) || !s2 && open(bx, by, bz, r * rx, r * ry, r * rz));
            } else { s1 = at(ax, ay, az).opaque(); s2 = at(bx, by, bz).opaque(); s3 = at(dx, dy, dz).opaque(); beyond = !s3 && !(s1 && s2); }
            shade[c] = SHADE[f] * AO[s1 && s2 ? 0 : 3 - (s1 ? 1 : 0) - (s2 ? 1 : 0) - (s3 ? 1 : 0)];
            int sum = sky(ox, oy, oz), hot = glow(ox, oy, oz), n = 1;
            if (!s1) { sum += sky(ax, ay, az); hot += glow(ax, ay, az); n++; }
            if (!s2) { sum += sky(bx, by, bz); hot += glow(bx, by, bz); n++; }
            if (beyond) { sum += sky(dx, dy, dz); hot += glow(dx, dy, dz); n++; }
            lit[c] = sum / (15f * n); warm[c] = Math.max(b.light, hot / (float) n) / 15f;
            if (b.light > 0) shade[c] = 1;
        }
    }

    /** Notes on corners of water that touch land, in place of a face; the second for water with land all round, which would be nothing but foam. */
    static final int SHORE = 14, NARROW = 13;
    /** Whether any of the cells round a corner of the water at x, z is land; ax, az is the one across. */
    private boolean land(int ax, int y, int az, int x, int z) { return at(ax, y, z).solid() || at(x, y, az).solid() || at(ax, y, az).solid(); }
    private static final float[] CROWN = {1.2f, 1, .85f, .74f};
    /** Leaves get darker the more of them are above, so a crown looks round. */
    private void crown(int f, int x, int y, int z) {
        int n = 0; while (n < 3 && at(x, y + n + 1, z).leafy()) n++;
        for (int c = 0; c < 4; c++) shade[c] *= f == 1 ? .85f : CROWN[n] * (f == 0 || c > 1 ? 1 : .88f);
    }
    private void face(Block b, int f, int x, int y, int z, int layer, float tint) {
        int nx = N[f][0], ny = N[f][1], nz = N[f][2], ux = 0, uy = ny == 0 ? 1 : 0, uz = -ny, rx = uy * nz - uz * ny, ry = uz * nx - ux * nz, rz = ux * ny - uy * nx;
        corners(b, f, x + nx, y + ny, z + nz); if (b.light == 0) tint = look(tint, f); if (b.leafy()) crown(f, x, y, z);
        // Split the square along its brighter diagonal, or corners shade unevenly.
        int start = shade[0] + shade[2] < shade[1] + shade[3] ? 1 : 0;
        boolean w = b.fluid() == Block.WATER;
        // Sides of running liquid slide downwards; the fraction tells the shader how fast.
        float slide = !b.liquid() || b.source() || ny != 0 ? 0 : w ? .25f : .4f;
        int coast = 0; if (w && f == 0) for (int c = 0; c < 4; c++) if (land(x + ((c == 1 || c == 2 ? 1 : -1) * rx + (c > 1 ? 1 : -1) * ux), y, z + ((c == 1 || c == 2 ? 1 : -1) * rz + (c > 1 ? 1 : -1) * uz), x, z)) coast |= 1 << c;
        for (int k = 0; k < 4; k++) {
            int c = k + start & 3; float r = c == 1 || c == 2 ? .5f : -.5f, u = c >= 2 ? .5f : -.5f;
            float py = y + .5f + ny * .5f + r * ry + u * uy;
            if (b.liquid() && py > y + .5f) py = y + surface(b, x, z, y, nx * .5f + r * rx + u * ux > 0 ? 1 : -1, nz * .5f + r * rz + u * uz > 0 ? 1 : -1);
            float to = w && f == 0 && (coast & 1 << c) != 0 ? look(tint, coast == 15 ? NARROW : SHORE) : tint;
            put(w, x - 16 + .5f + nx * .5f + r * rx + u * ux, py, z - 16 + .5f + nz * .5f + r * rz + u * uz, r + .5f, .5f - u, layer + slide, lit[c], shade[c], warm[c], to);
        }
    }
    // ---- parts of blocks ----

    /** Bits of a face's four quarters as few rectangles: a0, b0, a1, b1 in halves. */
    private static final int[][][] QUARTERS = new int[16][][];
    static {
        int[][] all = {{15, 0, 0, 2, 2}, {3, 0, 0, 2, 1}, {12, 0, 1, 2, 2}, {5, 0, 0, 1, 2}, {10, 1, 0, 2, 2}, {1, 0, 0, 1, 1}, {2, 1, 0, 2, 1}, {4, 0, 1, 1, 2}, {8, 1, 1, 2, 2}};
        for (int m = 0; m < 16; m++) { int left = m; java.util.List<int[]> out = new java.util.ArrayList<>(); for (int[] q : all) if ((left & q[0]) == q[0]) { left &= ~q[0]; out.add(Arrays.copyOfRange(q, 1, 5)); } QUARTERS[m] = out.toArray(int[][]::new); }
    }
    private static float[] rect(int axis, float plane, float a0, float b0, float a1, float b1) {
        float[] p = new float[12]; float[][] c = {{a0, b0}, {a1, b0}, {a1, b1}, {a0, b1}};
        for (int i = 0; i < 4; i++) { p[i * 3 + axis] = plane; p[i * 3 + (axis == 0 ? 2 : 0)] = c[i][0]; p[i * 3 + (axis == 1 ? 2 : 1)] = c[i][1]; }
        return p;
    }
    /** The light of a second cell, for slopes, which reach from one into the other. */
    private final float[] lit2 = new float[4], warm2 = new float[4], shade2 = new float[4];

    /** Whether the end of a post or rail is hidden by the post in the cell on that side. */
    private static boolean meets(int s, int next, int side) {
        if (!Shapes.post(next) || Shapes.grown(next)) return false;
        if (Shapes.fence(next)) return side < 2 ? Shapes.fence(s) || Shapes.width(s) <= 4 : Shapes.fence(s) && (next >> (side ^ 1) & 1) != 0;
        // A fence's rails reach up to 15/16.
        return Shapes.axis(next) == (side < 2 ? 1 : side < 4 ? 0 : 2) && Shapes.width(next) >= (Shapes.fence(s) && side > 1 ? 14 : Shapes.width(s));
    }
    private void shaped(Block b, int s, int x, int y, int z) {
        if (Shapes.slope(s)) { slope(b, s, x, y, z); return; }
        if (Shapes.grown(s)) { branch(b, s, x, y, z); return; }
        float[][] boxes = Shapes.post(s) ? Shapes.drawn(s) : null;
        for (int f = 0; f < 6; f++) {
            int side = SIDE[f], axis = side < 2 ? 1 : side < 4 ? 0 : 2, high = side == 1 || side == 2 || side == 4 ? 1 : 0, nx = x + N[f][0], ny = y + N[f][1], nz = z + N[f][2], there = cover(nx, ny, nz, side ^ 1);
            for (int in = 0; in < 2; in++) {
                boolean border = in == 0, ready = false; int bits = 0;
                if (boxes == null) for (int q = 0; q < 4; q++) {
                    boolean outer = (s >> Shapes.octant(axis, high, q & 1, q >> 1) & 1) != 0, inner = (s >> Shapes.octant(axis, 1 - high, q & 1, q >> 1) & 1) != 0;
                    if (border ? outer && (there >> q & 1) == 0 : inner && !outer) bits |= 1 << q;
                }
                for (int i = 0; i < (boxes == null ? QUARTERS[bits].length : boxes.length); i++) {
                    float[] p;
                    if (boxes == null) { int[] q = QUARTERS[bits][i]; p = rect(axis, border ? high : .5f, q[0] / 2f, q[1] / 2f, q[2] / 2f, q[3] / 2f); }
                    else {
                        float[] k = boxes[i]; float plane = k[axis + 3 * high]; if ((plane == high) != border) continue;
                        if (border && (there == 15 || ny >= 0 && ny < H && meets(s, shape[ny * LAYER + nz * W + nx], side))) continue;
                        if (!border && i > 0 && Shapes.fence(s) && axis == (k[0] == 0 || k[3] == 1 ? 0 : 2)) continue; // inside the post
                        int a = axis == 0 ? 2 : 0, c = axis == 1 ? 2 : 1; p = rect(axis, plane, k[a], k[c], k[a + 3], k[c + 3]);
                    }
                    if (!ready) { ready = true; if (border) corners(b, f, nx, ny, nz); else corners(b, f, x, y, z); }
                    skin(b, f, x, y, z, 1, 0, p);
                }
            }
        }
    }
    private void fitting(Block b, int s, int x, int y, int z) {
        if (b == Block.FURNACE) {
            for (int f = 0; f < 6; f++) if (cover(x + N[f][0], y + N[f][1], z + N[f][2], SIDE[f] ^ 1) != 15) face(b, f, x, y, z, SIDE[f] != Fittings.side(s) ? Textures.layer(b, 1) : (s & Fittings.LIT) != 0 ? Textures.FURNACE_LIT : Textures.FURNACE, NO_TINT);
            return;
        }
        float l = sky(x, y, z) / 15f, g = Math.max(b.light, glow(x, y, z)) / 15f; int layer = Textures.layer(b, 1);
        for (FittingModel.Quad q : FittingModel.of(b, s)) for (int k = 0; k < 4; k++) { float[] p = q.p(); int i = k * 5; put(false, x - 16 + p[i], y + p[i + 1], z - 16 + p[i + 2], p[i + 3], p[i + 4], layer, l, b.light > 0 ? 1 : SHADE[q.face()], g, b.light > 0 ? NO_TINT : look(NO_TINT, q.face())); }
    }
    private void cookware(int x, int y, int z) {
        float l = sky(x, y, z) / 15f, g = glow(x, y, z) / 15f;
        for (CookwareModel.Part m : CookwareModel.of(notes.getOrDefault(y * LAYER + z * W + x, 0))) for (int k = 0; k < 4; k++) { float[] p = m.quad().p(); int i = k * 5; put(false, x - 16 + p[i], y + p[i + 1], z - 16 + p[i + 2], p[i + 3], p[i + 4], Textures.layer(Block.COOKWARE, m.picture()), l, SHADE[m.quad().face()], g, pack(m.colour() >> 16 & 255, m.colour() >> 8 & 255, m.colour() & 255)); }
    }
    // ---- living wood ----

    private boolean air(int x, int y, int z) { return at(x, y, z) == Block.AIR; }
    private int shapeAt(int x, int y, int z) { return y < 0 || y >= H ? 0 : shape[y * LAYER + z * W + x]; }
    /** Leaves with nothing but leaves and wood around them: the ones outside draw their inner sides too, so no hole shows. */
    private boolean buried(int x, int y, int z) {
        for (int f = 0; f < 6; f++) { int nx = x + N[f][0], ny = y + N[f][1], nz = z + N[f][2]; if (!at(nx, ny, nz).leafy() && cover(nx, ny, nz, SIDE[f] ^ 1) != 15 && !Shapes.grown(shapeAt(nx, ny, nz))) return false; }
        return true;
    }
    private static Block wood(Block leaves) { return switch (leaves) { case REDWOOD_LEAVES -> Block.REDWOOD_LOG; case GREATWOOD_LEAVES -> Block.GREATWOOD_LOG; case SILVERWOOD_LEAVES -> Block.SILVERWOOD_LOG; default -> Block.LOG; }; }
    /** Which face looks along each direction of {@link Funnels#SIDES}. */
    private static final int[] FACE = {1, 0, 4, 5, 2, 3};
    private static int axis(int d) { return d < 2 ? 1 : d < 4 ? 0 : 2; }
    private static float end(int d) { return d == 1 || d == 2 || d == 4 ? 1 : 0; }

    /** Tapers from cell to cell, bends where it turns, and keeps its bark along the limb. */
    private void branch(Block b, int s, int x, int y, int z) {
        float own = Shapes.width(s) / 32f; float[] r = new float[6]; boolean[] cap = new boolean[6]; int n = 0, one = -1, two = -1, pair = -1;
        for (int d = 0; d < 6; d++) {
            if ((s >> d & 1) == 0) continue;
            int[] o = Funnels.SIDES[d]; int nx = x + o[0], ny = y + o[1], nz = z + o[2], q = shapeAt(nx, ny, nz); boolean joined = Shapes.grown(q) && (q >> (d ^ 1) & 1) != 0;
            r[d] = joined ? Math.min(own, Shapes.width(q) / 32f) : own; cap[d] = !joined && cover(nx, ny, nz, d ^ 1) != 15;
            n++; if (one < 0) one = d; else if (two < 0) two = d; if ((d & 1) == 1 && (s >> (d - 1) & 1) != 0 && pair < 0) pair = d - 1;
        }
        if (n == 0) { one = 0; r[0] = own; cap[0] = true; }
        if (n < 2) { int a = axis(one); float far = end(one) == 1 ? .25f : .75f; limb(b, a, end(one), r[one], far, own * .6f, x, y, z); if (cap[one]) cap(b, one, end(one), r[one], x, y, z); cap(b, one ^ 1, far, own * .6f, x, y, z); return; }
        if (n == 2 && pair < 0) { bend(b, one, two, r[one], r[two], x, y, z); if (cap[one]) cap(b, one, end(one), r[one], x, y, z); if (cap[two]) cap(b, two, end(two), r[two], x, y, z); return; }
        if (pair >= 0) limb(b, axis(pair), end(pair), r[pair], end(pair + 1), r[pair + 1], x, y, z);
        else for (int d = 0; d < 6; d++) if ((s >> d & 1) == 0) cap(b, d, .5f + (end(d) - .5f) * 2 * own, own, x, y, z);
        for (int d = 0; d < 6; d++) if ((s >> d & 1) != 0) { if (d != pair && d != pair + 1 || pair < 0) limb(b, axis(d), pair < 0 ? .5f + (end(d) - .5f) * 2 * own : .5f, own, end(d), r[d], x, y, z); if (cap[d]) cap(b, d, end(d), r[d], x, y, z); }
    }
    /** Four sides between two squares on one axis. */
    private void limb(Block b, int axis, float t0, float r0, float t1, float r1, int x, int y, int z) {
        for (int d = 0; d < 6; d++) {
            int a = axis(d); if (a == axis) continue; int k = 3 - axis - a; float up = end(d) * 2 - 1; float[] p = new float[12];
            for (int i = 0; i < 4; i++) { float r = i == 0 || i == 3 ? r0 : r1; p[i * 3 + axis] = i == 0 || i == 3 ? t0 : t1; p[i * 3 + a] = .5f + up * r; p[i * 3 + k] = .5f + (i < 2 ? -r : r); }
            bark(b, FACE[d], axis, x, y, z, p);
        }
    }
    /** One slanted piece from the middle of a side to the middle of the one beside it. */
    private void bend(Block b, int d1, int d2, float r1, float r2, int x, int y, int z) {
        int a1 = axis(d1), a2 = axis(d2), k = 3 - a1 - a2; float e1 = end(d1), e2 = end(d2), s1 = e1 * 2 - 1, s2 = e2 * 2 - 1;
        for (int side = -1; side <= 1; side += 2) {
            float[] in = new float[12], flat = new float[12];
            // in: the hollow side for 1, the outer one for -1.
            for (int i = 0; i < 4; i++) { boolean first = i == 0 || i == 3; float r = first ? r1 : r2; in[i * 3 + a1] = first ? e1 : .5f + side * s1 * r; in[i * 3 + a2] = first ? .5f + side * s2 * r : e2; in[i * 3 + k] = .5f + (i < 2 ? -r : r);
                float w = i < 2 ? -1 : 1; flat[i * 3 + a1] = first ? e1 : .5f + w * s1 * r; flat[i * 3 + a2] = first ? .5f + w * s2 * r : e2; flat[i * 3 + k] = .5f + side * r; }
            int look = a1 == 1 ? d1 : a2 == 1 ? d2 : d1; if (side < 0) look ^= 1;
            bark(b, FACE[look], a1 == axis(look) ? a2 : a1, x, y, z, in); bark(b, FACE[k == 1 ? side > 0 ? 1 : 0 : k == 0 ? side > 0 ? 2 : 3 : side > 0 ? 4 : 5], a1 == 1 ? a2 : a1, x, y, z, flat);
        }
    }
    private void bark(Block b, int f, int along, int x, int y, int z, float[] p) {
        corners(b, f, x, y, z); sideways = along != (N[f][1] != 0 ? 2 : 1); poly(b, f, x, y, z, Textures.layer(b, 1), tint(b, x, z), 1, 0, p); sideways = false;
    }
    private void cap(Block b, int d, float at, float r, int x, int y, int z) { corners(b, FACE[d], x, y, z); poly(b, FACE[d], x, y, z, Textures.layer(b, 0), tint(b, x, z), 1, 0, rect(axis(d), at, .5f - r, .5f - r, .5f + r, .5f + r)); }
    /** Turns the picture a quarter, for limbs that lie. */
    private boolean sideways;

    private void slope(Block b, int s, int x, int y, int z) {
        boolean up = Shapes.base(s) == Shapes.UPRIGHT, hang = Shapes.base(s) == Shapes.CEILING; int k = s & 3;
        for (int f = 0; f < 6; f++) {
            int side = SIDE[f], axis = side < 2 ? 1 : side < 4 ? 0 : 2, high = side == 1 || side == 2 || side == 4 ? 1 : 0, nx = x + N[f][0], ny = y + N[f][1], nz = z + N[f][2], there = cover(nx, ny, nz, side ^ 1);
            if (up) {
                if (axis == 1) { if ((there & 1 << k) != 0 && there == 15) continue; int[] c = {k, k ^ 1, k ^ 2}; float[] p = new float[9]; for (int i = 0; i < 3; i++) { p[i * 3] = c[i] & 1; p[i * 3 + 1] = high; p[i * 3 + 2] = c[i] >> 1; } corners(b, f, nx, ny, nz); skin(b, f, x, y, z, 1, 0, p); }
                else if ((axis == 0 ? k & 1 : k >> 1) == high) { if (there == 15) continue; corners(b, f, nx, ny, nz); skin(b, f, x, y, z, 1, 0, rect(axis, high, 0, 0, 1, 1)); }
                else if (axis == 0) { int c = k ^ 1, d = k ^ 2; corners(b, f, x, y, z); skin(b, f, x, y, z, 1.12f, 0, c & 1, 0, c >> 1, d & 1, 0, d >> 1, d & 1, 1, d >> 1, c & 1, 1, c >> 1); }
                continue;
            }
            if (axis == 1) {
                if (high == 1 == hang) { if (there == 15) continue; corners(b, f, nx, ny, nz); skin(b, f, x, y, z, 1, 0, rect(1, high, 0, 0, 1, 1)); continue; }
                // Low parts take the light of this cell, high ones that of the next.
                corners(b, f, nx, ny, nz); System.arraycopy(lit, 0, lit2, 0, 4); System.arraycopy(warm, 0, warm2, 0, 4); System.arraycopy(shade, 0, shade2, 0, 4); corners(b, f, x, y, z);
                boolean flat = Shapes.corner(s, 0) + Shapes.corner(s, 3) == Shapes.corner(s, 1) + Shapes.corner(s, 2);
                for (int[] c : flat ? new int[][]{{0, 1, 3, 2}} : Shapes.fold(s) ? new int[][]{{0, 1, 3}, {0, 3, 2}} : new int[][]{{0, 1, 2}, {1, 3, 2}}) {
                    float[] p = new float[c.length * 3]; int sum = 0; for (int i = 0; i < c.length; i++) { float h = Shapes.corner(s, c[i]) / 2f; sum += Shapes.corner(s, c[i]); p[i * 3] = c[i] & 1; p[i * 3 + 1] = hang ? 1 - h : h; p[i * 3 + 2] = c[i] >> 1; }
                    if (sum == 0) continue;
                    float ax = p[3] - p[0], ay = p[4] - p[1], az = p[5] - p[2], bx = p[6] - p[0], by = p[7] - p[1], bz = p[8] - p[2], mx = ay * bz - az * by, my = az * bx - ax * bz, mz = ax * by - ay * bx, len = (float) Math.sqrt(mx * mx + my * my + mz * mz);
                    skin(b, f, x, y, z, hang ? 1 + .3f * Math.abs(mz) / len + .15f * Math.abs(mx) / len : 1 - .25f * Math.abs(mx) / len - .14f * Math.abs(mz) / len, hang ? 2 : 1, p);
                }
                continue;
            }
            int a = axis == 0 ? high : 2 * high, c = a + (axis == 0 ? 2 : 1); float ha = Shapes.corner(s, a) / 2f, hc = Shapes.corner(s, c) / 2f; if (ha + hc == 0) continue;
            int need = 0; for (int q = 0; q < 4; q++) { float most = Math.max(ha + (hc - ha) * (q & 1) / 2f, ha + (hc - ha) * ((q & 1) + 1) / 2f); if (most > (hang ? 1 - (q >> 1) : q >> 1) * .5f) need |= 1 << q; }
            int next = ny < H ? shape[ny * LAYER + nz * W + nx] : 0, a2 = axis == 0 ? a ^ 1 : a ^ 2, c2 = axis == 0 ? c ^ 1 : c ^ 2;
            if ((there & need) == need || Shapes.slope(next) && Shapes.base(next) == Shapes.base(s) && Shapes.corner(next, a2) >= Shapes.corner(s, a) && Shapes.corner(next, c2) >= Shapes.corner(s, c)) continue;
            java.util.List<float[]> p = new java.util.ArrayList<>(); float ground = hang ? 1 : 0, dir = hang ? -1 : 1;
            p.add(new float[]{a & 1, ground, a >> 1}); p.add(new float[]{c & 1, ground, c >> 1}); if (hc > 0) p.add(new float[]{c & 1, ground + dir * hc, c >> 1}); if (ha > 0) p.add(new float[]{a & 1, ground + dir * ha, a >> 1});
            float[] q = new float[p.size() * 3]; for (int i = 0; i < p.size(); i++) System.arraycopy(p.get(i), 0, q, i * 3, 3);
            corners(b, f, nx, ny, nz); skin(b, f, x, y, z, 1, 0, q);
        }
    }
    /** Draws a piece of a face in the pictures of its block, as if it were cut out of the whole one. */
    private void skin(Block b, int f, int x, int y, int z, float bright, int mix, float... p) {
        poly(b, f, x, y, z, Textures.layer(b, f == 0 ? 0 : f == 1 ? 2 : 1), b == Block.GRASS && f != 0 ? NO_TINT : tint(b, x, z), bright, mix, p);
        if (b == Block.GRASS && f > 1) poly(b, f, x, y, z, Textures.GRASS_FRINGE, tint(b, x, z), bright, mix, p);
    }
    /** @param mix 1 or 2 to blend towards the second light with height, upwards or downwards  @param p three or four points in the cell, in any direction round */
    private void poly(Block b, int f, int x, int y, int z, int layer, float tint, float bright, int mix, float[] p) {
        int nx = N[f][0], ny = N[f][1], nz = N[f][2], uy = ny == 0 ? 1 : 0, uz = -ny, rx = uy * nz - uz * ny, ry = uz * nx, rz = -uy * nx, n = p.length / 3;
        float ax = p[3] - p[0], ay = p[4] - p[1], az = p[5] - p[2], bx = p[6] - p[0], by = p[7] - p[1], bz = p[8] - p[2];
        boolean back = (ay * bz - az * by) * nx + (az * bx - ax * bz) * ny + (ax * by - ay * bx) * nz < 0; float[][] v = new float[4][];
        if (b.light == 0) tint = look(tint, way(f, ay * bz - az * by, ax * by - ay * bx, back));
        for (int k = 0; k < 4; k++) {
            int i = Math.min(k, n - 1); if (back) i = n - 1 - i; float px = p[i * 3], py = p[i * 3 + 1], pz = p[i * 3 + 2];
            float r = .5f + (px - .5f) * rx + (py - .5f) * ry + (pz - .5f) * rz, u = .5f + (py - .5f) * uy + (pz - .5f) * uz, m = mix == 0 ? 0 : mix == 1 ? py : 1 - py;
            v[k] = new float[]{x - 16 + px, y + py, z - 16 + pz, sideways ? u : r, sideways ? r : 1 - u, Textures.field(layer, f, x, y, z), blend(lit, lit2, r, u, m), Math.min(1, bright * blend(shade, shade2, r, u, m)), blend(warm, warm2, r, u, m), tint};
        }
        int start = n == 4 && v[0][7] + v[2][7] < v[1][7] + v[3][7] ? 1 : 0; for (int k = 0; k < 4; k++) put(false, v[k + start & 3]);
    }
    /** Sloping ground counts by the side it leans to, all else by its face. */
    private static int way(int f, float mx, float mz, boolean back) {
        if (f != 0 || Math.abs(mx) + Math.abs(mz) < .01f) return f; if (back) { mx = -mx; mz = -mz; }
        return 6 + (Math.abs(mz) >= Math.abs(mx) ? mz > 0 ? 2 : 3 : mx > 0 ? 4 : 5);
    }
    private static float blend(float[] a, float[] b, float r, float u, float m) { float v = across(a, r, u); return m == 0 ? v : v + (across(b, r, u) - v) * m; }
    private static float across(float[] c, float r, float u) { return (c[0] * (1 - r) + c[1] * r) * (1 - u) + (c[3] * (1 - r) + c[2] * r) * u; }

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
        int layer = b.crop() ? Textures.crop(b, notes.getOrDefault(y * LAYER + z * W + x, 0)) : Textures.layer(b, 1); float l = sky(x, y, z) / 15f, g = glow(x, y, z) / 15f, t = tint(b, x, z);
        for (int side = 0; side < 2; side++) for (int k = 0; k < 4; k++) {
            int c = side == 0 ? k : 3 - k;
            put(false, x - 16 + p[c * 3], p[c * 3 + 1], z - 16 + p[c * 3 + 2], c == 1 || c == 2 ? 1 : 0, c >= 2 ? 0 : 1, layer, l, b.light > 0 ? 1 : .92f, g, t);
        }
    }
    /** A lattice as one card, and what climbs it as a card on each side, seen only from outside: four faces where a fence would take twenty. */
    private void trellis(int x, int y, int z) {
        int note = notes.getOrDefault(y * LAYER + z * W + x, 0); boolean alongZ = (note & Farming.ALONG_Z) != 0; int wood = Textures.layer(Block.TRELLIS, 1);
        pane(wood, x, y, z, .5f, alongZ, false); pane(wood, x, y, z, .5f, alongZ, true);
        if (Farming.plant(note) != null) { int leaves = Textures.plant(note); pane(leaves, x, y, z, .62f, alongZ, false); pane(leaves, x, y, z, .38f, alongZ, true); }
    }
    /** @param back seen from the lower side */
    private void pane(int layer, int x, int y, int z, float at, boolean alongZ, boolean back) {
        float l = sky(x, y, z) / 15f, g = glow(x, y, z) / 15f;
        for (int k = 0; k < 4; k++) {
            int c = back != alongZ ? 3 - k : k; float u = c == 1 || c == 2 ? 1 : 0, v = c >= 2 ? 1 : 0;
            put(false, x - 16 + (alongZ ? at : u), y + v, z - 16 + (alongZ ? u : at), u, 1 - v, layer, l, alongZ ? .84f : .95f, g, NO_TINT);
        }
    }
    private void cross(Block b, int x, int y, int z) {
        // Plants stand a little off centre, so meadows do not look like a grid.
        int h = (x * 73 ^ z * 151) * 2654435 >>> 7; float ox = b.light > 0 || b.crop() ? 0 : (h & 7) / 28f - .125f, oz = b.light > 0 || b.crop() ? 0 : (h >> 3 & 7) / 28f - .125f, a = .1f, e = .9f;
        // On a slope they stand as deep as the ground is in the middle.
        int g = shapeAt(x, y - 1, z); float f = Shapes.ground(g) ? y - 1 + (float) Shapes.height(g, .5, .5) : y;
        card(b, x, y, z, a + ox, f, a + oz, e + ox, f, e + oz, e + ox, f + 1, e + oz, a + ox, f + 1, a + oz);
        card(b, x, y, z, a + ox, f, e + oz, e + ox, f, a + oz, e + ox, f + 1, a + oz, a + ox, f + 1, e + oz);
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

    /** Where the slice begins that is being built, and which slices have something that reaches out below: a plant on a slope stands half a block lower. */
    private int from, sunk;
    private void put(boolean w, float... v) {
        if (v[1] < from - .03f) sunk |= 1 << from / Sight.TALL;
        if (w) { if (waterN + FLOATS > water.length) water = Arrays.copyOf(water, water.length * 2); System.arraycopy(v, 0, water, waterN, FLOATS); waterN += FLOATS; }
        else { if (solidN + FLOATS > solid.length) solid = Arrays.copyOf(solid, solid.length * 2); System.arraycopy(v, 0, solid, solidN, FLOATS); solidN += FLOATS; }
    }

    /** Part of a tree as one piece. Cells as in {@link ToClient.Fell}; the result is relative to the middle of the cut cell's floor. */
    static float[] tree(int[] cells, byte biome) {
        Chunk[] all = new Chunk[25]; for (int i = 0; i < 25; i++) { all[i] = new Chunk(i % 5, i / 5); Arrays.fill(all[i].biomes, biome); }
        boolean[] used = new boolean[25];
        for (int i = 0; i < cells.length; i += 5) {
            int x = cells[i] + 40, y = cells[i + 1] + 40, z = cells[i + 2] + 40; if (x < 16 || z < 16 || x > 63 || z > 63 || y < 0 || y >= H) continue;
            int c = (z >> 4) * 5 + (x >> 4); used[c] = true; all[c].set(x & 15, y, z & 15, Block.of((byte) cells[i + 3]), cells[i + 4]);
        }
        float[] out = new float[0];
        for (int c = 0; c < 25; c++) if (used[c]) {
            byte[][] around = new byte[9][], biomes = new byte[9][]; int[][] shapes = new int[9][];
            for (int i = 0; i < 9; i++) { Chunk n = all[c + (i / 3 - 1) * 5 + i % 3 - 1]; around[i] = n.blocks; biomes[i] = n.biomes; shapes[i] = n.packed(); }
            float[] v = build(around, biomes, shapes).solid(); int at = out.length; out = Arrays.copyOf(out, at + v.length); System.arraycopy(v, 0, out, at, v.length);
            for (int i = at; i < out.length; i += FLOATS) { out[i] += c % 5 * 16 - 40.5f; out[i + 1] -= 40; out[i + 2] += c / 5 * 16 - 40.5f; }
        }
        return out;
    }
    /** A lone block centred on its origin, for lit TNT and flying debris. */
    static float[] cube(Block b) { return cube(b, b == Block.FURNACE ? Fittings.of(b, 5) : 0); }
    /** A loose eighth of a block, a little larger than life. */
    static float[] piece(Block b) { float[] v = cube(b, 1); for (int i = 0; i < v.length; i += FLOATS) for (int k = 0; k < 3; k++) v[i + k] = (v[i + k] + .25f) * 1.3f; return v; }
    static float[] cube(Block b, int shape) {
        byte[][] around = new byte[9][Chunk.VOLUME];
        around[4][Chunk.index(8, 100, 8)] = b.id();
        int[][] shapes = new int[9][0]; if (shape != 0) shapes[4] = new int[]{Chunk.index(8, 100, 8) << 16 | shape};
        Mesh m = build(around, new byte[9][256], shapes); float[] v = b.fluid() == Block.WATER ? m.water() : m.solid();
        for (int i = 0; i < v.length; i += FLOATS) { v[i] -= 8.5f; v[i + 1] -= 100.5f; v[i + 2] -= 8.5f; }
        return v;
    }
}
