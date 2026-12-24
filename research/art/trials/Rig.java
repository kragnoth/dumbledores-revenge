package jaffa.client;
import jaffa.core.*;
import java.awt.*; import java.awt.image.*; import java.io.File; import java.util.*; import java.util.List;
import javax.imageio.ImageIO; import org.joml.*; import org.joml.Math;

/** Study tool: draws the game's own meshes and proposed ones with a small software rasteriser that follows world.frag. */
public final class Rig {
    static final int F = Mesher.FLOATS; static final Map<Integer,int[]> TEX = new HashMap<>();
    static int[] tex(int l) { return TEX.computeIfAbsent(l, k -> { try { var m = Textures.class.getDeclaredMethod("read", int.class); m.setAccessible(true); return ((int[]) m.invoke(null, k)).clone(); } catch (Exception e) { throw new RuntimeException(e); } }); }
    static boolean[] holes(int l) { tex(l); return Textures.filled(l); }

    // ---------- picture ----------
    final int w, h; final float[] r, g, b, z; Matrix4f vp = new Matrix4f(); Vector3f eye = new Vector3f();
    float fogA = 105, fogB = 186; float[] fog = {.72f, .81f, .93f}, high = {.37f, .62f, .93f};
    boolean sunny; Vector3f sun = new Vector3f(.62f, .55f, -.56f).normalize(); boolean model; float day = 1; float[] lampAt; boolean foam;
    Rig(int w, int h) { this.w = w; this.h = h; r = new float[w * h]; g = new float[w * h]; b = new float[w * h]; z = new float[w * h]; Arrays.fill(z, 1e9f); }
    void flat(int c) { for (int i = 0; i < r.length; i++) { r[i] = (c >> 16 & 255) / 255f; g[i] = (c >> 8 & 255) / 255f; b[i] = (c & 255) / 255f; } }
    void sky(float pitch) { for (int y = 0; y < h; y++) { float up = (float) java.lang.Math.sin(java.lang.Math.toRadians((.5 - (y + .5) / h) * 70 - pitch)), t = Math.clamp(0, 1, up / .5f); t = t * t * (3 - 2 * t); for (int x = 0; x < w; x++) { int i = y * w + x; r[i] = fog[0] + (high[0] - fog[0]) * t; g[i] = fog[1] + (high[1] - fog[1]) * t; b[i] = fog[2] + (high[2] - fog[2]) * t; } } }
    static float ss(float a, float b, float v) { float t = Math.clamp(0, 1, (v - a) / (b - a)); return t * t * (3 - 2 * t); }

