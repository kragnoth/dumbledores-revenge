package jaffa.core.history;
import jaffa.core.*;
import java.util.*;
/** Trial of a small history: the same from the same seed, nothing saved. */
public final class Annals {
    static final int STEP = 10, SPAN = 11, HALF = SPAN / 2, CELL = 320;
    enum Way { // land, sounds first / middle / last
        FIELD(Biome.PLAINS, "Ha Bre Mo We Ta Lo", "l r m n d", "den ley wick mer dow"), WOOD(Biome.FOREST, "El O Fa Ny Si Ve", "r l th n s", "wen ash orn ith ael"),
        FEN(Biome.SWAMP, "Mu Glo Ub Do Pu Sho", "g b m d l", "mok ulm og ush umb"), DUNE(Biome.DESERT, "Za Qa Ir Sha Ke Ta", "r z h m k", "eth ar im ush et"),
        FROST(Biome.SNOWY, "Sk Hro Ga Ji Ul Sta", "v r k l d", "gar inn holt ek ur"), GIANTWOOD(Biome.REDWOOD, "Do Ha Bo Gru Te Ro", "r m rr nd l", "dun ock am und ost"),
        VINE(Biome.JUNGLE, "Xi To Ca Yu Pa Ne", "l c t p n", "tla oca ali ixa uma"), GLIMMER(Biome.MAGIC_FOREST, "Ae Lu I Se My Vi", "l v ss n r", "iel ume ai ora ys");
        final Biome land; final String[] a, b, c;
        Way(Biome l, String a, String b, String c) { land = l; this.a = a.split(" "); this.b = b.split(" "); this.c = c.split(" "); }
        String word(Random r) { String s = a[r.nextInt(a.length)]; if (!"aeiouy".contains(s.substring(s.length() - 1))) s += "aeiou".charAt(r.nextInt(5)); return s + b[r.nextInt(b.length)] + c[r.nextInt(c.length)]; }
        static Way of(Biome b) { for (Way w : values()) if (w.land == b) return w; return null; }
    }
    enum What { FOUNDED, ROAD, WORK, WAR, SACK, PLAGUE, FIRE, STAR, FORGED, TAKEN, BURIED, LEFT, END }
    record Event(int year, What what, int nation, int other, int cell, int thing) {}
    static final class Nation { int id, seat, born, end = -1; Way way; String name; double strength = 1; final Set<Integer> cells = new LinkedHashSet<>(); boolean lives() { return end < 0; } }
    static final class Relic { int id, maker, year, cell; String name; final List<int[]> owners = new ArrayList<>(); int lost = -1; What how; }
    /** Who held a cell last, when it was built and left, and why. */
    static final class Place { int nation = -1, built, left = -1; What why; boolean work; }
    final int today; final List<Nation> nations = new ArrayList<>(); final List<Relic> relics = new ArrayList<>(); final List<Event> events = new ArrayList<>(); final Place[] places = new Place[SPAN * SPAN];
    private final Biome[] land = new Biome[SPAN * SPAN]; private final Random r;
    private static final String[] FIRST = {"Ember","Hollow","Rust","Lantern","Salt","Thunder","Moss","Copper","Winter","Gravel","Raven","Tallow","Marrow","River","Cinder","Bramble","Iron","Dusk","Clay","Storm"}, SECOND = {"Vow","Song","Tooth","Promise","Hand","Debt","Whisper","Crown","Answer","Oath","Shift","Bell","Thorn","Ledger","Spark","Grudge","Mercy","Wake","Anvil","Errand"};

