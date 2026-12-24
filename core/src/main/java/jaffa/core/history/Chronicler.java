package jaffa.core.history;

import static jaffa.core.history.Annals.*;
import jaffa.core.Biome;
import jaffa.core.history.Annals.*;
import java.util.*;

/** Makes the history of one square, ten years at a time. The same seed, square and land always give the same one. */
final class Chronicler {
    private static final int STEP = 10, HALF = SPAN / 2;
    private static final class People { int id, seat, from, until = -1; Way way; String name; double strength = 1; final Set<Integer> cells = new LinkedHashSet<>(); boolean lives() { return until < 0 && !cells.isEmpty(); } }
    private static final class Site { int builder = -1, built, holder = -1, held, left = -1, work = -1; What end; boolean inUse() { return holder >= 0 && left < 0; } }
    private static final class Thing { int id, title, lost = -1, cell; What end; final List<Owner> owners = new ArrayList<>(); int owner() { return owners.getLast().nation(); } }

    private final Random r; private final int today;
    private final Biome[] land = new Biome[CELLS]; private final Site[] sites = new Site[CELLS];
    private final List<People> peoples = new ArrayList<>(); private final List<Thing> things = new ArrayList<>(); private final List<Event> events = new ArrayList<>();
    /** Seats of nations that are still to come. */
    private final Set<Integer> kept = new HashSet<>();

    static int today(long seed) { return 1180 + new Random(seed * 6364136223846793005L + 1442695040888963407L).nextInt(81); }
    static Annals write(long seed, int sx, int sz, Land land) { return new Chronicler(seed, sx, sz, land).run(); }

    private Chronicler(long seed, int sx, int sz, Land from) {
        today = today(seed); r = new Random((seed ^ sx * 0x9E3779B97F4A7C15L ^ Long.rotateLeft(sz * 0xC2B2AE3D27D4EB4FL, 29)) * 6364136223846793005L + 1442695040888963407L);
        for (int i = 0; i < CELLS; i++) { sites[i] = new Site(); land[i] = from.at(sx * SIZE + (i % SPAN - HALF) * CELL + CELL / 2, sz * SIZE + (i / SPAN - HALF) * CELL + CELL / 2); }
        Set<Way> used = EnumSet.noneOf(Way.class); Set<String> names = new HashSet<>(); boolean home = sx == 0 && sz == 0;
        for (int n = 0, want = 5 + r.nextInt(3); n < want; n++) {
            int best = -1; double most = 0; boolean near = home && n == 0; // the first nation of the first square lives next to where the players wake
            for (int k = 0; k < 40; k++) {
                int c = near ? (HALF + r.nextInt(3) - 1) * SPAN + HALF + r.nextInt(3) - 1 : r.nextInt(CELLS); Way w = Way.of(land[c]); if (w == null || used.contains(w) && n < 4) continue;
                double d = 9; for (People o : peoples) d = Math.min(d, far(c, o.seat)); if (d < 2.2) continue;
                double v = 5 - Math.abs(d - 3.2) - .5 * far(c, HALF * SPAN + HALF) + r.nextDouble(); if (best < 0 || v > most) { most = v; best = c; }
            }
            if (best < 0) continue;
            People a = new People(); a.id = peoples.size(); a.seat = best; a.way = Way.of(land[best]); a.from = n < 3 ? 40 + 10 * r.nextInt(20) : 250 + 10 * r.nextInt(50);
            do a.name = a.way.name(r); while (!names.add(a.name)); used.add(a.way); kept.add(best); peoples.add(a);
        }
    }
    private Annals run() {
        for (int y = 0; y + STEP <= today - 110; y += STEP) step(y);
        // The last century: whoever is left grows small and goes. Nobody rules on the day the players come.
        for (People a : peoples) if (a.until < 0) {
            int year = today - 20 - r.nextInt(70); List<Integer> had = List.copyOf(a.cells);
            for (int c : had) leave(c, c == a.seat ? year : year - r.nextInt(20), What.LEFT);
            for (Thing q : things) if (q.lost < 0 && q.owner() == a.id && r.nextInt(4) > 0) { int c = had.get(r.nextInt(had.size())); lose(q, sites[c].left, c, What.LEFT); }
            fall(a, year, What.LEFT, null);
        }
        events.sort(Comparator.comparingInt(Event::year));
        return new Annals(today, peoples.stream().map(a -> new Nation(a.way, a.name, a.seat, a.from, a.until)).toList(),
            Arrays.stream(sites).map(p -> p.holder < 0 ? Place.WILD : new Place(p.builder, p.built, p.holder, p.held, p.left, p.end, p.work)).toList(),
            things.stream().map(q -> new Relic(q.title, q.owners, q.lost, q.cell, q.end)).toList(), events);
    }

