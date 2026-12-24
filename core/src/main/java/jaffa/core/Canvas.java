package jaffa.core;

/** Lets a feature be drawn in world coordinates while only the part inside one chunk is kept. */
final class Canvas {
    final Chunk chunk;
    final int x0, z0;
    Canvas(Chunk c) { chunk = c; x0 = c.cx * 16; z0 = c.cz * 16; }

    boolean has(int x, int y, int z) { return x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16 && y > 0 && y < Chunk.HEIGHT; }
    /** Only valid where {@link #has} is true; elsewhere returns null. */
    Block get(int x, int y, int z) { return has(x, y, z) ? chunk.get(x - x0, y, z - z0) : null; }
    void put(int x, int y, int z, Block b) { if (has(x, y, z)) chunk.set(x - x0, y, z - z0, b); }
    void put(int x, int y, int z, Block b, int shape) { if (has(x, y, z)) chunk.set(x - x0, y, z - z0, b, shape); }
    /** Leaves, vines and other soft things never replace what is already there. */
    void soft(int x, int y, int z, Block b) { if (get(x, y, z) == Block.AIR) put(x, y, z, b); }
    void box(int ax, int ay, int az, int bx, int by, int bz, Block b) {
        for (int x = Math.max(ax, x0); x <= Math.min(bx, x0 + 15); x++) for (int z = Math.max(az, z0); z <= Math.min(bz, z0 + 15); z++) for (int y = ay; y <= by; y++) put(x, y, z, b);
    }
}
