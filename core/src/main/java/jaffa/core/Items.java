package jaffa.core;

import java.util.*;

/** Things that can be carried. An item is a number: a block's id, or {@link #FIRST_MATERIAL} and up for things that cannot be placed. 0 is nothing. */
public final class Items {
    /** The order is saved: only ever append. */
    public enum Material { COAL, CRUSHED_IRON, IRON_INGOT, IRON_PLATE, STICK,
        WOODEN_PICKAXE, WOODEN_AXE, WOODEN_SHOVEL, WOODEN_SWORD, WOODEN_HAMMER, STONE_PICKAXE, STONE_AXE, STONE_SHOVEL, STONE_SWORD, STONE_HAMMER, IRON_PICKAXE, IRON_AXE, IRON_SHOVEL, IRON_SWORD, IRON_HAMMER,
        /** Changes the shape of blocks and does nothing else, so that digging never reshapes by accident. */
        CHISEL,
        WOODEN_HOE, STONE_HOE, IRON_HOE, WHEAT, WHEAT_SEEDS, BARLEY, BARLEY_SEEDS, BREAD, CABBAGE, PUMPKIN, BEANS, TOMATO, GRAPES,
        COPPER_LUMP, TIN_LUMP, BRONZE_LUMP, DIAMOND_LUMP, COPPER_INGOT, TIN_INGOT, BRONZE_INGOT, DIAMOND, BUCKET, BUCKET_WATER, BUCKET_LAVA, APPLE, COOKED_MEAT,
        IRON_HELMET, IRON_CHESTPLATE, IRON_LEGGINGS, IRON_BOOTS,
        BRONZE_PICKAXE, BRONZE_AXE, BRONZE_SHOVEL, BRONZE_SWORD, BRONZE_HAMMER, DIAMOND_PICKAXE, DIAMOND_AXE, DIAMOND_SHOVEL, DIAMOND_SWORD, DIAMOND_HAMMER,
        WOOL, /** for sheep */ SHEARS, /** goes on water */ RAFT,
        /** Brings far places near while the right button is down, and writes them into the travel book. */
        SPYGLASS,
        PAN, POT, BAKED_APPLE, GOLDEN_BAKED_APPLE, JAM, PORRIDGE, SOUP, ODD_BROTH, HEARTY_STEW, FRIED_GREENS, GOLDEN_GREENS }
    public enum Tool { NONE, PICKAXE, AXE, SHOVEL, SWORD, HAMMER, HOE }
    private static int hoe(int item) { int i = item - FIRST_MATERIAL - Material.WOODEN_HOE.ordinal(); return i >= 0 && i < 3 ? i : -1; }
    /** What kind of tool this is. */
    public static Tool tool(int item) { item = plain(item); if (hoe(item) >= 0) return Tool.HOE; int i = make(item); return i < 0 ? Tool.NONE : Tool.values()[1 + i % 5]; }
    /** 0 for bare hands, 1 wood, 2 stone, 3 iron and bronze, 4 diamond. */
    public static int tier(int item) { item = plain(item); if (hoe(item) >= 0) return 1 + hoe(item); int i = make(item); return i < 0 ? 0 : i < 15 ? 1 + i / 5 : i / 5; }
    /** Number of a tool, five to each stuff in the order they came into the game, or -1. */
    private static int make(int item) {
        int i = item - FIRST_MATERIAL - Material.WOODEN_PICKAXE.ordinal(), j = item - FIRST_MATERIAL - Material.BRONZE_PICKAXE.ordinal(); return i >= 0 && i < 15 ? i : j >= 0 && j < 10 ? 15 + j : -1;
    }
    /** Added to a block's number: one eighth of it, left over from shaping. Eight of them become the block again. */
    public static final int PIECES = 4096;
    public static int pieces(Block b) { return PIECES + b.ordinal(); }
    public static final int FIRST_MATERIAL = 128;
    /** From here up every number is one single graded piece, see {@link jaffa.core.loot.Gear}. No client can ask for one: {@link #valid} says no. */
    public static final int GEAR = 1 << 20;
    public static boolean gear(int item) { return item >= GEAR; }
    /** The ordinary thing a graded piece is made as; anything else is itself. */
    public static int plain(int item) { return gear(item) ? jaffa.core.loot.Gear.base(item).item() : item; }
    private static final Material[] MATERIALS = Material.values();
    /** @param chance of getting the last one of count */
    public record Result(int item, int count, double chance) {}
    private Items() {}

