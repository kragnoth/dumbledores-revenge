package jaffa.core.loot;

import jaffa.core.loot.Gear.*;
import java.util.*;

/** The ashen altar: one gamble for each piece, for good. It costs one ember. Show {@link #odds} before the player agrees. */
public final class Altar {
    public enum Flame { LOW, HIGH }
    public enum Outcome { ASCEND, FORBIDDEN, MARRED, SILENT, SHATTERED }
    /** @param piece what is left, or null when it shattered; then scrap is what lies in the ashes */
    public record Result(Outcome outcome, Piece piece, int scrap) {}
    /** Scrap for steadying the altar once: up to 10 points of the bad result become silence. */
    public static final int STEADY_COST = 12;
    private Altar() {}

    /** Why this piece cannot go on the altar, or null. */
    public static String refusal(Piece p) {
        return p.has(Gear.TEMPERED) ? "The altar has already spoken" : p.has(Gear.UNAPPRAISED) ? "Appraise it first" : p.grade() == Grade.UNIQUE || p.grade() == Grade.SET ? "The flame turns away from it" : null;
    }
    /** The true chances for this piece. What cannot happen to it is already counted as what happens instead. */
    public static Map<Outcome, Double> odds(Piece p, Flame flame, boolean steadied, Set<Need> ready) {
        if (refusal(p) != null) throw new IllegalArgumentException(refusal(p));
        double lean = (p.workmanship() - 5.5) * .08, good = 1 + lean, bad = 1 - lean; boolean low = flame == Flame.LOW;
        double[] o = { (low ? 25 : 40) * good, (low ? 25 : 30) * good, low ? 30 * bad : 0, low ? 20 : 0, low ? 0 : 30 * bad };
        double sum = 0; for (double v : o) sum += v; for (int i = 0; i < o.length; i++) o[i] /= sum;
        if (steadied) for (int i : new int[] { 2, 4 }) { double calm = Math.min(.10, o[i]); o[i] -= calm; o[3] += calm; }
        if (p.grade() == p.base().material.best) { o[1] += o[0]; o[0] = 0; }
        if (extra(p, Affix.Kind.FORBIDDEN, ready, new Random(0)) == null) { o[3] += o[1]; o[1] = 0; }
        if (extra(p, Affix.Kind.FLAW, ready, new Random(0)) == null) { o[3] += o[2]; o[2] = 0; }
        Map<Outcome, Double> out = new EnumMap<>(Outcome.class); for (Outcome k : Outcome.values()) out.put(k, o[k.ordinal()]);
        return out;
    }
    /** The gamble. It follows from the piece's own seed, so trying again after a reload gives the same answer. */
    public static Result offer(Piece p, Flame flame, boolean steadied, Set<Need> ready) {
        var odds = odds(p, flame, steadied, ready); Random r = Loot.random(p.seed(), 3); double at = r.nextDouble(); Outcome got = null;
        for (var e : odds.entrySet()) if (e.getValue() > 0) { got = e.getKey(); if ((at -= e.getValue()) < 0) break; }
        int flags = p.flags() | Gear.TEMPERED;
        return switch (got) {
            case ASCEND -> {
                Piece up = Loot.make(r, p.id(), p.base(), Grade.values()[p.grade().ordinal() + 1], -1, p.seed(), flags & ~Gear.OVERREACHING, ready);
                yield new Result(got, new Piece(up.id(), up.base(), up.grade(), up.flags(), Math.min(p.wear(), up.durability()), p.rerolls(), -1, up.title(), up.seed(), up.work(), up.affixes()), 0);
            }
            case FORBIDDEN, MARRED -> {
                List<Roll> list = new ArrayList<>(p.affixes()); list.add(extra(p, got == Outcome.MARRED ? Affix.Kind.FLAW : Affix.Kind.FORBIDDEN, ready, r));
                yield new Result(got, p.withAffixes(flags, p.rerolls(), list), 0);
            }
            case SILENT -> new Result(got, p.withFlags(flags), 0);
            case SHATTERED -> new Result(got, null, 2 * Bench.scrap(p));
        };
    }
    private static Roll extra(Piece p, Affix.Kind kind, Set<Need> ready, Random r) {
        Affix a = Loot.choose(r, p.base(), p.grade(), p.affixes(), kind, ready); return a == null ? null : new Roll(a, Loot.strength(r, p.grade(), p.base(), a));
    }
}
