package jaffa.core;

/**
 * How long a block takes to break. Always whole swings of the arm, so that the last blow is the one that breaks it.
 * Bare hands are slow but break everything that can be broken; a tool made for something else works like a bare hand.
 */
public final class Digging {
    /** Seconds for one swing. */
    public static final double SWING = .3;
    private static final double PAUSE = .2, PAUSE_LEAST = .05, PAUSE_MOST = .3;

    /** Swings with a bare hand, then with the right tool of wood, stone and iron. */
    private enum Matter {
        AT_ONCE(1, 1, 1, 1), SOFT(2, 1, 1, 1), EARTH(3, 2, 2, 1), GRAVEL(4, 3, 2, 1),
        TRUNK(10, 6, 4, 2), JOINERY(6, 4, 3, 2), MACHINE(4, 2, 2, 1),
        ROCK(12, 5, 3, 2), HARD_ROCK(16, 8, 5, 3), OBSIDIAN(60, 40, 25, 12);
        final int[] swings;
        Matter(int... swings) { this.swings = swings; }
    }
    private Digging() {}

    /** Goes by the right tool and the strength of a block where it can, so that new blocks get a sensible time by themselves. */
    private static Matter matter(Block b) {
        if (b.leafy()) return Matter.SOFT;
        if (!b.solid() || b == Block.TNT) return Matter.AT_ONCE;
        if (b.machine()) return Matter.MACHINE;
        return switch (b.tool()) {
            case AXE -> switch (b) { case CACTUS -> Matter.SOFT; case PLANKS, CHEST, SCREEN_WALL -> Matter.JOINERY; default -> Matter.TRUNK; };
            case SHOVEL -> switch (b) { case SNOW -> Matter.SOFT; case GRAVEL -> Matter.GRAVEL; default -> Matter.EARTH; };
            default -> b.resistance >= 10 ? Matter.OBSIDIAN : b.resistance >= 4 || b == Block.IRON_ORE ? Matter.HARD_ROCK : Matter.ROCK;
        };
    }

    /**
     * Blows needed, or 0 if it never breaks.
     * @param tier 0 for none, 1 wood, 2 stone, 3 iron, as in {@link Items#tier}
     */
    public static int swings(Block b, Items.Tool tool, int tier) {
        if (!b.breakable()) return 0;
        int[] s = matter(b).swings; return s[tool != Items.Tool.NONE && tool == b.tool() ? Math.max(0, Math.min(s.length - 1, tier)) : 0];
    }
    /** Seconds until it breaks, endless if it never does. */
    public static double seconds(Block b, Items.Tool tool, int tier) { int n = swings(b, tool, tier); return n == 0 ? Double.POSITIVE_INFINITY : n * SWING; }
    /** With the thing in hand, which may be no tool at all. */
    public static double seconds(Block b, int item) { return seconds(b, Items.tool(item), Items.tier(item)); }
    /** Rest before the next block while the button is held, so that each one has an ending. */
    public static double pause(double seconds) { return Math.max(PAUSE_LEAST, Math.min(PAUSE_MOST, seconds * PAUSE)); }
}
