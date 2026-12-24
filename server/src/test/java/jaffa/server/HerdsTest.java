package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.core.creature.Animal;
import jaffa.core.creature.Animal.Pose;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class HerdsTest {
    private static final int WHEAT = Items.of(Items.Material.WHEAT), SHEARS = Items.of(Items.Material.SHEARS), WOOL = Items.of(Items.Material.WOOL);
    @TempDir Path dir;
    /** Their luck in these tests. Any other number has to do as well. */
    private long luck = 1;
    private int ids; private final List<int[]> dropped = new ArrayList<>(); private final Set<Long> known = new HashSet<>(); private final List<ToClient> told = new ArrayList<>();

    /** Level land of one kind, grass on top at y 9, 160 blocks wide. */
    private World land(Biome biome, Block top) {
        World w = new World();
        for (int cx = -5; cx < 5; cx++) for (int cz = -5; cz < 5; cz++) { Chunk c = new Chunk(cx, cz); Arrays.fill(c.biomes, (byte) biome.ordinal()); for (int i = 0; i < 256; i++) { for (int y = 0; y < 9; y++) c.set(i & 15, y, i >> 4, Block.DIRT); c.set(i & 15, 9, i >> 4, top); } w.put(c); known.add(Chunk.key(cx, cz)); }
        return w;
    }
    private Herds herds(World w, long seed) { Herds h = new Herds(w, seed, () -> ++ids, (item, n, x, y, z) -> dropped.add(new int[] { item, n })); h.luck(luck); return h; }
    private GameServer server(Path dir) throws Exception { GameServer s = new GameServer(dir, 42); s.herds().luck(luck); return s; }
    /** No herds of their own: every piece of land counts as looked at. */
    private Herds alone(World w) throws Exception { Herds h = herds(w, 1); h.tick(0, List.of(eye(1, 0, 0, 0))); for (var b : List.copyOf(h.all())) h.all().remove(b); assertTrue(h.all().isEmpty()); told.clear(); return h; }
    private Herds.Eye eye(int id, double x, double z, int held) { return new Herds.Eye(id, x, 10, z, held, known, told::add); }
    private static void run(Herds h, int from, int ticks, Herds.Eye... eyes) { for (int i = 0; i < ticks; i++) h.tick(from + i, List.of(eyes)); }

    @Test void theyFollowWheatAndStopWhenItIsPutAway() throws Exception {
        for (Animal kind : Animal.values()) {
            Herds h = alone(land(Biome.PLAINS, Block.GRASS)); var b = h.add(kind, 5.5, 10, .5); run(h, 0, 60, eye(1, 0, 0, SHEARS)); double x = b.body.x; assertTrue(b.far(0, 0) > 1.2 && b.far(0, 0) < Herds.SEES_WHEAT, kind + " has it in sight, from " + b.far(0, 0));
            for (int i = 0; i < 500; i++) h.tick(i, List.of(eye(1, -Math.min(30, i * .15), 0, WHEAT))); assertTrue(b.far(-30, 0) < 4, kind + " came along, " + b.far(-30, 0)); assertTrue(b.far(-30, 0) > .9, "but not into the player"); assertSame(Pose.LOOK, b.pose);
            run(h, 0, 900, eye(1, 30, 0, 0)); assertTrue(b.far(-30, 0) < 16, kind + " stays where it was led"); assertTrue(x > 0);
        }
    }
    @Test void aFenceHoldsThemEvenWithWheatOutside() throws Exception {
        World w = land(Biome.PLAINS, Block.GRASS); int fence = Shapes.POST | Shapes.FENCE | 0b111100; for (int i = -4; i <= 4; i++) { w.set(i, 10, -4, Block.PLANKS, fence); w.set(i, 10, 4, Block.PLANKS, fence); w.set(-4, 10, i, Block.PLANKS, fence); w.set(4, 10, i, Block.PLANKS, fence); }
        Herds h = alone(w); for (int i = 0; i < 8; i++) h.add(Animal.values()[i % 4], i % 3 - .5, 10, i / 3 - .5);
        for (int i = 0; i < 3000; i++) { h.tick(i, List.of(eye(1, 7, 0, i < 1500 ? WHEAT : 0))); if (i > 1500 && i % 100 == 0) h.scare(3, 10, 0, 20); }
        for (var b : h.all()) assertTrue(Math.abs(b.body.x) < 4.5 && Math.abs(b.body.z) < 4.5, b.kind + " got out to " + b.body.x + " " + b.body.z);
    }
    @Test void struckOnesBoltAndTheirFriendsToo() throws Exception {
        for (Animal kind : Animal.values()) {
            Herds h = alone(land(Biome.PLAINS, Block.GRASS)); var b = h.add(kind, 2.5, 10, .5); var friend = h.add(kind, 5.5, 10, .5); var far = h.add(kind, 40.5, 10, .5); var e = eye(1, 0, .5, 0); run(h, 0, 11, e);
            h.strike(e, far.id); run(h, 11, 1, e); assertNotSame(Pose.BOLT, far.pose, "out of reach"); h.strike(e, b.id); run(h, 12, 2, e); assertSame(Pose.BOLT, b.pose); assertSame(Pose.BOLT, friend.pose);
            run(h, 14, 78, e); assertTrue(b.far(0, .5) > 9, kind + " ran " + b.far(0, .5)); run(h, 92, 60, e); assertNotSame(Pose.BOLT, b.pose); assertEquals(3, h.all().size(), "nobody is harmed");
        }
    }
    @Test void aShornSheepGrowsWoolOnlyOnGrass() throws Exception {
        for (Block ground : new Block[] { Block.GRASS, Block.STONE }) {
            Herds h = alone(land(Biome.PLAINS, ground)); var s = h.add(Animal.SHEEP, 1.5, 10, .5); var cow = h.add(Animal.COW, -1.5, 10, .5); var e = eye(1, 0, 0, SHEARS); run(h, 0, 11, e); dropped.clear();
            assertFalse(h.tend(e, s.id, Items.of(Items.Material.STICK))); assertFalse(h.tend(e, cow.id, SHEARS)); assertTrue(h.tend(e, s.id, SHEARS)); assertFalse(h.tend(e, s.id, SHEARS), "only once"); assertTrue(s.shorn); assertEquals(1, dropped.size()); assertEquals(WOOL, dropped.get(0)[0]); assertTrue(dropped.get(0)[1] >= 1 && dropped.get(0)[1] <= 3);
            run(h, 11, 300, e); assertTrue(s.shorn, "not at once"); int t = 311; for (; t < 20_000 && s.shorn; t++) h.tick(t, List.of(e)); assertEquals(ground != Block.GRASS, s.shorn, ground.toString());
        }
    }
    @Test void theyEatWheatFromTheHandAndASheepGrowsWoolFromIt() throws Exception {
        Herds h = alone(land(Biome.PLAINS, Block.STONE)); var s = h.add(Animal.SHEEP, 1.5, 10, .5); var e = eye(1, 0, 0, WHEAT); run(h, 0, 11, e); assertTrue(h.tend(e, s.id, SHEARS)); assertTrue(h.tend(e, s.id, WHEAT)); assertSame(Pose.GRAZE, s.pose); assertFalse(h.tend(e, s.id, WHEAT), "one at a time"); assertTrue(s.shorn);
        run(h, 11, 45, e); assertTrue(h.tend(e, s.id, WHEAT)); assertFalse(s.shorn, "two ears make wool, even where no grass grows"); h.strike(e, s.id); run(h, 56, 1, e); assertFalse(h.tend(e, s.id, WHEAT), "not while it runs");
    }
    @Test void aThousandBlowsAreOne() throws Exception {
        Herds h = alone(land(Biome.PLAINS, Block.GRASS)); var b = h.add(Animal.COW, 1.5, 10, .5); var one = eye(1, 0, .5, 0); var two = eye(2, 0, .5, 0); run(h, 0, 11, one, two); double wx = b.body.vx, wz = b.body.vz; for (int i = 0; i < 4000; i++) h.strike(one, b.id); assertEquals(6, Math.hypot(b.body.vx - wx, b.body.vz - wz), 1e-6);
        double x = b.body.x; run(h, 11, 5, one, two); for (int i = 0; i < 4000; i++) h.strike(one, b.id); assertTrue(b.body.x - x < 3, "went " + (b.body.x - x)); double v = b.body.vx; h.strike(two, b.id); assertTrue(b.body.vx > v + 4, "another player may");
        run(h, 16, 1, one, two); b.body.x = 1.5; b.body.z = .5; run(h, 17, 3, one, two); v = b.body.vy; h.strike(one, b.id); assertEquals(4.5, b.body.vy, "and the same one a moment later");
    }
    @Test void herdsComeOnceInFittingLandsAndStayFew() {
        int[] kinds = new int[4]; int herds = 0, lands = 0;
        for (Biome biome : Biome.values()) for (int seed = 0; seed < 25; seed++) {
            World w = land(biome, biome == Biome.SNOWY ? Block.SNOWY_GRASS : Block.GRASS); Herds h = herds(w, seed); h.tick(0, List.of(eye(1, 0, 0, 0))); int n = h.all().size(); h.tick(10, List.of(eye(1, 0, 0, 0))); assertEquals(n, h.all().size(), "only once"); lands++; if (n > 0) herds++;
            Map<Long, Integer> by = new HashMap<>(); for (var b : h.all()) { assertTrue(b.kind.lands.contains(biome), b.kind + " in " + biome); kinds[b.kind.ordinal()]++; assertTrue(b.far(0, 0) > 10, "not on top of the player"); assertFalse(b.body.collides(w)); assertEquals(10, b.body.y, .3); by.merge(Chunk.key(Math.floorDiv((int) Math.floor(b.homeX), Herds.LAND), Math.floorDiv((int) Math.floor(b.homeZ), Herds.LAND)), 1, Integer::sum); }
            for (int c : by.values()) assertTrue(c <= Herds.MOST && c >= 2, "" + c);
        }
        for (int k : kinds) assertTrue(k > 20, Arrays.toString(kinds)); assertTrue(herds > 40 && herds < lands, herds + " of " + lands);
    }
    @Test void aCrowdedLandGetsNoNewHerd() {
        for (int seed = 0; seed < 40; seed++) { World w = land(Biome.PLAINS, Block.GRASS); Herds h = herds(w, seed); for (int x = -2; x < 2; x++) for (int z = -2; z < 2; z++) for (int i = 0; i < Herds.MOST; i++) h.add(Animal.COW, x * 64 + 20 + i * 2, 10, z * 64 + 30); int n = h.all().size(); h.tick(0, List.of(eye(1, 0, 0, 0))); assertEquals(n, h.all().size()); }
    }
    @Test void theyAppearOnSlopesAtTheHeightOfTheSlope() {
        int lean = Shapes.slope(0, 2, 2, 0, 0), seen = 0;
        for (int seed = 0; seed < 20; seed++) { World w = land(Biome.PLAINS, Block.GRASS); for (int x = -80; x < 80; x++) for (int z = -80; z < 80; z++) w.set(x, 9, z, Block.GRASS, lean); Herds h = herds(w, seed); h.tick(1, List.of(eye(1, 0, 0, 0))); h.tick(10, List.of(eye(1, 0, 0, 0))); for (var b : h.all()) { seen++; assertTrue(b.body.y > 9.5 && b.body.y < 9.999, "" + b.body.y); assertFalse(b.body.collides(w)); } }
        assertTrue(seen > 20);
    }
    private record Step(double x, double y, double z, double facing, Pose pose) {}
    /** What one cow does in 400 ticks, with one and the same luck, while somebody is there. */
    private List<Step> way(long luck, Herds.Eye who) throws Exception {
        Herds h = alone(land(Biome.PLAINS, Block.GRASS)); h.luck(luck); var b = h.add(Animal.COW, 6.5, 10, .5); List<Step> way = new ArrayList<>();
        for (int i = 0; i < 400; i++) { h.tick(i, List.of(who)); way.add(new Step(b.body.x, b.body.y, b.body.z, b.legs.facing, b.pose)); } assertEquals(1, h.all().size()); return way;
    }
    @Test void nobodyNoticesASpectator() throws Exception {
        List<ToClient> seen = new ArrayList<>(); boolean strolls = false;
        for (long day = luck; day < luck + 10; day++) {
            // An animal rests with nobody around at all, so one player watches from far away.
            List<Step> alone = way(day, eye(1, 40, 0, 0)); strolls |= Math.hypot(alone.getLast().x - 6.5, alone.getLast().z - .5) > 1;
            assertEquals(alone, way(day, new Herds.Eye(3, 0, 10, 0, WHEAT, known, seen::add, true)), "it does just what it would do alone"); assertNotEquals(alone, way(day, eye(3, 0, 0, WHEAT)), "a player it does notice");
        }
        assertTrue(strolls); assertTrue(seen.stream().anyMatch(m -> m instanceof ToClient.Animal), "but they see it");
        Herds h = alone(land(Biome.PLAINS, Block.GRASS)); var b = h.add(Animal.COW, 6.5, 10, .5); var ghost = new Herds.Eye(3, 5.5, 10, .5, SHEARS, known, seen::add, true); run(h, 0, 11, ghost); h.strike(ghost, b.id); assertNotSame(Pose.BOLT, b.pose); assertTrue(b.body.vy < 1); assertFalse(h.tend(ghost, b.id, WHEAT));
        run(h, 11, 1, eye(1, 5.5, .5, WHEAT)); assertTrue(h.tend(eye(1, 5.5, .5, WHEAT), b.id, WHEAT), "a player there could");
    }
    @Test void inEveryModeOnlyWhatIsAllowed(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        for (Mode mode : Mode.values()) for (boolean owns : new boolean[] { false, true }) try (GameServer s = server(dir.resolve(mode + "" + owns))) {
            var a = new GameServerTest.Fake(s, "a"); for (int i = 0; i < 400 && a.world.chunks.size() < 49; i++) { s.tick(); a.read(); }
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = 99; y < 104; y++) s.world().set(a.x() + x, y, a.z() + z, y == 99 ? Block.STONE : Block.AIR); double px = a.x() + .5, pz = a.z() + .5; a.link.send(new ToServer.Move(px, 100, pz, 0, 0));
            if (owns) { a.link.send(new ToServer.Give(SHEARS, 1)); a.link.send(new ToServer.Give(WHEAT, 2)); } a.link.send(new ToServer.Say("/" + mode.name().toLowerCase())); for (int i = 0; i < 4; i++) { s.tick(); a.read(); } String what = mode + ", owns " + owns; assertEquals(mode, a.mode, what);
            var sheep = s.herds().add(Animal.SHEEP, px + 1.5, 100, pz); a.link.send(new ToServer.Move(px, 100, pz, 0, 0)); for (int i = 0; i < 12; i++) { s.tick(); a.read(); } assertTrue(a.animals.containsKey(sheep.id), what); boolean may = mode == Mode.CREATIVE || mode == Mode.SURVIVAL && owns;
            a.link.send(new ToServer.Tend(sheep.id, SHEARS, false)); for (int i = 0; i < 3; i++) { s.tick(); a.read(); } assertEquals(may, sheep.shorn, what);
            a.link.send(new ToServer.Tend(sheep.id, WHEAT, false)); for (int i = 0; i < 3; i++) { s.tick(); a.read(); } assertEquals(may, sheep.pose == Pose.GRAZE && !sheep.shorn || may && sheep.shorn && sheep.pose == Pose.GRAZE, what); if (owns) assertEquals(mode == Mode.SURVIVAL ? 1 : 2, a.bag.get(WHEAT), what);
            a.link.send(new ToServer.Strike(sheep.id)); for (int i = 0; i < 2; i++) { s.tick(); a.read(); } assertEquals(mode != Mode.SPECTATOR, sheep.pose == Pose.BOLT, what);
        }
    }
    @Test void whileTheMenuIsOpenTheyStandStill(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        try (GameServer s = server(dir)) {
            var a = new GameServerTest.Fake(s, "a"); for (int i = 0; i < 400 && a.world.chunks.size() < 49; i++) { s.tick(); a.read(); } var b = s.herds().add(Animal.COW, a.x() + 1.5, a.y() + 1, a.z() + .5); for (int i = 0; i < 12; i++) { s.tick(); a.read(); } s.herds().strike(new Herds.Eye(a.me.playerId(), a.x() + .5, a.y(), a.z() + .5, 0, a.world.chunks.keySet(), m -> { }), b.id);
            s.hold(true); s.start(); Thread.sleep(300); double x = b.body.x, z = b.body.z, y = b.body.y; Thread.sleep(300); assertEquals(x, b.body.x); assertEquals(y, b.body.y); assertEquals(z, b.body.z); s.hold(false); Thread.sleep(400); assertNotEquals(x + z, b.body.x + b.body.z);
        }
    }
    @Test void thoseFarAwayRest() throws Exception {
        Herds h = alone(land(Biome.PLAINS, Block.GRASS)); List<Herds.Beast> all = new ArrayList<>(); for (int i = 0; i < 6; i++) all.add(h.add(Animal.SHEEP, 40 + i * 3, 10, 40)); double[] x = all.stream().mapToDouble(b -> b.body.x).toArray();
        run(h, 0, 1500, eye(1, -40, -40, 0)); for (int i = 0; i < 6; i++) assertEquals(x[i], all.get(i).body.x); run(h, 0, 1500, eye(1, 30, 30, 0)); boolean moved = false; for (int i = 0; i < 6; i++) moved |= x[i] != all.get(i).body.x; assertTrue(moved);
    }

    // ---- the pig ----
    private World swamp() { World w = land(Biome.SWAMP, Block.GRASS); for (int x = -80; x < 80; x++) for (int z = -80; z < 80; z++) { w.set(x, 9, z, Block.WATER); if ((x * 7 + z * 13) % 11 == 0) w.set(x, 10, z, Block.LILY_PAD); } return w; }
    @Test void thePigStandsOnItsPadAndLooksAtYou() throws Exception {
        World w = land(Biome.SWAMP, Block.GRASS); for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = 7; y < 10; y++) w.set(x, y, z, Block.WATER); w.set(0, 10, 0, Block.LILY_PAD);
        Herds h = alone(w); var pig = h.perch(0, 10, 0); assertNotNull(pig); assertNull(h.perch(0, 10, 0), "one is enough");
        for (double a = 0; a < 6; a += .02) { double px = Math.cos(a) * 6, pz = Math.sin(a) * 6; h.tick((int) (a * 50), List.of(eye(1, px + .5, pz + .5, WHEAT))); if (a > 1) assertTrue(Math.abs(pig.legs.turn(px, pz)) < .1, "it looks at you"); }
        assertSame(Pose.PERCH, pig.pose); assertEquals(.5, pig.body.x); assertEquals(10, pig.body.y);
        var e = eye(1, 2.5, .5, 0); run(h, 300, 11, e); h.strike(e, pig.id); boolean dry = false; for (int i = 0; i < 600 && !dry; i++) { h.tick(311 + i, List.of(e)); dry = pig.body.onGround && pig.body.y >= 10; } assertTrue(dry, "it swims ashore"); assertFalse(pig.perched);
        Herds h2 = alone(w); var other = h2.perch(0, 10, 0); w.set(0, 10, 0, Block.AIR); run(h2, 0, 20, e); assertFalse(other.perched, "no pad, no pig on it");
    }
    @Test void thePigIsVeryRareAndNeverTwiceInASwamp() {
        World w = swamp(); int found = 0; // the pads must lie where the sea is
        World high = new World(); for (Chunk c : w.chunks.values()) { Chunk d = new Chunk(c.cx, c.cz); Arrays.fill(d.biomes, (byte) Biome.SWAMP.ordinal()); for (int i = 0; i < 256; i++) { for (int y = 0; y <= Terrain.SEA; y++) d.set(i & 15, y, i >> 4, y < Terrain.SEA - 3 ? Block.DIRT : Block.WATER); if (c.get(i & 15, 10, i >> 4) == Block.LILY_PAD) d.set(i & 15, Terrain.SEA + 1, i >> 4, Block.LILY_PAD); } high.put(d); }
        for (int seed = 0; seed < 300; seed++) { Herds h = herds(high, seed); h.tick(0, List.of(new Herds.Eye(1, 0, Terrain.SEA + 1, 0, 0, known, m -> { }))); long pigs = h.all().stream().filter(b -> b.perched).count(); assertTrue(pigs <= 1); found += (int) pigs; for (var b : h.all()) if (b.perched) assertEquals(Terrain.SEA + 1, b.body.y); }
        assertTrue(found > 5 && found < 200, found + " of 300 swamps");
    }

    // ---- saving, and two players ----
    @Test void savedWithTheWorld() throws Exception {
        World w = land(Biome.PLAINS, Block.GRASS); w.set(9, 10, 9, Block.LILY_PAD); Herds h = alone(w); for (int i = 0; i < 12; i++) h.add(Animal.values()[i % 4], i * 3 - 15, 10, 5); var pig = h.perch(9, 10, 9); var e = eye(1, 0, 4, 0); run(h, 0, 11, e); for (var b : h.all()) h.tend(e, b.id, SHEARS);
        byte[] data = h.save(); Herds again = herds(w, 1); again.load(data); assertArrayEquals(data, again.save()); assertEquals(13, again.all().size()); assertTrue(again.all().stream().anyMatch(b -> b.shorn)); assertEquals(1, again.all().stream().filter(b -> b.perched).count()); assertNotNull(pig);
        again.tick(0, List.of(e)); assertEquals(13, again.all().size(), "no second herd in the same land"); for (int n : new int[] { 0, 3, 20, data.length - 1 }) assertThrows(java.io.IOException.class, () -> herds(new World(), 1).load(Arrays.copyOf(data, n))); herds(new World(), 1).load(null);
    }
    private static void step(GameServer s, int ticks, GameServerTest.Fake... fakes) throws Exception { for (int i = 0; i < ticks; i++) { s.tick(); for (var f : fakes) f.read(); } }
    @Test void twoPlayersSeeTheSameAnimalsAndFindThemAgain() throws Exception {
        int before;
        try (GameServer s = server(dir)) {
            var a = new GameServerTest.Fake(s, "a"); var b = new GameServerTest.Fake(s, "b"); for (int i = 0; i < 400 && (a.world.chunks.size() < 49 || b.world.chunks.size() < 49); i++) step(s, 1, a, b);
            for (Animal k : Animal.values()) s.herds().add(k, a.me.x() + k.ordinal() - 1.5, a.me.y() + .1, a.me.z() + 2); step(s, 200, a, b); assertTrue(a.animals.size() >= 4); assertEquals(a.animals, b.animals);
            var sheep = a.animals.values().stream().filter(m -> m.kind() == Animal.SHEEP.ordinal()).min(Comparator.comparingDouble(m -> Math.hypot(m.x() - a.me.x(), m.z() - a.me.z()))).orElseThrow();
            a.link.send(new ToServer.Move(sheep.x() + 1, sheep.y(), sheep.z(), 0, 0)); a.link.send(new ToServer.Tend(sheep.id(), SHEARS, true)); step(s, 2, a, b); assertEquals(0, b.animals.get(sheep.id()).look() & Animal.SHORN, "no shears in the bag");
            a.link.send(new ToServer.Give(SHEARS, 1)); a.link.send(new ToServer.Tend(sheep.id(), SHEARS, true)); step(s, 3, a, b); assertEquals(Animal.SHORN, b.animals.get(sheep.id()).look() & Animal.SHORN); assertEquals(a.animals, b.animals);
            a.link.send(new ToServer.Strike(sheep.id())); step(s, 3, a, b); assertEquals(Pose.BOLT.ordinal(), b.animals.get(sheep.id()).pose()); step(s, 300, a, b); assertEquals(a.animals, b.animals);
            for (var m : s.herds().all()) if (a.animals.containsKey(m.id)) { var seen = a.animals.get(m.id); assertEquals(m.body.x, seen.x(), .3); assertEquals(m.body.y, seen.y(), .5); assertEquals(m.body.z, seen.z(), .3); }
            b.link.send(new ToServer.Move(b.me.x() + 3000, 60, b.me.z(), 0, 0)); step(s, 15, a, b); assertTrue(b.animals.keySet().stream().noneMatch(a.animals::containsKey), "out of view"); before = s.herds().all().size();
        }
        try (GameServer s = server(dir)) { assertEquals(before, s.herds().all().size()); assertTrue(s.herds().all().stream().anyMatch(b -> b.shorn)); }
    }
}
