package jaffa.client;

import jaffa.core.*;
import java.util.*;

/** What a pan or pot on a furnace looks like, all from its note. No OpenGL in it; the {@link Mesher} adds light. */
final class CookwareModel {
    /** @param picture 0 iron, 1 copper, 2 food, as in {@link Block#COOKWARE}  @param colour the picture is mixed with, 0x7F7F7F for as it is */
    record Part(FittingModel.Quad quad, int picture, int colour) {}
    private static final int PLAIN = 0x7F7F7F, RIM = 0xC8C8C8;
    /** Raw, now is the time, golden, brown; apples, then greens. */
    private static final int[][] FRIED = {{0x9E2A22, 0xC98A3A, 0xE8A81E, 0x7A4A22}, {0x4E8A2C, 0xA8A23A, 0xE0B02A, 0x6A5A22}};
    private static final int[] DISH = {0x9C1F38, 0xB8401A, 0x7E4A22, 0xD9C48E, 0xB8702C, 0x6A4490}; private static final int WATER = 0x5E8FA8;
    private static final float[][] SPOTS = {{.24f, .24f}, {.53f, .5f}, {.52f, .22f}, {.23f, .53f}};
    private final List<Part> out = new ArrayList<>(); private final int way;
    private CookwareModel(int way) { this.way = way; }

    static List<Part> of(int note) { CookwareModel m = new CookwareModel(Cookware.way(note)); if (Cookware.kind(note) == Cookware.Kind.PAN) m.pan(note); else m.pot(note); return m.out; }

    /** What to say about a pan or pot. @param fire whether the furnace below burns */
    static List<String> says(int note, boolean fire) {
        List<String> out = new ArrayList<>(); boolean pan = Cookware.kind(note) == Cookware.Kind.PAN; int n = Cookware.count(note); Cooking.Dish d = Cookware.dish(note); out.add(pan ? "pan" : "pot");
        if (d != null) out.add(Ui.nice(d.name()) + (Cookware.done(note) ? ", " + n + (n == 1 ? " bowl" : " bowls") : ""));
        if (n == 0) out.add(pan ? "right click with fruit or greens" : "right click with 2 to 4 pieces of food");
        else if (Cookware.done(note)) out.add("ready, right click to take");
        else if (!pan && n < Cookware.LEAST) out.add("one thing is no meal, add another");
        else if (Cookware.working(note) && !fire) out.add("cold stove, it wants fuel");
        else if (pan) out.add(Cookware.look(note) == Cookware.FLIP_NOW ? "flip it! right click" : Cookware.look(note) == Cookware.GOLDEN ? "golden" : "frying");
        else out.add(Cookware.working(note) ? "simmering, hands off" : n + " of " + Cookware.MOST + ", the lid goes on soon");
        return out;
    }
    private void pan(int note) {
        wall(0, .4f, .44f, 0, .13f, false); wall(0, .4f, .4f, .03f, .13f, true); disc(0, PLAIN, .4f, .03f, 0); rim(0, .4f, .44f, .13f);
        // The handle, out over the edge of the furnace.
        box(0, PLAIN, .45f, .09f, .84f, .55f, .13f, 1.22f, 0b111011, .1f, .5f, .9f, .6f);
        int colour = soft(FRIED[Cookware.greens(note) ? 1 : 0][Math.min(3, Cookware.look(note))]);
        for (int i = 0; i < Math.min(Cookware.count(note), SPOTS.length); i++) { float x = SPOTS[i][0], z = SPOTS[i][1]; box(2, colour, x, .03f, z, x + .23f, .1f, z + .23f, 0b111101, i % 2 * .5f, i / 2 * .5f, i % 2 * .5f + .5f, i / 2 * .5f + .5f); }
    }
    private void pot(int note) {
        // Narrow foot, wide belly, a neck that draws in.
        wall(1, .3f, .42f, 0, .22f, false); wall(1, .42f, .35f, .22f, .46f, false); rim(1, .31f, .35f, .46f); wall(1, .31f, .31f, .1f, .46f, true);
        int n = Cookware.count(note); Cooking.Dish d = Cookware.dish(note); float at = n == 0 ? .1f : .16f + .05f * n;
        disc(n == 0 ? 1 : 2, n == 0 ? PLAIN : soft(d == null ? WATER : DISH[d.ordinal()]), .31f, at, 0);
        for (float x : new float[]{.03f, .86f}) box(1, PLAIN, x, .24f, .42f, x + .11f, .31f, .58f, 0b111111, .1f, .4f, .4f, .6f);
        // Open while there is still room for something, shut while it cooks, pushed aside when it is done.
        if (n > 0 && !Cookware.working(note) && !Cookware.done(note)) return;
        float off = Cookware.done(note) ? -.26f : 0; z = off; wall(1, .35f, .35f, .46f, .5f, false); wall(1, .35f, .12f, .5f, .56f, false); disc(1, PLAIN, .12f, .56f, 0); if (off != 0) disc(1, PLAIN, .35f, .465f, 1); z = 0;
        box(0, PLAIN, .45f, .56f, .45f + off, .55f, .62f, .55f + off, 0b111101, .4f, .1f, .6f, .3f);
    }
    /** The food picture is light grey, and 0x7F is as bright as the picture. */
    private static int soft(int c) { return (c >> 16 & 255) * 5 / 8 << 16 | (c >> 8 & 255) * 5 / 8 << 8 | (c & 255) * 5 / 8; }

