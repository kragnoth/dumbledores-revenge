package jaffa.core;

import static jaffa.core.Cooking.Type.*;
import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.Cooking.*;
import jaffa.core.Items.Material;
import java.util.*;
import org.junit.jupiter.api.Test;

class CookingTest {
    private static final int APPLE = Items.of(Material.APPLE), WHEAT = Items.of(Material.WHEAT), MEAT = Items.of(Material.COOKED_MEAT), BARLEY = Items.of(Material.BARLEY);
    /** Every way to choose this many types, order aside. */
    private static List<List<Type>> mixes(int n, int from) { if (n == 0) return List.of(List.of()); List<List<Type>> out = new ArrayList<>(); for (int i = from; i < Type.values().length; i++) for (List<Type> rest : mixes(n - 1, i)) { List<Type> m = new ArrayList<>(List.of(Type.values()[i])); m.addAll(rest); out.add(m); } return out; }
    private static void run(Cookware c, int ticks, boolean hot) { for (int i = 0; i < ticks; i++) c.tick(hot); }
    private static Cookware with(Cookware.Kind k, int... items) { Cookware c = new Cookware(k); for (int i : items) assertTrue(c.put(i), Items.name(i)); return c; }

    /** The table of the design, written out a second time as plain sentences. */
    @Test void all120MixesGiveTheDishOfTheTable() {
        int all = 0, odd = 0;
        for (int n = 2; n <= 4; n++) for (List<Type> m : mixes(n, 0)) {
            all++; int g = Collections.frequency(m, GRAIN), v = Collections.frequency(m, VEG), h = Collections.frequency(m, HEARTY), f = Collections.frequency(m, FRUIT), s = Collections.frequency(m, SPICE); Dish want;
            if (g + v + h + s == 0) want = Dish.JAM; else if (s >= 1 && g + v + h >= 2) want = Dish.EMBER_STEW; else if (h >= 1 && v >= 1) want = Dish.HEARTY_STEW; else if (g >= f + v + h + s) want = Dish.PORRIDGE; else if (v + h >= g + f + s) want = Dish.SOUP; else want = Dish.ODD_BROTH;
            for (int turn = 0; turn < n; turn++) { Collections.rotate(m, 1); assertEquals(want, Cooking.dish(m), m.toString()); } if (n == 4 && want == Dish.ODD_BROTH) odd++;
        }
        assertEquals(120, all); assertEquals(18, odd, "as counted in the design");
    }

    @Test void whateverThePotAcceptsBecomesSomethingWeHave() {
        List<Integer> food = Items.all().stream().filter(i -> Cooking.type(i) != null).toList(); assertEquals(9, food.size()); assertTrue(food.containsAll(List.of(WHEAT, BARLEY, MEAT, APPLE))); Set<Integer> made = new HashSet<>();
        for (int a : food) for (int b : food) for (int c : food) for (int d : food) { Cookware p = with(Cookware.Kind.POT, a, b, c, d); assertFalse(p.put(a), "full"); int bowl = Cooking.bowl(p.dish()); assertTrue(Items.valid(bowl)); run(p, Cookware.WAIT + Cookware.BOIL, true); assertTrue(p.done()); assertEquals(Collections.nCopies(4, bowl), p.contents()); made.add(bowl); }
        assertEquals(Set.of(Items.of(Material.JAM), Items.of(Material.PORRIDGE), Items.of(Material.SOUP), Items.of(Material.ODD_BROTH), Items.of(Material.HEARTY_STEW)), made);
        for (int i : Items.all()) { if (Cooking.type(i) == null) assertFalse(new Cookware(Cookware.Kind.POT).put(i), Items.name(i)); if (Cooking.fried(i, false) == 0) assertFalse(new Cookware(Cookware.Kind.PAN).put(i), Items.name(i)); else assertNotEquals(Cooking.fried(i, false), Cooking.fried(i, true)); }
    }

    /** What others see is all in one number beside the block. */
    @Test void theNoteTellsWhatIsInIt() {
        for (Cookware.Kind k : Cookware.Kind.values()) for (int way = 0; way < 4; way++) for (int n = 0; n <= 4; n++) {
            Cookware c = new Cookware(k); for (int i = 0; i < n; i++) c.put(APPLE); boolean flipped = false; Set<Integer> looks = new HashSet<>();
            for (int t = 0; t < 600; t++) {
                int s = c.note(way); assertTrue(s > 0 && s < 0x8000); assertEquals(k, Cookware.kind(s)); assertEquals(way, Cookware.way(s)); assertEquals(n, Cookware.count(s)); assertEquals(c.works(), Cookware.working(s)); assertEquals(c.done(), Cookware.done(s)); assertFalse(Cookware.greens(s)); looks.add(Cookware.look(s));
                if (k == Cookware.Kind.POT) assertEquals(n >= 2 ? Dish.JAM : c.done() ? Dish.JAM : null, Cookware.dish(s)); else { assertNull(Cookware.dish(s)); if (n == 2 && Cookware.look(s) == Cookware.FLIP_NOW) assertTrue(c.flip()); }
                World w = new World(); w.put(new Chunk(0, 0)); w.set(1, 5, 1, Block.COOKWARE, s); assertEquals(s, w.note(1, 5, 1)); assertEquals(0, w.shape(1, 5, 1)); c.tick(true);
            }
            if (k == Cookware.Kind.PAN && n > 0) assertEquals(n == 2 ? Set.of(0, 1, 2) : Set.of(0, 1, 3), looks);
        }
        for (Material m : new Material[]{Material.TOMATO, Material.CABBAGE, Material.PUMPKIN, Material.BEANS}) { Cookware c = with(Cookware.Kind.PAN, Items.of(m)); assertTrue(Cookware.greens(c.note(0))); run(c, 200, true); assertTrue(Cookware.greens(c.note(0))); assertEquals(Items.of(Material.FRIED_GREENS), c.take()); }
    }

