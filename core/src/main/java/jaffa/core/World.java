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

    /** @return whether the block was changed */
    public boolean set(int x, int y, int z, Block b) {
        if (y < 0 || y >= Chunk.HEIGHT) return false;
        Chunk c = chunkAt(x, z);
        if (c == null || c.get(x & 15, y, z & 15) == b) return false;
        c.set(x & 15, y, z & 15, b);
        return true;
    }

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
            if (get(x, y, z).target()) return new Hit(x, y, z, nx, ny, nz);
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

    public record Hit(int x, int y, int z, int nx, int ny, int nz) {}
}
