package jaffa.core;

import java.util.*;

/** Things that can be carried. An item is a number: a block's id, or {@link #FIRST_MATERIAL} and up for things that cannot be placed. 0 is nothing. */
public final class Items {
    /** The order is saved: only ever append. */
    public enum Material { COAL, CRUSHED_IRON, IRON_INGOT, IRON_PLATE }
    public static final int FIRST_MATERIAL = 128;
    private static final Material[] MATERIALS = Material.values();
    /** @param chance of getting the last one of count */
    public record Result(int item, int count, double chance) {}
    private Items() {}

    public static int of(Block b) { return b.ordinal(); }
    public static int of(Material m) { return FIRST_MATERIAL + m.ordinal(); }
    public static boolean valid(int item) { return item >= FIRST_MATERIAL ? item < FIRST_MATERIAL + MATERIALS.length : item > 0 && item < Block.values().length && Block.of(item).placeable(); }
    /** The block this item places, or AIR for a material. */
    public static Block block(int item) { return item > 0 && item < FIRST_MATERIAL ? Block.of(item) : Block.AIR; }
    public static String name(int item) { return (item == 0 ? "nothing" : item < FIRST_MATERIAL ? Block.of(item).name() : MATERIALS[item - FIRST_MATERIAL].name()).toLowerCase(Locale.ROOT); }

    /** What digging a block up gives; 0 for nothing. */
    public static int dugUp(Block b) {
        if (b.leafy()) return 0;
        return switch (b) { case GRASS, SNOWY_GRASS -> of(Block.DIRT); case SLIMY_GRASS -> of(Block.SLIME_DIRT); case STONE -> of(Block.COBBLESTONE); case COAL_ORE -> of(Material.COAL); case TALL_GRASS, SLIMY_TUFT, DEAD_BUSH -> 0; default -> of(b); };
    }

    private static final Map<Integer, Integer> PRESS = Map.of(of(Material.IRON_INGOT), of(Material.IRON_PLATE), of(Block.SAND), of(Block.SANDSTONE), of(Block.GRASS), of(Block.DIRT));
    private static final Map<Integer, Integer> SMELT = Map.of(of(Material.CRUSHED_IRON), of(Material.IRON_INGOT), of(Block.IRON_ORE), of(Material.IRON_INGOT), of(Block.COBBLESTONE), of(Block.STONE), of(Block.LOG), of(Material.COAL));
    private static final Map<Integer, Result> CRUSH = Map.of(of(Block.IRON_ORE), new Result(of(Material.CRUSHED_IRON), 2, .75), of(Block.COAL_ORE), new Result(of(Material.COAL), 3, .5),
        of(Block.STONE), new Result(of(Block.COBBLESTONE), 1, 1), of(Block.COBBLESTONE), new Result(of(Block.SAND), 1, 1), of(Block.SANDSTONE), new Result(of(Block.SAND), 2, .5), of(Block.METEOR), new Result(of(Material.CRUSHED_IRON), 4, .5));
    /** 0 if pressing does nothing. */
    public static int press(int item) { return PRESS.getOrDefault(item, 0); }
    public static int smelt(int item) { return SMELT.getOrDefault(item, 0); }
    /** Null if crushing does nothing. */
    public static Result crush(int item) { return CRUSH.get(item); }

