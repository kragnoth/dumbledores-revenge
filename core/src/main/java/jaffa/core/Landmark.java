package jaffa.core;

/** A large feature with a fixed centre. {@code ground} is the land height there before the landmark changed it. */
public record Landmark(Kind kind, int x, int z, int ground, long seed) {
    public enum Kind {
        OIL_GEYSER(34), SEA_PAGODA(15), GIANT_TREE_ISLAND(34), VOLCANO(52), CRATER_FIELD(80), OIL_SEEP(9), OIL_POOL(9), OBSIDIAN_ALTAR(9), BLOOD_SHRINE(12), SLIME_ISLAND(18);
        /** No part reaches further than this from the centre, except tree crowns. */
        public final int radius;
        Kind(int radius) { this.radius = radius; }
    }
}
