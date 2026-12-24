package jaffa.core;

import java.util.Set;

/** Soil and crops. A crop's cell keeps how many steps it still has to grow, 0 when ripe, see {@link World#stage}. */
public final class Farming {
    /** Steps from seed to ripe. */
    public static final int STEPS = 3;
    /** Water this near, level with the soil or one lower, keeps it wet: one channel serves five rows on each side. */
    public static final int DAMP = 5;
    private static final int GLOW = 3;
    private Farming() {}

    /** Plants that are their own seed. One block serves them all: the note beside a cell says which plant stands there and how far it is. The order is saved: only ever append. */
    public enum Plant {
        CABBAGE(false, 160, 3, 2, Items.Material.CABBAGE, Biome.SNOWY, Biome.PLAINS), PUMPKIN(false, 220, 3, 1, Items.Material.PUMPKIN, Biome.SWAMP),
        BEANS(true, 150, 2, 2, Items.Material.BEANS, Biome.FOREST), TOMATO(true, 170, 2, 2, Items.Material.TOMATO, Biome.JUNGLE), GRAPES(true, 300, 2, 3, Items.Material.GRAPES, Biome.FOREST, Biome.PLAINS);
        /** Grows on a trellis and bears again after picking. */ public final boolean climbs;
        final double step; /** Steps left after picking. */ public final int again; /** How many a tended plant gives. */ public final int gives; public final Items.Material fruit; final Set<Biome> home;
        Plant(boolean climbs, double step, int again, int gives, Items.Material fruit, Biome... home) { this.climbs = climbs; this.step = step; this.again = again; this.gives = gives; this.fruit = fruit; this.home = Set.of(home); }
        private static final Plant[] ALL = values();
        public int item() { return Items.of(fruit); }
        /** @param left steps to ripe */
        public int note(int left) { return left | ordinal() + 1 << 2; }
    }
    /** Which plant a note names, or null for none. */
    public static Plant plant(int note) { int k = note >> 2 & 31; return k == 0 || k > Plant.ALL.length ? null : Plant.ALL[k - 1]; }
    /** The plant that grows from this item, or null. */
    public static Plant plantOf(int item) { for (Plant p : Plant.ALL) if (p.item() == item) return p; return null; }
    /** Set in a trellis' note if it runs from north to south. */
    public static final int ALONG_Z = 1 << 7;
    /** Most cells of trellis on top of each other. */
    public static final int TRELLIS_HIGH = 3;
    /** The lowest cell of a trellis. */
    public static int foot(World w, int x, int y, int z) { while (w.get(x, y - 1, z) == Block.TRELLIS) y--; return y; }
    public static boolean sows(int item) { return crop(item) != Block.AIR || plantOf(item) != null; }

    /** The crop a seed grows into, or AIR. */
    public static Block crop(int seed) { return seed == Items.of(Items.Material.WHEAT_SEEDS) ? Block.WHEAT_CROP : seed == Items.of(Items.Material.BARLEY_SEEDS) ? Block.BARLEY_CROP : Block.AIR; }
    public static int seed(Block crop) { return Items.of(crop == Block.BARLEY_CROP ? Items.Material.BARLEY_SEEDS : Items.Material.WHEAT_SEEDS); }
    public static int grain(Block crop) { return Items.of(crop == Block.BARLEY_CROP ? Items.Material.BARLEY : Items.Material.WHEAT); }
    public static boolean tillable(Block b) { return b == Block.DIRT || b == Block.GRASS || b == Block.SNOWY_GRASS; }

    /** What using an item on a cell would do. */
    public enum Act { NONE, TILL, SOW, REAP, /** takes the fruit, the plant stays */ PICK }
    /** Pointing at a plant with a hoe means the ground below it. */
    public static Act act(World w, int x, int y, int z, int item) {
        Block at = w.get(x, y, z), above = w.get(x, y + 1, z); int shape = w.shape(x, y, z);
        if (at == Block.TRELLIS) {
            int note = w.note(x, y, z), foot = foot(w, x, y, z); Plant p = plantOf(item); if (plant(note) != null && (note & 3) == 0) return Act.PICK;
            return p != null && p.climbs && plant(w.note(x, foot, z)) == null && w.get(x, foot - 1, z).farmland() ? Act.SOW : Act.NONE;
        }
        if (Items.tool(item) == Items.Tool.HOE) return at.crop() ? w.stage(x, y, z) == 0 && w.get(x, y - 1, z).farmland() ? Act.REAP : Act.NONE : tillable(at) && (shape == 0 || Shapes.ground(shape)) && y + 1 < Chunk.HEIGHT && !above.solid() && !above.liquid() && !above.crop() ? Act.TILL : Act.NONE;
        Plant p = plantOf(item); return (crop(item) != Block.AIR || p != null && !p.climbs) && at.farmland() && y + 1 < Chunk.HEIGHT && above == Block.AIR ? Act.SOW : Act.NONE;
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
    public static double pace(Plant p, Biome biome, boolean wet) { return p.step * (wet ? 1 : 2) * (p.home.contains(biome) ? 1 : 1.5); }
    /** The grain that grows wild in a kind of land, or AIR. @param region slow noise, -1 to 1 */
    static Block wild(Biome b, double region) {
        return switch (b) { case PLAINS -> region > -.12 ? Block.WHEAT_CROP : Block.BARLEY_CROP; case FOREST -> Block.WHEAT_CROP; case SNOWY, REDWOOD -> Block.BARLEY_CROP; default -> Block.AIR; };
    }
}
