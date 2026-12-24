package jaffa.core.loot;

import jaffa.core.*;
import jaffa.core.loot.Gear.*;
import java.util.*;

/** What all the gear a player uses adds up to, with the limits applied. The server must work this out itself. */
public final class Sums {
    /** The most that gear may do to damage in a second, and to digging. */
    public static final double MOST_POWER = 2;
    private static final Map<Stat, Double> MOST = Map.of(Stat.REACH, 1.5, Stat.WALK, .25, Stat.JUMP, .75, Stat.PICKUP, 4.0, Stat.BURN, .75);
    private final Map<Stat, Double> sums = new EnumMap<>(Stat.class); private final Map<GearSet, Integer> sets = new EnumMap<>(GearSet.class);
    private final Piece held; private double armour;

    /** Seconds for one swing at a block with this in hand, or null for something ordinary. Only the right tool, or one that helps, gets faster. */
    public static double swing(Piece held, Block b, int y) { return held == null || !Digging.matter(b).suits(Items.tool(held.base().item())) ? Digging.SWING : Digging.SWING / new Sums(held, List.of()).digging(y); }

    /** @param held the piece in hand or null; @param worn at most one for each of head, body and feet */
    public Sums(Piece held, Collection<Piece> worn) {
        if (held != null && !held.base().slot.held()) throw new IllegalArgumentException(held.base() + " in hand");
        Set<Slot> taken = EnumSet.noneOf(Slot.class); this.held = held != null && !held.broken() ? held : null; if (this.held != null) add(this.held);
        for (Piece p : worn) {
            if (p.base().slot.held() || !taken.add(p.base().slot)) throw new IllegalArgumentException(p.base() + " cannot be worn with the rest");
            if (!p.broken()) { add(p); armour += p.base().armour * p.work(Stat.ARMOUR) * (1 + p.affix(Stat.ARMOUR)); }
        }
        sets.forEach((s, n) -> { if (n >= 2) add(s.second, s.secondValue); if (n >= 3) add(s.third, s.thirdValue); });
    }
    private void add(Piece p) {
        for (Stat s : Stat.values()) if (s != Stat.ARMOUR && s != Stat.DURABILITY && s != Stat.WEAR_RATE) add(s, p.affix(s));
        if (p.set() != null && !p.has(Gear.UNAPPRAISED)) sets.merge(p.set(), 1, Integer::sum);
    }
    private void add(Stat s, double v) { if (v != 0) sums.merge(s, v, s.strongest() ? Math::max : Double::sum); }

    /** The sum of one number, never above its limit. Armour, damage and digging have their own methods. */
    public double get(Stat s) { double v = sums.getOrDefault(s, 0.0), most = MOST.getOrDefault(s, Double.MAX_VALUE); return Math.max(-most, Math.min(most, v)); }
    /** How many pieces of this set count. */
    public int count(GearSet s) { return sets.getOrDefault(s, 0); }
    public boolean ability(GearSet s) { return count(s) >= s.pieces.size(); }
    public double armour() { return armour; }
    /** Times the plain swing speed. */
    public double swing() { return held == null ? 1 : 1 + get(Stat.SWING); }
    /** Times the plain damage. Together with {@link #swing} at most {@link #MOST_POWER}. */
    public double damage() { return held == null ? 1 : Math.min(MOST_POWER / swing(), held.work(Stat.DAMAGE) * (1 + get(Stat.DAMAGE))); }
    /** Times the plain digging speed at this height, swing speed included. */
    public double digging(int y) {
        if (held == null) return 1;
        double more = get(Stat.DIGGING) + (y < 30 ? get(Stat.DEEP) : 0) + (held.unique() == Unique.LAST_SHIFT && !held.has(Gear.UNAPPRAISED) ? .4 * held.worn() : 0);
        return Math.min(MOST_POWER, held.work(Stat.DIGGING) * (1 + more) * swing());
    }
}