    public static int of(Block b) { return b.ordinal(); }
    public static int of(Material m) { return FIRST_MATERIAL + m.ordinal(); }
    public static boolean valid(int item) { if (item >= PIECES) return item < PIECES + Block.values().length && Block.of(item - PIECES).shapeable(); return item >= FIRST_MATERIAL ? item < FIRST_MATERIAL + MATERIALS.length : item > 0 && item < Block.values().length && Block.of(item).placeable(); }
    /** The block this item places, or AIR for a material. */
    public static Block block(int item) { return item > 0 && item < FIRST_MATERIAL ? Block.of(item) : Block.AIR; }
    public static String name(int item) { item = plain(item); return (item >= PIECES ? Block.of(item - PIECES).name() + "_pieces" : item == 0 ? "nothing" : item < FIRST_MATERIAL ? Block.of(item).name() : MATERIALS[item - FIRST_MATERIAL].name()).toLowerCase(Locale.ROOT); }

    /** Puts things in a bag or chest. Pieces turn into whole blocks as soon as there are eight. */
    public static void gain(Map<Integer, Integer> bag, int item, int n) {
        int have = bag.merge(item, n, Integer::sum);
        if (item >= PIECES && have >= 8) { if (have % 8 == 0) bag.remove(item); else bag.put(item, have % 8); bag.merge(item - PIECES, have / 8, Integer::sum); }
    }
    /** Takes eighths of a block, loose pieces first. False, taking nothing, if there is not enough. */
    public static boolean pay(Map<Integer, Integer> bag, Block b, int eighths) {
        int whole = bag.getOrDefault(of(b), 0), left = bag.getOrDefault(pieces(b), 0) + whole * 8 - eighths; if (left < 0) return false;
        // Break no more blocks than needed.
        int loose = bag.getOrDefault(pieces(b), 0), broken = Math.max(0, (eighths - loose + 7) / 8); put(bag, of(b), whole - broken); put(bag, pieces(b), loose + broken * 8 - eighths); return true;
    }
    private static void put(Map<Integer, Integer> bag, int item, int n) { if (n > 0) bag.put(item, n); else bag.remove(item); }

    /** The block whose pieces come off when this one is dug or cut in part: cobblestone for stone. */
    public static Block crumbs(Block b) { Block c = block(dugUp(b)); return c.shapeable() ? c : b; }
    /** What digging a block up gives; 0 for nothing. */
    public static int dugUp(Block b) {
        if (b.leafy()) return 0;
        return switch (b) { case GRASS, SNOWY_GRASS, FARMLAND, WET_FARMLAND -> of(Block.DIRT); case WHEAT_CROP, BARLEY_CROP -> Farming.grain(b); case CROP, COOKWARE -> 0; case SLIMY_GRASS -> of(Block.SLIME_DIRT); case STONE -> of(Block.COBBLESTONE); case COAL_ORE -> of(Material.COAL); case COPPER_ORE -> of(Material.COPPER_LUMP); case TIN_ORE -> of(Material.TIN_LUMP); case DIAMOND_ORE -> of(Material.DIAMOND_LUMP); case TALL_GRASS, SLIMY_TUFT, DEAD_BUSH -> 0; default -> of(b); };
    }

