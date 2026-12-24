package jaffa.core;

import jaffa.core.Items.Tool;
import java.util.*;

/**
 * How long a block takes to break. Always whole swings of the arm, so that the last blow is the one that breaks it.
 * Every block is tagged with what it is made of, and each matter knows which tool is right for it and which ones help a little.
 * Bare hands are slow but break everything that can be broken; a tool made for something else works like a bare hand.
 */
public final class Digging {
    /** Seconds for one swing. */
    public static final double SWING = .3;
    private static final double PAUSE = .2, PAUSE_LEAST = .05, PAUSE_MOST = .3;

    /** The right tool, then swings with a bare hand and with the right tool of wood, stone and iron, then tools that do about half as well. */
    public enum Matter {
        /** air, liquids and bedrock */ NONE(Tool.NONE, 0, 0, 0, 0), PLANT(Tool.NONE, 1, 1, 1, 1), CROP(Tool.HOE, 1, 1, 1, 1),
        LEAVES(Tool.HOE, 2, 1, 1, 1, Tool.AXE, Tool.SWORD), PULP(Tool.AXE, 2, 1, 1, 1, Tool.SWORD), JELLY(Tool.SHOVEL, 3, 2, 2, 1, Tool.SWORD),
        SNOW(Tool.SHOVEL, 2, 1, 1, 1), EARTH(Tool.SHOVEL, 3, 2, 2, 1, Tool.HOE), GRAVEL(Tool.SHOVEL, 4, 3, 2, 1, Tool.PICKAXE),
        TRUNK(Tool.AXE, 10, 6, 4, 2), JOINERY(Tool.AXE, 6, 4, 3, 2), WOODWORK(Tool.AXE, 4, 2, 2, 1, Tool.PICKAXE, Tool.HAMMER), METALWORK(Tool.PICKAXE, 4, 2, 2, 1, Tool.AXE, Tool.HAMMER),
        ROCK(Tool.PICKAXE, 12, 5, 3, 2, Tool.HAMMER), HARD_ROCK(Tool.PICKAXE, 16, 8, 5, 3, Tool.HAMMER), OBSIDIAN(Tool.PICKAXE, 60, 40, 25, 12);
        public final Tool tool; private final int[] swings; private final Set<Tool> helps;
        Matter(Tool tool, int hand, int wood, int stone, int iron, Tool... helps) { this.tool = tool; swings = new int[]{hand, wood, stone, iron}; this.helps = Set.of(helps); }
        /** Whether this tool is better than a bare hand here, if only a little. */
        public boolean suits(Tool t) { return t != Tool.NONE && t == tool || helps.contains(t); }
    }
    private Digging() {}

    /** No default on purpose: a new block does not compile until somebody has said what it is made of. */
    public static Matter matter(Block b) {
        return switch (b) {
            case HOT_METEOR -> Matter.NONE; // too hot to dig until it is METEOR
            case AIR, BEDROCK, WATER, LAVA, OIL, BLOOD, WATER_7, WATER_6, WATER_5, WATER_4, WATER_3, WATER_2, WATER_1, WATER_FALL, LAVA_3, LAVA_2, LAVA_1, LAVA_FALL -> Matter.NONE;
            case TALL_GRASS, DANDELION, ROSE, INDIGO, DEAD_BUSH, LILY_PAD, VINES, SLIMY_TUFT, SHIMMERLEAF, AIR_CRYSTAL, FIRE_CRYSTAL, WATER_CRYSTAL, EARTH_CRYSTAL, TNT -> Matter.PLANT;
            case WHEAT_CROP, BARLEY_CROP, CROP -> Matter.CROP;
            case LEAVES, REDWOOD_LEAVES, PINE_LEAVES, SLIMY_LEAVES, SILVERWOOD_LEAVES, GREATWOOD_LEAVES -> Matter.LEAVES;
            case CACTUS -> Matter.PULP; case CONGEALED_SLIME -> Matter.JELLY; case SNOW, CLOUD -> Matter.SNOW; case GRAVEL -> Matter.GRAVEL;
            case DIRT, GRASS, SNOWY_GRASS, SLIMY_GRASS, SLIME_DIRT, SAND, FARMLAND, WET_FARMLAND -> Matter.EARTH;
            case LOG, REDWOOD_LOG, SILVERWOOD_LOG, GREATWOOD_LOG -> Matter.TRUNK;
            case PLANKS, CHEST, SCREEN_WALL -> Matter.JOINERY;
            case TRELLIS, COG, LARGE_COG, WATER_WHEEL, BELT, PEG_DRUM, CHIME -> Matter.WOODWORK;
            case SHAFT, GEARBOX, CHAIN_DRIVE, MOTOR, PRESS, CRUSHING_WHEEL, CRAFTER, FUNNEL_IN, FUNNEL_OUT, SPRING_PAD -> Matter.METALWORK;
            case COOKWARE -> Matter.PLANT; // it only stands there: one blow lifts it off
            case STONE, COBBLESTONE, COAL_ORE, SANDSTONE, MARBLE, ROOF_TILE, AMBER_STONE, SHALE, LIMESTONE, CLAYSTONE -> Matter.ROCK;
            case IRON_ORE, BASALT, METEOR, RUNE -> Matter.HARD_ROCK; case OBSIDIAN -> Matter.OBSIDIAN;
            case FURNACE, COPPER_ORE, TIN_ORE -> Matter.ROCK;
            case DIAMOND_ORE -> Matter.HARD_ROCK;
            case DOOR, BED -> Matter.JOINERY;
            case LADDER -> Matter.WOODWORK;
            case TORCH, LANTERN, GLASS -> Matter.PLANT; // one blow with anything
        };
    }