    private void log(int year, What w, People a, People b, int cell, Thing q) { events.add(new Event(year, w, a == null ? -1 : a.id, b == null ? -1 : b.id, cell, q == null ? -1 : q.id)); }
    private void settle(People a, int c, int year) { Site p = sites[c]; if (!p.inUse()) { p.builder = a.id; p.built = year; } a.cells.add(c); p.holder = a.id; p.held = year; p.left = -1; p.end = null; }
    private void leave(int c, int year, What end) { Site p = sites[c]; peoples.get(p.holder).cells.remove(c); p.left = year; p.end = end; }
    /** Moves the seat if it is gone, or ends the nation if nothing is left. */
    private void after(People a, int year, What why, People by) { if (a.cells.isEmpty()) fall(a, year, why, by); else if (!a.cells.contains(a.seat)) a.seat = a.cells.iterator().next(); }
    private void fall(People a, int year, What why, People by) {
        a.until = year; a.cells.clear();
        for (Thing q : things) if (q.lost < 0 && q.owner() == a.id) if (by != null && r.nextInt(4) > 0) take(q, by, a, year, a.seat); else lose(q, year, a.seat, why);
        log(year, What.END, a, by, a.seat, null);
    }
    private void take(Thing q, People by, People from, int year, int cell) { q.owners.add(new Owner(by.id, year)); log(year, What.TAKEN, by, from, cell, q); }
    private void lose(Thing q, int year, int c, What why) { q.lost = year; q.cell = c; q.end = why; log(year, why == What.BURIED ? why : What.LOST, peoples.get(q.owner()), null, c, q); }

    private void step(int y) {
        int[] when = new int[peoples.size()]; for (int i = 0; i < when.length; i++) when[i] = y + r.nextInt(STEP);
        List<People> turn = new ArrayList<>(peoples); turn.sort(Comparator.comparingInt(a -> when[a.id]));
        for (People a : turn) {
            int year = when[a.id];
            if (a.from == y) { settle(a, a.seat, year); kept.remove(a.seat); a.from = year; log(year, What.FOUNDED, a, null, a.seat, null); continue; }
            if (!a.lives()) continue;
            int size = a.cells.size(); a.strength = Math.min(3, a.strength + .02 * size / (1 + size * .4)); double roll = r.nextDouble();
            if (roll < .22) {
                int c = beside(a); if (size < 3 + y / 110 && c >= 0 && !sites[c].inUse() && !kept.contains(c) && land[c] != Biome.OCEAN) { settle(a, c, year); log(year, y > 500 ? What.ROAD : What.FOUNDED, a, null, c, null); }
            } else if (roll < .27) { int c = pick(a); if (sites[c].work < 0) { sites[c].work = a.id; log(year, What.WORK, a, null, c, null); }
            } else if (roll < .33) { if (things.size() < MOST_RELICS) forge(a, year);
            } else if (roll < .43) { People b = rival(a, year); if (b != null) war(a, b, year);
            } else if (roll < .445) {
                int c = pick(a); a.strength *= .5; log(year, What.PLAGUE, a, null, c, null);
                if (c != a.seat || size == 1 && year > a.from + 80 && r.nextInt(3) == 0) { leave(c, year, What.PLAGUE); after(a, year, What.PLAGUE, null); }
            } else if (roll < .475) { // only what was stolen is worth hiding
                for (Thing q : things) if (q.lost < 0 && q.owner() == a.id && q.owners.size() > 1) { lose(q, year, pick(a), What.BURIED); break; }
            }
        }
        if (y > 200 && r.nextInt(10) == 0) {
            int year = y + STEP - 1, c = r.nextInt(CELLS); What w = land[c] == Biome.JUNGLE ? What.FIRE : What.STAR; People a = sites[c].inUse() ? peoples.get(sites[c].holder) : null; if (a != null && a.from == year) return;
            log(year, w, a, null, c, null); if (a != null) { leave(c, year, w); after(a, year, w, null); }
        }
    }
    private void forge(People a, int year) {
        Thing q = new Thing(); q.id = things.size(); do q.title = r.nextInt(WORDS) << 16 | r.nextInt(WORDS); while (things.stream().anyMatch(o -> o.title == q.title));
        q.owners.add(new Owner(a.id, year)); things.add(q); log(year, What.FORGED, a, null, a.seat, q);
    }
    private int pick(People a) { return List.copyOf(a.cells).get(r.nextInt(a.cells.size())); }
    private int beside(People a) { int c = pick(a), x = c % SPAN + r.nextInt(3) - 1, z = c / SPAN + r.nextInt(3) - 1; return x < 0 || z < 0 || x >= SPAN || z >= SPAN ? -1 : z * SPAN + x; }
    /** The nearest nation within five cells; both must be eighty years old. */
    private People rival(People a, int year) {
        People best = null; double d = 5.5;
        for (People b : peoples) if (b != a && b.lives() && year > Math.max(a.from, b.from) + 80) for (int c : b.cells) for (int e : a.cells) if (far(c, e) < d) { d = far(c, e); best = b; }
        return best;
    }
    private void war(People a, People b, int year) {
        double pa = a.strength * Math.sqrt(a.cells.size()) * (.5 + r.nextDouble()), pb = b.strength * Math.sqrt(b.cells.size()) * (.6 + r.nextDouble());
        People w = pa > pb ? a : b, l = w == a ? b : a; int c = pick(l); w.strength *= .85; l.strength *= .65; log(year, What.WAR, w, l, c, null);
        // from a seat most of the treasure goes along, from elsewhere one piece
        List<Thing> loot = new ArrayList<>(things); loot.removeIf(q -> q.lost >= 0 || q.owner() != l.id); Collections.shuffle(loot, r);
        if (c == l.seat) { for (Thing q : loot) if (q == loot.getFirst() || r.nextInt(3) > 0) take(q, w, l, year, c); } else if (!loot.isEmpty()) take(loot.getFirst(), w, l, year, c);
        if (r.nextBoolean()) { leave(c, year, What.SACK); log(year, What.SACK, w, l, c, null); } else { l.cells.remove(c); settle(w, c, year); }
        after(l, year, What.WAR, w);
    }
}
