package jaffa.core.creature;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.core.creature.Mind.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Hunts over real, open land, once as it is, with sloping ground, and once with every slope filled up to a whole block. */
class ChaseTest {
    private static final int CHASES = 60, SECONDS = 15;
    /** Reached the player, ticks standing still while chasing and all of them, and ticks inside a block. */
    private record Result(int reached, int still, int ticks, int inside) { double idle() { return 100.0 * still / Math.max(1, ticks); } }

    /** Seven by seven chunks around a place in the desert. */
    private static World desert(Terrain t, int[] middle, boolean slopes) {
        World w = new World(); for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) { Chunk c = t.generate((middle[0] >> 4) + cx, (middle[1] >> 4) + cz); if (!slopes) c.shapes.values().removeIf(s -> Shapes.ground(s & 0xFFFF)); w.put(c); }
        return w;
    }
    private static int[] place(Terrain t) {
        for (int r = 0; r < 4000; r += 32) for (int a = 0; a < 24; a++) { int x = (int) (r * Math.cos(a * .262)), z = (int) (r * Math.sin(a * .262)); boolean all = true; for (int i = -48; i <= 48 && all; i += 16) for (int k = -48; k <= 48 && all; k += 16) all = t.biome(x + i, z + k) == Biome.DESERT && t.height(x + i, z + k) > Terrain.SEA + 1; if (all) return new int[] { x, z }; }
        throw new AssertionError("no desert");
    }
    /** Where feet stand on open ground here. */
    private static double[] ground(World w, int x, int z) {
        int y = Chunk.HEIGHT - 1; while (y > 0 && !w.get(x, y, z).solid()) y--; Block b = w.get(x, y, z); if (b != Block.SAND && b != Block.SANDSTONE) return null; int s = w.shape(x, y, z);
        return new double[] { x + .5, s != 0 && Shapes.ground(s) ? y + Shapes.height(s, .5, .5) : y + 1, z + .5 };
    }
    /** Places to start from and to go to where the body fits and finds a way, on both kinds of land: a player on a cliff proves nothing. */
    private static List<int[]> hunts(World a, World b, Species s, int[] middle) {
        Random r = new Random(s.ordinal()); List<int[]> out = new ArrayList<>();
        while (out.size() < CHASES) {
            double turn = r.nextDouble() * 2 * Math.PI, d = 10 + r.nextDouble() * 6; int x = middle[0] + r.nextInt(40) - 20, z = middle[1] + r.nextInt(40) - 20, tx = x + (int) (d * Math.cos(turn)), tz = z + (int) (d * Math.sin(turn)); boolean fine = true;
            for (World w : List.of(a, b)) { double[] from = ground(w, x, z), to = ground(w, tx, tz); if (from == null || to == null) { fine = false; break; } Paths p = new Paths(w, s); Paths.Cell c = p.at(from[0], from[1], from[2]); fine &= p.stands(c.x(), c.y(), c.z()) && p.find(c, to[0], to[1], to[2], s.reach * .7, Mind.LOOK_AT).complete(); }
            if (fine) out.add(new int[] { x, z, tx, tz });
        }
        return out;
    }
    private static Result chase(World w, Species s, List<int[]> hunts) {
        int reached = 0, still = 0, ticks = 0, inside = 0;
        for (int n = 0; n < CHASES; n++) {
            int[] h = hunts.get(n); double[] from = ground(w, h[0], h[1]), to = ground(w, h[2], h[3]); Paths p = new Paths(w, s); Paths.Cell c = p.at(from[0], from[1], from[2]); from = new double[] { p.middleX(c), p.feet(c), p.middleZ(c) };
            Mind m = new Mind(s, from[0], from[1] + .01, from[2], n); Target t = new Target(to[0], to[1], to[2], 60); double x = 0, z = 0, y = 0;
            for (int k = 0; k < SECONDS * Rules.TICKS_PER_SECOND; k++) {
                if (k % 60 == 0) m.hurt(to[0], to[1], to[2], false); Event e = m.tick(w, t); if (k > 10 && m.body.collides(w)) inside++;
                if (e == Event.WIND_UP) { reached++; break; } if (k > 10) { ticks++; if (Math.abs(m.body.x - x) + Math.abs(m.body.y - y) + Math.abs(m.body.z - z) < .01) still++; } x = m.body.x; y = m.body.y; z = m.body.z;
            }
        }
        return new Result(reached, still, ticks, inside);
    }
    @Test void slopesAreAsGoodAsSteps() {
        Terrain t = new Terrain(42); int[] middle = place(t); World sloping = desert(t, middle, true), stepped = desert(t, middle, false); assertTrue(sloping.chunks.values().stream().mapToInt(c -> (int) c.shapes.values().stream().filter(s -> Shapes.ground(s & 0xFFFF)).count()).sum() > 300, "there are slopes here");
        List<String> wrong = new ArrayList<>();
        for (Species s : new Species[] { Species.CLODLING, Species.MOSSBACK, Species.COGBACK, Species.HUSH, Species.SHARDMITE }) {
            List<int[]> hunts = hunts(stepped, sloping, s, middle); Result a = chase(stepped, s, hunts), b = chase(sloping, s, hunts); System.out.printf(Locale.ROOT, "CHASE %-10s steps: %d of %d reached, still %.1f %%, inside %d | slopes: %d, %.1f %%, %d%n", s, a.reached, CHASES, a.idle(), a.inside, b.reached, b.idle(), b.inside);
            if (b.reached < CHASES || a.reached < CHASES) wrong.add(s + " reached " + b.reached + " on slopes, " + a.reached + " on steps"); if (b.idle() > a.idle() + 1 || b.idle() > 3) wrong.add(s + " stands still " + b.idle()); if (a.inside + b.inside > 0) wrong.add(s + " was inside a block");
        }
        assertEquals(List.of(), wrong);
    }
}
