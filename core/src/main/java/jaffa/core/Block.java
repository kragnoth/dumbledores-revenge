package jaffa.core;

import static jaffa.core.Block.Shape.*;
import static jaffa.core.Block.Tint.*;

/** Every block type. The ordinal is the saved id: only ever append, never reorder. */
public enum Block {
    AIR(null, null, null, 0, CUBE),
    STONE("stone", 3), DIRT("dirt", 1), GRASS("grass_top", "grass_side", "dirt", 1, CUBE, Tint.GRASS, 0), COBBLESTONE("cobblestone", 3.5f),
    SAND("sand", .8f), LOG("log_end", "log_side", "log_end", 2), LEAVES("leaves", .2f, CUBE, FOLIAGE), PLANKS("planks", 2),
    COAL_ORE("coal_ore", 3), IRON_ORE("iron_ore", 3), TNT("tnt_top", "tnt_side", "tnt_bottom", 0),
    WATER("water", 100, LIQUID, Tint.WATER), BEDROCK("bedrock", Float.POSITIVE_INFINITY),
    SNOWY_GRASS("snow", "snowy_grass_side", "dirt", 1), SNOW("snow", .5f), SANDSTONE("sandstone_top", "sandstone_side", "sandstone_top", 2),
    MARBLE("marble", 3), BASALT("basalt", 4), LAVA("lava", "lava", "lava", 100, LIQUID, NONE, 15), OIL("oil", 100, LIQUID, NONE),
    CACTUS("cactus_top", "cactus_side", "cactus_top", .3f), TALL_GRASS("tall_grass", 0, CROSS, Tint.GRASS), DANDELION("dandelion", 0, CROSS, NONE),
    ROSE("rose", 0, CROSS, NONE), INDIGO("indigo", 0, CROSS, NONE), DEAD_BUSH("dead_bush", 0, CROSS, NONE), LILY_PAD("lily_pad", 0, PAD, FOLIAGE), VINES("vines", 0, VINE, FOLIAGE),
    REDWOOD_LOG("redwood_end", "redwood_side", "redwood_end", 2.5f), REDWOOD_LEAVES("redwood_leaves", .2f), PINE_LEAVES("pine_leaves", .2f),
    SLIMY_GRASS("slimy_grass_top", "slimy_grass_side", "slime_dirt", 1), SLIME_DIRT("slime_dirt", 1), SLIMY_LEAVES("slimy_leaves", .2f), CONGEALED_SLIME("congealed_slime", 1), SLIMY_TUFT("slimy_tuft", 0, CROSS, NONE),
    ROOF_TILE("roof_tile", 2), SCREEN_WALL("screen_wall", 1), METEOR("meteor", "meteor", "meteor", 5, CUBE, NONE, 9),
    OBSIDIAN("obsidian", 14), SILVERWOOD_LOG("silverwood_end", "silverwood_side", "silverwood_end", 2), SILVERWOOD_LEAVES("silverwood_leaves", .2f),
    GREATWOOD_LOG("greatwood_end", "greatwood_side", "greatwood_end", 2.5f), GREATWOOD_LEAVES("greatwood_leaves", .2f),
    SHIMMERLEAF("shimmerleaf", CROSS, 6), AIR_CRYSTAL("air_crystal", CROSS, 9), FIRE_CRYSTAL("fire_crystal", CROSS, 9), WATER_CRYSTAL("water_crystal", CROSS, 9), EARTH_CRYSTAL("earth_crystal", CROSS, 9),
    AMBER_STONE("amber_stone", 3f), RUNE("rune", 4f), BLOOD("blood", 100, LIQUID, NONE),
    SHAFT("shaft", 2, MACHINE, NONE), COG("cog", 2, MACHINE, NONE), LARGE_COG("cog", 2, MACHINE, NONE), GEARBOX("casing", 3, MACHINE, NONE), CHAIN_DRIVE("casing", 3, MACHINE, NONE),
    WATER_WHEEL("wheel_wood", 2, MACHINE, NONE), MOTOR("motor", 5, MACHINE, NONE),
    PRESS("casing", 3, MACHINE, NONE), CRUSHING_WHEEL("crusher", 5, MACHINE, NONE), CRAFTER("crafter", 3, MACHINE, NONE),
    // Running water and lava by how much is left of them, and falling straight down. See Fluids.
    WATER_7("water", 100, LIQUID, Tint.WATER), WATER_6("water", 100, LIQUID, Tint.WATER), WATER_5("water", 100, LIQUID, Tint.WATER), WATER_4("water", 100, LIQUID, Tint.WATER), WATER_3("water", 100, LIQUID, Tint.WATER), WATER_2("water", 100, LIQUID, Tint.WATER), WATER_1("water", 100, LIQUID, Tint.WATER),
    WATER_FALL("water", 100, LIQUID, Tint.WATER), LAVA_3("lava", "lava", "lava", 100, LIQUID, NONE, 15), LAVA_2("lava", "lava", "lava", 100, LIQUID, NONE, 15), LAVA_1("lava", "lava", "lava", 100, LIQUID, NONE, 15), LAVA_FALL("lava", "lava", "lava", 100, LIQUID, NONE, 15),
    BELT("belt", 2, MACHINE, NONE), FUNNEL_IN("funnel", 2, MACHINE, NONE), FUNNEL_OUT("funnel", 2, MACHINE, NONE), CHEST("chest_top", "chest_side", "chest_top", 2),
    // Layers of rock, seen in cliffs and craters.
    SHALE("shale", 3), LIMESTONE("limestone", 3), CLAYSTONE("claystone", 2.5f), GRAVEL("gravel", .8f),
    // Soil and what grows on it. See Farming.
    FARMLAND("farmland", "dirt", "dirt", 1), WET_FARMLAND("farmland_wet", "dirt", "dirt", 1), WHEAT_CROP("wheat_crop_0", 0, CROSS, NONE), BARLEY_CROP("barley_crop_0", 0, CROSS, NONE),
    /** any {@link Farming.Plant} in a field or wild */ CROP("crop_cabbage_0", 0, CROSS, NONE), TRELLIS("trellis", 0, CROSS, NONE),
    // Which way they stand, halves, open and lit are in the shape, see Fittings.
    FURNACE("cobblestone", 3.5f), TORCH("torch", FITTING, 14), LANTERN("lantern", FITTING, 15), DOOR("door", 2, FITTING, NONE), LADDER("ladder", 1, FITTING, NONE), BED("bed", 1, FITTING, NONE), GLASS("glass", .3f),
    COPPER_ORE("copper_ore", 3), TIN_ORE("tin_ore", 3), DIAMOND_ORE("diamond_ore", 4),
    /** Throws whatever steps on it, see {@link Springs}. */
    SPRING_PAD("spring_plate", 3, MACHINE, NONE),
    /** A stone of a fallen star. Too hot to dig or build with; it turns into METEOR by itself, see {@link Stars}. */
    HOT_METEOR("hot_meteor", "hot_meteor", "hot_meteor", 5, CUBE, NONE, 15),
    // Music: the drum turns on a shaft, the chime stands beside it.
    PEG_DRUM("peg_drum", 2, MACHINE, NONE), CHIME("chime", 2, MACHINE, NONE),
    /** Holds nobody up for long, see {@link Clouds}. */
    CLOUD("cloud", .2f, Shape.CLOUD, NONE),
    /** Pan or pot on a furnace, see {@link Cookware}. Its pictures are iron, copper and what is in it. */ COOKWARE("cook_iron", "cook_copper", "cook_food", 1, CROSS);

