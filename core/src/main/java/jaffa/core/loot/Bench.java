package jaffa.core.loot;

import jaffa.core.loot.Gear.*;
import java.util.*;

/** The marking bench: scrap from what you do not want, for what you do. Prices are in scrap; taking them is up to the caller. */
public final class Bench {
    /** For a crafted piece that is at least journeyman. */
    public static final int STAMP_COST = 6;
    private Bench() {}

    /** What taking a piece apart by hand gives. Nothing for crafted gear, or planks would turn into scrap without end. */
    public static int scrap(Piece p) { if (!p.has(Gear.FOUND)) return 0; int w = p.workmanship(); return Math.max(1, p.grade().scrap + (w <= 3 ? -1 : w == 10 ? 2 : w >= 7 ? 1 : 0)); }
    /** What crushing wheels make of it: three quarters, but never nothing of a find. */
    public static int crushed(Piece p) { int n = scrap(p); return n == 0 ? 0 : Math.max(1, n * 3 / 4); }

    /** For each quarter of the durability. */
    public static int mendCost(Piece p) { return p.grade().hidden() ? 2 : 1; }
    public static Piece mend(Piece p) { int all = p.durability(); return p.withWear(Math.min(p.wear(), all) - (all + 3) / 4); }

    /** 4, 8, 16, then 32 every time. */
    public static int rerollCost(Piece p) { return 4 << Math.min(3, p.rerolls()); }
    /** Why this affix cannot be rolled again, or null. Flaws and forbidden affixes stay. */
    public static String refusal(Piece p, int index) {
        return p.has(Gear.UNAPPRAISED) ? "Appraise it first" : p.rerolls() >= 255 ? "It has been worked too often"
            : index < 0 || index >= p.affixes().size() || p.affixes().get(index).affix().kind.ordinal() > Affix.Kind.SUFFIX.ordinal() ? "That cannot be changed" : null;
    }
    /** Another affix in the same place, as strong as the grade allows. It can be the same one again with another strength. */
    public static Piece reroll(Piece p, int index, Set<Need> ready) {
        if (refusal(p, index) != null) throw new IllegalArgumentException(refusal(p, index));
        List<Roll> list = new ArrayList<>(p.affixes()); Affix old = list.remove(index).affix(); Random r = Loot.random(p.seed(), 1000 + p.rerolls());
        Affix a = Loot.choose(r, p.base(), p.grade(), list, old.kind, ready); if (a == null) a = old;
        list.add(index, new Roll(a, Loot.strength(r, p.grade(), p.base(), a)));
        return p.withAffixes(index == 0 ? p.flags() & ~Gear.OVERREACHING : p.flags(), p.rerolls() + 1, list);
    }

    /** Whether both can be given away with one of each still left. */
    public static boolean spares(Piece a, Piece b, Collection<Piece> owned) {
        if (a.id() == b.id() || a.set() == null || a.set() != b.set()) return false;
        Set<Base> left = new HashSet<>(); Set<Integer> ids = new HashSet<>();
        for (Piece p : owned) { ids.add(p.id()); if (p.set() == a.set() && p.id() != a.id() && p.id() != b.id()) left.add(p.base()); }
        return ids.contains(a.id()) && ids.contains(b.id()) && left.contains(a.base()) && left.contains(b.base());
    }
    /** Two spares for a piece of the same set that is missing. The caller destroys the two. */
    public static Piece trade(Piece a, Piece b, Base wanted, Collection<Piece> owned, int id, Set<Need> ready) {
        if (!spares(a, b, owned) || !a.set().pieces.contains(wanted)) throw new IllegalArgumentException("not two spares of a set with " + wanted);
        for (Piece p : owned) if (p.set() == a.set() && p.base() == wanted) throw new IllegalArgumentException("nothing is missing there");
        Random r = Loot.random(a.seed() ^ Long.rotateLeft(b.seed(), 1), 4); return Loot.make(r, id, wanted, Grade.SET, a.special(), r.nextLong(), a.flags() & b.flags() & Gear.FOUND, ready);
    }
}
