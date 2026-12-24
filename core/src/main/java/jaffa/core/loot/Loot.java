package jaffa.core.loot;

import jaffa.core.loot.Gear.*;
import java.util.*;

/** Rolls gear. Everything follows from the seed, so the same find is the same piece on any machine. */
public final class Loot {
    /** Shares of found gear. */
    public static final double UNIQUE_CHANCE = .01, SET_CHANCE = .08, SMART_CHANCE = .60;
    static final double HIGHEST_DANGER = 12;
    private static final int PLAIN_GRADES = Grade.GEARWROUGHT.ordinal() + 1;
    private Loot() {}

    /**
     * Where and how something is found.
     * @param danger  0 to 8 from the place; bonuses may push it a little higher
     * @param atLeast no plain grade below this one
     * @param uniques false once this dungeon has given its unique
     * @param set     the set of this place, or null; only from floor 3 on
     * @param owned   set pieces the player has, so that drops can favour the others
     * @param over    from floor 4 on: one affix goes 15 percent above its limit
     * @param ready   what the game has; affixes that wait for more are left out
     */
    public record Find(double danger, Grade atLeast, boolean uniques, GearSet set, Set<Base> owned, boolean over, Set<Need> ready) {
        public Find { owned = Set.copyOf(owned); ready = Set.copyOf(ready); if (atLeast.ordinal() >= PLAIN_GRADES) throw new IllegalArgumentException("not a plain grade: " + atLeast); }
        /** Plain gear, no uniques or sets, in a game that has everything. */
        public static Find at(double danger) { return new Find(danger, Grade.SHODDY, false, null, Set.of(), false, EnumSet.allOf(Need.class)); }
    }

    /** The chance of each plain grade, shoddy first; they add up to 1. */
    public static double[] odds(double danger) { return odds(danger, Grade.SHODDY, false); }
    /** Crafted gear: danger 0 and half the chance of the two best grades. A stamp makes it journeyman or better. */
    public static double[] craftOdds(boolean stamp) { return odds(0, stamp ? Grade.JOURNEYMAN : Grade.SHODDY, true); }
    private static double[] odds(double danger, Grade atLeast, boolean crafted) {
        if (Double.isNaN(danger)) throw new IllegalArgumentException("danger is not a number");
        double d = Math.max(0, Math.min(HIGHEST_DANGER, danger)), sum = 0; double[] out = new double[PLAIN_GRADES];
        for (int i = atLeast.ordinal(); i < out.length; i++) { Grade g = Grade.values()[i]; sum += out[i] = g.weight * Math.pow(g.growth, d) * (crafted && g.hidden() ? .5 : 1); }
        for (int i = 0; i < out.length; i++) out[i] /= sum;
        return out;
    }
    /** Extra danger for the next dungeon heart, after this many hearts without a gearwrought piece: the sixth in a row gets 1, the seventh 2. */
    public static int patience(int heartsWithout) { return Math.max(0, heartsWithout - 4); }

    public static Piece roll(long seed, int id, Base base, double danger) { return find(seed, id, base, Find.at(danger)); }
    /** One found piece. A set drop chooses its own base. */
    public static Piece find(long seed, int id, Base base, Find f) {
        Random r = random(seed, 1); Unique u = Unique.of(base);
        // always the same number of draws, so that an option changes no more than it has to
        double set = r.nextDouble(), unique = r.nextDouble(), grade = r.nextDouble(); long own = r.nextLong();
        if (f.set != null && set < SET_CHANCE) {
            List<Base> missing = new ArrayList<>(f.set.pieces); missing.removeAll(f.owned);
            List<Base> from = missing.isEmpty() || r.nextDouble() >= SMART_CHANCE ? f.set.pieces : missing;
            return make(r, id, from.get(r.nextInt(from.size())), Grade.SET, f.set.ordinal(), own, Gear.FOUND | Gear.UNAPPRAISED | (f.over ? Gear.OVERREACHING : 0), f.ready);
        }
        if (f.uniques && u != null && unique < UNIQUE_CHANCE) return make(r, id, base, Grade.UNIQUE, u.ordinal(), own, Gear.FOUND | Gear.UNAPPRAISED, f.ready);
        Grade g = capped(pick(grade, odds(f.danger, f.atLeast, false)), base);
        return make(r, id, base, g, -1, own, Gear.FOUND | (g.hidden() ? Gear.UNAPPRAISED : 0) | (f.over && g.ordinal() >= Grade.JOURNEYMAN.ordinal() ? Gear.OVERREACHING : 0), f.ready);
    }
    /** One crafted piece: known from the start. */
    public static Piece craft(long seed, int id, Base base, boolean stamp, Set<Need> ready) {
        Random r = random(seed, 2); double grade = r.nextDouble(); long own = r.nextLong();
        return make(r, id, base, capped(pick(grade, craftOdds(stamp)), base), -1, own, 0, ready);
    }

