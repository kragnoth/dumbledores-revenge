package jaffa.core.loot;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.loot.Gear.*;
import jaffa.core.loot.Loot.Find;
import java.util.*;
import java.util.stream.*;
import org.junit.jupiter.api.Test;

class LootTest {
    static final Set<Need> ALL = EnumSet.allOf(Need.class);
    private static final int ID = Gear.FIRST;
    static Piece plain(Base b, Grade g, long seed) { return Loot.make(Loot.random(seed, 9), ID, b, g, -1, seed, 0, ALL); }
    private static void sound(Piece p) { assertNull(Loot.problem(p), () -> p.toString()); }

    @Test void oddsFollowTheDesignAndDanger() {
        double[][] table = { { 20, 45, 27, 7.6, .4 }, { 12, 37.3, 34.9, 14.8, 1 }, { 6.3, 27, 39.5, 25.2, 2 }, { 2.9, 17, 38.9, 37.4, 3.7 }, { 1.2, 9.5, 34, 49.3, 6 } };
        for (int d = 0; d <= 8; d++) {
            double[] now = Loot.odds(d), more = Loot.odds(d + 1); assertEquals(1, DoubleStream.of(now).sum(), 1e-9);
            assertTrue(more[0] < now[0] && more[3] > now[3] && more[4] > now[4], "danger " + d);
            if (d % 2 == 0) for (int g = 0; g < 5; g++) assertEquals(table[d / 2][g], now[g] * 100, .06, d + " " + g);
        }
        assertThrows(IllegalArgumentException.class, () -> Loot.odds(Double.NaN));
        assertEquals(0, Loot.patience(4)); assertEquals(1, Loot.patience(5)); assertEquals(2, Loot.patience(6));
    }
    @Test void manyFindsMatchTheOdds() {
        int n = 100_000;
        for (int d : new int[] { 0, 4, 8 }) {
            int[] seen = new int[7]; for (int i = 0; i < n; i++) seen[Loot.roll(i, ID, Base.IRON_SWORD, d).grade().ordinal()]++;
            double[] odds = Loot.odds(d); for (int g = 0; g < 5; g++) assertEquals(odds[g], seen[g] / (double) n, 5 * Math.sqrt(odds[g] / n), "danger " + d + ", grade " + g);
            assertEquals(0, seen[5] + seen[6]);
        }
        int[] made = new int[7]; for (int i = 0; i < n; i++) made[Loot.craft(i, ID, Base.IRON_SWORD, false, ALL).grade().ordinal()]++;
        assertEquals(.038 / .96, made[3] / (double) n, .004); assertEquals(.002 / .96, made[4] / (double) n, .001);
        for (int i = 0; i < 5000; i++) assertTrue(Loot.craft(i, ID, Base.IRON_SWORD, true, ALL).grade().ordinal() >= Grade.JOURNEYMAN.ordinal());
    }
    @Test void everyRollIsPossibleAndWithinItsGrade() {
        for (Base b : Base.values()) for (Grade g : Grade.values()) {
            if (g.ordinal() > 4 || g != Loot.capped(g, b)) continue;
            for (int i = 0; i < 4000; i++) {
                Piece p = plain(b, g, i); sound(p); int n = p.affixes().size(); assertTrue(n >= g.fewest && n <= g.most, () -> p.toString());
                for (int w : p.work()) assertTrue(w >= g.workLow * 255 - 1 && w <= g.workHigh * 255 + 1);
                double cap = b.material.cap;
                for (Roll r : p.affixes()) if (g == Grade.SHODDY) assertSame(Affix.Kind.FLAW, r.affix().kind);
                    else assertTrue(r.amount() >= Math.min(cap, g.rollLow) * 255 - 1 && r.amount() <= Math.min(cap, g.rollHigh) * 255 + 1, () -> p.toString());
                assertEquals(n, p.affixes().stream().map(r -> r.affix().group).distinct().count());
            }
        }
    }
    @Test void slotsHaveRoomForTheBestGear() {
        for (Slot s : Slot.values()) for (Affix.Kind k : Affix.Kind.values()) {
            long groups = Arrays.stream(Affix.values()).filter(a -> a.kind == k && a.fits(s)).map(a -> a.group).distinct().count();
            assertTrue(groups >= switch (k) { case PREFIX, SUFFIX -> 3; case FLAW -> 2; case FORBIDDEN -> 1; }, s + " " + k + " " + groups);
        }
    }
    @Test void workmanshipAgreesWithTheDesign() { // damage times swing speed: 5 %, middle, 95 %
        double[][] table = { { .73, .80, .87 }, { .89, 1.01, 1.14 }, { .98, 1.12, 1.27 }, { 1.13, 1.30, 1.48 }, { 1.30, 1.48, 1.64 } };
        for (int g = 0; g < 5; g++) {
            Grade grade = Grade.values()[g]; // the design's shoddy swords are all warped; a brittle one keeps its damage
            double[] v = IntStream.range(0, 40_000).mapToObj(i -> plain(Base.IRON_SWORD, grade, i)).filter(p -> grade != Grade.SHODDY || p.affix(Stat.DAMAGE) < 0).mapToDouble(p -> { Sums s = new Sums(p, List.of()); return s.damage() * s.swing(); }).sorted().toArray();
            for (int k = 0; k < 3; k++) assertEquals(table[g][k], v[(int) (v.length * new double[] { .05, .5, .95 }[k])], .02, grade + " " + k);
        }
    }
    @Test void sameSeedSamePiece() {
        Find f = new Find(6, Grade.SHODDY, true, GearSet.FORGE, Set.of(Base.IRON_BOOTS), true, ALL); Set<Piece> different = new HashSet<>();
        for (long s = 0; s < 2000; s++) { Piece p = Loot.find(s, ID, Base.IRON_PICKAXE, f); assertEquals(p, Loot.find(s, ID, Base.IRON_PICKAXE, f)); sound(p); different.add(p); }
        assertEquals(2000, different.size());
        // a change here means that finds in existing worlds change too
        assertEquals(GOLDEN, Loot.roll(42, ID, Base.IRON_SWORD, 8).toString());
    }
    private static final String GOLDEN = "Piece[id=1048576, base=IRON_SWORD, grade=MASTERWORK, flags=5, wear=0, rerolls=0, special=-1, title=524302, seed=-6441925683861464963, work=[186], affixes=[Roll[affix=HONED, amount=174], "
        + "Roll[affix=BLEEDING, amount=139], Roll[affix=LONG_HAFTED, amount=138], Roll[affix=KEEPING, amount=177]]]";
    @Test void savedOrdersOnlyGrow() {
        assertEquals("[SHODDY, COMMON, JOURNEYMAN, MASTERWORK, GEARWROUGHT, UNIQUE, SET]", Arrays.toString(Grade.values()));
        assertEquals("[HONED, HEAVY, BALANCED, QUARRIERS, LONG_HAFTED, MAGPIES, LAMPLIT, RIVETED, PADDED, FLEET, SPRUNG, KEEPING, FORTUNE, MOLE, ECHOES, EMBERS, BLEEDING, REAPER, VIGOUR, TIDE, SOFT_LANDING, SALAMANDER, REPRISAL, "
            + "WARPED, DULL, BRITTLE, LEADEN, RAVENOUS, BLOODTHIRSTY, ENTOMBED]", Arrays.toString(Affix.values()));
        assertEquals("[WOODEN_SWORD, STONE_SWORD, IRON_SWORD, WOODEN_HAMMER, STONE_HAMMER, IRON_HAMMER, WOODEN_PICKAXE, STONE_PICKAXE, IRON_PICKAXE, WOODEN_AXE, STONE_AXE, IRON_AXE, WOODEN_SHOVEL, STONE_SHOVEL, IRON_SHOVEL, "
            + "IRON_HELMET, IRON_CHESTPLATE, IRON_BOOTS]", Arrays.toString(Base.values()));
        assertEquals("[FOREMANS_WHISTLE, WELLSPOKEN, LAST_SHIFT, QUIET_FUSE]", Arrays.toString(Unique.values())); assertEquals("[FORGE]", Arrays.toString(GearSet.values()));
    }
    @Test void affixesWaitForTheGame() {
        for (int i = 0; i < 3000; i++) for (Base b : Base.values()) {
            Piece p = Loot.make(Loot.random(i, 9), ID, b, Loot.capped(Grade.GEARWROUGHT, b), -1, i, 0, Set.of()); sound(p);
            for (Roll r : p.affixes()) assertTrue(r.affix().needs.isEmpty(), () -> p.toString());
        }
        assertTrue(Loot.make(Loot.random(1, 9), ID, Base.IRON_SWORD, Grade.SHODDY, -1, 1, 0, Set.of()).affixes().isEmpty());
    }
    @Test void poorMaterialsHaveLimits() {
        for (int i = 0; i < 20_000; i++) { Piece p = Loot.roll(i, ID, Base.WOODEN_SWORD, 8); sound(p); assertTrue(p.grade().ordinal() <= Grade.JOURNEYMAN.ordinal()); }
    }
    @Test void uniquesAndSets() {
        int n = 50_000, uniques = 0, sets = 0, missing = 0; Set<Base> owned = Set.of(Base.IRON_PICKAXE, Base.IRON_HELMET, Base.IRON_BOOTS); Find f = new Find(4, Grade.SHODDY, true, GearSet.FORGE, owned, false, ALL);
        for (int i = 0; i < n; i++) {
            Piece p = Loot.find(i, ID, Base.IRON_SWORD, f); sound(p);
            if (p.unique() != null) { uniques++; assertSame(Unique.QUIET_FUSE, p.unique()); } if (p.set() != null) { sets++; if (!owned.contains(p.base())) missing++; }
        }
        assertEquals(.08, sets / (double) n, .006); assertEquals(.01 * .92, uniques / (double) n, .002); assertEquals(.60 + .40 / 4, missing / (double) sets, .04);
        for (int i = 0; i < 5000; i++) assertNull(Loot.find(i, ID, Base.IRON_AXE, new Find(4, Grade.JOURNEYMAN, true, null, Set.of(), false, ALL)).unique());
        for (int i = 0; i < 5000; i++) assertTrue(Loot.find(i, ID, Base.IRON_AXE, new Find(0, Grade.JOURNEYMAN, true, null, Set.of(), false, ALL)).grade().ordinal() >= 2);
    }
    @Test void unappraisedGearSleepsAndKeepsItsSecrets() {
        Piece p = null; for (long s = 0; p == null || p.grade() != Grade.GEARWROUGHT; s++) p = Loot.roll(s, ID, Base.IRON_BOOTS, 8);
        assertTrue(p.has(Gear.UNAPPRAISED)); for (Stat s : Stat.values()) assertEquals(0, p.affix(s));
        Piece seen = p.shown(); assertTrue(seen.affixes().isEmpty()); assertEquals(0, seen.seed()); assertEquals(-1, seen.title()); assertEquals(p.grade(), seen.grade());
        assertEquals("Unappraised Iron Boots", GearText.name(p)); assertEquals(GearText.lines(p, 0), GearText.lines(seen, 0));
        Piece known = p.appraised(); assertFalse(known.has(Gear.UNAPPRAISED)); assertEquals(p.affixes(), known.affixes()); assertEquals(known.affixes(), known.shown().affixes()); assertEquals(0, known.shown().seed());
        assertTrue(GearText.lines(known, 0).size() >= 4 + known.affixes().size());
    }
    @Test void namesAndLinesReadWell() {
        Piece p = new Piece(ID, Base.IRON_SWORD, Grade.JOURNEYMAN, 0, 25, 0, -1, -1, 1, List.of(128), List.of(new Roll(Affix.HONED, 128), new Roll(Affix.KEEPING, 0)));
        assertEquals("Honed Iron Sword of Keeping", GearText.name(p));
        assertEquals("[Honed Iron Sword of Keeping, Journeyman Iron Sword, workmanship 6, 6.9 damage, 2.0 swings a second, Honed: +9% damage, of Keeping: +15% durability, Durability 291 of 316]", GearText.lines(p, 0).stream().map(GearText.Line::text).toList().toString());
        for (Base b : Base.values()) for (int i = 0; i < 500; i++) for (int k = 0; k < 2; k++) {
            Piece q = Loot.find(i, ID, b, new Find(8, Grade.SHODDY, true, GearSet.FORGE, Set.of(), true, ALL)); if (k == 1) q = q.appraised();
            for (GearText.Line l : GearText.lines(q, 4)) assertTrue(l.text().matches("[ -~]+") && !l.text().contains("%s") && l.text().length() < 70, l.text());
        }
    }
    @Test void limitsHoldWithTheBestGear() {
        List<Piece> worn = new ArrayList<>(); Roll[] all = Arrays.stream(Affix.values()).map(a -> new Roll(a, 255)).toArray(Roll[]::new);
        for (Base b : Base.values()) {
            List<List<Roll>> hands = new ArrayList<>(); // every choice that is best for one number
            for (Stat s : Stat.values()) {
                List<Roll> best = new ArrayList<>(); for (int pass = 0; pass < 2; pass++) for (Roll r : all) if ((r.affix().stat == s) == (pass == 0) && r.affix().fits(b.slot) && best.size() < 7 && r.affix().max > 0 && best.stream().noneMatch(o -> o.affix().group.equals(r.affix().group))) best.add(r);
                hands.add(best);
            }
            for (List<Roll> best : hands) {
                Piece p = new Piece(ID, b, Grade.GEARWROUGHT, Gear.TEMPERED | Gear.OVERREACHING, 0, 0, -1, -1, 0, Collections.nCopies(b.slot.works, 255), best);
                if (!b.slot.held()) { worn.removeIf(o -> o.base().slot == b.slot); worn.add(p); }
                Sums s = b.slot.held() ? new Sums(p, List.of()) : new Sums(null, worn);
                assertTrue(s.damage() * s.swing() <= 2 + 1e-9 && s.digging(10) <= 2 && s.get(Stat.REACH) <= 1.5 && s.get(Stat.WALK) <= .25 && s.get(Stat.JUMP) <= .75 && s.get(Stat.PICKUP) <= 4 && s.get(Stat.BURN) <= .75, () -> p.toString());
            }
        }
        assertEquals(3, worn.size());
    }
    @Test void sumsKnowSlotsSetsAndBrokenGear() {
        List<Piece> forge = GearSet.FORGE.pieces.stream().map(b -> new Piece(ID + b.ordinal(), b, Grade.SET, 0, 0, 0, 0, -1, 0, Collections.nCopies(b.slot.works, 0), List.of())).toList();
        Sums four = new Sums(forge.get(0), forge.subList(1, 4)); assertTrue(four.ability(GearSet.FORGE)); assertEquals(7, four.get(Stat.LIGHT)); assertEquals(.3, four.get(Stat.BURN)); assertEquals(10 * .8, four.armour(), 1e-9);
        Piece helmet = forge.get(1), broken = helmet.withWear(helmet.durability()); assertTrue(broken.broken());
        Sums three = new Sums(forge.get(0), List.of(broken, forge.get(2), forge.get(3))); assertEquals(3, three.count(GearSet.FORGE)); assertFalse(three.ability(GearSet.FORGE)); assertEquals(8 * .8, three.armour(), 1e-9);
        assertThrows(IllegalArgumentException.class, () -> new Sums(null, List.of(helmet, helmet))); assertThrows(IllegalArgumentException.class, () -> new Sums(helmet, List.of()));
        Piece shift = new Piece(ID, Base.IRON_PICKAXE, Grade.UNIQUE, 0, 0, 0, Unique.LAST_SHIFT.ordinal(), -1, 0, List.of(109, 0), List.of()); int all = shift.durability();
        assertEquals(1.2, new Sums(shift.withWear(all / 2), List.of()).digging(64) / new Sums(shift, List.of()).digging(64), .01);
        Piece mole = new Piece(ID, Base.IRON_PICKAXE, Grade.JOURNEYMAN, 0, 0, 0, -1, -1, 0, List.of(0, 0), List.of(new Roll(Affix.MOLE, 0))); assertEquals(.85, new Sums(mole, List.of()).digging(30), 1e-9); assertEquals(.935, new Sums(mole, List.of()).digging(29), 1e-9);
    }
    @Test void nonsenseIsRefused() {
        assertFalse(Gear.is(4097)); assertTrue(Gear.is(ID));
        for (int id : new int[] { 0, 127, 128, 4097, -1 }) assertThrows(IllegalArgumentException.class, () -> Loot.roll(1, id, Base.IRON_SWORD, 0));
        assertThrows(IllegalArgumentException.class, () -> new Roll(Affix.HONED, 256));
        assertThrows(IllegalArgumentException.class, () -> new Piece(ID, Base.IRON_SWORD, Grade.COMMON, 0, 0, 0, -1, -1, 0, List.of(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Piece(ID, Base.IRON_SWORD, Grade.UNIQUE, 0, 0, 0, -1, -1, 0, List.of(1), List.of()));
        assertNotNull(Loot.problem(new Piece(ID, Base.IRON_SWORD, Grade.JOURNEYMAN, 0, 0, 0, -1, -1, 0, List.of(1), List.of(new Roll(Affix.FLEET, 1)))));
        assertNotNull(Loot.problem(new Piece(ID, Base.IRON_SWORD, Grade.MASTERWORK, 0, 0, 0, -1, -1, 0, List.of(1), List.of(new Roll(Affix.HONED, 1), new Roll(Affix.HEAVY, 1)))));
    }
}
