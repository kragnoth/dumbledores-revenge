package jaffa.core.ruins;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.Test;

class RuinSetTest {
    private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}};
    private static final List<RuinSet.Ruin> ALL = RuinSet.standard().all();
    private static String text() throws IOException { try (InputStream in = RuinSet.class.getResourceAsStream("/ruins/ruins.txt")) { return new String(in.readAllBytes(), StandardCharsets.UTF_8); } }

    @Test void thereAreSixteenAndEveryLandHasSome() throws IOException {
        assertEquals(16, ALL.size()); assertEquals(ALL, RuinSet.read(new StringReader(text())).all());
        for (Biome b : Biome.values()) assertFalse(RuinSet.standard().in(b).isEmpty(), b + " has no ruin");
        for (RuinSet.Meets m : RuinSet.Meets.values()) assertTrue(ALL.stream().anyMatch(r -> r.meets() == m), m + " is never used");
    }

    /** Firm blocks hang together and touch the land, also after every loose stone has fallen. */
    @Test void nothingFloats() {
        for (RuinSet.Ruin r : ALL) {
            Set<List<Integer>> firm = new HashSet<>(), held = new HashSet<>(); Deque<List<Integer>> todo = new ArrayDeque<>();
            for (int y = r.first(); y <= r.last(); y++) for (int z = 0; z < r.deep(); z++) for (int x = 0; x < r.wide(); x++) { char c = r.at(x, y, z); if (c != '?' && c != '%' && solid(r, c)) { firm.add(List.of(x, y, z)); if (y <= 0 || y == 1 && r.at(x, 0, z) == '.' || c == 'I' && y == lowest(r, x, z)) { held.add(List.of(x, y, z)); todo.add(List.of(x, y, z)); } } }
            while (!todo.isEmpty()) { List<Integer> p = todo.poll(); for (int[] s : SIDES) { List<Integer> n = List.of(p.get(0) + s[0], p.get(1) + s[1], p.get(2) + s[2]); if (firm.contains(n) && held.add(n)) todo.add(n); } }
            firm.removeAll(held); assertEquals(Set.of(), firm, r.name() + " has blocks in the air (x, layer, z)");
            for (int y = Math.max(1, r.first()); y <= r.last(); y++) for (int z = 0; z < r.deep(); z++) for (int x = 0; x < r.wide(); x++) if ("?%".indexOf(r.at(x, y, z)) >= 0) assertTrue(y == 1 || solid(r, r.at(x, y - 1, z)), r.name() + ": a loose stone needs something below it at " + x + ", layer " + y + ", " + z);
        }
    }
    private static int lowest(RuinSet.Ruin r, int x, int z) { int y = r.first(); while (r.at(x, y, z) != 'I') y++; return y; }
    private static boolean solid(RuinSet.Ruin r, char c) { Block b = r.block(c, r.lands().iterator().next()); return b != null && b.solid(); }

    @Test void plantsStandLiquidsStayAndChestsCanBeOpened() {
        for (RuinSet.Ruin r : ALL) for (Biome land : r.lands()) for (int y = r.first(); y <= r.last(); y++) for (int z = 0; z < r.deep(); z++) for (int x = 0; x < r.wide(); x++) {
            char c = r.at(x, y, z); Block b = r.block(c, land); if (b == null) continue; String at = r.name() + " at " + x + ", layer " + y + ", " + z;
            if (b.shape == Block.Shape.CROSS && !(y == 1 && r.at(x, 0, z) == '.')) { Block below = r.block(r.at(x, y - 1, z), land); assertTrue(below != null && b.standsOn(below) && "?%".indexOf(r.at(x, y - 1, z)) < 0, at + " a plant or crystal has no ground"); }
            if (b == Block.WATER && land != Biome.OCEAN) for (int[] s : SIDES) if (s[1] <= 0) { char n = r.at(x + s[0], y + s[1], z + s[2]); assertTrue(n == '~' || solid(r, n) && "?%".indexOf(n) < 0, at + " water on dry land would run out"); }
            if (b == Block.CHEST) {
                assertTrue(solid(r, r.at(x, y - 1, z)) || y == 1, at + " the chest hangs in the air"); boolean open = false;
                for (int[] s : SIDES) { Block n = r.block(r.at(x + s[0], y + s[1], z + s[2]), land); open |= n == Block.AIR || n == Block.WATER || n == null && y > 0; }
                assertTrue(open, at + " the chest is walled in");
            }
        }
    }

    @Test void spansReachTheLandAtBothEndsAndWellsAreClosedBelow() {
        for (RuinSet.Ruin r : ALL) {
            assertTrue(r.slope() <= 12 && r.last() <= 8 && r.first() >= -8, r.name());
            if (r.meets() == RuinSet.Meets.SPAN) assertTrue(r.layers().stream().flatMap(List::stream).anyMatch(s -> s.indexOf('I') >= 0), r.name() + " has nothing that goes down");
            if (r.meets() == RuinSet.Meets.FOLLOW) for (List<String> l : r.layers()) for (String s : l) assertTrue(s.indexOf('-') < 0 && s.indexOf('C') < 0, r.name() + " follows the land, so it can neither cut rooms nor hold a chest");
            // Air that is dug in has walls or more air on every side, and a floor.
            for (int y = r.first(); y < 0; y++) for (int z = 0; z < r.deep(); z++) for (int x = 0; x < r.wide(); x++) if (r.at(x, y, z) == '-') for (int[] s : SIDES) if (s[1] <= 0) assertNotEquals('.', r.at(x + s[0], y + s[1], z + s[2]), r.name() + " is open to the rock at layer " + y);
        }
    }

    @Test void holdsAreRealAndMostlyModest() {
        for (RuinSet.Ruin r : ALL) { assertTrue(r.gear() <= 20, r.name()); for (RuinSet.Hold h : r.holds()) { assertTrue(Items.valid(h.item()) && h.most() <= 16, r.name()); } }
        assertTrue(ALL.stream().filter(r -> !r.holds().isEmpty()).count() >= 8);
    }

    @Test void badRuinsAreRefusedByName() throws IOException {
        String good = text(); String[][] wrong = {
            {"broken_tower", "..#####..\n.#+++++#.", "..#####..\n.#+++++#"}, {"dry_well", "#-C-#", "#-Z-#"}, {"dry_well", "#-C-#", "#---#"}, {"dry_well", "layer -5--1", "layer -4--1"}, {"hunters_camp", "COAL:1-5@80", "GOLD:1-5@80"}, {"hunters_camp", "COAL:1-5@80", "COAL:5-1@80"},
            {"old_bridge", "lands=PLAINS,FOREST,JUNGLE,REDWOOD,SWAMP", "lands=PLAINS"}, {"old_bridge", "meets=span", "meets=level"}, {"stone_circle", "second=MARBLE", "second=MARBEL"}, {"sunken_boat", "slope=5", "steep=5"}};
        for (String[] w : wrong) {
            int from = good.indexOf("ruin " + w[0]), at = good.indexOf(w[1], from); assertTrue(at >= 0, w[1]); String bad = good.substring(0, at) + w[2] + good.substring(at + w[1].length());
            assertTrue(assertThrows(IllegalArgumentException.class, () -> RuinSet.read(new StringReader(bad)), w[2]).getMessage().startsWith(w[0]), w[2]);
        }
    }
}
