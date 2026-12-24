package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Holds the far shapes against the land as it is really made; no test counts on a certain place. */
class SkylineTest {
    private static final List<Landmark.Kind> TALL = Arrays.stream(Landmark.Kind.values()).filter(Skyline::tall).toList();

    @Test void theListHasEveryTallPlaceAndNothingElse() {
        IntStream.range(0, 12).parallel().forEach(seed -> {
            Terrain t = new Terrain(seed * 17 + 3); Random r = new Random(seed); int px = r.nextInt(6000) - 3000, pz = r.nextInt(6000) - 3000; if (seed == 0) px = pz = 60;
            List<Skyline.Tall> list = Skyline.around(t, px, pz); Set<String> have = new HashSet<>(); double before = 0;
            for (Skyline.Tall q : list) {
                assertTrue(have.add(q.kind() + " " + q.x() + " " + q.z()), "twice: " + q); double d = q.distance(px, pz); assertTrue(d >= before && d <= Skyline.LISTED); before = d;
                Landmark m = t.at(q.x(), q.kind() == Landmark.Kind.SLIME_ISLAND ? 100 : 60, q.z()); assertTrue(m != null && m.kind() == q.kind() && m.x() == q.x() && m.z() == q.z(), "nothing is there: " + q);
            }
            // Another way of looking: ask for the nearest of each kind from many spots.
            for (Landmark.Kind k : TALL) for (int x = -600; x <= 600; x += 150) for (int z = -600; z <= 600; z += 150) { Landmark m = t.find(k.name(), px + x, pz + z); if (m != null && Math.hypot(m.x() + .5 - px, m.z() + .5 - pz) <= Skyline.LISTED) assertTrue(have.contains(k + " " + m.x() + " " + m.z()), "missed " + m); }
        });
    }

    /** Highest block that belongs to the place, and how far it reaches from its middle at each height, going by the blocks. */
    private static int[] real(Terrain t, Skyline.Tall q) {
        int r = q.kind().radius + 3; int[] wide = new int[Chunk.HEIGHT + 1], deep = new int[Chunk.HEIGHT]; Arrays.fill(wide, -1);
        for (int cx = q.x() - r >> 4; cx <= q.x() + r >> 4; cx++) for (int cz = q.z() - r >> 4; cz <= q.z() + r >> 4; cz++) {
            Chunk c = t.generate(cx, cz);
            for (int i = 0; i < Chunk.VOLUME; i++) {
                Block b = Block.of(c.blocks[i]); int x = cx * 16 + (i & 15) - q.x(), z = cz * 16 + (i >> 4 & 15) - q.z(), y = i >> 8; if (b == Block.AIR || Math.hypot(x, z) > r) continue;
                boolean mine = switch (q.kind()) {
                    case OIL_GEYSER -> b == Block.OIL && y > Terrain.SEA; case SEA_PAGODA -> y > Terrain.SEA + 1 && (b == Block.REDWOOD_LOG || b == Block.ROOF_TILE || b == Block.PLANKS || b == Block.SCREEN_WALL);
                    case GIANT_TREE_ISLAND -> y > q.ground() && (b == Block.LOG || b == Block.LEAVES); case VOLCANO -> b == Block.BASALT || b == Block.LAVA && y > 60; default -> y > 85 && (b.name().contains("SLIM") || b == Block.WATER); // not the tree tops below it
                };
                if (mine) { wide[y] = Math.max(wide[y], Math.abs(x)); deep[y] = Math.max(deep[y], Math.abs(z)); wide[Chunk.HEIGHT] = Math.max(wide[Chunk.HEIGHT], y); }
            }
        }
        // Islands are oval; a shape seen from any side takes the middle.
        for (int y = 0; y < Chunk.HEIGHT; y++) if (wide[y] >= 0) wide[y] = (wide[y] + deep[y] + 1) / 2;
        return wide;
    }
    private static double half(List<Skyline.Band> o, double y) { double w = 0; for (Skyline.Band b : o) if (y >= b.y0() && y < b.y1()) w = Math.max(w, b.low() + (b.high() - b.low()) * (y - b.y0()) / (b.y1() - b.y0())); return w; }

