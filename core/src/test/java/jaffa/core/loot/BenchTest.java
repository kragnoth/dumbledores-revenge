package jaffa.core.loot;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.loot.Altar.*;
import jaffa.core.loot.Gear.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Altar and marking bench. */
class BenchTest {
    private static final Set<Need> ALL = LootTest.ALL;
    private static Piece sword(Grade g, int work, long seed) { return new Piece(Gear.FIRST, Base.IRON_SWORD, g, Gear.FOUND, 0, 0, -1, -1, seed, List.of(work), List.of()); }
    private static int work(int shown) { return (shown - 1) * 255 / 9; }

    @Test void altarOddsFollowTheDesign() {
        int[][] low = { { 1, 17, 17, 44, 22 }, { 5, 24, 24, 31, 20 }, { 10, 32, 32, 18, 19 } }, high = { { 1, 30, 22, 48 }, { 5, 39, 29, 32 }, { 10, 48, 36, 17 } };
        for (int i = 0; i < 3; i++) {
            Piece p = sword(Grade.COMMON, work(low[i][0]), 1); assertEquals(low[i][0], p.workmanship());
            var l = Altar.odds(p, Flame.LOW, false, ALL); var h = Altar.odds(p, Flame.HIGH, false, ALL);
            for (int k = 0; k < 4; k++) assertEquals(low[i][k + 1], 100 * l.get(Outcome.values()[k]), .6, low[i][0] + " low " + k);
            assertEquals(high[i][1], 100 * h.get(Outcome.ASCEND), .6); assertEquals(high[i][2], 100 * h.get(Outcome.FORBIDDEN), .6); assertEquals(high[i][3], 100 * h.get(Outcome.SHATTERED), .6);
            for (Flame f : Flame.values()) for (boolean steady : new boolean[] { false, true }) assertEquals(1, Altar.odds(p, f, steady, ALL).values().stream().mapToDouble(v -> v).sum(), 1e-9);
            assertEquals(h.get(Outcome.SHATTERED) - .10, Altar.odds(p, Flame.HIGH, true, ALL).get(Outcome.SHATTERED), 1e-9); assertEquals(.10, Altar.odds(p, Flame.HIGH, true, ALL).get(Outcome.SILENT), 1e-9);
        }
    }
    @Test void altarKeepsItsOddsAndItsRules() {
        int n = 20_000;
        for (Flame f : Flame.values()) for (Grade g : List.of(Grade.SHODDY, Grade.JOURNEYMAN, Grade.GEARWROUGHT)) {
            Map<Outcome, Integer> seen = new EnumMap<>(Outcome.class); Map<Outcome, Double> sum = new EnumMap<>(Outcome.class);
            for (int i = 0; i < n; i++) {
                Piece p = LootTest.plain(Base.values()[i % 18], Loot.capped(g, Base.values()[i % 18]), i).withWear(40); Altar.odds(p, f, false, ALL).forEach((k, v) -> sum.merge(k, v, Double::sum));
                Result r = Altar.offer(p, f, false, ALL); assertEquals(r, Altar.offer(p, f, false, ALL)); seen.merge(r.outcome(), 1, Integer::sum);
                if (r.outcome() == Outcome.SHATTERED) { assertNull(r.piece()); assertEquals(2 * Bench.scrap(p), r.scrap()); continue; }
                Piece q = r.piece(); assertNull(Loot.problem(q), () -> p + " became " + q); assertEquals(p.id(), q.id()); assertEquals(p.seed(), q.seed()); assertEquals(0, r.scrap());
                assertNotNull(Altar.refusal(q)); assertThrows(IllegalArgumentException.class, () -> Altar.offer(q, f, false, ALL));
                assertEquals(p.broken(), q.broken(), "the altar neither breaks nor mends");
                switch (r.outcome()) {
                    case ASCEND -> { assertEquals(p.grade().ordinal() + 1, q.grade().ordinal()); assertEquals(p.worn(), q.worn(), 1.0 / q.durability()); }
                    case SILENT -> assertEquals(p.affixes(), q.affixes());
                    default -> { assertEquals(p.affixes(), q.affixes().subList(0, p.affixes().size())); assertSame(r.outcome() == Outcome.MARRED ? Affix.Kind.FLAW : Affix.Kind.FORBIDDEN, q.affixes().getLast().affix().kind); }
                }
            }
            for (Outcome o : Outcome.values()) assertEquals(sum.get(o) / n, seen.getOrDefault(o, 0) / (double) n, .018, f + " " + g + " " + o);
        }
    }
    @Test void altarNeverPromisesTheImpossible() {
        var top = Altar.odds(sword(Grade.GEARWROUGHT, 128, 1), Flame.LOW, false, ALL); assertEquals(0, top.get(Outcome.ASCEND)); assertTrue(top.get(Outcome.FORBIDDEN) > .45);
        var early = Altar.odds(sword(Grade.GEARWROUGHT, 128, 1), Flame.LOW, false, Set.of()); assertEquals(1, early.get(Outcome.SILENT), 1e-9);
        for (long s = 0; s < 500; s++) assertSame(Outcome.SILENT, Altar.offer(sword(Grade.GEARWROUGHT, 128, s), Flame.LOW, false, Set.of()).outcome());
        assertNotNull(Altar.refusal(sword(Grade.COMMON, 1, 1).withFlags(Gear.UNAPPRAISED)));
        assertNotNull(Altar.refusal(new Piece(Gear.FIRST, Base.IRON_SWORD, Grade.UNIQUE, 0, 0, 0, Unique.QUIET_FUSE.ordinal(), -1, 0, List.of(1), List.of())));
    }
    @Test void scrapAgreesWithTheTable() {
        int[][] want = { { 1, 1, 2, 3 }, { 1, 1, 2, 3 }, { 1, 2, 3, 4 }, { 3, 4, 5, 6 }, { 7, 8, 9, 10 } }; int[] shown = { 2, 5, 8, 10 };
        for (int g = 0; g < 5; g++) for (int w = 0; w < 4; w++) {
            Piece p = sword(Grade.values()[g], work(shown[w]) + (w == 0 ? 1 : 0), 1); assertEquals(shown[w], p.workmanship());
            assertEquals(want[g][w], Bench.scrap(p)); assertEquals(Math.max(1, want[g][w] * 3 / 4), Bench.crushed(p));
        }
    }
    @Test void craftingNeverMakesScrap() {
        Random r = new Random(4); boolean shattered = false;
        for (int i = 0; i < 20_000; i++) {
            Base b = Base.values()[i % 18]; boolean stamp = i % 3 == 0; Piece p = Loot.craft(i, Gear.FIRST, b, stamp, ALL); int balance = stamp ? -Bench.STAMP_COST : 0;
            for (int step = 0; step < 6 && p != null; step++) {
                assertFalse(p.has(Gear.FOUND), "nothing turns crafted gear into a find"); assertEquals(0, Bench.scrap(p)); assertEquals(0, Bench.crushed(p));
                switch (r.nextInt(4)) {
                    case 0 -> { p = p.withWear(r.nextInt(400)); balance -= Bench.mendCost(p); p = Bench.mend(p); }
                    case 1 -> { if (Bench.refusal(p, 0) == null) { balance -= Bench.rerollCost(p); p = Bench.reroll(p, 0, ALL); } }
                    case 2 -> p = p.appraised();
                    default -> { if (Altar.refusal(p) == null) { boolean steady = r.nextBoolean(); if (steady) balance -= Altar.STEADY_COST; Result q = Altar.offer(p, Flame.values()[r.nextInt(2)], steady, ALL); shattered |= q.piece() == null; balance += q.scrap(); p = q.piece(); } }
                }
            }
            if (p != null) balance += Math.max(Bench.scrap(p), Bench.crushed(p)); assertTrue(balance <= 0, "gained " + balance);
        }
        assertTrue(shattered);
    }
    @Test void changesNeverBreakAWorkingTool() {
        for (Base b : Base.values()) for (int i = 0; i < 400; i++) {
            Piece p = LootTest.plain(b, Loot.capped(Grade.GEARWROUGHT, b), i); p = p.withWear(p.durability() - 1 - i % 3);
            Piece q = Bench.reroll(p, i % p.affixes().size(), ALL); assertFalse(q.broken(), () -> q.toString()); Piece hidden = p.withFlags(Gear.UNAPPRAISED); assertFalse(hidden.broken()); assertFalse(hidden.appraised().broken());
            Piece gone = p.withWear(p.durability()); assertTrue(Bench.reroll(gone, 0, ALL).broken());
        }
        Piece p = LootTest.plain(Base.IRON_PICKAXE, Grade.COMMON, 1); assertEquals(GearText.lines(p, 0).get(3).text() + ", once mended", GearText.lines(p.withWear(9999), 0).get(3).text());
    }
    @Test void mendingInFourSteps() {
        for (Base b : Base.values()) { Piece p = LootTest.plain(b, Grade.COMMON, 3); p = p.withWear(99_999); assertTrue(p.broken()); for (int i = 0; i < 4; i++) p = Bench.mend(p); assertEquals(0, p.wear()); }
        assertEquals(1, Bench.mendCost(sword(Grade.JOURNEYMAN, 1, 1))); assertEquals(2, Bench.mendCost(sword(Grade.MASTERWORK, 1, 1)));
    }
    @Test void rollingAnAffixAgain() {
        for (Base b : Base.values()) for (int i = 0; i < 300; i++) {
            Piece p = LootTest.plain(b, Loot.capped(Grade.GEARWROUGHT, b), i); int[] cost = { 4, 8, 16, 32, 32 };
            for (int k = 0; k < 5; k++) {
                int at = (i + k) % p.affixes().size(); assertEquals(cost[k], Bench.rerollCost(p)); Piece q = Bench.reroll(p, at, ALL), before = p; assertEquals(q, Bench.reroll(p, at, ALL)); assertNull(Loot.problem(q));
                for (int j = 0; j < p.affixes().size(); j++) if (j != at) assertEquals(p.affixes().get(j), q.affixes().get(j)); else assertSame(before.affixes().get(j).affix().kind, q.affixes().get(j).affix().kind);
                p = q;
            }
        }
        Piece bad = LootTest.plain(Base.IRON_SWORD, Grade.SHODDY, 1); assertNotNull(Bench.refusal(bad, 0)); assertNotNull(Bench.refusal(bad, 5)); assertThrows(IllegalArgumentException.class, () -> Bench.reroll(bad, 0, ALL));
    }
    @Test void twoSparesBuyWhatIsMissing() {
        List<Piece> own = new ArrayList<>(); Base[] have = { Base.IRON_HELMET, Base.IRON_HELMET, Base.IRON_HELMET, Base.IRON_BOOTS };
        for (int i = 0; i < 4; i++) own.add(new Piece(Gear.FIRST + i, have[i], Grade.SET, 0, 0, 0, 0, -1, i, List.of(1), List.of()));
        assertTrue(Bench.spares(own.get(0), own.get(1), own)); assertFalse(Bench.spares(own.get(0), own.get(3), own)); assertFalse(Bench.spares(own.get(0), own.get(0), own)); assertFalse(Bench.spares(own.get(0), own.get(1), own.subList(0, 2)));
        Piece got = Bench.trade(own.get(0), own.get(1), Base.IRON_CHESTPLATE, own, Gear.FIRST + 9, ALL); assertSame(GearSet.FORGE, got.set()); assertFalse(got.has(Gear.FOUND)); assertSame(Base.IRON_CHESTPLATE, got.base()); assertNull(Loot.problem(got));
        assertThrows(IllegalArgumentException.class, () -> Bench.trade(own.get(0), own.get(1), Base.IRON_BOOTS, own, Gear.FIRST + 9, ALL)); assertThrows(IllegalArgumentException.class, () -> Bench.trade(own.get(0), own.get(1), Base.IRON_SWORD, own, Gear.FIRST + 9, ALL));
    }
}
