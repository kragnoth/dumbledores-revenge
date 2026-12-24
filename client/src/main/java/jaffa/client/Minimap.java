package jaffa.client;

import jaffa.core.*;
import java.util.*;

/** The land from above, north up. Each chunk is looked at once and again after it changes. */
final class Minimap {
    static final int SIZE = 72;
    private record Tile(int[] colour, int[] height) {}
    private final Map<Long, Tile> tiles = new HashMap<>();
    final int[] pixels = new int[SIZE * SIZE];
    /** Blocks per dot; 0 hides the map. */
    int scale = 1;
    private double wait;

    void zoom() { scale = scale == 0 ? 1 : scale == 4 ? 0 : scale * 2; wait = 0; }

    /** The next {@link #update} looks anew. */
    void again() { wait = 0; }

    /** Returns true when the picture changed. */
    boolean update(ClientWorld cw, double x, double z, double dt) {
        for (long k : cw.mapDirty) tiles.remove(k);
        cw.mapDirty.clear();
        if (scale == 0 || (wait -= dt) > 0) return false;
        wait = .12; int px = (int) Math.floor(x), pz = (int) Math.floor(z);
        for (int j = 0; j < SIZE; j++) for (int i = 0; i < SIZE; i++) {
            int bx = px + (i - SIZE / 2) * scale, bz = pz + (j - SIZE / 2) * scale; Tile t = tile(cw, bx >> 4, bz >> 4);
            if (t == null) { pixels[j * SIZE + i] = 0xFF16181C; continue; }
            int at = (bz & 15) << 4 | bx & 15, h = t.height[at]; Tile n = tile(cw, bx >> 4, bz - scale >> 4); int north = n == null ? h : n.height[(bz - scale & 15) << 4 | bx & 15];
            pixels[j * SIZE + i] = shade(t.colour[at], h > north ? 1.18f : h < north ? .8f : 1);
        }
        return true;
    }
    private Tile tile(ClientWorld cw, int cx, int cz) {
        long key = Chunk.key(cx, cz); Tile t = tiles.get(key); if (t != null) return t;
        Chunk c = cw.world.chunk(cx, cz); if (c == null) return null;
        t = new Tile(new int[256], new int[256]);
        for (int i = 0; i < 256; i++) {
            int y = Chunk.HEIGHT - 1; Block b; while ((b = c.get(i & 15, y, i >> 4)) == Block.AIR || b == Block.TALL_GRASS || b == Block.VINES) if (--y <= 0) break;
            Biome at = Biome.of(c.biomes[i]); int rgb = Textures.average(b);
            if (b.tint != Block.Tint.NONE) rgb = b.tint == Block.Tint.GRASS ? at.grass : b.tint == Block.Tint.FOLIAGE ? at.leaves : at.water;
            if (b.fluid() == Block.WATER) { int deep = 0; while (y - deep > 1 && deep < 12 && c.get(i & 15, y - deep, i >> 4).liquid()) deep++; rgb = shade(rgb, 1.35f - deep * .05f); }
            t.colour[i] = 0xFF000000 | rgb; t.height[i] = y;
        }
        tiles.put(key, t); if (tiles.size() > 3000) tiles.clear();
        return t;
    }
    /** In the upper right corner. @param below lines under it. Returns its left edge. */
    float draw(Ui ui, float yaw, String... below) {
        if (scale == 0) return ui.width(); float x = ui.width() - SIZE - 6, y = 6, cx = x + SIZE / 2f, cy = y + SIZE / 2f; ui.panel(x - 1, y - 1, SIZE + 2, SIZE + 2); ui.map(x, y, SIZE); ui.layer(); ui.text("N", cx - 2, y + 1, Theme.WHITE);
        // The player: an arrow that points where they look, dark edge first.
        double a = Math.toRadians(yaw); float sin = (float) Math.sin(a), cos = (float) Math.cos(a);
        for (int pass = 0; pass < 2; pass++) for (int side = -1; side <= 1; side += 2) { float k = pass == 0 ? 1.55f : 1; float[] p = {0, -4, 2.6f * side, 3, 0, 1.6f, 0, 1.6f}, q = new float[8]; for (int i = 0; i < 8; i += 2) { q[i] = cx + (p[i] * cos - p[i + 1] * sin) * k; q[i + 1] = cy + (p[i] * sin + p[i + 1] * cos) * k; } ui.quad(pass == 0 ? Theme.INK : Theme.WHITE, q); }
        for (int i = 0; i < below.length; i++) ui.right(below[i], ui.width() - 5, y + SIZE + 5 + i * Ui.LINE, i == 0 ? Theme.TEXT : Theme.QUIET);
        return x - 3;
    }
    private static int shade(int c, float k) { int r = (int) Math.min(255, (c >> 16 & 255) * k), g = (int) Math.min(255, (c >> 8 & 255) * k), b = (int) Math.min(255, (c & 255) * k); return 0xFF000000 | r << 16 | g << 8 | b; }
}
