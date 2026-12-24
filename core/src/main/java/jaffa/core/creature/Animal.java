package jaffa.core.creature;

import jaffa.core.Biome;
import java.util.*;

/** Creatures that need no fighting. The order is saved and sent: only ever append. */
public enum Animal {
    COW(.9, 1.4, 1.1, 4.6, 3, 5, Biome.PLAINS, Biome.FOREST),
    SHEEP(.8, 1.1, 1.1, 4.8, 4, 7, Biome.PLAINS, Biome.SNOWY),
    PIG(.8, .85, 1.2, 5, 2, 5, Biome.FOREST, Biome.JUNGLE, Biome.SWAMP),
    CHICKEN(.4, .65, 1.3, 4.4, 3, 6, Biome.PLAINS, Biome.JUNGLE);

    /** What it is doing, for drawing. The order is sent: only ever append. Walking and running show in how fast it moves. */
    public enum Pose {
        STAND, /** head down, eating */ GRAZE, /** head up, turned to a player */ LOOK, /** lying down */ LIE, /** running in fright */ BOLT, /** a pig on a lily pad, looking at you */ PERCH }

    /** Set in the look of a sheep without its wool. */
    public static final int SHORN = 16;
    /** The lowest bits of a look: one of four coats. */
    public static final int COATS = 3;

    /** The size of the body; its position is the middle of its feet. */
    public final double width, height;
    /** Blocks per second. */
    public final double stroll, run;
    public final int fewest, most; public final Set<Biome> lands;
    /** They step up one block, never onto a fence, and do not jump far down. */
    public static final Species.Move MOVE = new Species.Move(1, 2, 0, false, null);
    Animal(double width, double height, double stroll, double run, int fewest, int most, Biome... lands) { this.width = width; this.height = height; this.stroll = stroll; this.run = run; this.fewest = fewest; this.most = most; this.lands = Set.of(lands); }
}
