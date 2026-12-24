package jaffa.client;

import static org.lwjgl.opengl.GL33C.*;
import java.util.*;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

/**
 * Draws the interface straight onto the window, over the finished picture of the world, so that letters stay sharp in every look.
 * Letters and things are kept as small pictures; everything goes out as one list of quads in a single call.
 */
final class Paint implements Ui {
    /** Draws the model of a thing with this matrix; only needed once for each thing and size. */
    interface Models { void draw(int item, int shape, float size, Matrix4f m); }
    /** Draws a player with this matrix, in blocks from the feet. */
    interface Dolls { void draw(jaffa.core.Avatar a, Figure.Pose pose, double turn, Matrix4f m); }
    /** Room for {@link #need} pixels across and this many down. */
    private static final int HIGH = 210, CELL_W = 8, CELL_H = 12, ROW = 32, LETTERS = 256, ICONS = 2048, SCRATCH = 512, INTS = 6;
    private static final class Quads {
        int[] d = new int[4096]; int n;
        void corner(float x, float y, float u, float v, int argb, int from) {
            if (n + INTS > d.length) d = Arrays.copyOf(d, d.length * 2);
            d[n++] = Float.floatToRawIntBits(x); d[n++] = Float.floatToRawIntBits(y); d[n++] = Float.floatToRawIntBits(u); d[n++] = Float.floatToRawIntBits(v); d[n++] = argb & 0xFF00FF00 | argb >> 16 & 255 | (argb & 255) << 16; d[n++] = Float.floatToRawIntBits(from);
        }
        void box(float a, float b, float c, float e, float u0, float v0, float u1, float v1, int argb, int from) { corner(a, b, u0, v0, argb, from); corner(c, b, u1, v0, argb, from); corner(c, e, u1, v1, argb, from); corner(a, e, u0, v1, argb, from); }
        void add(Quads o) { if (n + o.n > d.length) d = Arrays.copyOf(d, Math.max(d.length * 2, n + o.n)); System.arraycopy(o.d, 0, d, n, o.n); n += o.n; o.n = 0; }
    }
    private record Kept(int x, int y, int size) {}

    private final Shader glass = new Shader("glass.vert", "glass.frag"), edge = new Shader("image.vert", "edge.frag"); private final Models models; private final Dolls dolls;
    private final int vao = glGenVertexArrays(), vbo = glGenBuffers(), empty = glGenVertexArrays(), letters = picture(LETTERS), icons = picture(ICONS), scratch = picture(SCRATCH), mapTexture = glGenTextures(), iconsTo = target(icons), scratchTo = target(scratch);
    private final Quads out = new Quads(), fills = new Quads(), things = new Quads(), words = new Quads();
    private final Map<Character, Integer> cells = new HashMap<>(); private final Map<Long, Kept> kept = new HashMap<>(); private int atX, atY, rowHigh; private boolean full, mapReady;
    private int w = 1280, h = 720; private java.nio.IntBuffer sent;
    /** How many interface pixels a screen wants across: windows of the game need more than what lies on the view while playing. */
    int need = 250;
    /** Smaller letters and more room; still as large as guides for readable text ask. */
    boolean small;