    /** Ore that falls apart into lumps: the right tool gets more out of it. Not iron ore, which comes off as a block. */
    public static boolean lumpy(Block b) { return b == Block.COAL_ORE || b == Block.COPPER_ORE || b == Block.TIN_ORE || b == Block.DIAMOND_ORE; }
    /**
     * What a block leaves when it is dug, as item and count, or null: the thing itself, or as many pieces as there was of it.
     * A pickaxe or hammer of stone or better gets two lumps out of ore the land made. Ore that somebody laid is marked with {@link Shapes#PLACED} and gives one for good,
     * so that nobody gains by laying and digging.
     * @param item what it is dug with, 0 for a bare hand and for whatever is no digging
     */
    public static int[] gives(Block b, int shape, int item) {
        int out = Items.dugUp(b); if (out == 0) return null;
        if (lumpy(b)) return new int[]{out, shape != Shapes.PLACED && Items.tier(item) >= 2 && (Items.tool(item) == Tool.PICKAXE || Items.tool(item) == Tool.HAMMER) ? 2 : 1};
        return Shapes.whole(shape) || Shapes.ground(shape) || !b.shapeable() ? new int[]{out, 1} : new int[]{Items.pieces(Items.crumbs(b)), Shapes.volume(shape)};
    }
    /** What comes back of a block that was laid a moment ago: just what it cost. */
    public static int[] returns(Block b, int shape) { return Shapes.whole(shape) || !b.shapeable() ? new int[]{Items.of(b), 1} : new int[]{Items.pieces(b), Shapes.volume(shape)}; }

    /**
     * Blows needed, or 0 if it never breaks.
     * @param tier 0 for none, 1 wood, 2 stone, 3 iron and bronze, 4 diamond, which takes a third fewer blows than iron, as in {@link Items#tier}
     */
    public static int swings(Block b, Tool tool, int tier) {
        Matter m = matter(b); int hand = m.swings[0]; if (!m.suits(tool)) return hand;
        int right = m.swings[Math.max(0, Math.min(m.swings.length - 1, tier))]; if (tier > 3) right = (2 * right + 1) / 3;
        // One block of rock is work for a pickaxe; a hammer is made for nine, see Hammer.
        if (tool == Tool.HAMMER && (m == Matter.ROCK || m == Matter.HARD_ROCK)) return Math.min(hand, right + (right + 1) / 2);
        return tool == m.tool ? right : (hand + right) / 2;
    }
    /**
     * Strokes of the chisel to take so many eighths off a block. It does about half as well as the right tool made of iron, on everything:
     * a small cut is one stroke in common stuff, and nobody quarries with it.
     */
    public static int strokes(Block b, int eighths) {
        Matter m = matter(b); int whole = (m.swings[0] + m.swings[3]) / 2; return Math.max(1, (whole * eighths + 7) / 8);
    }
    /** Seconds until it breaks, endless if it never does. */
    public static double seconds(Block b, Tool tool, int tier) { int n = swings(b, tool, tier); return n == 0 ? Double.POSITIVE_INFINITY : n * SWING; }
    /** With the thing in hand, which may be no tool at all. */
    public static double seconds(Block b, int item) { return seconds(b, Items.tool(item), Items.tier(item)); }
    /** Rest before the next block while the button is held, so that each one has an ending. */
    public static double pause(double seconds) { return Math.max(PAUSE_LEAST, Math.min(PAUSE_MOST, seconds * PAUSE)); }
}