    public enum Shape { CUBE, LIQUID, /** two crossed cards */ CROSS, /** flat on water */ PAD, /** flat against walls */ VINE, /** drawn as a moving model, see {@link Gears} */ MACHINE, /** fixed to something, see {@link Fittings} */ FITTING, /** drawn like a cube, but nothing rests on it */ CLOUD }
    /** Which biome colour is mixed in. */
    public enum Tint { NONE, GRASS, FOLIAGE, WATER }

    private static final Block[] ALL = values();
    public final String top, side, bottom;
    /** How strongly the block resists explosions. */
    public final float resistance;
    public final Shape shape;
    public final Tint tint;
    /** 0 to 15 */
    public final int light;

    Block(String all, float resistance) { this(all, all, all, resistance, CUBE); }
    /** A glowing plant or crystal. */
    Block(String all, Shape shape, int light) { this(all, all, all, 0, shape, NONE, light); }
    Block(String all, float resistance, Shape shape, Tint tint) { this(all, all, all, resistance, shape, tint, 0); }
    Block(String top, String side, String bottom, float resistance) { this(top, side, bottom, resistance, CUBE); }
    Block(String top, String side, String bottom, float resistance, Shape shape) { this(top, side, bottom, resistance, shape, NONE, 0); }
    Block(String top, String side, String bottom, float resistance, Shape shape, Tint tint, int light) {
        this.top = top; this.side = side; this.bottom = bottom; this.resistance = resistance; this.shape = shape; this.tint = tint; this.light = light;
    }