    Paint(int quadIndices, Models models, Dolls dolls) {
        this.models = models; this.dolls = dolls; glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER, vbo); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, quadIndices);
        glEnableVertexAttribArray(0); glVertexAttribPointer(0, 2, GL_FLOAT, false, INTS * 4, 0); glEnableVertexAttribArray(1); glVertexAttribPointer(1, 2, GL_FLOAT, false, INTS * 4, 8);
        glEnableVertexAttribArray(2); glVertexAttribPointer(2, 4, GL_UNSIGNED_BYTE, true, INTS * 4, 16); glEnableVertexAttribArray(3); glVertexAttribPointer(3, 1, GL_FLOAT, false, INTS * 4, 20);
        alphabet(); int program = glGetProgram(glass); glUniform1i(glGetUniformLocation(program, "uLetters"), 0); glUniform1i(glGetUniformLocation(program, "uIcons"), 1); glUniform1i(glGetUniformLocation(program, "uMap"), 2);
    }
    private static int glGetProgram(Shader s) { s.use(); return glGetInteger(GL_CURRENT_PROGRAM); }
    private static int picture(int size) { int t = glGenTextures(); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, t); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, size, size, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0); nearest(); return t; }
    private static void nearest() { glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST); }
    private static int target(int texture) { int f = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, f); glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texture, 0); glBindFramebuffer(GL_FRAMEBUFFER, 0); return f; }

    /** Four kinds of every sign: with a shadow, bare, with an edge all round, and small figures with an edge. */
    private void alphabet() {
        int i = 0; for (char c : Font.signs()) cells.put(c, i++); if (i > 2 * ROW * 2) throw new IllegalStateException("too many signs");
        int[] px = new int[LETTERS * LETTERS];
        cells.forEach((c, n) -> { for (int kind = 0; kind < 4; kind++) {
            boolean few = kind == 3; if (few && !(c >= '0' && c <= '9' || c == 'K')) continue; int ox = n % ROW * CELL_W + 1, oy = (n / ROW + kind * 4) * CELL_H + 1;
            for (int pass = 0; pass < 2; pass++) for (int y = 0; y < 9; y++) for (int x = 0; x < 5; x++) if (few ? Font.smallDot(c, x, y) : Font.dot(c, x, y)) {
                if (pass == 1) px[(oy + y) * LETTERS + ox + x] = -1; else if (kind == 0) px[(oy + y + 1) * LETTERS + ox + x + 1] = Theme.INK; else if (kind > 1) for (int dy = -1; dy < 2; dy++) for (int dx = -1; dx < 2; dx++) px[(oy + y + dy) * LETTERS + ox + x + dx] = Theme.INK;
            }
        } });
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, letters); glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, LETTERS, LETTERS, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, px);
    }

    /** Real pixels per interface pixel: a whole number whenever everything still fits. */
    private float unit() { return unit(w, h, need, small); }
    static float unit(int w, int h, int need, boolean small) { float s = Math.min((float) w / need, (float) h / HIGH); if (s < 1) return s; int n = (int) s; return small ? Math.min(n, Math.max((n * 2 + 1) / 3, (h + 539) / 540)) : n; }
    /** The same, worked out once for each frame. */
    private float u = 1;
    @Override public float width() { return w / unit(); }
    @Override public float height() { return h / unit(); }

    void begin(int winW, int winH) { w = winW; h = winH; u = unit(); if (full) { full = false; kept.clear(); atX = atY = rowHigh = 0; } }
    /** Sends everything to the window. */
    void end() { send(); }
    private void send() {
        layer(); if (out.n == 0) return;
        glBindFramebuffer(GL_FRAMEBUFFER, 0); glViewport(0, 0, w, h); glDisable(GL_DEPTH_TEST); glDisable(GL_CULL_FACE); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glActiveTexture(GL_TEXTURE2); glBindTexture(GL_TEXTURE_2D, mapTexture); glActiveTexture(GL_TEXTURE1); glBindTexture(GL_TEXTURE_2D, icons); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, letters);
        glass.use().set("uSize", w, h); glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER, vbo); if (sent == null || sent.capacity() < out.n) { MemoryUtil.memFree(sent); sent = MemoryUtil.memAllocInt(out.d.length); } sent.clear(); sent.put(out.d, 0, out.n).flip(); glBufferData(GL_ARRAY_BUFFER, sent, GL_STREAM_DRAW);
        glDrawElements(GL_TRIANGLES, out.n / INTS / 4 * 6, GL_UNSIGNED_INT, 0); out.n = 0; glDisable(GL_BLEND); glEnable(GL_CULL_FACE);
    }
    @Override public void layer() { out.add(fills); out.add(things); out.add(words); }

    @Override public void fill(float x, float y, float fw, float fh, int argb) { float s = u; fills.box(Math.round(x * s), Math.round(y * s), Math.round((x + fw) * s), Math.round((y + fh) * s), 0, 0, 0, 0, argb, 0); }
    @Override public void quad(int argb, float... xy) { float s = u; for (int i = 0; i < 8; i += 2) words.corner(xy[i] * s, xy[i + 1] * s, 0, 0, argb, 0); }
    private void letter(char c, int kind, float x, float y, int argb) {
        int n = cells.getOrDefault(c, cells.get('?')); float s = u, px = Math.round(x * s), py = Math.round(y * s), left = n % ROW * CELL_W, v = (n / ROW + kind * 4) * CELL_H, k = 1f / LETTERS;
        words.box(px - s, py - s, px + (CELL_W - 1) * s, py + (CELL_H - 1) * s, left * k, v * k, (left + CELL_W) * k, (v + CELL_H) * k, argb, 1);
    }
    private void write(String t, int kind, float x, float y, int argb) { x = (float) Math.floor(x); y = (float) Math.floor(y); for (int i = 0; i < t.length(); i++) { char c = t.charAt(i); if (c != ' ') letter(c, kind, x, y, argb); x += Font.width(c) + 1; } }
    @Override public void text(String t, float x, float y, int argb) { write(t, 0, x, y, argb); }
    @Override public void bare(String t, float x, float y, int argb) { write(t, 1, x, y, argb); }
    @Override public void sign(char c, float x, float y, int argb) { letter(c, 2, x, y, argb); }
    @Override public void count(int n, float right, float y, int argb) { String t = Font.count(n); for (int i = 0; i < t.length(); i++) letter(t.charAt(i), 3, right - (t.length() - i) * 4 + 1, y, argb); }

    /** New dots for the map, n by n. */
    void map(int[] pixels, int n) {
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, mapTexture);
        if (mapReady) glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, n, n, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, pixels); else { mapReady = true; glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, n, n, 0, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, pixels); nearest(); }
    }
    @Override public void map(float x, float y, float size) { float s = u; if (mapReady) things.box(Math.round(x * s), Math.round(y * s), Math.round((x + size) * s), Math.round((y + size) * s), 0, 0, 1, 1, -1, 3); }

    @Override public void icon(int item, float cx, float cy, float size, float alpha) { icon(item, 0, cx, cy, size, alpha); }
    @Override public void icon(int item, int shape, float cx, float cy, float size, float alpha) {
        if (item == 0) return; float s = u; int px = Math.max(4, Math.round(size * s)); long key = (long) item << 32 | (long) shape << 12 | px; Kept k = kept.get(key); if (k == null && (k = keep(item, shape, px, s)) != null) kept.put(key, k); if (k == null) return;
        float x = Math.round(cx * s - k.size / 2f), y = Math.round(cy * s - k.size / 2f), n = 1f / ICONS; things.box(x, y, x + k.size, y + k.size, k.x * n, (k.y + k.size) * n, (k.x + k.size) * n, k.y * n, Math.round(alpha * 255) << 24 | 0xFFFFFF, 2);
    }
    @Override public void avatar(jaffa.core.Avatar a, float x, float y, float bw, float bh, float size, float middle, double turn, Figure.Pose pose) {
        send(); float s = unit(), k = size * s * 16; glBindFramebuffer(GL_FRAMEBUFFER, 0); glViewport(0, 0, w, h);
        glEnable(GL_SCISSOR_TEST); glScissor(Math.round(x * s), h - Math.round((y + bh) * s), Math.round(bw * s), Math.round(bh * s)); glDepthMask(true); glEnable(GL_DEPTH_TEST); glDisable(GL_BLEND); glClear(GL_DEPTH_BUFFER_BIT);
        dolls.draw(a, pose, turn, new Matrix4f().ortho(0, w, h, 0, -2000, 2000).translate((x + bw / 2) * s, (y + bh / 2) * s, 0).scale(k, -k, k).rotateX((float) Math.toRadians(8)).translate(0, -middle / 16, 0));
        glDisable(GL_DEPTH_TEST); glDisable(GL_SCISSOR_TEST);
    }
    /** Draws a thing aside, then puts it with its edge among the others. Null, for one frame, when there is no room left. */
    private Kept keep(int item, int shape, int px, float s) {
        int e = Math.max(1, Math.round(s * .6f)), size = Math.min(SCRATCH, (int) Math.ceil(px * 1.15) + 2 * e + 2); if (full) return null;
        if (atX + size > ICONS) { atX = 0; atY += rowHigh; rowHigh = 0; } if (atY + size > ICONS) { full = true; return null; }
        glDisable(GL_BLEND); glDisable(GL_DEPTH_TEST); glBindFramebuffer(GL_FRAMEBUFFER, scratchTo); glViewport(0, 0, size, size); glClearColor(0, 0, 0, 0); glClear(GL_COLOR_BUFFER_BIT);
        models.draw(item, shape, px, new Matrix4f().ortho(0, size, size, 0, -512, 512).translate(size / 2f, size / 2f, 0));
        glDisable(GL_CULL_FACE); glBindFramebuffer(GL_FRAMEBUFFER, iconsTo); glViewport(atX, atY, size, size); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, scratch);
        edge.use().set("uBox", -1, 1, 1, -1).set("uAt", atX, atY).set("uEdge", (float) e); glBindVertexArray(empty); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        Kept k = new Kept(atX, atY, size); atX += size; rowHigh = Math.max(rowHigh, size); return k;
    }
}