    public Annals(long seed, Terrain t) {
        r = new Random(seed * 6364136223846793005L + 1442695040888963407L); today = 1180 + r.nextInt(81);
        for (int i = 0; i < land.length; i++) { places[i] = new Place(); int x = (i % SPAN - HALF) * CELL + 160, z = (i / SPAN - HALF) * CELL + 160; land[i] = t.biome(x, z); }
        Set<Way> used = EnumSet.noneOf(Way.class); int want = 5 + r.nextInt(3); Set<String> names = new HashSet<>();
        for (int n = 0; n < want; n++) {
            int best = -1; double score = -99;
            for (int k = 0; k < 40; k++) { int c = n == 0 ? nearHome() : r.nextInt(land.length); Way w = Way.of(land[c]); if (w == null || used.contains(w) && n < 4) continue; double d = 9; for (Nation o : nations) d = Math.min(d, far(c, o.seat)); if (d < 2.2) continue; double v = 5 - Math.abs(d - 3.2) - .5 * far(c, HALF * SPAN + HALF) + r.nextDouble(); if (n == 0 && best < 0 || v > score) { score = v; best = c; } }
            if (best < 0) continue; Nation a = new Nation(); a.id = nations.size(); a.seat = best; a.way = Way.of(land[best]); used.add(a.way); a.born = n < 3 ? 40 + 10 * r.nextInt(20) : 250 + 10 * r.nextInt(50); do a.name = Names.valueOf(a.way.name()).next(r); while (!names.add(a.name)); nations.add(a);
        }
        for (int y = 0; y < today - 110; y += STEP) step(y);
        // The last century: whoever is left grows small and goes. Nobody rules on the day the player comes.
        for (Nation a : nations) if (a.lives()) { int y = today - 20 - r.nextInt(70); List<Integer> had = List.copyOf(a.cells); for (Relic q : relics) if (q.lost < 0 && owner(q) == a.id && r.nextInt(4) > 0) { int c = had.get(r.nextInt(had.size())); lose(q, y - r.nextInt(10), c, What.LEFT); } for (int c : had) leave(c, c == a.seat ? y : y - r.nextInt(20), What.LEFT); fall(a, y, What.LEFT, -1); }
        for (Relic q : relics) if (q.lost < 0) throw new IllegalStateException(); events.sort(Comparator.comparingInt(Event::year));
    }
    private int nearHome() { int x = HALF + r.nextInt(3) - 1, z = HALF + r.nextInt(3) - 1; return z * SPAN + x; }
    private static double far(int a, int b) { return Math.hypot(a % SPAN - b % SPAN, a / SPAN - b / SPAN); }
    private void log(int y, What w, int n, int o, int c, int t) { events.add(new Event(y, w, n, o, c, t)); }
    private void take(Nation a, int c, int y) { Place p = places[c]; a.cells.add(c); p.nation = a.id; p.built = y; p.left = -1; p.why = null; }
    private void leave(int c, int y, What why) { Place p = places[c]; if (p.nation >= 0) nations.get(p.nation).cells.remove(c); p.left = Math.max(p.built, y); p.why = why; }
    private void fall(Nation a, int y, What why, int by) {
        a.end = y; a.cells.clear(); log(y, What.END, a.id, by, a.seat, -1);
        for (Relic q : relics) if (q.lost < 0 && owner(q) == a.id) if (by >= 0 && r.nextInt(3) > 0) { q.owners.add(new int[]{by, y}); q.cell = nations.get(by).seat; log(y, What.TAKEN, by, a.id, a.seat, q.id); } else lose(q, y, a.seat, why);
    }
    private void lose(Relic q, int y, int c, What why) { q.lost = y; q.cell = c; q.how = why; log(y, What.BURIED, owner(q), -1, c, q.id); }
    private static int owner(Relic q) { return q.owners.getLast()[0]; }