    // ---- eight-sided things round the middle of the cell ----

    private float z;
    private static final int[] SIDES = {2, 2, 2, 5, 3, 3, 3, 4};
    /** One corner; they go round clockwise as seen from above. */
    private float[] corner(int k, float r, float y, float u, float v) { double a = Math.PI * (2 * k + 1) / 8; return new float[]{.5f + r * 1.08f * (float) Math.cos(a), y, .5f + z + r * 1.08f * (float) Math.sin(a), u, v}; }
    private void face(int f, int picture, int colour, float[]... c) { float[] p = new float[20]; for (int i = 0; i < 4; i++) System.arraycopy(c[i], 0, p, i * 5, 5); out.add(new Part(turned(new FittingModel.Quad(f, p)), picture, colour)); }
    private void wall(int picture, float below, float above, float low, float high, boolean inside) {
        for (int k = 0; k < 8; k++) { int a = inside ? k : k + 1, b = inside ? k + 1 : k; float u = k % 2 * .4f, v = 1 - high, w = 1 - low; int side = SIDES[k]; face(inside ? side ^ 1 : side, picture, PLAIN, corner(a, below, low, u, w), corner(b, below, low, u + .4f, w), corner(b, above, high, u + .4f, v), corner(a, above, high, u, v)); }
    }
    /** Worn bright. */
    private void rim(int picture, float in, float to, float y) { for (int k = 0; k < 8; k++) face(0, picture, RIM, corner(k + 1, to, y, 0, .1f), corner(k, to, y, .4f, .1f), corner(k, in, y, .4f, 0), corner(k + 1, in, y, 0, 0)); }
    /** @param f 0 seen from above, 1 from below */
    private void disc(int picture, int colour, float r, float y, int f) {
        for (int[] q : new int[][]{{7, 6, 5, 4}, {7, 4, 3, 0}, {3, 2, 1, 0}}) { float[][] c = new float[4][]; for (int i = 0; i < 4; i++) { float[] p = corner(q[f == 0 ? i : 3 - i], r, y, 0, 0); p[3] = p[0]; p[4] = Math.max(0, Math.min(1, p[2] - z)); c[i] = p; } face(f, picture, colour, c); }
    }
    /** @param faces one bit for each, in the order of {@link FittingModel.Quad} */
    private void box(int picture, int colour, float x0, float y0, float z0, float x1, float y1, float z1, int faces, float u0, float v0, float u1, float v1) {
        for (int f = 0; f < 6; f++) if ((faces >> f & 1) != 0) out.add(new Part(turned(FittingModel.side(f, x0, y0, z0, x1, y1, z1, u0, v0, u1, v1)), picture, colour));
    }
    /** Everything above is drawn with the handle to the south; ways are east, west, south, north. */
    private FittingModel.Quad turned(FittingModel.Quad q) {
        if (way == 2) return q;
        float[] p = q.p().clone(); int face = q.face();
        for (int i = 0; i < p.length; i += 5) { float x = p[i], z = p[i + 2]; p[i] = way == 0 ? z : way == 1 ? 1 - z : 1 - x; p[i + 2] = way == 0 ? 1 - x : way == 1 ? x : 1 - z; }
        // south 2, north 3, east 4, west 5
        int[] to = way == 0 ? new int[]{4, 5, 3, 2} : way == 1 ? new int[]{5, 4, 2, 3} : new int[]{3, 2, 5, 4}; return new FittingModel.Quad(face < 2 ? face : to[face - 2], p);
    }
}