    public static Block of(int id) { return ALL[id]; }
    public byte id() { return (byte) ordinal(); }
    /** Stops movement. */
    public boolean solid() { return shape == CUBE && this != AIR || shape == MACHINE || this == DOOR || this == BED; }
    public boolean machine() { return shape == MACHINE; }
    /** Fully hides whatever is behind it and stops light. */
    public boolean opaque() { return solid() && !leafy() && shape == CUBE && this != GLASS; }
    public boolean leafy() { return solid() && side.endsWith("leaves"); }
    public boolean liquid() { return shape == LIQUID; }
    /** The liquid this is a part of (WATER, LAVA, OIL, BLOOD), or AIR. */
    public Block fluid() { return ordinal() >= WATER_7.ordinal() && ordinal() <= WATER_FALL.ordinal() ? WATER : ordinal() >= LAVA_3.ordinal() && ordinal() <= LAVA_FALL.ordinal() ? LAVA : liquid() ? this : AIR; }
    /** A spring or still liquid, not one that ran here from somewhere else. */
    public boolean source() { return liquid() && fluid() == this; }
    /** 8 for full water down to 1, lava from 4. */
    public int level() {
        return switch (this) { case WATER, WATER_FALL, OIL, BLOOD -> 8; case LAVA, LAVA_FALL -> 4; default -> fluid() == WATER ? 7 - ordinal() + WATER_7.ordinal() : fluid() == LAVA ? 3 - ordinal() + LAVA_3.ordinal() : 0; };
    }
    /** Height of the surface, 0 to 1, when nothing is above. */
    public float surface() { return .875f * level() / (fluid() == LAVA ? 4 : 8); }
    /** Running liquid of a level, or falling when 0. */
    static Block flow(Block kind, int level) { return kind == WATER ? level == 0 ? WATER_FALL : ALL[WATER_7.ordinal() + 7 - level] : level == 0 ? LAVA_FALL : ALL[LAVA_3.ordinal() + 3 - level]; }
    /** Can be pointed at. */
    public boolean target() { return this != AIR && !liquid(); }
    /** Can be built over. Cloud cannot, or it would be lost under what is put there. */
    public boolean replaceable() { return !solid() && shape != FITTING && this != TRELLIS && this != CLOUD && this != COOKWARE; }
    /** Lies only on something, and falls when that goes. */
    public boolean loose() { return this == SAND || this == GRAVEL; }
    /** Can be built and cut in other shapes than a whole block. */
    public boolean shapeable() {
        return shape == CUBE && !leafy() && switch (this) { case AIR, BEDROCK, TNT, CACTUS, COAL_ORE, IRON_ORE, AMBER_STONE, METEOR, HOT_METEOR, RUNE, CHEST, CONGEALED_SLIME, FURNACE, GLASS, COPPER_ORE, TIN_ORE, DIAMOND_ORE, FARMLAND, WET_FARMLAND -> false; default -> true; };
    }
    public boolean farmland() { return this == FARMLAND || this == WET_FARMLAND; }
    public boolean crop() { return this == WHEAT_CROP || this == BARLEY_CROP || this == CROP; }
    /** Keeps a note about its state where other blocks have their shape, see {@link World#note}. */
    public boolean noted() { return grows() || this == COOKWARE; }
    /** Changes by itself in a field. */
    public boolean grows() { return crop() || this == TRELLIS; }
    /** The tool that works this material best. */
    public Items.Tool tool() {
        return Digging.matter(this).tool;
    }
    public boolean breakable() { return target() && this != BEDROCK && this != HOT_METEOR; }
    /** Players may put this down. */
    public boolean placeable() { return breakable() && !crop() && this != COOKWARE && this != WET_FARMLAND || source(); }
    /** Whether this can stay on top of the given block. Plants, crystals and cacti need something under them. */
    public boolean standsOn(Block below) {
        return shape == PAD ? below.liquid() : this == CACTUS ? below == CACTUS || below == SAND : this == TRELLIS ? below.opaque() || below == TRELLIS : this == COOKWARE ? below == FURNACE : crop() ? below.farmland() || Farming.tillable(below) : shape != CROSS || below.opaque();
    }
}
