package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class FarShapeTest {
    private static final EnumSet<Landmark.Kind> TALL = EnumSet.of(Landmark.Kind.OIL_GEYSER, Landmark.Kind.SEA_PAGODA, Landmark.Kind.GIANT_TREE_ISLAND, Landmark.Kind.VOLCANO, Landmark.Kind.SLIME_ISLAND);

    @Test void theServerNamesTheNearestTallOnesAndNoOthers() {
        for (int seed : new int[]{7, 42}) {
            Terrain t = new Terrain(seed); List<Landmark> start = FarShape.around(t, 0, 0); assertEquals(Landmark.Kind.OIL_GEYSER, start.stream().filter(m -> m.kind() != Landmark.Kind.SLIME_ISLAND).findFirst().orElseThrow().kind());
            for (int x = -4000; x <= 4000; x += 500) for (int z = -4000; z <= 4000; z += 500) {
                List<Landmark> l = FarShape.around(t, x, z); double before = 0; assertTrue(l.size() <= FarShape.MOST); assertEquals(l.size(), new HashSet<>(l).size());
                for (Landmark m : l) { double d = Math.hypot(m.x() - x, m.z() - z); assertTrue(FarShape.tall(m.kind()) && d <= FarShape.TOLD && d >= before); before = d; }
                for (Landmark.Kind k : TALL) { Landmark m = t.find(k.name(), x, z); if (m != null && Math.hypot(m.x() - x, m.z() - z) <= FarShape.TOLD && l.size() < FarShape.MOST) assertTrue(l.stream().anyMatch(o -> o.x() == m.x() && o.z() == m.z()), k + " is missing"); }
            }
        }
    }
    /** Seen from the south and from the east, the boxes cover what the real blocks cover. */
    @Test void theShapesLookLikeTheRealOnes() {
        Map<Landmark.Kind, Integer> done = new EnumMap<>(Landmark.Kind.class);
        for (int seed = 1; seed < 4; seed++) {
            Terrain t = new Terrain(seed); List<Landmark> all = new ArrayList<>(); for (Landmark.Kind k : TALL) for (int[] at : new int[][]{{0, 0}, {3000, 1000}}) { Landmark m = t.find(k.name(), at[0], at[1]); if (m != null) all.add(m); }
            for (Landmark raw : new LinkedHashSet<>(all)) {
                Landmark m = FarShape.around(t, raw.x(), raw.z()).getFirst(); assertEquals(raw.kind(), m.kind()); int r = m.kind().radius, low = m.kind() == Landmark.Kind.SLIME_ISLAND ? 86 : (int) FarShape.foot(m)[1]; List<float[]> boxes = FarShape.boxes(m); assertTrue(boxes.size() <= 20, m.kind() + ": " + boxes.size());
                boolean[][][] real = new boolean[2][2 * r + 1][Chunk.HEIGHT], drawn = new boolean[2][2 * r + 1][Chunk.HEIGHT];
                for (int cx = m.x() - r >> 4; cx <= m.x() + r >> 4; cx++) for (int cz = m.z() - r >> 4; cz <= m.z() + r >> 4; cz++) { Chunk c = t.generate(cx, cz); for (int i = low << 8; i < Chunk.VOLUME; i++) {
                    int x = cx * 16 + (i & 15) - m.x() + r, z = cz * 16 + (i >> 4 & 15) - m.z() + r; Block b = Block.of(c.blocks[i]); if (x < 0 || z < 0 || x > 2 * r || z > 2 * r || b == Block.AIR || b.shape == Block.Shape.CROSS || m.kind() == Landmark.Kind.VOLCANO && (b.leafy() || Digging.matter(b) == Digging.Matter.TRUNK)) continue;
                    real[0][x][i >> 8] = real[1][z][i >> 8] = true; } }
                for (float[] b : boxes) for (int y = low; y < Chunk.HEIGHT; y++) if (y + .5 > b[1] && y + .5 < b[4]) for (int i = 0; i <= 2 * r; i++) { drawn[0][i][y] |= m.x() - r + i + .5 > b[0] && m.x() - r + i + .5 < b[3]; drawn[1][i][y] |= m.z() - r + i + .5 > b[2] && m.z() - r + i + .5 < b[5]; }
                for (int side = 0; side < 2; side++) {
                    int both = 0, any = 0, topReal = 0, topDrawn = 0; for (int i = 0; i <= 2 * r; i++) for (int y = low; y < Chunk.HEIGHT; y++) { if (real[side][i][y] && drawn[side][i][y]) both++; if (real[side][i][y] || drawn[side][i][y]) any++; if (real[side][i][y]) topReal = Math.max(topReal, y); if (drawn[side][i][y]) topDrawn = Math.max(topDrawn, y); }
                    double same = both / (double) any; System.out.printf("%s seed %d side %d: %.2f, top %d and %d, %d boxes%n", m.kind(), seed, side, same, topReal, topDrawn, boxes.size()); assertTrue(same > .72, m + ": only " + same + " the same"); assertTrue(Math.abs(topReal - topDrawn) <= 3, m + " tops " + topReal + " " + topDrawn);
                }
                done.merge(m.kind(), 1, Integer::sum);
            }
        }
        assertEquals(TALL, done.keySet());
    }
}
