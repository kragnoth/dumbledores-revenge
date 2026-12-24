package jaffa.core.dungeon;

import static jaffa.core.Block.*;
import jaffa.core.*;

/** What a dungeon is made of. Only blocks that exist; see {@link Dungeon} for the stand-ins. */
public enum Theme {
    //          shell      inside     pillars      weak wall     gate          liquid light
    BLACK_VAULT(OBSIDIAN,  MARBLE,    BASALT,      SHALE,        AMBER_STONE,  WATER, AIR_CRYSTAL),
    BURIED_HALL(SANDSTONE, LIMESTONE, SANDSTONE,   CLAYSTONE,    REDWOOD_LOG,  OIL,   FIRE_CRYSTAL),
    RED_CISTERN(COBBLESTONE, STONE,   COBBLESTONE, SHALE,        OBSIDIAN,     BLOOD, FIRE_CRYSTAL),
    STAR_PIT(   SHALE,     STONE,     SHALE,       IRON_ORE,     OBSIDIAN,     LAVA,  METEOR),
    /** Leaves the middle cell of every floor alone, for the pipe of the volcano. */
    FORGE(      BASALT,    SHALE,     BASALT,      COBBLESTONE,  OBSIDIAN,     LAVA,  FIRE_CRYSTAL),
    UNDERCROFT( STONE,     MARBLE,    REDWOOD_LOG, COBBLESTONE,  OBSIDIAN,     WATER, WATER_CRYSTAL),
    ROOT_CELLAR(LOG,       DIRT,      LOG,         AMBER_STONE,  OBSIDIAN,     WATER, SHIMMERLEAF);

    /** The weak stone is the one that does not belong: it differs from everything else in the walls. */
    public final Block shell, inside, pillar, weak, gate, liquid, light;
    Theme(Block shell, Block inside, Block pillar, Block weak, Block gate, Block liquid, Block light) {
        this.shell = shell; this.inside = inside; this.pillar = pillar; this.weak = weak; this.gate = gate; this.liquid = liquid; this.light = light;
    }
    boolean hollowCore() { return this == FORGE; }

    /** The dungeon under this kind of landmark, or null if it has none. */
    public static Theme under(Landmark.Kind k) {
        return switch (k) {
            case OBSIDIAN_ALTAR -> BLACK_VAULT; case OIL_POOL, OIL_SEEP -> BURIED_HALL; case BLOOD_SHRINE -> RED_CISTERN; case CRATER_FIELD -> STAR_PIT;
            case VOLCANO -> FORGE; case SEA_PAGODA -> UNDERCROFT; case GIANT_TREE_ISLAND -> ROOT_CELLAR; case OIL_GEYSER, SLIME_ISLAND -> null;
        };
    }
}
