package jaffa.core;

/** Soil and crops. A crop's cell keeps how many steps it still has to grow, 0 when ripe, see {@link World#stage}. */
public final class Farming {
    /** Steps from seed to ripe. */
    public static final int STEPS = 3;
    /** Water this near, level with the soil or one lower, keeps it wet: one channel serves five rows on each side. */
    public static final int DAMP = 5;
    private static final int GLOW = 3;
    private Farming() {}

    /** The crop a seed grows into, or AIR. */
    public static Block crop(int seed) { return seed == Items.of(Items.Material.WHEAT_SEEDS) ? Block.WHEAT_CROP : seed == Items.of(Items.Material.BARLEY_SEEDS) ? Block.BARLEY_CROP : Block.AIR; }
    public static int seed(Block crop) { return Items.of(crop == Block.BARLEY_CROP ? Items.Material.BARLEY_SEEDS : Items.Material.WHEAT_SEEDS); }
    public static int grain(Block crop) { return Items.of(crop == Block.BARLEY_CROP ? Items.Material.BARLEY : Items.Material.WHEAT); }
    public static boolean tillable(Block b) { return b == Block.DIRT || b == Block.GRASS || b == Block.SNOWY_GRASS; }

    /** What using an item on a cell would do. */
    public enum Act { NONE, TILL, SOW, REAP }
    /** Pointing at a plant with a hoe means the ground below it. */
    public static Act act(World w, int x, int y, int z, int item) {
        Block at = w.get(x, y, z), above = w.get(x, y + 1, z); int shape = w.shape(x, y, z);
        if (Items.tool(item) == Items.Tool.HOE) return at.crop() ? w.stage(x, y, z) == 0 && w.get(x, y - 1, z).farmland() ? Act.REAP : Act.NONE : tillable(at) && (shape == 0 || Shapes.ground(shape)) && y + 1 < Chunk.HEIGHT && !above.solid() && !above.liquid() && !above.crop() ? Act.TILL : Act.NONE;
        return crop(item) != Block.AIR && at.farmland() && y + 1 < Chunk.HEIGHT && above == Block.AIR ? Act.SOW : Act.NONE;
    }

    public static boolean damp(World w, int x, int y, int z) {
        for (int dy = 0; dy >= -1; dy--) for (int dz = -DAMP; dz <= DAMP; dz++) for (int dx = -DAMP; dx <= DAMP; dx++) if (w.get(x + dx, y + dy, z + dz).fluid() == Block.WATER) return true;
        return false;
    }
    /** Open to the sky, through leaves if need be, or close to something that glows. */
    public static boolean lit(World w, int x, int y, int z) {
        int up = y + 1; while (up < Chunk.HEIGHT && !w.get(x, up, z).opaque()) up++; if (up >= Chunk.HEIGHT) return true;
        for (int dy = -GLOW; dy <= GLOW; dy++) for (int dz = -GLOW; dz <= GLOW; dz++) for (int dx = -GLOW; dx <= GLOW; dx++) if (Fittings.light(w.get(x + dx, y + dy, z + dz), w.shape(x + dx, y + dy, z + dz)) >= 9) return true;
        return false;
    }
    /** Seconds a step takes on average. Wheat likes it warm and wet; barley puts up with cold and dry land. */
    public static double pace(Block crop, Biome biome, boolean wet) {
        boolean harsh = biome == Biome.SNOWY || biome == Biome.REDWOOD || biome == Biome.DESERT;
        return 140 * (crop == Block.WHEAT_CROP ? (wet ? 1 : 3) * (harsh ? 2 : 1) : wet ? 1.15 : 1.8);
    }
    /** The grain that grows wild in a kind of land, or AIR. @param region slow noise, -1 to 1 */
    static Block wild(Biome b, double region) {
        return switch (b) { case PLAINS -> region > -.12 ? Block.WHEAT_CROP : Block.BARLEY_CROP; case FOREST -> Block.WHEAT_CROP; case SNOWY, REDWOOD -> Block.BARLEY_CROP; default -> Block.AIR; };
    }
}
