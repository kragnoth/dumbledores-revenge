package jaffa.core.creature;

import jaffa.core.Block;

/** The creatures of research/design/CREATURES.md, as numbers. The order may be saved: only ever append. Times are in ticks of 1/20 second. */
public enum Species {
    CLODLING(.8, .8, 8, 2, Temper.NEUTRAL, 2, 3.5, walk(1, 3), 10, 0, 12, 2, 16, 1.6, 90, 4, true),
    MOSSBACK(1.9, 1.6, 40, 5, Temper.NEUTRAL, 1.2, 4.2, walk(1, 2), 12, 0, 20, 4, 40, 2.6, 80, 5, false),
    SILTJAW(1.4, .7, 18, 5, Temper.HOSTILE, 2.5, 6, new Move(1, 2, 0, false, Block.SAND), 10, 1.5, 14, 4, 34, 2.6, 60, 9, true),
    RATTLEPOT(.7, 1.1, 6, 0, Temper.SHY, 1.5, 5.6, walk(1, 4), 9, 1, 0, 0, 0, 0, 0, 0, true),
    WICK(.5, .7, 6, 2, Temper.HOSTILE, 1.5, 3, new Move(0, 0, 0, true, null), 12, 0, 16, 2, 30, 7, 20, 0, true),
    COGBACK(.9, .7, 14, 3, Temper.HOSTILE, 2, 4.4, new Move(1, 3, 12, false, null), 12, .5, 12, 3, 22, 2, 70, 7, true),
    DRIP(.8, .6, 10, 3, Temper.HOSTILE, 1.2, 3, walk(1, 6), 7, 1, 16, 3, 24, 1.8, 120, 5, true),
    HUSH(.7, 2.4, 24, 6, Temper.HOSTILE, 1.2, 6.2, walk(1, 3), 0, 1, 12, 3, 30, 2.2, 110, 3, false),
    SHARDMITE(.4, .4, 3, 1, Temper.HOSTILE, 3, 5.4, walk(1, 6), 12, 0, 8, 3, 14, 1.6, 60, 8, true),
    PLINTH(1.8, 2.8, 60, 9, Temper.GUARD, 1.4, 3.2, walk(1, 1), 10, 0, 24, 3, 50, 3.2, 100, 0, false);

    /** NEUTRAL fights only back, SHY runs away, a GUARD never goes far from its post. */
    public enum Temper { HOSTILE, NEUTRAL, SHY, GUARD }
    /** @param up blocks it can jump; @param drop blocks it dares to fall; @param climb how high above the floor it goes up walls; @param only the one block it can live on, or null */
    public record Move(int up, int drop, int climb, boolean flies, Block only) {}
    private static Move walk(int up, int drop) { return new Move(up, drop, 0, false, null); }

    public final double width, height; public final int health, damage; public final Temper temper;
    /** Blocks per second. A player walks 4.6 and runs 7. */
    public final double stroll, run;
    public final Move move;
    /** How far it sees, and what share of the reach of a noise it hears. */
    public final double sight, hearing;
    public final int windUp, strike, recover;
    /** Reach counts from middle to middle; the arc is in degrees; lunge is the speed of a jump forward during the strike. */
    public final double reach, arc, lunge;
    /** A heavy hit during the wind-up stops the attack. */
    public final boolean staggers;

    Species(double width, double height, int health, int damage, Temper temper, double stroll, double run, Move move, double sight, double hearing, int windUp, int strike, int recover, double reach, double arc, double lunge, boolean staggers) {
        this.width = width; this.height = height; this.health = health; this.damage = damage; this.temper = temper; this.stroll = stroll; this.run = run; this.move = move; this.sight = sight; this.hearing = hearing;
        this.windUp = windUp; this.strike = strike; this.recover = recover; this.reach = reach; this.arc = arc; this.lunge = lunge; this.staggers = staggers;
    }
    /** Whole blocks a body takes up, sideways and upwards. */
    int wide() { return (int) Math.ceil(width); }
    int high() { return (int) Math.ceil(height); }
}
