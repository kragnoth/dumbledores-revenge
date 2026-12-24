package jaffa.core;

/** Which way a funnel faces: always at the chest (or crafter) beside it, so there is nothing to set. */
public final class Funnels {
    /** x, y, z of the six directions; the opposite of i is i ^ 1. */
    public static final int[][] SIDES = {{0, -1, 0}, {0, 1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}};
    private Funnels() {}
    /** Index into SIDES, or -1 if there is nothing to serve. Only funnels that fill can serve a crafter. */
    public static int faces(World w, int x, int y, int z, Block funnel) {
        for (Block want : new Block[]{Block.CHEST, Block.FURNACE, Block.CRAFTER}) if (want != Block.CRAFTER || funnel == Block.FUNNEL_IN)
            for (int i = 0; i < 6; i++) if (w.get(x + SIDES[i][0], y + SIDES[i][1], z + SIDES[i][2]) == want) return i;
        return -1;
    }
}