    public enum Method { CRAFT, PRESS, CRUSH, SMELT, DIG }
    /** @param grid rows from top to bottom; a single cell for everything but crafting */
    public record Recipe(Method method, int[][] grid, Result out) {
        /** Small enough to make without crafters. */
        public boolean byHand() { return method == Method.CRAFT && grid.length <= 3 && grid[0].length <= 3; }
        /** Each ingredient and how many of it. */
        public Map<Integer, Integer> needs() { Map<Integer, Integer> m = new LinkedHashMap<>(); for (int[] row : grid) for (int i : row) if (i != 0) m.merge(i, 1, Integer::sum); return m; }
        public boolean affordable(Map<Integer, Integer> bag) { for (var e : needs().entrySet()) if (bag.getOrDefault(e.getKey(), 0) < e.getValue()) return false; return true; }
    }
    private static final List<Recipe> CRAFT = new ArrayList<>(), ALL_RECIPES = new ArrayList<>();
    /** Every way to get something. The position in this list identifies a recipe in messages. */
    public static List<Recipe> recipes() { return Collections.unmodifiableList(ALL_RECIPES); }
    /** Everything that exists, in a sensible order for a list: machines, materials, then blocks. */
    public static List<Integer> all() {
        List<Integer> out = new ArrayList<>();
        for (Block b : Block.values()) if (b.machine()) out.add(of(b));
        for (Material m : MATERIALS) out.add(of(m));
        for (Block b : Block.values()) if (b.placeable() && !b.machine()) out.add(of(b));
        return out;
    }
    /** The item with this name (spaces or underscores), or 0. */
    public static int named(String name) { for (int i : all()) if (name(i).equals(name.toLowerCase(Locale.ROOT).replace(' ', '_'))) return i; return 0; }
    /** Rows from top to bottom; a space means there must be no crafter there. */
    private static void craft(Block out, int count, String... rows) {
        int[][] g = new int[rows.length][rows[0].length()];
        for (int y = 0; y < g.length; y++) for (int x = 0; x < g[0].length; x++) g[y][x] = switch (rows[y].charAt(x)) {
            case ' ' -> 0; case 'P' -> of(Block.PLANKS); case 'L' -> of(Block.LOG); case 'S' -> of(Block.SHAFT); case 'C' -> of(Block.COG); case 'I' -> of(Material.IRON_INGOT); case '#' -> of(Material.IRON_PLATE);
            case 'K' -> of(Material.COAL); case 'A' -> of(Block.SAND); case 'B' -> of(Block.STONE); default -> throw new IllegalArgumentException(rows[y]);
        };
        CRAFT.add(new Recipe(Method.CRAFT, g, new Result(of(out), count, 1)));
    }
    static {
        craft(Block.PLANKS, 4, "L");
        craft(Block.SHAFT, 8, "I", "I");
        craft(Block.COG, 1, "P", "S"); craft(Block.LARGE_COG, 1, "P", "S", "P");
        craft(Block.GEARBOX, 1, " C ", "CPC", " C "); craft(Block.CHAIN_DRIVE, 2, "#S#");
        craft(Block.WATER_WHEEL, 1, "PPP", "PSP", "PPP"); craft(Block.MOTOR, 1, "###", "KCK", "###");
        craft(Block.PRESS, 1, "S", "#", "I"); craft(Block.CRAFTER, 3, "#", "C", "P");
        craft(Block.CRUSHING_WHEEL, 2, " ### ", "#BPB#", "#PSP#", "#BPB#", " ### ");
        craft(Block.TNT, 1, "KAK", "AKA", "KAK");
        craft(Block.BELT, 4, "S#S"); craft(Block.CHEST, 1, "PPP", "P P", "PPP"); craft(Block.FUNNEL_IN, 2, "P", "#"); craft(Block.FUNNEL_OUT, 2, "#", "P");
        ALL_RECIPES.addAll(CRAFT);
        for (int i : all()) {
            if (press(i) != 0) one(Method.PRESS, i, new Result(press(i), 1, 1));
            if (crush(i) != null) one(Method.CRUSH, i, crush(i));
            if (smelt(i) != 0) one(Method.SMELT, i, new Result(smelt(i), 1, 1));
            if (block(i).breakable() && dugUp(block(i)) != 0 && dugUp(block(i)) != i) one(Method.DIG, i, new Result(dugUp(block(i)), 1, 1));
        }
    }
    private static void one(Method m, int in, Result out) { ALL_RECIPES.add(new Recipe(m, new int[][]{{in}}, out)); }
    /** What a grid of crafters makes, or null. Seen from behind it is mirrored, which counts as the same. */
    public static Result craft(int[][] grid) {
        for (Recipe r : CRAFT) if (Arrays.deepEquals(r.grid, grid) || Arrays.deepEquals(r.grid, mirror(grid))) return r.out;
        return null;
    }
    private static int[][] mirror(int[][] g) {
        int[][] m = new int[g.length][g[0].length];
        for (int y = 0; y < g.length; y++) for (int x = 0; x < g[0].length; x++) m[y][x] = g[y][g[0].length - 1 - x];
        return m;
    }
}