    @Test void aFlipBetweenFourAndSixSecondsMakesItGolden() {
        for (double at : new double[]{0, 3, 3.9, 4, 5, 6, 6.1, 7}) {
            Cookware p = with(Cookware.Kind.PAN, APPLE, APPLE); run(p, (int) Math.round(at * Rules.TICKS_PER_SECOND), true); boolean right = at >= 4 && at <= 6; assertEquals(right, p.flip(), at + " s"); assertFalse(p.flip(), "only once");
            run(p, 1000, true); assertEquals(Collections.nCopies(2, Cooking.fried(APPLE, right)), p.contents(), at + " s; and nothing burns");
        }
        Cookware p = with(Cookware.Kind.PAN, APPLE); run(p, 100, true); assertTrue(p.put(APPLE)); run(p, 159, true); assertFalse(p.done(), "the last piece needs its time"); run(p, 1, true); assertTrue(p.done());
        assertFalse(with(Cookware.Kind.POT, WHEAT, WHEAT).flip());
    }

    @Test void onlyFireCooksAndOnlyWorkWantsFire() {
        Cookware pan = new Cookware(Cookware.Kind.PAN), pot = with(Cookware.Kind.POT, WHEAT); assertFalse(pan.works()); run(pot, 1000, true); assertFalse(pot.works() || pot.done(), "one thing is no dish");
        pot.put(APPLE); run(pot, Cookware.WAIT - 1, true); assertFalse(pot.works()); assertTrue(pot.put(BARLEY), "still time to add"); run(pot, Cookware.WAIT, false); assertTrue(pot.works()); run(pot, 1000, false); assertEquals(0, pot.progress(), "cold"); run(pot, 100, true); assertFalse(pot.put(WHEAT), "too late"); run(pot, 300, true); assertTrue(pot.done()); assertFalse(pot.works(), "done wants no fire");
        pan.put(APPLE); assertTrue(pan.works()); run(pan, 500, false); assertFalse(pan.done());
    }

    /** Random hands at it for a long time: what goes in is what comes out, one for one. */
    @Test void nothingIsLostAndNothingIsMade() {
        for (Cookware.Kind k : Cookware.Kind.values()) for (int seed = 0; seed < 200; seed++) {
            Random r = new Random(seed); Cookware c = new Cookware(k); int[] food = {APPLE, WHEAT, MEAT, BARLEY}; int in = 0, out = 0; Map<Integer, Integer> raw = new HashMap<>();
            for (int i = 0; i < 300; i++) switch (r.nextInt(6)) {
                case 0, 1 -> { int f = food[r.nextInt(4)]; if (c.put(f)) { in++; raw.merge(f, 1, Integer::sum); } }
                case 2 -> { int t = c.take(); if (t != 0) { out++; if (raw.containsKey(t)) assertTrue(raw.merge(t, -1, Integer::sum) >= 0, "came out more often than it went in"); } }
                case 3 -> { if (r.nextInt(8) == 0) out += c.spill().size(); }
                case 4 -> c.flip();
                default -> run(c, r.nextInt(300), r.nextInt(4) > 0);
            }
            assertEquals(in, out + c.contents().size(), k + " " + seed); assertTrue(c.contents().size() <= Cookware.MOST);
        }
        // Two players at the last bowl: one gets it.
        Cookware p = with(Cookware.Kind.POT, WHEAT, WHEAT); run(p, 1000, true); int bowl = Items.of(Material.PORRIDGE); assertEquals(List.of(bowl, bowl, 0, 0), List.of(p.take(), p.take(), p.take(), p.take())); assertTrue(p.put(APPLE), "and it can be used again");
        // Dug up half way: everything as it was.
        p = with(Cookware.Kind.POT, WHEAT, APPLE); run(p, 200, true); assertEquals(0, p.take(), "too hot to fish it out"); assertEquals(List.of(WHEAT, APPLE), p.spill()); assertEquals(List.of(), p.spill()); assertFalse(p.works());
    }
}
