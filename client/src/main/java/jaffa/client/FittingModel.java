package jaffa.client;

import jaffa.core.*;
import java.util.*;

/** What torches, lanterns, doors, ladders and beds look like. No OpenGL in it; the {@link Mesher} adds light. */
final class FittingModel {
    /** Four corners as x y z u v, running from bottom left anticlockwise as seen from the front. The face tells how it is shaded: 0 up, 1 down, 2 south, 3 north, 4 east, 5 west. */
    record Quad(int face, float[] p) {}
    private static final int[][] N = {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}};
    /** Faces in the order of {@link Funnels#SIDES}. */
    private static final int[] FACE = {1, 0, 4, 5, 2, 3};
    private final List<Quad> out = new ArrayList<>();
    private FittingModel() {}

    static List<Quad> of(Block b, int s) {
        FittingModel m = new FittingModel(); int side = Fittings.side(s); int[] d = Funnels.SIDES[side];
        switch (b) {
            case TORCH -> m.torch(d, side);
            case LANTERN -> m.lantern(side == 1 ? .3f : 0);
            case LADDER -> m.wall(side, .07f);
            case DOOR -> m.door(Fittings.panel(s), (s & Fittings.FAR) != 0);
            case BED -> m.bed(side, (s & Fittings.FAR) != 0);
            default -> { }
        }
        return m.out;
    }

    private void both(int face, float... p) {
        out.add(new Quad(face, p)); float[] q = new float[20]; for (int i = 0; i < 4; i++) System.arraycopy(p, (3 - i) * 5, q, i * 5, 5); out.add(new Quad(face ^ 1, q));
    }
    /** Two crossed pictures, leaning out from a wall. */
    private void torch(int[] d, int side) {
        // Only the middle of the picture, so that nothing reaches far into the wall.
        float a = 11 / 32f, b = 21 / 32f, w = .125f, h = .8f, low = side == 0 ? 0 : .14f, x = .5f + (side == 0 ? 0 : d[0] * .44f), z = .5f + (side == 0 ? 0 : d[2] * .44f), tx = .5f + (side == 0 ? 0 : d[0] * .2f), tz = .5f + (side == 0 ? 0 : d[2] * .2f);
        both(2, x - w, low, z, a, 1, x + w, low, z, b, 1, tx + w, low + h, tz, b, 0, tx - w, low + h, tz, a, 0);
        both(4, x, low, z + w, a, 1, x, low, z - w, b, 1, tx, low + h, tz - w, b, 0, tx, low + h, tz + w, a, 0);
    }
    private void lantern(float y) {
        // Picture: roof, glass and foot from 7 to 25 across and 7 to 32 down, the ring above.
        float u0 = 5 / 32f, u1 = 27 / 32f, a = .5f - 5 / 16f, b = .5f + 5 / 16f, h = .55f;
        for (int f = 2; f < 6; f++) box(f, a, y, a, b, y + h, b, u0, 8 / 32f, u1, 1);
        box(0, a, y, a, b, y + h * .92f, b, 9 / 32f, 9 / 32f, 23 / 32f, 12 / 32f); box(1, a, y, a, b, y + h, b, 7 / 32f, 28 / 32f, 25 / 32f, 1);
        float t = y + h; both(2, .3f, t, .5f, 8 / 32f, 8 / 32f, .7f, t, .5f, 24 / 32f, 8 / 32f, .7f, t + .16f, .5f, 24 / 32f, 0, .3f, t + .16f, .5f, 8 / 32f, 0);
    }
    /** A picture flat before a wall. */
    private void wall(int side, float off) {
        switch (side) {
            case 2 -> both(4, 1 - off, 0, 1, 0, 1, 1 - off, 0, 0, 1, 1, 1 - off, 1, 0, 1, 0, 1 - off, 1, 1, 0, 0);
            case 3 -> both(4, off, 0, 1, 0, 1, off, 0, 0, 1, 1, off, 1, 0, 1, 0, off, 1, 1, 0, 0);
            case 4 -> both(2, 0, 0, 1 - off, 0, 1, 1, 0, 1 - off, 1, 1, 1, 1, 1 - off, 1, 0, 0, 1, 1 - off, 0, 0);
            default -> both(2, 0, 0, off, 0, 1, 1, 0, off, 1, 1, 1, 1, off, 1, 0, 0, 1, off, 0, 0);
        }
    }
    private void door(int panel, boolean upper) {
        float t = 3 / 16f, x0 = panel == 2 ? 1 - t : 0, x1 = panel == 3 ? t : 1, z0 = panel == 4 ? 1 - t : 0, z1 = panel == 5 ? t : 1, v = upper ? 0 : .5f;
        for (int f = 0; f < 6; f++) {
            boolean flat = f == FACE[panel] || f == FACE[panel ^ 1];
            if (f == (upper ? 1 : 0)) continue; // where the halves meet
            if (flat) box(f, x0, 0, z0, x1, 1, z1, .25f, v, .75f, v + .5f); else if (f < 2) box(f, x0, 0, z0, x1, 1, z1, .26f, .01f, .74f, .04f); else box(f, x0, 0, z0, x1, 1, z1, .26f, v, .32f, v + .5f);
        }
    }
    private void bed(int side, boolean head) {
        float[] wood = {.06f, .4f, .1f, .9f}, white = {.18f, .44f, .36f, .52f}, red = {.5f, .55f, .85f, .72f};
        // Frame, mattress, then the board at the end; measured along the bed from the seam to the end.
        part(side, head, 0, .94f, .19f, .31f, 0, wood); part(side, head, 0, .94f, .31f, .56f, .04f, head ? white : red);
        if (head) part(side, true, 0, .3f, .3f, .575f, .03f, red);
        part(side, head, .88f, 1, 0, head ? .95f : .7f, 0, wood);
    }
    /** @param in how much narrower on both sides */
    private void part(int side, boolean head, float from, float to, float low, float high, float in, float[] uv) {
        int[] d = Funnels.SIDES[head ? side : side ^ 1]; float a = d[0] + d[2] > 0 ? from : 1 - to, b = d[0] + d[2] > 0 ? to : 1 - from; boolean x = d[0] != 0;
        for (int f = 0; f < 6; f++) box(f, x ? a : in, low, x ? in : a, x ? b : 1 - in, high, x ? 1 - in : b, uv[0], uv[1], uv[2], uv[3]);
    }
    /** One face of a box, with a part of the picture stretched over it. */
    static Quad side(int f, float x0, float y0, float z0, float x1, float y1, float z1, float u0, float v0, float u1, float v1) {
        int nx = N[f][0], ny = N[f][1], nz = N[f][2], uy = ny == 0 ? 1 : 0, uz = -ny, rx = uy * nz - uz * ny, ry = uz * nx, rz = -uy * nx; float[] p = new float[20];
        for (int k = 0; k < 4; k++) {
            int r = k == 1 || k == 2 ? 1 : -1, u = k >= 2 ? 1 : -1, dx = nx + r * rx, dy = ny + r * ry + u * uy, dz = nz + r * rz + u * uz;
            p[k * 5] = dx > 0 ? x1 : x0; p[k * 5 + 1] = dy > 0 ? y1 : y0; p[k * 5 + 2] = dz > 0 ? z1 : z0; p[k * 5 + 3] = r > 0 ? u1 : u0; p[k * 5 + 4] = u > 0 ? v0 : v1;
        }
        return new Quad(f, p);
    }
    private void box(int f, float x0, float y0, float z0, float x1, float y1, float z1, float u0, float v0, float u1, float v1) { out.add(side(f, x0, y0, z0, x1, y1, z1, u0, v0, u1, v1)); }
}