    @Test void outlinesFitTheRealThings() {
        for (Landmark.Kind k : TALL) IntStream.range(1, 6).parallel().forEach(seed -> {
            Terrain t = new Terrain(seed); Landmark m = t.find(k.name(), seed * 400, -seed * 300); assertNotNull(m); Skyline.Tall q = Skyline.of(t, m); int[] real = real(t, q); List<Skyline.Band> o = Skyline.outline(q);
            double top = o.getLast().y1(), low = o.getFirst().y0(); String at = k + " in " + seed; boolean rough = k == Landmark.Kind.VOLCANO;
            assertEquals(real[Chunk.HEIGHT] + 1, top, rough ? 7 : 2, at + ": height");
            // Leaves and rock are ragged, so the mean counts, and that no height is far off.
            double off = 0; int n = 0; for (int y = (int) Math.max(low, rough ? q.ground() + 8 : Terrain.SEA + 2); y < Math.min(top, real[Chunk.HEIGHT]) - 1; y++) if (real[y] >= 0) { double d = Math.abs(real[y] + .5 - half(o, y + .5)); assertTrue(d < (rough ? 13 : 7), at + ": at height " + y + " it is " + real[y] + " wide, not " + half(o, y + .5)); off += d; n++; }
            assertTrue(n > 8 && off / n < (rough ? 6 : 2.5), at + ": off by " + off / n + " over " + n);
            double y = low; for (Skyline.Band b : o) { assertEquals(y, b.y0(), 1e-9, at + ": bands lie on each other"); assertTrue(b.y1() > b.y0() && b.low() > 0 && b.high() > 0, at); y = b.y1(); }
        });
    }

    @Test void pointingNeedsTheRightDirection() {
        Skyline.Tall q = new Skyline.Tall(Landmark.Kind.OIL_GEYSER, 100, -300, Terrain.SEA, 0); double d = q.distance(100.5, 100.5), up = -Math.toDegrees(Math.atan2(Terrain.SEA + 20 - 60, d));
        assertTrue(Skyline.pointed(q, 100.5, 60, 100.5, 0, up)); assertFalse(Skyline.pointed(q, 100.5, 60, 100.5, 180, up), "behind"); assertFalse(Skyline.pointed(q, 100.5, 60, 100.5, 4, up)); assertFalse(Skyline.pointed(q, 100.5, 60, 100.5, 0, -30)); assertFalse(Skyline.pointed(q, 100.5, 60, 100.5, 0, 20));
        assertEquals("south", Skyline.WAYS[Skyline.side(100, -300, 100, 100)]); assertEquals("east", Skyline.WAYS[Skyline.side(0, 0, 50, 0)]); assertEquals("north-west", Skyline.WAYS[Skyline.side(0, 0, -50, -50)]);
    }

    /** Checked against the straight line of sight, looked at in steps of one block. */
    @Test void hillsInBetweenHideWhatTheyShould() {
        Random r = new Random(5); int cut = 0, whole = 0; double most = 0;
        for (int spot = 0; spot < 40; spot++) {
            Terrain t = new Terrain(spot % 4); double px = r.nextInt(8000) - 4000 + .5, pz = r.nextInt(8000) - 4000 + .5, eye = Math.max(Terrain.SEA, t.height((int) Math.floor(px), (int) Math.floor(pz)) + 1) + Rules.EYE;
            for (Skyline.Tall q : Skyline.around(t, px, eye, pz, 160)) {
                double d = q.distance(px, pz), real = Double.NEGATIVE_INFINITY; for (double s = 160; s < d - q.kind().radius - 8; s++) real = Math.max(real, eye + (Math.max(Terrain.SEA, t.height((int) Math.floor(px + (q.x() + .5 - px) / d * s), (int) Math.floor(pz + (q.z() + .5 - pz) / d * s)) + 1) - eye) / s * d);
                double said = q.hidden(px, eye, pz); if (Double.isInfinite(said)) { whole++; assertTrue(real <= Terrain.SEA + 9, "hidden up to " + real + " but not said"); } else { cut++; most = Math.max(most, Math.abs(real - said)); }
                assertEquals(Double.NEGATIVE_INFINITY, new Skyline.Tall(q.kind(), q.x(), q.z(), q.ground(), q.size()).hidden(px, eye, pz)); if (q.before() > 0) assertTrue(q.hidden(px, q.hill() + 60, pz) < q.hill(), "from high up one looks over it");
            }
        }
        assertTrue(cut > 20 && whole > 20, cut + " cut, " + whole + " whole"); assertTrue(most < 9, "off by " + most);
    }

    @Test void theBookHasOnePageForEachKind() {
        TravelBook b = new TravelBook(); assertTrue(b.see(Landmark.Kind.VOLCANO, 4)); assertFalse(b.see(Landmark.Kind.VOLCANO, 1), "another one of the same kind"); assertEquals(1, b.pages().size()); assertEquals(4, b.pages().get(Landmark.Kind.VOLCANO).from());
        assertTrue(b.visit(Landmark.Kind.VOLCANO)); assertFalse(b.visit(Landmark.Kind.VOLCANO)); assertFalse(b.see(Landmark.Kind.VOLCANO, 2)); assertTrue(b.visit(Landmark.Kind.OIL_SEEP)); assertEquals(-1, b.pages().get(Landmark.Kind.OIL_SEEP).from());
        assertEquals(b.pages(), TravelBook.load(b.save()).pages()); assertEquals(2, b.pages().size()); assertTrue(TravelBook.load(null).pages().isEmpty()); assertEquals(1, TravelBook.load("VOLCANO:4 NOSUCH:1 OIL_POOL:9 rubbish").pages().size());
    }
}
