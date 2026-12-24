package jaffa.core;

/** A 16x16 column of blocks, {@value #HEIGHT} high. */
public final class Chunk {
    public static final int SIZE = 16, HEIGHT = 128, VOLUME = SIZE * SIZE * HEIGHT;
    public final int cx, cz;
    public final byte[] blocks;
    /** {@link Biome} per column, z * 16 + x */
    public final byte[] biomes;
    /** {@link Shapes} of blocks that do not fill their cell, by index. Whole blocks have no entry. */
    public final java.util.Map<Integer, Short> shapes = new java.util.HashMap<>();

    public Chunk(int cx, int cz) { this(cx, cz, new byte[VOLUME], new byte[SIZE * SIZE]); }
    public Chunk(int cx, int cz, byte[] blocks, byte[] biomes) {
        if (blocks.length != VOLUME || biomes.length != SIZE * SIZE) throw new IllegalArgumentException("bad chunk size " + blocks.length + ", " + biomes.length);
        this.cx = cx; this.cz = cz; this.blocks = blocks; this.biomes = biomes;
    }

    public static int index(int x, int y, int z) { return y << 8 | z << 4 | x; }
    public static long key(int cx, int cz) { return (long) cx << 32 | cz & 0xffffffffL; }
    public static int keyX(long key) { return (int) (key >> 32); }
    public static int keyZ(long key) { return (int) key; }
    public Block get(int x, int y, int z) { return Block.of(blocks[index(x, y, z)]); }
    /** Also makes it a whole block again. */
    public void set(int x, int y, int z, Block b) { set(x, y, z, b, 0); }
    public void set(int x, int y, int z, Block b, int shape) { int i = index(x, y, z); blocks[i] = b.id(); if (shape != 0) shapes.put(i, (short) shape); else if (!shapes.isEmpty()) shapes.remove(i); }
    public int shape(int x, int y, int z) { return shapes.isEmpty() ? 0 : shapes.getOrDefault(index(x, y, z), (short) 0) & 0xFFFF; }
    /** All shapes as index << 16 | shape, for sending and saving. */
    public int[] packed() { return shapes.entrySet().stream().mapToInt(e -> e.getKey() << 16 | e.getValue() & 0xFFFF).toArray(); }
    public Chunk unpack(int[] packed) { for (int p : packed) shapes.put(p >>> 16, (short) p); return this; }
}