    static Grade capped(Grade g, Base b) { return g.ordinal() < PLAIN_GRADES && g.ordinal() > b.material.best.ordinal() ? b.material.best : g; }
    private static Grade pick(double at, double[] odds) {
        int last = 0;
        for (int i = 0; i < odds.length; i++) { if (odds[i] > 0) last = i; if ((at -= odds[i]) < 0) return Grade.values()[i]; }
        return Grade.values()[last];
    }

    static Piece make(Random r, int id, Base b, Grade g, int special, long seed, int flags, Set<Need> ready) {
        List<Integer> work = new ArrayList<>(); List<Roll> list = new ArrayList<>();
        for (int i = 0; i < b.slot.works; i++) work.add(amount(r, g.workLow, g.workHigh));
        int count = g.fewest + r.nextInt(g.most - g.fewest + 1);
        while (list.size() < count) { Affix a = choose(r, b, g, list, g == Grade.SHODDY ? Affix.Kind.FLAW : null, ready); if (a == null) break; list.add(new Roll(a, strength(r, g, b, a))); }
        int title = g == Grade.MASTERWORK || g == Grade.GEARWROUGHT ? GearText.title(r) : -1;
        return new Piece(id, b, g, list.isEmpty() ? flags & ~Gear.OVERREACHING : flags, 0, 0, special, title, seed, work, list);
    }
    /** How strong an affix comes out: within the grade's band, below the material's cap. Flaws are not capped. */
    static int strength(Random r, Grade g, Base b, Affix a) {
        if (a.kind == Affix.Kind.FLAW || a.kind == Affix.Kind.FORBIDDEN) return amount(r, 0, 1);
        double cap = b.material.cap; return amount(r, Math.min(g.rollLow, cap), Math.min(g.rollHigh, cap));
    }
    /** An affix by weight that may join these, or null. A kind of null means before or after the name, whichever has room. */
    static Affix choose(Random r, Base b, Grade g, List<Roll> with, Affix.Kind kind, Set<Need> ready) {
        List<Affix> can = new ArrayList<>(); int sum = 0;
        for (Affix a : Affix.values()) if (a.fits(b.slot) && a.ready(ready) && (kind == null ? a.kind == Affix.Kind.PREFIX || a.kind == Affix.Kind.SUFFIX : a.kind == kind) && room(a, g, with)) { can.add(a); sum += a.weight; }
        if (can.isEmpty()) return null;
        int at = r.nextInt(sum); for (Affix a : can) if ((at -= a.weight) < 0) return a;
        throw new AssertionError();
    }
    /** Journeyman gear takes one before and one after the name, so that its name says it all; better gear three of each. */
    private static boolean room(Affix a, Grade g, List<Roll> with) {
        int same = 0;
        for (Roll o : with) { if (o.affix().group.equals(a.group)) return false; if (o.affix().kind == a.kind) same++; }
        return same < (a.kind == Affix.Kind.FORBIDDEN ? 1 : g == Grade.JOURNEYMAN ? 1 : 3);
    }

    /** What is impossible about this piece, or null. For tests and for looking into strange saves. */
    public static String problem(Piece p) {
        List<Roll> before = new ArrayList<>(); int extra = 0, own = 0;
        for (Roll a : p.affixes()) {
            Affix x = a.affix(); boolean flaw = x.kind == Affix.Kind.FLAW;
            if (!x.fits(p.base().slot)) return x + " does not go on " + p.base();
            if (!room(x, p.grade(), before)) return x + " has no room beside the others";
            if (x.kind == Affix.Kind.FORBIDDEN || flaw && (p.grade() != Grade.SHODDY || own > 0)) extra++; else own++;
            before.add(a);
        }
        if (extra > (p.has(Gear.TEMPERED) ? 1 : 0)) return "more from the altar than it can give";
        if (own > p.grade().most) return own + " affixes on " + p.grade();
        if (p.grade() != capped(p.grade(), p.base())) return p.grade() + " is too good for " + p.base();
        if (p.unique() != null && p.unique().base != p.base()) return p.unique() + " is not a " + p.base();
        if (p.set() != null && !p.set().pieces.contains(p.base())) return p.set() + " has no " + p.base();
        return null;
    }

    static int amount(Random r, double low, double high) { return (int) Math.round(255 * (low + r.nextDouble() * (high - low))); }
    /** Separate streams from one seed, so that one decision never changes another. */
    static Random random(long seed, long stream) {
        long z = seed + stream * 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L; z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return new Random(z ^ z >>> 31);
    }
}
