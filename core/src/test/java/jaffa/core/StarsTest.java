package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class StarsTest {
    /** Land without a server. Which chunks count as touched is up to the test. */
    private static final class Fake implements Stars.Land {
        final Terrain t; final World w = new World(); final Set<Long> touched = new HashSet<>(), dug = new HashSet<>(); final List<int[]> hot = new ArrayList<>(); final Set<List<Integer>> gone = new HashSet<>(); java.util.function.BiPredicate<Integer, Integer> also = (x, z) -> false;
        Fake(long seed) { t = new Terrain(seed); }
        public boolean touched(int cx, int cz) { return touched.contains(Chunk.key(cx, cz)) || also.test(cx, cz); }
        public World around(int x, int z) { for (int cz = z - Stars.ROOM >> 4; cz <= z + Stars.ROOM >> 4; cz++) for (int cx = x - Stars.ROOM >> 4; cx <= x + Stars.ROOM >> 4; cx++) if (w.chunk(cx, cz) == null) w.put(t.generate(cx, cz)); return w; }
        public void set(int x, int y, int z, Block b) { w.set(x, y, z, b); dug.add(Chunk.key(x >> 4, z >> 4)); if (b == Block.AIR) gone.add(List.of(x, z)); if (b == Block.HOT_METEOR) hot.add(new int[]{x, y, z}); }
    }
    private static final String[] CALL = {"/star"};
    private static List<double[]> at(double x, double z) { return List.of(new double[]{x, z}); }

    /** The chests of a ruin count as touched as soon as they are there, so no star is promised to that place. */
    @Test void noStarIsPromisedToARuin() {
        Fake land = new Fake(42); int seen = 0;
        for (int cx = -40; cx < 40; cx++) for (int cz = -40; cz < 40; cz++) { int x = cx * 16 + 8, z = cz * 16 + 8; if (land.t.ruins.in(cx * 16, cz * 16, cx * 16 + 15, cz * 16 + 15, 0).isEmpty()) continue; seen++; for (int dx = -16; dx <= 16; dx += 16) for (int dz = -16; dz <= 16; dz += 16) assertFalse(Stars.free(x + dx, z + dz, List.of(), land.t, land), (x + dx) + " " + (z + dz)); }
        assertTrue(seen > 5, seen + " chunks with ruins");
    }
    /** Half the land is touched, in random patches, and players stand about: no star may ever come down on or next to any of it. */
    @Test void neverHitsWhatAnyoneTouched() {
        int fell = 0, none = 0;
        for (long seed : new long[]{1, 42}) {
            Fake land = new Fake(seed); Random r = new Random(seed); int salt = r.nextInt();
            // Patches of touched chunks, four by four, on about a third of the map.
            land.also = (cx, cz) -> new Random((cx >> 2) * 73856093L ^ (cz >> 2) * 19349663L ^ salt).nextInt(100) < 30;
            for (int i = 0; i < 500; i++) {
                double px = r.nextInt(700) - 350, pz = r.nextInt(700) - 350; List<double[]> players = List.of(new double[]{px, pz}, new double[]{px + r.nextInt(300) - 150, pz + r.nextInt(300) - 150});
                Stars s = new Stars(); land.dug.clear(); land.hot.clear(); s.command(CALL, r, px, pz, players, land.t, land); List<ToClient.Star> m = s.messages(); if (m.isEmpty()) { none++; continue; }
                ToClient.Star star = m.getFirst(); double d = Math.hypot(star.x() - px, star.z() - pz); assertTrue(d >= 119 && d <= 251, "distance " + d); for (double[] p : players) assertTrue(Math.hypot(star.x() - p[0], star.z() - p[1]) >= 79);
                for (int k = 0; k < Stars.FLIGHT; k++) s.tick(r, players, land.t, land);
                assertFalse(land.dug.isEmpty()); fell++;
                for (long c : land.dug) assertFalse(land.touched(Chunk.keyX(c), Chunk.keyZ(c)), "hit a touched chunk");
                for (int cz = -1; cz <= 1; cz++) for (int cx = -1; cx <= 1; cx++) assertFalse(land.touched((star.x() >> 4) + cx, (star.z() >> 4) + cz));
                for (int a = 0; a < 360; a += 15) assertNull(land.t.at(star.x() + (int) (30 * Math.cos(Math.toRadians(a))), 100, star.z() + (int) (30 * Math.sin(Math.toRadians(a)))), "near a landmark");
                for (int[] h : land.hot) { assertTrue(land.w.get(h[0], h[1] - 1, h[2]).solid(), "a stone in the air"); }
                for (long c : land.dug) land.w.chunks.remove(c); // fresh land for the next one
            }
        }
        assertTrue(fell > 100, "only " + fell + " fell, " + none + " found no place");
    }
    @Test void aStarBurnsUpIfSomeoneGetsThereFirst() {
        for (int how = 0; how < 2; how++) {
            Fake land = new Fake(42); Stars s = new Stars(); Random r = new Random(3); s.command(CALL, r, 0, -300, at(0, -300), land.t, land); ToClient.Star m = s.messages().getFirst(); if (how == 0) land.touched.add(Chunk.key((m.x() >> 4) + 1, m.z() >> 4));
            List<ToClient.Star> all = new ArrayList<>(); for (int i = 0; i < 300; i++) all.addAll(s.tick(r, how == 0 ? at(0, -300) : at(m.x() + 20, m.z()), land.t, land)); assertTrue(land.dug.isEmpty()); assertTrue(all.stream().noneMatch(ToClient.Star::landed)); assertTrue(s.messages().isEmpty());
        }
    }
    @Test void craterAndStonesHaveTheRightSize() {
        Set<Integer> counts = new TreeSet<>(); Random r = new Random(5);
        for (int i = 0; i < 40; i++) {
            Fake land = new Fake(42); Stars s = new Stars(); while (s.messages().isEmpty()) s.command(CALL, r, 0, -300, at(0, -300), land.t, land); ToClient.Star m = s.messages().getFirst(); for (int k = 0; k < Stars.FLIGHT; k++) s.tick(r, at(0, -300), land.t, land);
            assertTrue(s.messages().getFirst().landed()); int n = land.hot.size(); counts.add(n); assertTrue(n >= 6 && n <= 12); assertEquals(n, land.hot.stream().map(Arrays::toString).distinct().count());
            for (List<Integer> c : land.gone) assertTrue(Math.hypot(c.get(0) - m.x(), c.get(1) - m.z()) < 4.5); for (int d = -3; d <= 3; d++) assertTrue(land.gone.contains(List.of(m.x() + d, m.z())), "too small");
            for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) for (int y = m.y() - 6; y < m.y() + 9; y++) { Block b = land.w.get(m.x() + x, y, m.z() + z); if (b.loose()) assertTrue(land.w.get(m.x() + x, y - 1, m.z() + z).solid(), "sand left hanging"); }
        }
        assertEquals(Set.of(6, 7, 8, 9, 10, 11, 12), counts);
    }
    @Test void stonesCoolByTheServersTicksAlsoAcrossAPause() {
        Fake land = new Fake(42); Stars s = new Stars(); Random r = new Random(8); List<double[]> me = at(0, -300); s.command(new String[]{"/star", "off"}, r, 0, 0, me, land.t, land); s.command(CALL, r, 0, -300, me, land.t, land); int cooled = 0, first = 0, t = 0;
        for (; t < 8 * 60 * 20; t++) {
            if (t % 997 == 500) { Properties p = new Properties(); s.save(p); s = new Stars(); s.load(p); land.w.chunks.keySet().removeIf(k -> !land.dug.contains(k)); } // closed and opened again
            s.tick(r, me, land.t, land); if (t < Stars.FLIGHT + 10) continue;
            int hot = 0; for (int[] h : land.hot) { Block b = land.w.get(h[0], h[1], h[2]); if (b == Block.HOT_METEOR) { hot++; assertTrue(s.cooling(h[0], h[1], h[2])); } else assertEquals(Block.METEOR, b); }
            if (hot < land.hot.size() && first == 0) first = t; if (hot == 0) break;
        }
        assertTrue(first >= 4 * 60 * 20, "cold already after " + first); assertTrue(t <= 7 * 60 * 20 + Stars.FLIGHT + 20, "still hot at " + t);
        for (int i = 0; i < 4 * 60 * 20; i++) s.tick(r, me, land.t, land); assertTrue(s.messages().isEmpty(), "the smoke is gone");
    }
    @Test void aStoneThatIsGoneIsNotBroughtBack() {
        Fake land = new Fake(42); Stars s = new Stars(); Random r = new Random(8); List<double[]> me = at(0, -300); s.command(CALL, r, 0, -300, me, land.t, land); for (int i = 0; i < 200; i++) s.tick(r, me, land.t, land); int[] h = land.hot.getFirst(); land.w.set(h[0], h[1], h[2], Block.CHEST);
        for (int i = 0; i < 8 * 60 * 20; i++) s.tick(r, me, land.t, land); assertEquals(Block.CHEST, land.w.get(h[0], h[1], h[2]));
    }
    @Test void theyComeEveryFortyToSixtyMinutesUnlessSwitchedOff() {
        Fake land = new Fake(42); Stars s = new Stars(); Random r = new Random(4); List<Integer> when = new ArrayList<>();
        for (int t = 0; t < 5 * 60 * 60 * 20; t++) for (ToClient.Star m : s.tick(r, at(0, -300), land.t, land)) if (!m.landed()) when.add(t);
        assertTrue(when.size() >= 3 && when.size() <= 7, when.size() + " in five hours"); int last = 0; for (int t : when) { assertTrue(t - last >= 40 * 60 * 20 - 1, "too soon: " + (t - last) / 1200 + " minutes"); last = t; }
        s.command(new String[]{"/star", "off"}, r, 0, 0, at(0, -300), land.t, land); Properties p = new Properties(); s.save(p); s = new Stars(); s.load(p); for (int t = 0; t < 2 * 60 * 60 * 20; t++) assertTrue(s.tick(r, at(0, -300), land.t, land).stream().allMatch(ToClient.Star::landed));
    }
    @Test void hotStoneGivesNothingAndCannotBeHad() {
        assertFalse(Block.HOT_METEOR.breakable()); assertFalse(Block.HOT_METEOR.placeable()); assertFalse(Items.valid(Items.of(Block.HOT_METEOR))); assertFalse(Items.all().contains(Items.of(Block.HOT_METEOR))); assertFalse(Block.HOT_METEOR.shapeable()); assertTrue(Block.HOT_METEOR.solid()); assertTrue(Block.HOT_METEOR.light > Block.METEOR.light);
        assertEquals(Block.SPRING_PAD.ordinal() + 1, Block.HOT_METEOR.ordinal(), "saved worlds know blocks by their number");
    }
}