    private void step(int y) {
        int[] when = new int[nations.size()]; for (int i = 0; i < when.length; i++) when[i] = y + r.nextInt(STEP); List<Nation> turn = new ArrayList<>(nations); turn.sort(Comparator.comparingInt(n -> when[n.id]));
        for (Nation a : turn) { int year = when[a.id];
            if (a.born / STEP * STEP == y) { take(a, a.seat, year); a.born = year; log(year, What.FOUNDED, a.id, -1, a.seat, -1); }
            if (a.cells.isEmpty() || !a.lives()) continue;
            a.strength = Math.min(3, a.strength + .02 * a.cells.size() / (1 + a.cells.size() * .4)); double roll = r.nextDouble();
            if (roll < .22 && a.cells.size() < 3 + y / 110) { // spread
                int c = beside(a); if (c >= 0 && places[c].nation < 0 | places[c].left >= 0 && land[c] != Biome.OCEAN) { take(a, c, year); log(year, y > 500 ? What.ROAD : What.FOUNDED, a.id, -1, c, -1); }
            } else if (roll < .27) { int c = pick(a); if (!places[c].work) { places[c].work = true; log(year, What.WORK, a.id, -1, c, -1); } }
            else if (roll < .33 && relics.size() < 40) { Relic q = new Relic(); q.id = relics.size(); q.maker = a.id; q.year = year; q.cell = a.seat; Set<String> had = new HashSet<>(); for (Relic o : relics) had.add(o.name); do q.name = FIRST[r.nextInt(20)] + " " + SECOND[r.nextInt(20)]; while (had.contains(q.name)); q.owners.add(new int[]{a.id, year}); relics.add(q); log(year, What.FORGED, a.id, -1, a.seat, q.id); }
            else if (roll < .41) { Nation b = rival(a, year); if (b != null) war(a, b, year); }
            else if (roll < .425) { int c = pick(a); a.strength *= .5; log(year, What.PLAGUE, a.id, -1, c, -1); if (c != a.seat) leave(c, year, What.PLAGUE); else if (a.cells.size() == 1 && r.nextInt(3) == 0) { leave(c, year, What.PLAGUE); fall(a, year, What.PLAGUE, -1); } }
            else if (roll < .455) { for (Relic q : relics) if (q.lost < 0 && owner(q) == a.id) { if (r.nextBoolean()) { lose(q, year, pick(a), What.BURIED); break; } } }
        }
        if (y > 200 && r.nextInt(40) == 0) { int year = y + STEP - 1, c = r.nextInt(land.length); What w = land[c] == Biome.JUNGLE ? What.FIRE : What.STAR; Place p = places[c]; log(year, w, p.left < 0 ? p.nation : -1, -1, c, -1); if (p.nation >= 0 && p.left < 0) { Nation a = nations.get(p.nation); leave(c, year, w); if (a.lives() && a.cells.isEmpty()) fall(a, year, w, -1); else if (c == a.seat) a.seat = a.cells.iterator().next(); } }
    }
    private int pick(Nation a) { int k = r.nextInt(a.cells.size()); for (int c : a.cells) if (k-- == 0) return c; return a.seat; }
    private int beside(Nation a) { int c = pick(a), x = c % SPAN + r.nextInt(3) - 1, z = c / SPAN + r.nextInt(3) - 1; return x < 0 || z < 0 || x >= SPAN || z >= SPAN ? -1 : z * SPAN + x; }
    private Nation rival(Nation a, int year) { Nation best = null; double d = 5.5; for (Nation b : nations) if (b != a && b.lives() && !b.cells.isEmpty() && year > b.born + 80 && year > a.born + 80) for (int c : b.cells) for (int e : a.cells) if (far(c, e) < d) { d = far(c, e); best = b; } return best; }
    private void war(Nation a, Nation b, int y) {
        double pa = a.strength * Math.sqrt(a.cells.size()) * (.5 + r.nextDouble()), pb = b.strength * Math.sqrt(b.cells.size()) * (.6 + r.nextDouble()); Nation w = pa > pb ? a : b, l = w == a ? b : a; int c = pick(l); w.strength *= .85; l.strength *= .65;
        log(y, What.WAR, w.id, l.id, c, -1); boolean seat = c == l.seat;
        if (seat || r.nextInt(3) == 0) for (Relic q : relics) if (q.lost < 0 && owner(q) == l.id) { q.owners.add(new int[]{w.id, y}); q.cell = w.seat; log(y, What.TAKEN, w.id, l.id, c, q.id); break; }
        if (r.nextInt(2) == 0) { leave(c, y, What.SACK); log(y, What.SACK, w.id, l.id, c, -1); } else { l.cells.remove(c); take(w, c, y); }
        if (l.cells.isEmpty()) fall(l, y, What.WAR, w.id); else if (seat) l.seat = l.cells.iterator().next();
    }
    // ---- telling ----
    String where(int c) { int dx = c % SPAN - HALF, dz = c / SPAN - HALF; return dx == 0 && dz == 0 ? "where you woke" : ((dz < 0 ? "north" : dz > 0 ? "south" : "") + (dx < 0 ? "west" : dx > 0 ? "east" : "")) + " " + (int) (Math.hypot(dx, dz) * CELL); }
    String tell(Event e) {
        String n = e.nation < 0 ? "nobody" : nations.get(e.nation).name, o = e.other < 0 ? "" : nations.get(e.other).name, q = e.thing < 0 ? "" : relics.get(e.thing).name;
        return e.year + "  " + switch (e.what) { case FOUNDED -> n + " settle"; case ROAD -> n + " lay a road and settle"; case WORK -> n + " raise a great work"; case WAR -> n + " beat " + o; case SACK -> n + " burn a place of " + o; case PLAGUE -> "plague in " + n; case FIRE -> "the mountain burns, " + n + " flee"; case STAR -> "a star falls on " + n; case FORGED -> n + " make " + q; case TAKEN -> n + " take " + q + " from " + o; case BURIED -> q + " is lost with " + n; case LEFT -> n + " leave"; case END -> n + " are no more" + (o.isEmpty() ? "" : ", through " + o); } + " (" + where(e.cell) + ")";
    }
    public static void main(String[] a) {
        int bad = 0; double sum = 0, worst = 0; List<Integer> ev = new ArrayList<>(), na = new ArrayList<>(), re = new ArrayList<>(), own = new ArrayList<>(), pl = new ArrayList<>(), nearR = new ArrayList<>(), age = new ArrayList<>(); int[] why = new int[What.values().length]; double land = 0;
        int runs = 500; for (long s = 1; s <= runs; s++) {
            long t0 = System.nanoTime(); Terrain t = new Terrain(s); for (int i = 0; i < 121; i++) t.biome((i % 11 - 5) * 320 + 160, (i / 11 - 5) * 320 + 160); long t1 = System.nanoTime(); Annals h = new Annals(s, t); long t2 = System.nanoTime(); double ms = (t2 - t0) / 1e6; if (s > 20) { sum += ms; worst = Math.max(worst, ms); }
            Annals g = new Annals(s, t); if (!g.events.equals(h.events)) { bad++; System.out.println("not the same " + s); }
            ev.add(h.events.size()); na.add(h.nations.size()); re.add(h.relics.size()); int p = 0; for (Place q : h.places) if (q.nation >= 0) { p++; if (q.left < 0 || q.left > h.today || q.left < q.built) { bad++; if (bad < 5) System.out.println("place " + s + " " + q.built + " " + q.left + " today " + h.today); } why[q.why.ordinal()]++; age.add(h.today - q.left); } pl.add(p); int close = 0;
            for (Relic q : h.relics) { own.add(q.owners.size()); if (q.lost < 0) { bad++; if (bad < 9) System.out.println("relic not lost " + s); } int last = q.year - 1; for (int[] o : q.owners) { if (o[1] < last) { bad++; if (bad < 9) System.out.println("order " + s); } last = o[1]; Nation n = h.nations.get(o[0]); if (n.end >= 0 && o[1] > n.end + 2) { bad++; if (bad < 9) System.out.println("dead owner " + s); } } if (q.lost < last) { bad++; if (bad < 9) System.out.println("lost early"); } if (Math.hypot(q.cell % SPAN - HALF, q.cell / SPAN - HALF) < 2.9) close++; } nearR.add(close);
        }
        System.out.printf("bad %d; with land %.2f ms on average, worst %.2f%n", bad, sum / (runs - 20), worst); for (var e : Map.of("events", ev, "nations", na, "relics", re, "owners", own, "places of 121", pl, "relics within 900", nearR, "years empty", age).entrySet()) { List<Integer> l = e.getValue(); Collections.sort(l); System.out.println(e.getKey() + ": 10% " + l.get(l.size() / 10) + " middle " + l.get(l.size() / 2) + " 90% " + l.get(l.size() * 9 / 10) + " least " + l.getFirst() + " most " + l.getLast()); }
        for (What w : What.values()) if (why[w.ordinal()] > 0) System.out.print(w + " " + why[w.ordinal()] + "  "); System.out.println();
        for (long s : new long[]{Long.parseLong(a.length > 0 ? a[0] : "12")}) { Annals h = new Annals(s, new Terrain(s)); System.out.println("\nseed " + s + ", today " + h.today); for (Nation n : h.nations) System.out.println(n.name + " " + n.way + " " + n.born + "-" + n.end + " seat " + h.where(n.seat)); for (Event e : h.events) if (e.what != What.ROAD && !(e.what == What.FOUNDED && e.cell != h.nations.get(e.nation).seat)) System.out.println(h.tell(e)); for (Relic q : h.relics) if (q.owners.size() > 2) { System.out.print(q.name + ": made " + q.year); for (int[] o : q.owners) System.out.print(" > " + h.nations.get(o[0]).name + " " + o[1]); System.out.println(" lost " + q.lost + " " + q.how + " " + h.where(q.cell)); } }
    }
}