    private static final Map<Integer, Integer> PRESS = Map.of(of(Material.IRON_INGOT), of(Material.IRON_PLATE), of(Block.SAND), of(Block.SANDSTONE), of(Block.GRASS), of(Block.DIRT));
    private static final Block[] LOGS = {Block.LOG, Block.REDWOOD_LOG, Block.SILVERWOOD_LOG, Block.GREATWOOD_LOG};
    /** Rock that gives itself when dug, but serves as well as cobblestone. */
    private static final Block[] ROCKS = {Block.MARBLE, Block.BASALT, Block.SHALE, Block.LIMESTONE, Block.CLAYSTONE};
    private static final Map<Integer, Integer> SMELT = new HashMap<>(Map.of(of(Material.CRUSHED_IRON), of(Material.IRON_INGOT), of(Block.IRON_ORE), of(Material.IRON_INGOT), of(Block.COBBLESTONE), of(Block.STONE),
        of(Material.COPPER_LUMP), of(Material.COPPER_INGOT), of(Material.TIN_LUMP), of(Material.TIN_INGOT), of(Material.BRONZE_LUMP), of(Material.BRONZE_INGOT), of(Block.SAND), of(Block.GLASS)));
    static { for (Block b : LOGS) SMELT.put(of(b), of(Material.COAL)); }
    private static final Map<Integer, Result> CRUSH = Map.of(of(Block.IRON_ORE), new Result(of(Material.CRUSHED_IRON), 2, .75), of(Block.COAL_ORE), new Result(of(Material.COAL), 3, .5),
        of(Block.STONE), new Result(of(Block.COBBLESTONE), 1, 1), of(Block.COBBLESTONE), new Result(of(Block.SAND), 1, 1), of(Block.SANDSTONE), new Result(of(Block.SAND), 1, 1), of(Block.METEOR), new Result(of(Material.CRUSHED_IRON), 4, .5));
    /** 0 if pressing does nothing. */
    public static int press(int item) { return PRESS.getOrDefault(item, 0); }
    public static int smelt(int item) { return SMELT.getOrDefault(item, 0); }
    /** Ticks a furnace takes for one thing. */
    public static final int SMELT_TICKS = 120;
    /** How many ticks one of this burns in a furnace; 0 if it does not. */
    public static int fuel(int item) {
        if (item == of(Material.COAL)) return 8 * SMELT_TICKS;
        if (item == of(Material.STICK)) return SMELT_TICKS / 2;
        return switch (block(item)) { case LOG, REDWOOD_LOG, SILVERWOOD_LOG, GREATWOOD_LOG -> 3 * SMELT_TICKS; case PLANKS, LADDER -> SMELT_TICKS; default -> 0; };
    }
    /** Leaves sometimes let an apple go. */
    public static final double APPLE = .05;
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
    public static int named(String name) { for (Block b : Block.values()) if (b.shapeable() && name(pieces(b)).equals(name.toLowerCase(Locale.ROOT).replace(' ', '_'))) return pieces(b); for (int i : all()) if (name(i).equals(name.toLowerCase(Locale.ROOT).replace(' ', '_'))) return i; return 0; }
    /** Rows from top to bottom; a space means there must be no crafter there. */
    private static void craft(Block out, int count, String... rows) { craft(of(out), count, rows); }
    private static void craft(int out, int count, String... rows) {
        int[][] g = new int[rows.length][rows[0].length()];
        for (int y = 0; y < g.length; y++) for (int x = 0; x < g[0].length; x++) g[y][x] = switch (rows[y].charAt(x)) {
            case ' ' -> 0; case 'P' -> of(Block.PLANKS); case 'L' -> of(Block.LOG); case 'S' -> of(Block.SHAFT); case 'C' -> of(Block.COG); case 'I' -> of(Material.IRON_INGOT); case '#' -> of(Material.IRON_PLATE);
            case 'K' -> of(Material.COAL); case 'A' -> of(Block.SAND); case 'B' -> of(Block.STONE); case 'O' -> of(Block.COBBLESTONE); case '/' -> of(Material.STICK); case 'Z' -> of(Material.BRONZE_INGOT); case 'D' -> of(Material.DIAMOND); case 'T' -> of(Block.TORCH); case 'w' -> of(Material.WOOL); case 'W' -> of(Material.WHEAT); case 'Y' -> of(Material.BARLEY); case 'G' -> of(Block.GLASS);
            case 'c' -> of(Material.COPPER_LUMP); case 't' -> of(Material.TIN_LUMP); case 'd' -> of(Material.DIAMOND_LUMP); case 'Q' -> of(Material.COPPER_INGOT); case 'N' -> of(Material.TIN_INGOT); default -> throw new IllegalArgumentException(rows[y]);
        };
        CRAFT.add(new Recipe(Method.CRAFT, g, new Result(out, count, 1)));
    }
    static {
        for (Block b : LOGS) CRAFT.add(new Recipe(Method.CRAFT, new int[][]{{of(b)}}, new Result(of(Block.PLANKS), 4, 1)));
        for (Block b : ROCKS) CRAFT.add(new Recipe(Method.CRAFT, new int[][]{{of(b)}}, new Result(of(Block.COBBLESTONE), 1, 1)));
        craft(of(Material.IRON_PLATE), 1, "II"); // beaten by hand, for the first press; that needs only half the iron
        craft(Block.SHAFT, 8, "I", "I");
        craft(Block.COG, 1, "P", "S"); craft(Block.LARGE_COG, 1, "P", "S", "P");
        craft(Block.GEARBOX, 1, " C ", "CPC", " C "); craft(Block.CHAIN_DRIVE, 2, "#S#");
        craft(Block.WATER_WHEEL, 1, "PPP", "PSP", "PPP"); // no recipe for the motor: power for nothing belongs to creative building
        craft(Block.PRESS, 1, "S", "#", "I"); craft(Block.CRAFTER, 3, "#", "C", "P");
        craft(Block.CRUSHING_WHEEL, 2, " ### ", "#BPB#", "#PSP#", "#BPB#", " ### ");
        craft(Block.TNT, 1, "KAK", "AKA", "KAK");
        craft(Block.BELT, 4, "S#S"); craft(Block.CHEST, 1, "PPP", "P P", "PPP"); craft(Block.FUNNEL_IN, 2, "P", "#"); craft(Block.FUNNEL_OUT, 2, "#", "P");
        craft(Block.SPRING_PAD, 1, "###", "I I", "###");
        craft(Block.PEG_DRUM, 1, "#P#", "PSP", "#P#"); craft(Block.CHIME, 1, "###", "PPP");
        craft(of(Material.STICK), 4, "P", "P");
        craft(of(Material.CHISEL), 1, "I", "/");
        craft(of(Material.BREAD), 1, "WWW"); craft(of(Material.BREAD), 1, "YYY");
        craft(of(Material.RAFT), 1, "PPP", "LLL");
        craft(of(Material.SHEARS), 1, " I", "I ");
        craft(Block.TRELLIS, 4, "///", "/ /", "///");
        String heads = "POIZD";
        for (int t = 0; t < heads.length(); t++) {
            String h = heads.substring(t, t + 1); int first = t < 3 ? of(Material.WOODEN_PICKAXE) + t * 5 : of(Material.BRONZE_PICKAXE) + (t - 3) * 5;
            craft(first, 1, h + h + h, " / ", " / "); craft(first + 1, 1, h + h, h + "/", " /"); craft(first + 2, 1, h, "/", "/"); craft(first + 3, 1, h, h, "/"); craft(first + 4, 1, h + h + h, h + "/" + h, " / ");
            if (t < 3) craft(of(Material.WOODEN_HOE) + t, 1, h + h, " /", " /"); // no hoes of bronze and diamond yet
        }
        craft(Block.FURNACE, 1, "OOO", "O O", "OOO"); craft(Block.TORCH, 4, "K", "/"); craft(Block.LANTERN, 1, "#", "T", "#");
        craft(Block.DOOR, 1, "PP", "PP", "PP"); craft(Block.LADDER, 3, "/ /", "///", "/ /"); craft(Block.BED, 1, "www", "PPP");
        // Three parts copper to one of tin, before or after smelting.
        craft(of(Material.BRONZE_LUMP), 4, "cc", "ct"); craft(of(Material.BRONZE_INGOT), 4, "QQ", "QN");
        craft(of(Material.DIAMOND), 1, "d", "A"); craft(of(Material.SPYGLASS), 1, "G", "Z", "Z"); craft(of(Material.BUCKET), 1, "# #", " # ");
        craft(of(Material.IRON_HELMET), 1, "###", "# #"); craft(of(Material.IRON_CHESTPLATE), 1, "# #", "###", "###"); craft(of(Material.IRON_LEGGINGS), 1, "###", "# #", "# #"); craft(of(Material.IRON_BOOTS), 1, "# #", "# #");
        craft(of(Material.PAN), 1, "###", " / "); craft(of(Material.POT), 1, "# #", "###");
        ALL_RECIPES.addAll(CRAFT);
        for (int i : all()) {
            if (press(i) != 0) one(Method.PRESS, i, new Result(press(i), 1, 1));
            if (crush(i) != null) one(Method.CRUSH, i, crush(i));
            if (smelt(i) != 0) one(Method.SMELT, i, new Result(smelt(i), 1, 1));
            if (block(i).breakable() && dugUp(block(i)) != 0 && dugUp(block(i)) != i) one(Method.DIG, i, new Result(dugUp(block(i)), 1, 1));
        }
        one(Method.DIG, of(Block.LEAVES), new Result(of(Material.APPLE), 1, APPLE));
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
