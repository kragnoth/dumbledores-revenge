package jaffa.core.history;

import jaffa.core.history.Annals.*;
import java.util.*;

/** History in short lines of at most 60 plain letters. */
public final class Tale {
    public static final int LONGEST = 60;
    private Tale() {}

    /** Where a thing comes from. @param by who had it last, if that is not the maker  @param stolen or else bought */
    public record Make(int maker, int year, int by, int since, boolean stolen) {}
    /**
     * Maker and year of a thing without a story of its own, by the seed of the piece: most are the owner's work, some are stolen, few are bought.
     * Null if nobody ever lived in this square.
     */
    public static Make make(Annals h, int cell, long seed) {
        int o = h.owner(cell); if (o < 0) return null;
        Random r = new Random(seed ^ 0x5DEECE66DL * (cell + 1)); Nation n = h.nations.get(o); Place p = h.places.get(cell); int end = p.lived() ? p.left() : n.until(), kind = r.nextInt(10);
        if (kind < 3) {
            List<Event> wars = h.events.stream().filter(e -> e.what() == What.WAR && e.nation() == o && e.year() <= end).toList();
            if (!wars.isEmpty()) { Event e = wars.get(r.nextInt(wars.size())); return new Make(e.other(), between(r, h.nations.get(e.other()).from(), e.year()), o, e.year(), true); }
        } else if (kind == 3) {
            int year = between(r, n.from(), end); List<Integer> alive = new ArrayList<>();
            for (int i = 0; i < h.nations.size(); i++) if (i != o && h.nations.get(i).from() <= year && year <= h.nations.get(i).until()) alive.add(i);
            if (!alive.isEmpty()) { int m = alive.get(r.nextInt(alive.size())); return new Make(m, between(r, h.nations.get(m).from(), year), o, year, false); }
        }
        return new Make(o, between(r, n.from(), end), -1, 0, false);
    }
    /** At most a hundred and twenty years back. */
    private static int between(Random r, int from, int to) { from = Math.max(from, to - 120); return from + r.nextInt(to - from + 1); }

    /** @param yours the year in which the player took it, or 0 */
    public static List<String> thing(Annals h, int cell, long seed, int yours) {
        Make m = make(h, cell, seed); List<String> out = new ArrayList<>();
        if (m != null) { out.add("Made in " + name(h, m.maker) + ", " + m.year); if (m.by >= 0) out.add((m.stolen ? "Taken by " : "Bought by ") + name(h, m.by) + ", " + m.since); }
        if (yours > 0) out.add("Taken by you, " + yours); return out;
    }
    /** The whole list of owners. */
    public static List<String> relic(Annals h, int relic, int yours) {
        Relic q = h.relics.get(relic); List<String> out = new ArrayList<>(); Set<Integer> had = new HashSet<>(); String last = name(h, q.owners().getLast().nation());
        for (Owner o : q.owners()) { out.add((out.isEmpty() ? "Made in " : had.contains(o.nation()) ? "Taken back by " : "Taken by ") + name(h, o.nation()) + ", " + o.year()); had.add(o.nation()); }
        out.add(switch (q.end()) {
            case BURIED -> "Buried by " + last + ", " + q.lost() + ", to be fetched later";
            case PLAGUE -> "Never collected. " + last + " was empty by " + q.lost();
            case STAR -> "Lost under the star of " + q.lost();
            case FIRE -> "Lost when the mountain burned, " + q.lost();
            case LEFT -> "Packed in " + q.lost() + ", and then not taken";
            default -> "Lost when " + last + " fell, " + q.lost();
        });
        if (yours > 0) out.add("Taken by you, " + yours); return out;
    }
    /** Who built it, who had it last, how it ended and for how long it has been empty. No lines where nobody ever lived. */
    public static List<String> place(Annals h, int cell) {
        Place p = h.places.get(cell); if (!p.lived()) return List.of(); List<String> out = new ArrayList<>(); int empty = h.today - p.left();
        out.add("Built by " + name(h, p.builder()) + ", " + p.built()); if (p.holder() != p.builder() || p.held() != p.built()) out.add("Taken by " + name(h, p.holder()) + ", " + p.held());
        out.add(switch (p.end()) { case SACK -> "Burned in war, "; case PLAGUE -> "Emptied by sickness, "; case STAR -> "Struck by a star, "; case FIRE -> "Burned by the mountain, "; default -> "Left, "; } + p.left());
        out.add("Empty for " + empty + (empty == 1 ? " year" : " years")); return out;
    }
    /** For somebody who walks in; null if this was no seat. */
    public static String arrival(Annals h, int cell) { return h.seat(cell) ? name(h, h.places.get(cell).holder()) + ". Empty since " + h.places.get(cell).left() + "." : null; }
    private static String name(Annals h, int nation) { return h.nations.get(nation).name(); }
}
