package jaffa.core;

import java.util.HashMap;
import java.util.Map;

/** Loaded chunks, addressed by world coordinates. Each side of the game keeps its own copy. Not thread-safe. */
public final class World {
    public final Map<Long, Chunk> chunks = new HashMap<>();

    public Chunk chunk(int cx, int cz) { return chunks.get(Chunk.key(cx, cz)); }
    public Chunk chunkAt(int x, int z) { return chunk(x >> 4, z >> 4); }
    public void put(Chunk c) { chunks.put(Chunk.key(c.cx, c.cz), c); }

    /** Air above and below the world and in chunks that are not loaded. */
    public Block get(int x, int y, int z) {
        if (y < 0 || y >= Chunk.HEIGHT) return Block.AIR;
        Chunk c = chunkAt(x, z);
        return c == null ? Block.AIR : c.get(x & 15, y, z & 15);
    }

    /** 0 for whole blocks, see {@link Shapes}. */
    public int shape(int x, int y, int z) { if (y < 0 || y >= Chunk.HEIGHT) return 0; Chunk c = chunkAt(x, z); if (c == null) return 0; int s = c.shape(x & 15, y, z & 15); Block b = c.get(x & 15, y, z & 15); return b == Block.SPRING_PAD ? PAD : s != 0 && b.noted() ? 0 : s; }
    /** A spring pad is always half a block high; nothing is stored for that. */
    private static final int PAD = 0x0F;
    /** What a crop or trellis remembers, 0 for everything else. It is kept where other blocks have their shape; the lowest two bits are the steps to ripe. */
    public int note(int x, int y, int z) { return get(x, y, z).noted() ? chunkAt(x, z).shape(x & 15, y, z & 15) : 0; }
    /** What can be pointed at: the shape, but only the lower half of a cell with a pan or pot. */
    public int form(int x, int y, int z) { return get(x, y, z) == Block.COOKWARE ? 0x0F : shape(x, y, z); }
    /** Steps a crop still has to grow, 0 when ripe. */
    public int stage(int x, int y, int z) { return note(x, y, z) & 3; }

    /** @return whether anything changed */
    public boolean set(int x, int y, int z, Block b) { return set(x, y, z, b, 0); }
    public boolean set(int x, int y, int z, Block b, int shape) {
        if (y < 0 || y >= Chunk.HEIGHT) return false;
        Chunk c = chunkAt(x, z);
        if (c == null || c.get(x & 15, y, z & 15) == b && c.shape(x & 15, y, z & 15) == shape) return false;
        c.set(x & 15, y, z & 15, b, shape);
        return true;
    }
    /** Whether a loose block on top of this cell would stay. */
    public boolean carries(int x, int y, int z) { int s = shape(x, y, z); return get(x, y, z).solid() && (s == 0 || Shapes.cover(s, 1) != 0); }
    /** Whether the block could be in that cell, going by what is below it. */
    public boolean stands(Block b, int x, int y, int z) { if (b == Block.TRELLIS && get(x, y - 1, z) == b && y - Farming.foot(this, x, y, z) >= Farming.TRELLIS_HIGH) return false; int s = shape(x, y - 1, z); return b.standsOn(get(x, y - 1, z)) && (s == 0 || b.solid() || b.shape != Block.Shape.CROSS || Shapes.ground(s) || Shapes.cover(s, 1) == 15); }

    /** First block that can be pointed at along a ray, or null. The normal points out of the face that was hit. */
    public Hit raycast(double ox, double oy, double oz, double dx, double dy, double dz, double reach) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len == 0) return null;
        dx /= len; dy /= len; dz /= len;
        int x = (int) Math.floor(ox), y = (int) Math.floor(oy), z = (int) Math.floor(oz);
        int sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1;
        double tx = first(ox, dx), ty = first(oy, dy), tz = first(oz, dz), t = 0;
        int nx = 0, ny = 0, nz = 0;
        while (t <= reach) {
            if (get(x, y, z).target() && (t > 0 || get(x, y, z) != Block.CLOUD)) { // out of a cloud one looks at what is beyond
                int s = form(x, y, z);
                if (s == 0) return new Hit(x, y, z, nx, ny, nz, ox + dx * t, oy + dy * t, oz + dz * t);
                double[] h = Shapes.ray(s, ox - x, oy - y, oz - z, dx, dy, dz);
                if (h != null && h[0] <= reach) return new Hit(x, y, z, (int) h[1], (int) h[2], (int) h[3], ox + dx * h[0], oy + dy * h[0], oz + dz * h[0]);
            }
            nx = ny = nz = 0;
            if (tx <= ty && tx <= tz) { t = tx; tx += Math.abs(1 / dx); x += sx; nx = -sx; }
            else if (ty <= tz) { t = ty; ty += Math.abs(1 / dy); y += sy; ny = -sy; }
            else { t = tz; tz += Math.abs(1 / dz); z += sz; nz = -sz; }
        }
        return null;
    }

    private static double first(double o, double d) {
        if (d == 0) return Double.POSITIVE_INFINITY;
        double f = o - Math.floor(o);
        return (d > 0 ? 1 - f : f) / Math.abs(d);
    }

    /** @param px and py, pz: the exact spot */
    public record Hit(int x, int y, int z, int nx, int ny, int nz, double px, double py, double pz) {
        /** In the middle of a face. */
        public Hit(int x, int y, int z, int nx, int ny, int nz) { this(x, y, z, nx, ny, nz, x + .5 + nx * .5, y + .5 + ny * .5, z + .5 + nz * .5); }
    }
}
