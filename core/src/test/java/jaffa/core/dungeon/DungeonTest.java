package jaffa.core.dungeon;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.io.*;
import java.util.*;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class DungeonTest {
    /** For each theme and number of floors. 25 were run once, 875 dungeons, which takes over a minute. */
    private static final int SEEDS = 8;
    private static Dungeon.Site site(Theme t, int floors, long seed) { return new Dungeon.Site(-37, 211, 53, t, floors, (int) (seed & 3), seed); }
    /** Every theme and every number of floors, with many seeds. */
    private static void each(Consumer<Dungeon> test) {
        List<Dungeon.Site> sites = new ArrayList<>(); for (Theme t : Theme.values()) for (int floors = 1; floors <= 5; floors++) for (long s = 0; s < SEEDS; s++) sites.add(site(t, floors, s * 7919 + floors));
        sites.parallelStream().forEach(s -> test.accept(Dungeon.plan(s)));
    }
    private static List<Dungeon.Feature> all(Dungeon d, Dungeon.What w) { return d.features().stream().filter(f -> f.what() == w).toList(); }

    @Test void sameSeedSameDungeonWhicheverChunkComesFirst() {
        for (Theme t : Theme.values()) {
            Dungeon a = Dungeon.plan(site(t, 4, 5)), b = Dungeon.plan(site(t, 4, 5)), other = Dungeon.plan(site(t, 4, 6));
            assertEquals(a.rooms(), b.rooms()); assertEquals(a.joins(), b.joins()); assertEquals(a.features(), b.features()); assertNotEquals(a.rooms(), other.rooms());
            Map<Long, Chunk> forth = new HashMap<>(), back = new HashMap<>(); int c0 = -37 - 48 >> 4, c1 = -37 + 48 >> 4, d0 = 211 - 48 >> 4, d1 = 211 + 48 >> 4;
            for (int x = c0; x <= c1; x++) for (int z = d0; z <= d1; z++) forth.put(Chunk.key(x, z), built(a, x, z));
            for (int x = c1; x >= c0; x--) for (int z = d1; z >= d0; z--) back.put(Chunk.key(x, z), built(b, x, z));
            forth.forEach((k, c) -> assertArrayEquals(c.blocks, back.get(k).blocks));
            // What the chunks hold is what at() says, and nothing else was touched.
            int inside = 0;
            for (Chunk c : forth.values()) for (int y = 0; y < Chunk.HEIGHT; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                Block is = a.at(c.cx * 16 + x, y, c.cz * 16 + z); if (is != null) { inside++; assertTrue(a.touches(c.cx, c.cz)); }
                if (c.get(x, y, z) != (is == null ? Block.BEDROCK : is)) fail("at " + x + " " + y + " " + z);
            }
            int whole = 0; for (int y = 0; y < Chunk.HEIGHT; y++) for (int z = 150; z < 280; z++) for (int x = -100; x < 30; x++) if (a.at(x, y, z) != null) whole++;
            assertEquals(whole, inside, "part of the dungeon lies in no chunk that was asked for");
        }
    }
    private static Chunk built(Dungeon d, int cx, int cz) { Chunk c = new Chunk(cx, cz); Arrays.fill(c.blocks, Block.BEDROCK.id()); d.build(c); return c; }

    @Test void limitsPerFloorHoldAndNothingOverlaps() {
        each(d -> {
            String at = d.site().toString(); Set<List<Integer>> cells = new HashSet<>();
            for (Dungeon.Room r : d.rooms()) {
                assertTrue(cells.add(List.of(r.floor(), r.cx(), r.cz())), at + " two rooms in one place");
                assertTrue(r.cx() >= 0 && r.cx() < 5 && r.cz() >= 0 && r.cz() < 5 && r.layout().min() <= r.floor(), at);
                assertFalse(d.site().theme().hollowCore() && r.cx() == 2 && r.cz() == 2, at + " a room in the pipe");
                int[] want = {r.floor() - 1 + d.site().tier(), r.role() == Dungeon.Role.SECRET ? 1 : r.role() == Dungeon.Role.HEART ? 2 : 0};
                assertEquals(Math.min(8, want[0] + want[1]), d.danger(r), at);
            }
            for (int f = 1; f <= d.site().floors(); f++) {
                Map<Dungeon.Role, Integer> n = new EnumMap<>(Dungeon.Role.class); for (Dungeon.Room r : d.rooms()) if (r.floor() == f) n.merge(r.role(), 1, Integer::sum);
                int rooms = n.values().stream().mapToInt(i -> i).sum(), floor = f; boolean last = f == d.site().floors();
                assertTrue(rooms >= 8 && rooms <= 13, at + " rooms " + rooms);
                assertEquals(1, n.get(Dungeon.Role.KEY), at); assertEquals(1, n.get(f == 1 ? Dungeon.Role.ENTRY : Dungeon.Role.LANDING), at); assertEquals(1, n.get(last ? Dungeon.Role.HEART : Dungeon.Role.STAIR), at);
                assertTrue(n.getOrDefault(Dungeon.Role.SECRET, 0) >= 1 && n.get(Dungeon.Role.SECRET) <= 2, at);
                assertEquals(f == Dungeon.ALTAR_FLOOR ? 1 : 0, n.getOrDefault(Dungeon.Role.ALTAR, 0), at);
                assertEquals(1, d.joins().stream().filter(j -> j.kind() == Dungeon.Kind.GATE && d.rooms().get(j.a()).floor() == floor).count(), at);
            }
            for (Dungeon.Join j : d.joins()) {
                Dungeon.Room a = d.rooms().get(j.a()), b = d.rooms().get(j.b());
                assertEquals(j.kind() == Dungeon.Kind.STAIRS ? 0 : 1, Math.abs(a.cx() - b.cx()) + Math.abs(a.cz() - b.cz()), at); assertEquals(j.kind() == Dungeon.Kind.STAIRS ? 1 : 0, b.floor() - a.floor(), at);
                assertEquals(j.kind() == Dungeon.Kind.GATE ? 1 : 0, b.zone() - a.zone(), at + " only a gate leads into the next zone");
            }
            for (Dungeon.Feature f : d.features()) {
                Block b = d.at(f.x(), f.y(), f.z()); assertEquals(f.room(), d.roomAt(f.x(), f.y(), f.z()).id(), at); assertFalse(d.sealed(f.x(), f.y(), f.z()), at);
                Block want = switch (f.what()) { case CHEST -> Block.CHEST; case TNT -> Block.TNT; case BELT -> Block.BELT; case SPIKES -> Block.DEAD_BUSH; case LOOSE_SAND -> Block.PLANKS; case CRUMBLING -> d.site().theme().inside; case HEART -> Block.METEOR; case KEY, ALTAR, DART -> Block.RUNE; case PLATE, GUARD -> Block.AIR; case SPINDLE -> Block.SHAFT; case DRUM -> Block.PEG_DRUM; };
                assertEquals(want, b, at + " " + f);
                assertEquals(f.what() == Dungeon.What.DART || f.what() == Dungeon.What.BELT ? 1 : 0, Math.abs(f.dx()) + Math.abs(f.dz()), at);
                if (f.what() == Dungeon.What.DART) assertEquals(Block.AIR, d.at(f.x() + f.dx(), f.y(), f.z() + f.dz()), at + " a dart flies into the wall");
            }
        });
    }

    /** Blocks around one dungeon, as an array with a margin of land. */
    private static final class Space {
        final Dungeon d; final int x0, y0, z0, w = 64, h; final Block[] blocks; final boolean[] sealed; /** the room whose inside this is, or -1 */ final int[] rooms; final Set<Integer> avoid = new HashSet<>();
        Space(Dungeon d) {
            this.d = d; x0 = d.site().x() - 32; z0 = d.site().z() - 32; y0 = 1; h = d.mouth()[1] + 5 - y0; blocks = new Block[w * w * h]; sealed = new boolean[blocks.length]; rooms = new int[blocks.length];
            for (int y = 0; y < h; y++) for (int z = 0; z < w; z++) for (int x = 0; x < w; x++) {
                Block b = d.at(x0 + x, y0 + y, z0 + z); int i = (y * w + z) * w + x;
                blocks[i] = b != null ? b : y0 + y > d.site().ground() ? Block.AIR : Block.STONE; sealed[i] = d.sealed(x0 + x, y0 + y, z0 + z);
                Dungeon.Room r = d.roomAt(x0 + x, y0 + y, z0 + z); rooms[i] = r != null && !sealed[i] && inner(x0 + x, z0 + z) ? r.id() : -1;
            }
            for (Dungeon.Feature f : d.features()) if (f.what() == Dungeon.What.CRUMBLING || f.what() == Dungeon.What.SPIKES) avoid.add(index(f.x(), f.y(), f.z()));
        }
        int index(int x, int y, int z) { return ((y - y0) * w + z - z0) * w + x - x0; }
        /** The rooms that can be entered by breaking whatever is not sealed, as a player with TNT and time. */
        Set<Integer> dig(Set<Integer> openGates, boolean ward) {
            boolean[] seen = new boolean[blocks.length]; int[] todo = new int[blocks.length]; int left = 1; todo[0] = (h - 1) * w * w; seen[todo[0]] = true; Set<Integer> in = new HashSet<>();
            while (left > 0) {
                int i = todo[--left], x = i % w, z = i / w % w, y = i / w / w; if (rooms[i] >= 0) in.add(rooms[i]);
                for (int s = 0; s < 6; s++) {
                    int nx = x + (s == 0 ? 1 : s == 1 ? -1 : 0), ny = y + (s == 2 ? 1 : s == 3 ? -1 : 0), nz = z + (s == 4 ? 1 : s == 5 ? -1 : 0); if (nx < 0 || ny < 0 || nz < 0 || nx >= w || nz >= w || ny >= h) continue;
                    int n = (ny * w + nz) * w + nx; if (seen[n] || ward && sealed[n] && !open(nx + x0, ny + y0, nz + z0, openGates)) continue; seen[n] = true; todo[left++] = n;
                }
            }
            return in;
        }
        /** Not in a doorway, which belongs to the room but may be reached from the other side. */
        boolean inner(int x, int z) { int cx = Math.floorMod(x - d.site().x() + 30, 12), cz = Math.floorMod(z - d.site().z() + 30, 12); return cx > 0 && cx < 11 && cz > 0 && cz < 11; }
        boolean open(int x, int y, int z, Set<Integer> gates) { for (int f : gates) if (d.gate(f).has(x, y, z)) return true; return false; }

        /** The rooms that can be reached on foot, jumping up one block at a time, without breaking anything or stepping on spikes or crumbling floor. */
        Set<Integer> walk(boolean weak, List<Integer> keys) {
            Set<Integer> gates = new HashSet<>(), in = new HashSet<>();
            while (true) {
                in = feet(weak, gates); boolean more = false;
                for (Dungeon.Feature f : all(d, Dungeon.What.KEY)) { Dungeon.Room r = d.rooms().get(f.room()); if (in.contains(r.id()) && gates.add(r.floor())) { keys.add(r.floor()); more = true; } }
                if (!more) return in;
            }
        }
        private Set<Integer> feet(boolean weak, Set<Integer> gates) { Set<Integer> in = new HashSet<>(); feet(weak, gates, in); return in; }
        /** Every place to stand on. */
        boolean[] feet(boolean weak, Set<Integer> gates, Set<Integer> in) {
            int[] m = d.mouth(); boolean[] seen = new boolean[blocks.length]; Deque<int[]> todo = new ArrayDeque<>();
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int y = m[1]; y <= m[1] + 1; y++) if (stand(m[0] + dx, y, m[2] + dz, weak, gates)) { todo.add(new int[]{m[0] + dx, y, m[2] + dz}); seen[index(m[0] + dx, y, m[2] + dz)] = true; }
            assertFalse(todo.isEmpty(), "no way in");
            while (!todo.isEmpty()) {
                int[] p = todo.poll(); Dungeon.Room r = d.roomAt(p[0], p[1], p[2]); if (r != null && inner(p[0], p[2])) in.add(r.id());
                for (int[] s : RoomSet.SIDES) for (int up = 1; up >= -2; up--) {
                    int x = p[0] + s[0], y = p[1] + up, z = p[2] + s[1]; if (Math.abs(x - d.site().x()) > 31 || Math.abs(z - d.site().z()) > 31 || y >= y0 + h - 2 || !stand(x, y, z, weak, gates)) continue;
                    if (up == 1 && !free(p[0], p[1] + 2, p[2], weak, gates) || up < 0 && !free(x, p[1] + 1, z, weak, gates)) continue;
                    if (up < 0) { boolean clear = true; for (int q = y; q <= p[1]; q++) clear &= free(x, q, z, weak, gates); if (!clear) continue; }
                    if (!seen[index(x, y, z)]) { seen[index(x, y, z)] = true; todo.add(new int[]{x, y, z}); }
                }
            }
            return seen;
        }
        private boolean stand(int x, int y, int z, boolean weak, Set<Integer> gates) { return y > y0 && free(x, y, z, weak, gates) && free(x, y + 1, z, weak, gates) && !free(x, y - 1, z, weak, gates) && blocks[index(x, y - 1, z)].solid() && !avoid.contains(index(x, y, z)) && !avoid.contains(index(x, y - 1, z)); }
        private boolean free(int x, int y, int z, boolean weak, Set<Integer> gates) {
            Block b = blocks[index(x, y, z)]; if (b == Block.AIR || open(x, y, z, gates)) return true;
            // In a doorway only a weak wall can be this block.
            return weak && b == d.site().theme().weak && !inner(x, z);
        }
    }

    @Test void theWholeDungeonCanBeWalkedAndKeysComeBeforeTheirGates() {
        each(d -> {
            Space s = new Space(d); List<Integer> keys = new ArrayList<>(); Set<Integer> in = s.walk(false, keys), more = s.walk(true, new ArrayList<>());
            for (Dungeon.Room r : d.rooms()) { if (r.role() != Dungeon.Role.SECRET) assertTrue(in.contains(r.id()), d.site() + " cannot reach " + r); assertTrue(more.contains(r.id()), d.site() + " cannot reach " + r); }
            List<Integer> want = new ArrayList<>(); for (int f = 1; f <= d.site().floors(); f++) want.add(f); assertEquals(want, keys, d.site().toString());
        });
    }

    @Test void diggingNeverPassesAGateButWouldWithoutTheSeal() {
        each(d -> {
            Space s = new Space(d); Set<Integer> open = new HashSet<>();
            for (int f = 0; f <= d.site().floors(); f++) {
                if (f > 0) open.add(f);
                Set<Integer> in = s.dig(open, true); for (Dungeon.Room r : d.rooms()) assertEquals(r.zone() <= f, in.contains(r.id()), d.site() + " with " + f + " gates open: " + r);
            }
            assertEquals(d.rooms().size(), s.dig(Set.of(), false).size(), "without the seal everything should be open, or this test proves nothing");
        });
    }

    @Test void entranceFollowsTheLandAndSitesThatDoNotFitAreRefused() {
        Dungeon d = Dungeon.plan(site(Theme.BURIED_HALL, 3, 9));
        for (int y = 52; y < 75; y++) {
            Dungeon e = d.withMouth(y); assertEquals(d.rooms(), e.rooms()); assertEquals(y, e.mouth()[1]);
            assertEquals(d.rooms().size(), new Space(e).walk(true, new ArrayList<>()).size(), "mouth at " + y);
        }
        assertThrows(IllegalArgumentException.class, () -> d.withMouth(30));
        assertThrows(IllegalArgumentException.class, () -> new Dungeon.Site(0, 0, 40, Theme.FORGE, 5, 0, 1));
        for (int ground = 15; ground < 124; ground++) { int f = Dungeon.floorsUnder(ground); if (f == 0) continue; Dungeon e = Dungeon.plan(new Dungeon.Site(0, 0, ground, Theme.FORGE, f, 0, ground)); for (int x = -30; x < 30; x++) for (int z = -30; z < 30; z++) for (int y = 0; y < 3; y++) assertNull(e.at(x, y, z), "in the bedrock"); }
        for (Landmark.Kind k : Landmark.Kind.values()) assertEquals(k == Landmark.Kind.OIL_GEYSER || k == Landmark.Kind.SLIME_ISLAND, Theme.under(k) == null);
        for (Theme t : Theme.values()) { assertFalse(List.of(t.shell, t.inside, t.pillar, t.gate, Block.RUNE).contains(t.weak), t + " hides its weak walls too well"); assertNotEquals(t.shell, t.gate); assertTrue(t.weak.resistance <= 5, "TNT must open a weak wall"); assertTrue(t.liquid.source() && t.light.light > 0); }
    }

    @Test void theCoreOfTheForgeStaysFree() {
        for (long s = 0; s < 50; s++) { Dungeon d = Dungeon.plan(new Dungeon.Site(100, 100, 60, Theme.FORGE, 5, 0, s)); for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) if (Math.hypot(x, z) < 3.6) for (int y = 1; y < 60; y++) assertNull(d.at(100 + x, y, 100 + z)); }
    }

    @Test void turningARoomMovesItWithoutChangingIt() {
        List<RoomSet.Layout> every = new ArrayList<>(RoomSet.standard().all()); every.addAll(RoomSet.of(Theme.OLD_WORKS).all());
        for (RoomSet.Layout l : every) for (int turn = 0; turn < 8; turn++) {
            Map<Character, Integer> was = new HashMap<>(), is = new HashMap<>(); int before = 0, after = 0;
            for (int x = 0; x < 10; x++) for (int z = 0; z < 10; z++) { was.merge(l.at(x, z), 1, Integer::sum); is.merge(l.at(x, z, turn), 1, Integer::sum); before += l.height(x, z, 0); after += l.height(x, z, turn); }
            assertEquals(was, is, l.name()); assertEquals(before, after, l.name());
        }
        // A quarter turn clockwise takes north-west to north-east, and east to south.
        RoomSet.Layout steps = RoomSet.standard().all().stream().filter(l -> l.name().equals("steps")).findFirst().orElseThrow();
        assertEquals('1', steps.at(1, 1)); assertEquals('1', steps.at(8, 1, 1)); assertEquals('7', steps.at(8, 7, 1)); assertEquals('1', steps.at(8, 1, 4)); assertArrayEquals(new int[]{0, 1}, RoomSet.turned(1, 0, 1));
    }

    @Test void badRoomsAreRefusedByName() throws IOException {
        String good; try (InputStream in = RoomSet.class.getResourceAsStream("/dungeon/rooms.txt")) { good = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8); }
        assertEquals(RoomSet.standard().all(), RoomSet.read(new StringReader(good)).all());
        String[][] wrong = {{".1234567..", ".1234576.."}, {"....OOOO..", "...OOOO..."}, {".#......#.\n..........\n...B..B...", ".#......#.\n..........\n...B..B.."}, {".~~~B.~~~.", ".~~~B.~~~?"}, {"...1KK1...", "...1..1..."}, {"room bridge", "room hall"}, {"room heart  roles=heart", "room heart  roles=room"}, {"....,,....\n.~~~..~~~.", "....,,....\n~~~~..~~~."}, {"room cistern  roles=room,branch  base=1", "room cistern  roles=room,branch  base=0"}};
        for (String[] w : wrong) { assertTrue(good.contains(w[0]), w[0]); int at = good.indexOf(w[0]); String bad = good.substring(0, at) + w[1] + good.substring(at + w[0].length()); assertThrows(IllegalArgumentException.class, () -> RoomSet.read(new StringReader(bad)), w[1]); }
    }

    /** In the works nobody has seen before nothing hurts, and whatever is wanted can be reached by hand from a place to stand on, before the gate it belongs to. */
    @Test void theOldWorksHaveNoTrapsAndEveryChestWheelAndSpindleIsInReach() {
        int chests = 0;
        for (long seed = 0; seed < 150; seed++) {
            Dungeon d = Dungeon.plan(site(Theme.OLD_WORKS, 3, seed)); Space s = new Space(d); String at = "seed " + seed;
            for (Dungeon.Feature f : d.features()) assertTrue(EnumSet.of(Dungeon.What.CHEST, Dungeon.What.KEY, Dungeon.What.ALTAR, Dungeon.What.HEART, Dungeon.What.SPINDLE, Dungeon.What.DRUM).contains(f.what()), at + " " + f);
            assertEquals(3, all(d, Dungeon.What.KEY).size(), at); assertEquals(3, all(d, Dungeon.What.SPINDLE).size(), at); chests += all(d, Dungeon.What.CHEST).size(); assertTrue(all(d, Dungeon.What.CHEST).size() >= 8, at);
            assertEquals(1, all(d, Dungeon.What.CHEST).stream().filter(f -> d.rooms().get(f.room()).role() == Dungeon.Role.HEART).count(), at);
            for (int open = 0; open <= 3; open++) {
                Set<Integer> gates = new HashSet<>(); for (int f = 1; f <= open; f++) gates.add(f); boolean[] seen = s.feet(true, gates, new HashSet<>());
                for (Dungeon.Feature f : d.features()) {
                    Dungeon.Room r = d.rooms().get(f.room()); if (r.zone() != open) continue; boolean near = false;
                    for (int x = -3; x <= 3 && !near; x++) for (int z = -3; z <= 3 && !near; z++) for (int y = -3; y <= 1; y++) if (seen[s.index(f.x() + x, f.y() + y, f.z() + z)] && Math.sqrt(x * x + z * z + Math.pow(f.y() + .5 - (f.y() + y + 1.62), 2)) < 4) near = true;
                    assertTrue(near, at + ": " + f + " in " + r.layout().name() + " is out of reach");
                }
            }
        }
        System.out.println("old works: " + chests / 150.0 + " chests"); assertTrue(chests / 150.0 > 11 && chests / 150.0 < 19, "" + chests / 150.0);
    }

    @Test void planningIsQuick() {
        for (long s = 0; s < 60; s++) Dungeon.plan(site(Theme.BLACK_VAULT, 5, s)); // warm up
        long[] plan = new long[200], chunk = new long[200];
        for (int i = 0; i < plan.length; i++) { long t = System.nanoTime(); Dungeon d = Dungeon.plan(site(Theme.BLACK_VAULT, 5, 1000 + i)); plan[i] = System.nanoTime() - t; Chunk c = new Chunk(-3, 13); t = System.nanoTime(); d.build(c); chunk[i] = System.nanoTime() - t; }
        Arrays.sort(plan); Arrays.sort(chunk);
        System.out.printf(Locale.ROOT, "five floors: plan median %.2f ms, slowest tenth %.2f ms; one chunk median %.3f ms%n", plan[100] / 1e6, plan[180] / 1e6, chunk[100] / 1e6);
        // Many times what it takes here, so that a busy machine does not fail it.
        assertTrue(plan[100] < 50_000_000 && chunk[100] < 5_000_000, plan[100] + " " + chunk[100]);
    }

    @Test void theMapShowsEveryRoom() {
        Dungeon d = Dungeon.plan(site(Theme.RED_CISTERN, 3, 4));
        for (int f = 1; f <= 3; f++) { int floor = f; long rooms = d.rooms().stream().filter(r -> r.floor() == floor).count(); assertEquals(rooms * 4, DungeonText.map(d, f).chars().filter(c -> c == '+').count()); assertEquals(1, DungeonText.map(d, f).chars().filter(c -> c == 'K').count()); assertTrue(DungeonText.blocks(d, f).contains("G")); }
    }
}