    /** @param at offset relative to the eye */
    void draw(float[] v, float ox, float oy, float oz, Matrix3f turn, float scale, float alpha) { draw(v, ox, oy, oz, turn, scale, alpha, null); }
    void draw(float[] v, float ox, float oy, float oz, Matrix3f turn, float scale, float alpha, float[] shore) {
        float[][] q = new float[4][]; Vector3f p = new Vector3f(); Vector4f c = new Vector4f();
        for (int k = 0; k + 4 * F <= v.length; k += 4 * F) {
            for (int i = 0; i < 4; i++) { int s = k + i * F; p.set(v[s], v[s + 1], v[s + 2]); if (turn != null) turn.transform(p); p.mul(scale).add(ox, oy, oz); c.set(p.x, p.y, p.z, 1); vp.transform(c); int t = Float.floatToRawIntBits(v[s + 9]);
                q[i] = new float[]{c.x, c.y, c.w, v[s + 3], v[s + 4], v[s + 6], v[s + 7], v[s + 8], (t & 255) / 127f, (t >> 8 & 255) / 127f, (t >> 16 & 255) / 127f, p.x, p.y, p.z, shore == null ? 0 : shore[k / F + i]}; }
            Vector3f n = new Vector3f(q[1][11] - q[0][11], q[1][12] - q[0][12], q[1][13] - q[0][13]).cross(q[2][11] - q[0][11], q[2][12] - q[0][12], q[2][13] - q[0][13]); if (n.lengthSquared() > 1e-14) n.normalize();
            boolean was = sunny; if (alpha < 1) sunny = false; int layer = (int) (v[k + 5] + .01f); tri(q[0], q[1], q[2], layer, n, alpha); tri(q[2], q[3], q[0], layer, n, alpha); sunny = was;
        }
    }
    void tri(float[] a, float[] b, float[] c, int layer, Vector3f n, float alpha) {
        List<float[]> in = new ArrayList<>(List.of(a, b, c)), out = new ArrayList<>(); float near = .03f;
        if (a[2] < near && b[2] < near && c[2] < near) return;
        for (int i = 0; i < 3; i++) { float[] p = in.get(i), q = in.get((i + 1) % 3); boolean pi = p[2] >= near, qi = q[2] >= near; if (pi) out.add(p); if (pi != qi) { float t = (near - p[2]) / (q[2] - p[2]); float[] m = new float[p.length]; for (int k = 0; k < m.length; k++) m[k] = p[k] + (q[k] - p[k]) * t; out.add(m); } }
        for (int i = 2; i < out.size(); i++) raster(out.get(0), out.get(i - 1), out.get(i), layer, n, alpha);
    }
    void raster(float[] A, float[] B, float[] C, int layer, Vector3f n, float alpha) {
        float ax = (A[0] / A[2] * .5f + .5f) * w, ay = (.5f - A[1] / A[2] * .5f) * h, bx = (B[0] / B[2] * .5f + .5f) * w, by = (.5f - B[1] / B[2] * .5f) * h, cx = (C[0] / C[2] * .5f + .5f) * w, cy = (.5f - C[1] / C[2] * .5f) * h;
        float area = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax); if (area >= 0 && alpha == 1) return; if (Math.abs(area) < 1e-9) return; // backs are culled
        int x0 = Math.max(0, (int) Math.floor(Math.min(ax, Math.min(bx, cx)))), x1 = Math.min(w - 1, (int) Math.ceil(Math.max(ax, Math.max(bx, cx)))), y0 = Math.max(0, (int) Math.floor(Math.min(ay, Math.min(by, cy)))), y1 = Math.min(h - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cy))));
        int[] t = tex(layer); boolean[] f = holes(layer); float[] m = new float[A.length];
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            float px = x + .5f, py = y + .5f, u = ((bx - px) * (cy - py) - (by - py) * (cx - px)) / area, v = ((cx - px) * (ay - py) - (cy - py) * (ax - px)) / area, s = 1 - u - v; if (u < 0 || v < 0 || s < 0) continue;
            float iw = u / A[2] + v / B[2] + s / C[2], d = 1 / iw; int i = y * w + x; if (d > z[i] * 1.00001f) continue;
            for (int k = 3; k < m.length; k++) m[k] = (u * A[k] / A[2] + v * B[k] / B[2] + s * C[k] / C[2]) * d;
            int tx = java.lang.Math.floorMod((int) Math.floor(m[3] * 32), 32), ty = java.lang.Math.floorMod((int) Math.floor(m[4] * 32), 32), o = ty * 32 + tx; if (m[3] >= 1 && m[3] < 1.0001) tx = 31; float dist = Math.sqrt(m[11] * m[11] + m[12] * m[12] + m[13] * m[13]);
            if (!f[o]) continue; // cut-out
            if (alpha == 1) z[i] = d;
            int col = t[o]; float[] rgb = shade(m, n, dist); float R = (col >> 16 & 255) / 255f * m[8] * rgb[0], G = (col >> 8 & 255) / 255f * m[9] * rgb[1], Bl = (col & 255) / 255f * m[10] * rgb[2]; float al = alpha;
            if (m[14] > 0 && foam) { // two stepped bands that breathe in and out, broken up by square blocks
                float wx = m[11] + eye.x, wz = m[13] + eye.z, gx = (float) Math.floor(wx * 8) / 8, gz = (float) Math.floor(wz * 8) / 8, wob = .07f * Math.sin(gx * 2.1f + gz * 1.3f) + .05f * Math.sin(gz * 3.7f - gx * 1.9f);
                float e = m[14] + wob; if (e > .74f) { R = .93f * rgb[0]; G = .97f * rgb[1]; Bl = .98f * rgb[2]; al = .95f; } else if (e > .5f && e < .58f) { R = R * .4f + .5f; G = G * .4f + .56f; Bl = Bl * .4f + .58f; al = .85f; } else { float k = m[14] * .35f; R += (.45f - R) * k; G += (.80f - G) * k; Bl += (.78f - Bl) * k; } }
            float fg = Math.clamp(0, 1, (dist - fogA) / (fogB - fogA)); R += (fog[0] - R) * fg; G += (fog[1] - G) * fg; Bl += (fog[2] - Bl) * fg;
            r[i] += (R - r[i]) * al; g[i] += (G - g[i]) * al; b[i] += (Bl - b[i]) * al;
        }
    }
    float[] shade(float[] m, Vector3f n, float dist) {
        float base = n.y > .01f ? 1 - (1 - n.y) * .2f : n.y < -.5f ? .5f : Math.abs(n.z) > Math.abs(n.x) ? .8f : .64f, k = m[6];
        if (model) k = n.x * n.x * .64f + n.y * n.y * (n.y > 0 ? 1 : .5f) + n.z * n.z * .8f;
        float sky = (float) java.lang.Math.pow(.82, 15 * (1 - m[5])) * day, warm = m[7] > 0 ? (float) java.lang.Math.pow(.82, 15 * (1 - m[7])) : 0;
        float[] tint = {1, 1, 1};
        if (sunny) {
            float side = .74f + .16f * (n.x * sun.x + n.z * sun.z) / (float) java.lang.Math.hypot(sun.x, sun.z), hor = 1 - Math.abs(n.y), own = n.y >= 0 ? side * hor + (1 - hor) * 1f : side * hor + (1 - hor) * .5f;
            float ao = model ? 1 : Math.min(1.12f, k / plain(n)); k = own * ao; float t = ss(.42f, .98f, k), s = m[5];
            tint = new float[]{1 + s * (.80f + .24f * t - 1), 1 + s * (.92f + .08f * t - 1), 1 + s * (1.20f - .26f * t - 1)};
        }
        float[] out = new float[3], fire = {1, .84f, .62f}; for (int i = 0; i < 3; i++) out[i] = (1 - (1 - Math.min(1, Math.max(sky, .05f))) * (1 - fire[i] * warm)) * k * tint[i]; return out;
    }
    /** Shade the mesher gave a face before corners were darkened. */
    static float plain(Vector3f n) { return n.y > .3f ? 1 : n.y < -.3f ? .5f : Math.abs(n.z) > Math.abs(n.x) ? .8f : .64f; }
    BufferedImage image(int zoom) { BufferedImage o = new BufferedImage(w * zoom, h * zoom, BufferedImage.TYPE_INT_RGB); for (int y = 0; y < h * zoom; y++) for (int x = 0; x < w * zoom; x++) { int i = y / zoom * w + x / zoom; o.setRGB(x, y, c(r[i]) << 16 | c(g[i]) << 8 | c(b[i])); } return o; }
    static int c(float v) { return Math.round(Math.clamp(0, 1, v) * 255); }
    void camera(float x, float y, float z, float yaw, float pitch, float fov) { eye.set(x, y, z); vp = new Matrix4f().perspective(Math.toRadians(fov), (float) w / h, .05f, 500).rotateX(Math.toRadians(pitch)).rotateY(Math.toRadians(yaw)); }

    // ---------- land ----------
    static final Terrain LAND = new Terrain(42); static final Map<Long, Chunk> CH = new HashMap<>(); static final Map<Long, Mesher.Mesh> ME = new HashMap<>();
    static Chunk chunk(int x, int z) { return CH.computeIfAbsent(Chunk.key(x, z), k -> LAND.generate(x, z)); }
    static Mesher.Mesh mesh(int cx, int cz) { long key = Chunk.key(cx, cz); Mesher.Mesh got = ME.get(key); if (got != null) return got;
        byte[][] a = new byte[9][], bi = new byte[9][]; int[][] s = new int[9][]; for (int i = 0; i < 9; i++) { Chunk c = chunk(cx + i % 3 - 1, cz + i / 3 - 1); a[i] = c.blocks; bi[i] = c.biomes; s[i] = c.packed(); } Mesher.Mesh m = Mesher.build(a, bi, s); ME.put(key, m); return m; }
    static Block at(int x, int y, int z) { return y < 0 || y >= Chunk.HEIGHT ? Block.AIR : chunk(x >> 4, z >> 4).get(x & 15, y, z & 15); }
    static final Set<Integer> LEAF = new HashSet<>(); static { for (Block b : Block.values()) if (b.leafy()) LEAF.add(Textures.layer(b, 1)); }
    /** Crown shading: light tops, dark undersides and hearts, and a tone of its own for each patch of crown. */
    static float[] crowns(float[] in, int cx, int cz) {
        float[] v = in.clone(); for (int k = 0; k + 4 * F <= v.length; k += 4 * F) { if (!LEAF.contains((int) (v[k + 5] + .01f))) continue;
            float mx = 0, my = 0, mz = 0; for (int i = 0; i < 4; i++) { mx += v[k + i * F] / 4; my += v[k + i * F + 1] / 4; mz += v[k + i * F + 2] / 4; }
            Vector3f n = new Vector3f(v[k + F] - v[k], v[k + F + 1] - v[k + 1], v[k + F + 2] - v[k + 2]).cross(v[k + 2 * F] - v[k], v[k + 2 * F + 1] - v[k + 1], v[k + 2 * F + 2] - v[k + 2]).normalize();
            int x = (int) Math.floor(mx - n.x * .5f) + cx * 16, y = (int) Math.floor(my - n.y * .5f), z = (int) Math.floor(mz - n.z * .5f) + cz * 16, up = 0; while (up < 5 && at(x, y + 1 + up, z).leafy()) up++; int down = 0; while (down < 4 && at(x, y - 1 - down, z).leafy()) down++;
            // how many of the eight cells around on the same level are open: rims catch light, the middle of a crown does not
            int open = 0; for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) if (!at(x + dx, y + 1, z + dz).leafy()) open++;
            float tone = 1 + .10f * (float) java.lang.Math.sin(java.lang.Math.floorDiv(x, 5) * 12.9 + java.lang.Math.floorDiv(z, 5) * 78.2);
            for (int i = 0; i < 4; i++) { float low = v[k + i * F + 1] - y; float e = up == 0 ? 1.20f + .02f * (open - 4) : up == 1 ? 1f : up == 2 ? .85f : .74f; if (n.y < .5f) e *= .90f + .12f * low; if (n.y < -.5f) e *= .82f; v[k + i * F + 7] *= e * tone; } }
        return v; }
    /** 1 at a corner of the water's surface that touches land, else 0. */
    static float[] shore(float[] v, int cx, int cz) { float[] s = new float[v.length / F]; for (int k = 0; k + 4 * F <= v.length; k += 4 * F) { float y0 = v[k + 1]; boolean top = true; for (int i = 1; i < 4; i++) top &= Math.abs(v[k + i * F + 1] - y0) < .01f; if (!top) continue; int y = (int) Math.floor(y0 - .2f);
        for (int i = 0; i < 4; i++) { int x = Math.round(v[k + i * F]) + cx * 16, z = Math.round(v[k + i * F + 2]) + cz * 16; boolean land = false; for (int c = 0; c < 4; c++) { Block b = at(x - (c & 1), y, z - (c >> 1)); land |= !b.liquid() && b.solid(); } s[k / F + i] = land ? 1 : .0001f; } } return s; }
    static int[] view(Rig g, int radius, boolean crowns, boolean foam, boolean paint) {
        int px = (int) Math.floor(g.eye.x) >> 4, pz = (int) Math.floor(g.eye.z) >> 4, quads = 0, n = 0, wq = 0; FrustumIntersection fr = new FrustumIntersection(g.vp); List<int[]> l = new ArrayList<>();
        for (int dz = -radius; dz <= radius; dz++) for (int dx = -radius; dx <= radius; dx++) { float x = (px + dx) * 16 - g.eye.x, z = (pz + dz) * 16 - g.eye.z; if (fr.testAab(x, -g.eye.y, z, x + 16, Chunk.HEIGHT - g.eye.y, z + 16)) l.add(new int[]{px + dx, pz + dz}); }
        l.sort(Comparator.comparingDouble(a -> java.lang.Math.hypot(a[0] * 16 + 8 - g.eye.x, a[1] * 16 + 8 - g.eye.z)));
        for (int[] a : l) { float[] s = mesh(a[0], a[1]).solid(); quads += s.length / F / 4; wq += mesh(a[0], a[1]).water().length / F / 4; n++; if (paint) g.draw(crowns ? crowns(s, a[0], a[1]) : s, a[0] * 16 - g.eye.x, -g.eye.y, a[1] * 16 - g.eye.z, null, 1, 1); }
        g.foam = foam; if (paint) for (int i = l.size() - 1; i >= 0; i--) { int[] a = l.get(i); float[] s = mesh(a[0], a[1]).water(); g.draw(s, a[0] * 16 - g.eye.x, -g.eye.y, a[1] * 16 - g.eye.z, null, 1, .72f, shore(s, a[0], a[1])); }
        return new int[]{n, quads, wq}; }

    // ---------- proposed models: blocks that taper ----------
    static final class Kit {
        float[] v = new float[4096]; int n; Matrix4f m = new Matrix4f();
        /** A box whose top may be smaller than its foot and moved sideways. Sizes in sixteenths. mask: faces to leave out, bit 0 top, 1 foot, 2 +z, 3 -z, 4 +x, 5 -x */
        Kit part(float x0, float z0, float x1, float z1, float y0, float X0, float Z0, float X1, float Z1, float y1, float layer, int mask) {
            float[][] a = {{x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}, {X0, y1, Z1}, {X1, y1, Z1}, {X1, y1, Z0}, {X0, y1, Z0}}; int[][] f = {{4, 5, 6, 7}, {3, 2, 1, 0}, {0, 1, 5, 4}, {2, 3, 7, 6}, {1, 2, 6, 5}, {3, 0, 4, 7}};
            for (int i = 0; i < 6; i++) if ((mask >> i & 1) == 0) quad(a[f[i][0]], a[f[i][1]], a[f[i][2]], a[f[i][3]], layer, i); return this; }
        Kit box(float x0, float y0, float z0, float x1, float y1, float z1, float layer) { return part(x0, z0, x1, z1, y0, x0, z0, x1, z1, y1, layer, 0); }
        void quad(float[] a, float[] b, float[] c, float[] d, float layer, int face) { for (float[] p : new float[][]{a, b, c, d}) { float tu = face < 2 ? p[0] : face < 4 ? (face == 2 ? p[0] : -p[0]) : (face == 4 ? -p[2] : p[2]), tv = face < 2 ? p[2] : -p[1]; if (n + F > v.length) v = Arrays.copyOf(v, v.length * 2); Vector3f q = m.transformPosition(new Vector3f(p[0], p[1], p[2])); float[] o = {q.x / 16, q.y / 16, q.z / 16, Math.clamp(-.49f, .49f, tu / 16) + .5f, Math.clamp(-.49f, .49f, tv / 16) + .5f, layer, 1, 1, 0, Mesher.NO_TINT}; System.arraycopy(o, 0, v, n, F); n += F; } }
        /** A ring or disc with straight sides; inner 0 closes it. */
        Kit ring(int sides, float outer, float inner, float y0, float y1, float layer, boolean hole) { for (int i = 0; i < sides; i++) { double a = 2 * java.lang.Math.PI * (i + .5) / sides, e = 2 * java.lang.Math.PI * (i - .5) / sides; float[] A = {(float) java.lang.Math.sin(a), (float) java.lang.Math.cos(a)}, E = {(float) java.lang.Math.sin(e), (float) java.lang.Math.cos(e)};
            quad(new float[]{E[0] * outer, y0, E[1] * outer}, new float[]{A[0] * outer, y0, A[1] * outer}, new float[]{A[0] * outer, y1, A[1] * outer}, new float[]{E[0] * outer, y1, E[1] * outer}, layer, 2);
            if (hole) quad(new float[]{A[0] * inner, y0, A[1] * inner}, new float[]{E[0] * inner, y0, E[1] * inner}, new float[]{E[0] * inner, y1, E[1] * inner}, new float[]{A[0] * inner, y1, A[1] * inner}, layer, 2);
            quad(new float[]{E[0] * outer, y1, E[1] * outer}, new float[]{A[0] * outer, y1, A[1] * outer}, new float[]{A[0] * inner, y1, A[1] * inner}, new float[]{E[0] * inner, y1, E[1] * inner}, layer, 0);
            quad(new float[]{A[0] * outer, y0, A[1] * outer}, new float[]{E[0] * outer, y0, E[1] * outer}, new float[]{E[0] * inner, y0, E[1] * inner}, new float[]{A[0] * inner, y0, A[1] * inner}, layer, 1); } return this; }
        Kit turn(float deg) { m = new Matrix4f().rotateY(Math.toRadians(deg)); return this; }
        float[] done() { return Arrays.copyOf(v, n); }
    }
    static int L(Block b, int g) { return Textures.layer(b, g); }
    static final int STEEL = L(Block.SHAFT, 1), GEAR = L(Block.COG, 1), CASE = L(Block.GEARBOX, 1), CRUSH = L(Block.CRUSHING_WHEEL, 1), WOOD = L(Block.WATER_WHEEL, 1);
    static float[] cog() { Kit k = new Kit(); k.ring(8, 2.6f, 0, -8.2f, 8.2f, STEEL, false); k.ring(8, 5.9f, 2.4f, -2.2f, 2.2f, GEAR, false); for (int i = 0; i < 8; i++) { k.m = new Matrix4f().rotateY(Math.toRadians(i * 45f)).rotateX(Math.PI_OVER_2_f); k.part(-1.7f, -1.8f, 1.7f, 1.8f, 5.2f, -.9f, -1.4f, .9f, 1.4f, 9.2f, GEAR, 2); } return k.done(); }
    static float[] large() { Kit k = new Kit(); k.ring(8, 2.6f, 0, -8.2f, 8.2f, STEEL, false); k.ring(8, 4.6f, 2.4f, -3, 3, GEAR, false); k.ring(16, 13.6f, 10.6f, -2, 2, GEAR, true); for (int i = 0; i < 4; i++) { k.m = new Matrix4f().rotateY(Math.toRadians(i * 90f)).rotateX(Math.PI_OVER_2_f); k.part(-2.2f, -1.3f, 2.2f, 1.3f, 4, -1.5f, -1.3f, 1.5f, 1.3f, 11, GEAR, 3); }
        for (int i = 0; i < 16; i++) { k.m = new Matrix4f().rotateY(Math.toRadians(i * 22.5f)).rotateX(Math.PI_OVER_2_f); k.part(-1.8f, -1.7f, 1.8f, 1.7f, 13.1f, -.9f, -1.3f, .9f, 1.3f, 16.8f, GEAR, 2); } return k.done(); }
    /** A press you can see through: foot, two posts that lean in, a beam with the shaft in it; the head hangs between. */
    static float[] press(float down) { Kit k = new Kit(); for (int s = -1; s <= 1; s += 2) k.part(s < 0 ? -8 : 4.5f, -5, s < 0 ? -4.5f : 8, 5, -8, s < 0 ? -8 : 5f, -3.6f, s < 0 ? -5f : 8, 3.6f, 1.5f, CASE, 1);
        k.part(-8, -5, 8, 5, 1.5f, -7, -4, 7, 4, 8, CASE, 0); k.box(-2, -4 - down, -2, 2, 1.6f, 2, STEEL); k.part(-4.4f, -4.4f, 4.4f, 4.4f, -7 - down, -3.2f, -3.2f, 3.2f, 3.2f, -4 - down, CRUSH, 0);
        k.m = new Matrix4f().translate(0, 4.6f, 0).rotateX(Math.PI_OVER_2_f); k.ring(8, 2.6f, 0, -8.2f, 8.2f, STEEL, false); k.ring(8, 3.7f, 0, -5.8f, 5.8f, CRUSH, false); return k.done(); }
    static float[] chest(float open) { int side = L(Block.CHEST, 1), top = L(Block.CHEST, 0); Kit k = new Kit(); k.m = new Matrix4f().translate(0, 0, 0); k.part(-6.4f, -5.4f, 6.4f, 5.4f, -8, -7, -6, 7, 6, 1, side, 0);
        for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) k.part(s * 6.2f - .9f, t * 5.2f - .9f, s * 6.2f + .9f, t * 5.2f + .9f, -8, s * 6.7f - .9f, t * 5.7f - .9f, s * 6.7f + .9f, t * 5.7f + .9f, 1.05f, STEEL, 3);
        k.m = new Matrix4f().translate(0, 1, -6).rotateX(Math.toRadians(-open)).translate(0, -1, 6); k.part(-7.4f, -6.4f, 7.4f, 6.4f, 1, -7.4f, -5.2f, 7.4f, 5.2f, 4, side, open > 0 ? 0 : 2); k.part(-7.4f, -5.2f, 7.4f, 5.2f, 4, -7.4f, -2.8f, 7.4f, 2.8f, 6, top, 2);
        for (int s = -1; s <= 1; s += 2) { k.part(s * 4.4f - .8f, -6.7f, s * 4.4f + .8f, 6.7f, 1, s * 4.4f - .8f, -5.5f, s * 4.4f + .8f, 5.5f, 4.15f, STEEL, 2); k.part(s * 4.4f - .8f, -5.5f, s * 4.4f + .8f, 5.5f, 4.15f, s * 4.4f - .8f, -3f, s * 4.4f + .8f, 3f, 6.3f, STEEL, 2); }
        k.part(-1.5f, 6.2f, 1.5f, 7.4f, -1.6f, -1.5f, 6.2f, 1.5f, 7.4f, 2.4f, STEEL, 8); return k.done(); }
    /** Two halves of a door as today, made from FittingModel. */
    static float[] door(boolean fresh, float swing) { Kit k = new Kit(); List<float[]> out = new ArrayList<>(); int s = Fittings.of(Block.DOOR, 5), layer = L(Block.DOOR, 1);
        for (int half = 0; half < 2; half++) for (FittingModel.Quad q : FittingModel.of(Block.DOOR, s | (half == 1 ? Fittings.FAR : 0))) { float[] v = new float[4 * F]; for (int i = 0; i < 4; i++) { float[] p = q.p(); float z = p[i * 5 + 2]; float[] o = {p[i * 5] - .5f, p[i * 5 + 1] + half - .5f, z, p[i * 5 + 3], p[i * 5 + 4], layer, 1, 1, 0, Mesher.NO_TINT}; System.arraycopy(o, 0, v, i * F, F); } out.add(v); }
        float[] all = new float[out.size() * 4 * F]; for (int i = 0; i < out.size(); i++) System.arraycopy(out.get(i), 0, all, i * 4 * F, 4 * F); if (!fresh) return all;
        // leaf thinner than its frame, straps and handle stand proud
        for (float y : new float[]{-2.5f, 11.5f}) k.part(-8, -.7f, 5.5f, 3.7f, y - 1.3f, -8, -.7f, 5.5f, 3.7f, y + 1.3f, STEEL, 0); k.box(4.6f, 3.4f, -1.6f, 6.4f, 6.8f, 4.6f, STEEL);
        for (int e = 0; e < 2; e++) k.part(e == 0 ? -8 : 6.8f, -.5f, e == 0 ? -6.8f : 8, 3.5f, -8, e == 0 ? -8 : 6.8f, -.5f, e == 0 ? -6.8f : 8, 3.5f, 24, L(Block.PLANKS, 1), 0); k.box(-6.8f, 22.6f, -.5f, 6.8f, 24, 3.5f, L(Block.PLANKS, 1));
        float[] add = k.done(), r = Arrays.copyOf(all, all.length + add.length); System.arraycopy(add, 0, r, all.length, add.length); return r; }
    /** Mitten fist round a handle that runs along the picture; arm goes to +y. */
    static float[] arm() { Kit k = new Kit(); int gl = Textures.GLOVE, sl = Textures.SLEEVE;
        // back of the hand, narrowing to the wrist; a row of four fingers folded over the handle; the thumb across them
        k.part(-2.6f, -2.1f, 2.6f, 2.1f, -.4f, -1.7f, -1.6f, 1.7f, 1.6f, 4.2f, gl, 3);
        float[] len = {-2.5f, -3.1f, -3f, -2.3f}; for (int i = 0; i < 4; i++) { float x = -2.75f + i * 1.4f; k.part(x + .2f, -1.9f, x + 1.1f, 1.9f, len[i], x, -2.5f, x + 1.3f, 2.5f, -.2f, gl, 0); }
        k.m = new Matrix4f().translate(-2.6f, .6f, -.2f).rotateZ(Math.toRadians(-24f)); k.part(-.7f, -.9f, .7f, .9f, -2.9f, -.9f, -1.1f, .9f, 1.1f, 1.8f, gl, 1); k.m = new Matrix4f();
        k.part(-2.4f, -2.4f, 2.4f, 2.4f, 4, -3, -3, 3, 3, 6.4f, sl, 0); k.part(-2.3f, -2.3f, 2.3f, 2.3f, 6.4f, -3.1f, -3.1f, 3.1f, 3.1f, 15, sl, 1); return k.done(); }
    static int tris(float[] v) { return v.length / F / 2; }

    static Rig hand(int item, boolean fresh, int w, int h, boolean sunny) {
        Rig g = new Rig(w, h); g.camera(-470, 62, 760, 60, 8, 70); g.sky(8); g.sunny = sunny; view(g, 7, sunny, sunny, true); Arrays.fill(g.z, 1e9f); g.fogA = 1000; g.fogB = 2000; g.model = true; g.eye.set(0, 0, 0);
        g.vp = new Matrix4f().perspective(Math.toRadians(60f), (float) w / h, .02f, 10); Swing.Kind k = Swing.Kind.of(item); double[] q = k.pose(0); boolean flat = Textures.picture(item) >= 0, tool = k != Swing.Kind.HAND;
        Vector3f o = new Vector3f((float) q[0], (float) q[1], (float) q[2]); if (fresh && !flat) o.add(.06f, -.03f, -.06f);
        Matrix3f turn = new Matrix3f().rotateZ((float) Math.toRadians(-q[5])).rotateX((float) Math.toRadians(q[3])).rotateY((float) Math.toRadians(q[4])); Vector3f back = new Vector3f(.62f, -.95f, .35f).sub(o).normalize();
        g.draw(fresh ? arm() : Models.build(Models.Part.ARM), o.x, o.y, o.z, fresh ? new Matrix3f().rotationTowards(back, new Vector3f(0, 1, 0)).rotateX(Math.PI_OVER_2_f).rotateY(Float.parseFloat(System.getProperty("roll", ".8"))) : new Matrix3f().rotationTowards(back, new Vector3f(0, 1, 0)), .5f, 1); if (item == 0) return g;
        float size = !flat ? fresh ? .19f : .26f : tool ? fresh ? .60f : .68f : .36f; Vector3f grip; if (tool) { turn.rotateZ(Math.PI_OVER_2_f / 2); grip = fresh ? new Vector3f(-.24f, -.24f, 0) : new Vector3f(-.33f, -.33f, 0); } else { turn.rotateY(flat ? -.5f : .7f); grip = new Vector3f(0, flat ? -.36f : -.62f, 0); }
        turn.transform(grip).mul(size); g.draw(flat ? Models.thick(Textures.picture(item)) : Mesher.cube(Items.block(item)), o.x - grip.x, o.y - grip.y, o.z - grip.z, turn, size, 1); return g; }

    static BufferedImage pair(String title, String note, BufferedImage a, BufferedImage b) {
        int W = a.getWidth(), H = a.getHeight(), top = 52; BufferedImage o = new BufferedImage(W * 2 + 24, H + top + 8, BufferedImage.TYPE_INT_RGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x20242A)); g.fillRect(0, 0, o.getWidth(), o.getHeight()); g.drawImage(a, 8, top, null); g.drawImage(b, W + 16, top, null); g.setColor(Color.WHITE); g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 20)); g.drawString(title, 10, 23); g.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 15)); g.setColor(new Color(0xC8CED6)); g.drawString(note, 10, 44);
        g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 15)); for (int i = 0; i < 2; i++) { int x = 8 + i * (W + 8); g.setColor(new Color(0xB0000000, true)); g.fillRect(x, top, 74, 24); g.setColor(Color.WHITE); g.drawString(i == 0 ? "BEFORE" : "AFTER", x + 8, top + 18); } return o; }
    static Rig stage(int w, int h, boolean sunny, float dist, float yaw, float pitch) { Rig g = new Rig(w, h); g.flat(0x6A7580); g.sunny = sunny; g.model = true; g.fogA = 1000; g.fogB = 2000; g.camera(0, 0, 0, yaw, pitch, 32); Vector3f e = new Vector3f(0, 0, dist).rotateX(-Math.toRadians(pitch)).rotateY(-Math.toRadians(yaw)); g.eye.set(e).add(0, .3f, 0); return g; }
    void put(float[] v, float x, float y, float z, Matrix3f t) { draw(v, x - eye.x, y - eye.y, z - eye.z, t, 1, 1); }

    public static void main(String[] a) throws Exception {
        String what = a[0]; int W = 360, H = 212;
        if (what.equals("count")) { for (Models.Part p : Models.Part.values()) System.out.println(p + " " + tris(Models.build(p))); for (Block b : new Block[]{Block.TORCH, Block.LANTERN, Block.LADDER}) System.out.println(b + " " + FittingModel.of(b, Fittings.of(b, b == Block.LADDER ? 5 : 0)).size() * 2); System.out.println("door both halves " + tris(door(false, 0)) + " new " + tris(door(true, 0)));
            for (Items.Material m : new Items.Material[]{Items.Material.IRON_PICKAXE, Items.Material.IRON_AXE, Items.Material.IRON_SWORD, Items.Material.STICK}) System.out.println("held " + m + " " + tris(Models.thick(Textures.picture(Items.of(m)))));
            System.out.println("new cog " + tris(cog()) + " large " + tris(large()) + " press " + tris(press(0)) + " chest " + tris(chest(0)) + " open " + tris(chest(60)) + " arm " + tris(arm())); return; }
        if (what.equals("views")) { Object[][] s = {{"plains", -250.5f, 71f, 191.5f}, {"forest", -359.5f, 69f, 849.5f}, {"redwood", -234.5f, 79f, 920.5f}, {"jungle", -500.5f, 91f, 509.5f}, {"desert", -527.5f, 68f, 117.5f}, {"magic forest", -3.5f, 70f, 815.5f}, {"start", 8f, 56.6f, 8f}, {"volcano", -501.5f, 68f, 605.5f}};
            for (Object[] q : s) { int[] sum = new int[3], most = new int[3]; for (int yaw = 0; yaw < 360; yaw += 45) { Rig g = new Rig(1280, 720); g.camera((float) q[1], (float) q[2], (float) q[3], yaw, 5, 70); int[] c = view(g, 12, false, false, false); for (int i = 0; i < 3; i++) { sum[i] += c[i]; most[i] = Math.max(most[i], c[i]); } } System.out.printf("%s mean chunks %d, triangles solid %,d water %,d; most %,d%n", q[0], sum[0] / 8, sum[1] / 4, sum[2] / 4, most[1] * 2); } return; }
        if (what.equals("peek")) { float[] c = new float[5]; for (int i = 0; i < 5; i++) c[i] = Float.parseFloat(a[2 + i]); for (int i = 0; i < 2; i++) { Rig g = new Rig(W, H); g.camera(c[0], c[1], c[2], c[3], c[4], 70); g.sky(c[4]); g.sunny = i == 1; view(g, 10, i == 1, i == 1, true); ImageIO.write(g.image(2), "png", new File(a[1] + i + ".png")); } return; }
        List<BufferedImage> rows = new ArrayList<>(); float[][] spots = {{205, 68, 1125, 0, 9}, {-3.5f, 74, 815.5f, 0, 12}, {-427, 54, 755, 20, 22}}; String[][] t = {
            {"1  Sun side and cool shade", "world.frag and Heaven: side faces lit by where the sun stands, shade turns blue instead of grey. No extra triangles."}, {"2  Crowns with volume", "Mesher: leaf faces lighter on top and dark in the heart and below, a tone per patch of crown. No extra triangles."}, {"3  Surf where water meets land", "Mesher writes shore = 1 into the unused fourth tint byte of the corner; world.frag draws two stepped bands. No extra triangles."}};
        if (a.length > 1) for (int i = 0; i < 3; i++) if (a.length > 2 + i) { String[] q = a[2 + i].split(","); for (int k = 0; k < 5; k++) spots[i][k] = Float.parseFloat(q[k]); }
        for (int i = 0; i < 3; i++) { BufferedImage[] im = new BufferedImage[2]; for (int j = 0; j < 2; j++) { Rig g = new Rig(W, H); g.camera(spots[i][0], spots[i][1], spots[i][2], spots[i][3], spots[i][4], 70); g.sky(spots[i][4]); g.sunny = j == 1 && i == 0; view(g, 10, j == 1 && i == 1, j == 1 && i == 2, true); im[j] = g.image(2); } rows.add(pair(t[i][0], t[i][1], im[0], im[1])); }
        { BufferedImage[] im = new BufferedImage[2]; for (int j = 0; j < 2; j++) { BufferedImage o = new BufferedImage(W * 2, H * 2, BufferedImage.TYPE_INT_RGB); Graphics2D g = o.createGraphics(); g.drawImage(hand(Items.of(Items.Material.IRON_PICKAXE), j == 1, W, H, false).image(2).getSubimage(W + 2, 0, W - 2, H * 2), 0, 0, null); g.drawImage(hand(Items.of(Block.GRASS), j == 1, W, H, false).image(2).getSubimage(W + 2, 0, W - 2, H * 2), W + 2, 0, null); im[j] = o; }
            rows.add(pair("4  A fist, and a smaller block in it", "Models.ARM: " + tris(Models.build(Models.Part.ARM)) + " to " + tris(arm()) + " triangles, once per frame. Held block .26 to .19, tool .68 to .60 and gripped higher.", im[0], im[1])); }
        { BufferedImage[] im = new BufferedImage[2]; for (int j = 0; j < 2; j++) { Rig g = stage(W, H, false, 6.3f, 24, 16); Matrix3f no = new Matrix3f(); floor(g); if (j == 0) { float[] c = Mesher.cube(Block.CHEST); g.put(c, -1.35f, 0, 0, no); g.put(c, -.05f, 0, .1f, no); g.put(door(false, 0), 1.45f, 0, -.2f, no); } else { g.put(chest(0), -1.35f, 0, 0, no); g.put(chest(62), -.05f, 0, .1f, no); g.put(door(true, 0), 1.45f, 0, -.2f, no); } im[j] = g.image(2); }
            rows.add(pair("5  Chest and door you know by their outline", "Chest 12 to " + tris(chest(0)) + " triangles with a lid that opens; door " + tris(door(false, 0)) + " to " + tris(door(true, 0)) + " with frame, straps and handle that stand proud.", im[0], im[1])); }
        { BufferedImage[] im = new BufferedImage[2]; for (int j = 0; j < 2; j++) { Rig g = stage(W, H, false, 5.8f, -18, 12); floor(g); Matrix3f lie = Models.towards(2); if (j == 0) { g.put(Models.build(Models.Part.LARGE_COG), -1.1f, .5f, 0, lie); g.put(Models.build(Models.Part.COG), .42f, .05f, .1f, new Matrix3f(lie)); g.put(Models.build(Models.Part.PRESS_CASE), 1.75f, 1, 0, lie); g.put(Models.build(Models.Part.SHAFT), 1.75f, 1, 0, lie); g.put(Models.build(Models.Part.PRESS_HEAD), 1.75f, .75f, 0, new Matrix3f()); }
                else { g.put(large(), -1.1f, .5f, 0, lie); g.put(cog(), .42f, .05f, .1f, new Matrix3f(lie)); g.put(press(3), 1.75f, 1, 0, new Matrix3f()); } im[j] = g.image(2); }
            rows.add(pair("6  Machines: real teeth, open frames", "Large cog " + tris(Models.build(Models.Part.LARGE_COG)) + " to " + tris(large()) + " triangles, cog " + tris(Models.build(Models.Part.COG)) + " to " + tris(cog()) + ", press " + (tris(Models.build(Models.Part.PRESS_CASE)) + tris(Models.build(Models.Part.PRESS_HEAD)) + 12) + " to " + tris(press(0)) + ".", im[0], im[1])); }
        int wide = rows.get(0).getWidth(), tall = rows.stream().mapToInt(BufferedImage::getHeight).sum(); BufferedImage o = new BufferedImage(wide, tall, BufferedImage.TYPE_INT_RGB); int y = 0; for (BufferedImage r : rows) { o.createGraphics().drawImage(r, 0, y, null); y += r.getHeight(); } ImageIO.write(o, "png", new File(a.length > 1 ? a[1] : "sheet.png"));
    }
    static void floor(Rig g) { float[] c = Mesher.cube(Block.PLANKS); for (int x = -4; x <= 4; x++) for (int z = -4; z <= 2; z++) g.put(c, x, -1, z, new Matrix3f()); }
}
