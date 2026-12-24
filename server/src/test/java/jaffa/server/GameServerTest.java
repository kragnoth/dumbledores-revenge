package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class GameServerTest {
    @TempDir Path dir;

    /** A client without graphics: keeps its own copy of the world, built only from messages. */
    static final class Fake {
        final Map<Integer, ToClient.Animal> animals = new HashMap<>(); final Map<Integer, ToClient.Raft> rafts = new HashMap<>(); final Map<Integer, ToClient.Gear> gear = new HashMap<>();
        final Link<ToClient, ToServer> link; final World world = new World(); final List<ToClient.Explosion> bangs = new ArrayList<>(); ToClient.Welcome me; ToClient.Teleport moved; final Map<Long, Tune> tunes = new HashMap<>(); final Map<Long, Integer> items = new HashMap<>(); final Map<Long, Float> speeds = new HashMap<>(); final Map<Integer, Integer> bag = new HashMap<>(); final Map<Integer, ToClient.Drop> drops = new HashMap<>(); int cycles; final List<ToClient.Fell> felled = new ArrayList<>(); final Set<Integer> falling = new HashSet<>(), landed = new HashSet<>(); Map<Integer, Integer> chest; ToClient.Furnace furnace; int[] horizon; ToClient.Book book; int books; final List<String> notes = new ArrayList<>();
        Mode mode; boolean lies; ToClient.Bars bars;
        ToClient.Sky sky; final List<ToClient.Star> stars = new ArrayList<>();
        /** Builds for free, as most tests need it. */
        Fake(GameServer s, String name) { this(s, name, Mode.CREATIVE); }
        /** With null for the mode it starts as anybody does. */
        Fake(GameServer s, String name, Mode start) { var p = Link.pair(); link = p.client(); s.connect(p.server()); link.send(new ToServer.Join(name, 2)); if (start != null) link.send(new ToServer.Say("/" + start.name().toLowerCase(Locale.ROOT))); }
        ToClient.Fed fed; int bites;
        void read() {
            for (ToClient m; (m = link.poll()) != null; ) switch (m) {
                case ToClient.Welcome w -> me = w;
                case ToClient.ChunkData c -> world.put(new Chunk(c.cx(), c.cz(), c.blocks(), c.biomes()).unpack(c.shapes()));
                case ToClient.ChunkGone g -> world.chunks.remove(Chunk.key(g.cx(), g.cz()));
                case ToClient.BlockSet b -> world.set(b.x(), b.y(), b.z(), Block.of(b.block()), b.shape());
                case ToClient.Explosion e -> bangs.add(e);
                case ToClient.Tnt t -> { }
                case ToClient.Raft r -> rafts.put(r.id(), r);
                case ToClient.RaftMove r -> rafts.computeIfPresent(r.id(), (k, o) -> new ToClient.Raft(k, r.x(), r.y(), r.z(), r.yaw(), o.rider()));
                case ToClient.RaftRider r -> rafts.computeIfPresent(r.id(), (k, o) -> new ToClient.Raft(k, o.x(), o.y(), o.z(), o.yaw(), r.rider()));
                case ToClient.RaftGone r -> rafts.remove(r.id());
                case ToClient.Animal a -> animals.put(a.id(), a);
                case ToClient.AnimalMove a -> animals.computeIfPresent(a.id(), (k, o) -> new ToClient.Animal(k, o.kind(), o.look(), o.pose(), a.x(), a.y(), a.z(), a.yaw()));
                case ToClient.AnimalPose a -> animals.computeIfPresent(a.id(), (k, o) -> new ToClient.Animal(k, o.kind(), a.look(), a.pose(), o.x(), o.y(), o.z(), o.yaw()));
                case ToClient.AnimalGone a -> animals.remove(a.id());
                case ToClient.Fell f -> felled.add(f);
                case ToClient.Falling f -> falling.add(f.id()); case ToClient.Landed f -> landed.add(f.id());
                case ToClient.Teleport t -> moved = t;
                case ToClient.Machine q -> { speeds.put(Gears.key(q.x(), q.y(), q.z()), q.speed()); items.put(Gears.key(q.x(), q.y(), q.z()), q.item()); }
                case ToClient.Bars b -> bars = b;
                case ToClient.Bag g -> { bag.clear(); for (int i = 0; i < g.items().length; i++) bag.put(g.items()[i], g.counts()[i]); }
                case ToClient.Gear g -> gear.put(g.piece().id(), g);
                case ToClient.Drop d -> drops.put(d.id(), d);
                case ToClient.DropGone d -> drops.remove(d.id());
                case ToClient.Work k -> cycles++;
                case ToClient.Mode k -> mode = k.mode();
                case ToClient.Fed f -> { fed = f; if (f.bite()) bites++; }
                case ToClient.Drum d -> tunes.put(Gears.key(d.x(), d.y(), d.z()), new Tune(d.pegs(), d.turn()));
                case ToClient.Sky k -> sky = k;
                case ToClient.Rest r -> lies = r.lies();
                case ToClient.Star k -> stars.add(k);
                case ToClient.Note n -> notes.add(n.text());
                case ToClient.Furnace f -> furnace = f;
                case ToClient.Horizon h -> horizon = h.places();
                case ToClient.Book b -> { books++; book = b; }
                case ToClient.Chest c -> { chest = new HashMap<>(); for (int i = 0; i < c.items().length; i++) chest.put(c.items()[i], c.counts()[i]); }
            }
        }
        int x() { return (int) Math.floor(me.x()); } int y() { return (int) me.y(); } int z() { return (int) Math.floor(me.z()); }
    }

    private static void run(GameServer s, int ticks, Fake... fakes) throws Exception { for (int i = 0; i < ticks; i++) { s.tick(); for (Fake f : fakes) f.read(); } }
    private static void ready(GameServer s, Fake... fakes) throws Exception {
        for (int i = 0; i < 400; i++) { run(s, 1, fakes); if (Arrays.stream(fakes).allMatch(f -> f.world.chunks.size() == 49)) return; }
        fail("chunks never arrived");
    }

    /** Clears a runway high in the air, with a floor, and puts a pad on it. */
    private static int[] runway(GameServer s, Fake a, int facing, int strength) throws Exception {
        int x = a.x(), y = a.y() + 20, z = a.z(); World w = s.world(); for (int dx = -2; dx <= 30; dx++) for (int dz = -2; dz <= 2; dz++) { if (w.chunkAt(x + dx, z + dz) == null) continue; for (int dy = 0; dy < 12; dy++) w.set(x + dx, y + dy, z + dz, Block.AIR); w.set(x + dx, y - 1, z + dz, Block.STONE); }
        a.link.send(new ToServer.Move(x + .5, y, z + 1.5, 0, 0)); a.link.send(new ToServer.Place(x, y, z, Block.SPRING_PAD.id(), (byte) facing)); for (int i = 0; i < strength; i++) a.link.send(new ToServer.Use(x, y, z, Items.of(Items.Material.IRON_HAMMER), false)); run(s, 1, a); assertEquals(Block.SPRING_PAD, w.get(x, y, z)); return new int[]{x, y, z};
    }
    private static int lying(GameServer s, int item) { return s.drops().stream().filter(d -> d.item == item).mapToInt(d -> d.count).sum(); }
    @Test void aPadThrowsItemsSandAndTntAsFarAsPlayersAndLosesNothing() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] p = runway(s, a, Springs.EAST, 1); int x = p[0], y = p[1], z = p[2]; double[] end = Springs.path(s.world(), x, y, z, Springs.item(Springs.EAST, 1), .3, .3).getLast(); assertEquals(x + 12.5, end[0], .6);
            int coal = Items.of(Items.Material.COAL); s.throwDown(coal, 30, x + .3, y + .6, z + .7); s.throwDown(coal, 30, x + .8, y + .9, z + .2); run(s, 80, a); assertEquals(60, lying(s, coal)); for (Drop d : s.drops()) if (d.item == coal) { assertEquals(end[0], d.body.x, .3); assertEquals(end[2], d.body.z, .3); }
            // Sand let go above the pad becomes a block again where it lands.
            s.world().set(x, y + 4, z, Block.STONE); a.link.send(new ToServer.Place(x, y + 5, z, Block.SAND.id())); run(s, 1, a); a.link.send(new ToServer.Break(x, y + 4, z)); run(s, 90, a); int sand = 0; for (int dx = 1; dx < 20; dx++) for (int dz = -2; dz <= 2; dz++) if (s.world().get(x + dx, y, z + dz) == Block.SAND) { sand++; assertEquals(12, dx, 1); assertEquals(0, dz); }
            assertEquals(1, sand + lying(s, Items.of(Block.SAND))); assertEquals(Block.SPRING_PAD, s.world().get(x, y, z));
            a.link.send(new ToServer.Place(x, y + 2, z, Block.TNT.id())); a.link.send(new ToServer.Ignite(x, y + 2, z)); run(s, Rules.FUSE_TICKS + 20, a); assertEquals(1, a.bangs.size(), "one bang, no more"); assertEquals(end[0], a.bangs.getFirst().x(), 1); assertTrue(a.cycles >= 3, "everyone hears the spring") /* two piles may have become one */;
        }
    }
    @Test void aPadKeepsItsSettingAndComesUpWhole() throws Exception {
        int[] p; try (GameServer s = new GameServer(dir, 42)) { Fake a = new Fake(s, "a"); ready(s, a); p = runway(s, a, Springs.NORTH, 2); a.link.send(new ToServer.Turn(p[0], p[1], p[2])); a.link.send(new ToServer.Use(p[0], p[1], p[2], 0, false)); run(s, 1, a); }
        try (GameServer s = new GameServer(dir, 7)) { Fake a = new Fake(s, "a"); ready(s, a); assertEquals(Springs.item(Springs.EAST, 2), a.items.get(Gears.key(p[0], p[1], p[2]))); a.link.send(new ToServer.Break(p[0], p[1], p[2])); run(s, 1, a); assertEquals(1, lying(s, Items.of(Block.SPRING_PAD))); assertEquals(0, lying(s, Items.pieces(Block.SPRING_PAD))); }
    }
    @Test void everyMotorSpeedCanBeReached() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int x = a.x() + 2, y = a.y() + 2, z = a.z(); a.link.send(new ToServer.Place(x, y, z, Block.MOTOR.id(), (byte) 0)); Set<Float> seen = new HashSet<>();
            for (int i = 0; i < 9; i++) { a.link.send(new ToServer.Use(x, y, z, 0, false)); run(s, 1, a); seen.add(a.speeds.get(Gears.key(x, y, z))); } assertEquals(Set.of(0f, 16f, 32f, 64f, 128f, -16f, -32f, -64f, -128f), seen);
        }
    }
    @Test void aDrumKeepsItsPegsThroughARestartAndWhenItIsMoved() throws Exception {
        int x, y, z; long at;
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"), b = new Fake(s, "b"); ready(s, a, b); x = a.x() + 2; y = a.y() + 2; z = a.z(); at = Gears.key(x, y, z);
            a.link.send(new ToServer.Place(x, y, z, Block.PEG_DRUM.id(), (byte) 0)); run(s, 1, a, b); assertTrue(b.tunes.get(at).empty());
            a.link.send(new ToServer.Peg(x, y, z, (byte) 3, (byte) 4)); a.link.send(new ToServer.Peg(x, y, z, (byte) 5, (byte) 0)); a.link.send(new ToServer.Peg(x, y, z, (byte) 5, (byte) 0)); a.link.send(new ToServer.Peg(x, y, z, (byte) 16, (byte) 0)); a.link.send(new ToServer.Peg(x, y, z, (byte) 0, (byte) -1)); a.link.send(new ToServer.Crank(x, y, z)); a.link.send(new ToServer.Peg(x + 1, y, z, (byte) 1, (byte) 1)); run(s, 1, a, b);
            Tune t = b.tunes.get(at); assertTrue(t.has(3, 4)); assertFalse(t.has(5, 0)); assertEquals(1, t.turn);
            a.link.send(new ToServer.Place(x, y, z + 1, Block.CHIME.id(), (byte) 1)); run(s, 1, a, b); assertEquals(Block.CHIME, b.world.get(x, y, z + 1));
        }
        try (GameServer s = new GameServer(dir, 7)) {
            Fake a = new Fake(s, "a"); ready(s, a); assertTrue(a.tunes.get(at).has(3, 4)); assertEquals(1, a.tunes.get(at).turn);
            a.link.send(new ToServer.Break(x, y, z)); a.link.send(new ToServer.Place(x, y + 1, z, Block.PEG_DRUM.id(), (byte) 0)); a.link.send(new ToServer.Place(x + 1, y + 1, z, Block.PEG_DRUM.id(), (byte) 0)); run(s, 1, a);
            assertTrue(a.tunes.get(Gears.key(x, y + 1, z)).has(3, 4), "it takes its tune along"); assertTrue(a.tunes.get(Gears.key(x + 1, y + 1, z)).empty(), "but only once");
        }
    }
    @Test void bothPlayersSeeAChangeAndItSurvivesARestart() throws Exception {
        int x, y, z;
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"), b = new Fake(s, "b"); ready(s, a, b);
            x = a.x() + 2; y = a.y() + 3; z = a.z();
            a.link.send(new ToServer.Place(x, y, z, Block.PLANKS.id())); a.link.send(new ToServer.Break(a.x(), a.y() - 1, a.z()));
            run(s, 1, a, b);
            assertEquals(Block.PLANKS, b.world.get(x, y, z)); assertEquals(Block.AIR, b.world.get(a.x(), a.y() - 1, a.z()));
            a.link.send(new ToServer.Move(a.me.x() + 1, a.me.y(), a.me.z(), 30, 5)); run(s, 1, a, b);
        }
        try (GameServer s = new GameServer(dir, 7)) { // the stored seed must win over this one
            Fake a = new Fake(s, "a"); ready(s, a);
            assertEquals(Block.PLANKS, a.world.get(x, y, z)); assertEquals(30, a.me.yaw());
            assertArrayEquals(new Terrain(42).generate((a.x() >> 4) + 2, a.z() >> 4).blocks, a.world.chunk((a.x() >> 4) + 2, a.z() >> 4).blocks);
        }
    }

    @Test void refusesCheatsAndCorrectsTheClient() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a);
            int x = a.x(), y = a.y(), z = a.z();
            a.world.set(x + 12, y + 1, z, Block.STONE); a.link.send(new ToServer.Place(x + 12, y + 1, z, Block.STONE.id())); // too far
            a.link.send(new ToServer.Place(x, y, z, Block.STONE.id())); // inside the player
            a.link.send(new ToServer.Place(x + 2, y + 3, z, (byte) Block.values().length)); // no such block
            a.link.send(new ToServer.Place(x + 2, y + 3, z, Block.BEDROCK.id()));
            Block far = s.world().get(x + 12, y + 1, z);
            run(s, 1, a);
            assertEquals(far, s.world().get(x + 12, y + 1, z)); assertEquals(far, a.world.get(x + 12, y + 1, z));
            assertEquals(Block.AIR, s.world().get(x, y, z)); assertEquals(Block.AIR, s.world().get(x + 2, y + 3, z));
        }
    }

    @Test void tntMakesACraterChainsAndSparesBedrock() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a);
            int x = a.x() + 3, y = a.y(), z = a.z(); World w = s.world();
            for (int i = -6; i <= 6; i++) for (int j = -6; j <= 6; j++) for (int k = y - 8; k < y; k++) w.set(x + i, k, z + j, k == y - 3 ? Block.BEDROCK : Block.DIRT);
            for (int i = 0; i < 3; i++) for (int k = 0; k < 4; k++) w.set(x + i, y + k, z, k == 0 ? Block.TNT : Block.AIR);
            a.link.send(new ToServer.Ignite(x, y, z));
            run(s, Rules.FUSE_TICKS + 60, a);
            assertEquals(3, a.bangs.size(), "all three should go off");
            assertEquals(Block.AIR, w.get(x, y - 1, z)); assertEquals(Block.BEDROCK, w.get(x, y - 3, z));
            assertEquals(Block.AIR, a.world.get(x, y - 1, z), "the client must see the crater");
        }
    }

    @Test void sandFallsWhenUndermined() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a);
            int x = a.x() + 2, y = a.y(), z = a.z(); World w = s.world();
            for (int k = 0; k < 6; k++) w.set(x, y + k, z, k == 0 ? Block.DIRT : k < 3 ? Block.SAND : Block.AIR);
            a.link.send(new ToServer.Break(x, y, z)); run(s, 30, a); assertEquals(2, a.falling.size()); assertEquals(a.falling, a.landed);
            assertEquals(List.of(Block.SAND, Block.SAND, Block.AIR), List.of(w.get(x, y, z), w.get(x, y + 1, z), w.get(x, y + 2, z)));
        }
    }

    @Test void aSandColumnFallsAsOneAndLosesNothing() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); int x = o[0] + 2, y = o[1], z = o[2] + 2, n = 0;
            a.link.send(new ToServer.Place(x, y + 1, z, Block.PLANKS.id())); for (int i = 2; i < 5; i++) if (s.world().get(x, y + i, z) == Block.AIR) { a.link.send(new ToServer.Place(x, y + i, z, Block.SAND.id())); n++; }
            run(s, 1, a); assertTrue(n >= 2); a.link.send(new ToServer.Break(x, y + 1, z)); run(s, 4, a); assertEquals(n, a.falling.size(), "all start together");
            run(s, 16, a); assertEquals(a.falling, a.landed); for (int i = 0; i < n; i++) assertEquals(Block.SAND, a.world.get(x, y + i, z)); assertEquals(0, lying(a, Items.of(Block.SAND)));
        }
    }

    @Test void aTreeTopplesAwayAndLeavesItsWood() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); int x = o[0] + 7, y = o[1], z = o[2] + 4; World w = s.world(); int trunk = Shapes.NATURAL | Shapes.POST | 7 << 6;
            for (int i = 0; i < 5; i++) w.set(x, y + i, z, Block.LOG, trunk | (i == 4 ? 1 : 3)); w.set(x, y + 4, z + 1, Block.LEAVES);
            a.link.send(new ToServer.Break(x, y, z)); run(s, 2, a); assertEquals(1, a.felled.size()); ToClient.Fell f = a.felled.get(0);
            assertEquals(Math.PI / 2, f.yaw(), 1e-9, "away from the player"); assertTrue(f.stop() > 60, "" + f.stop()); assertEquals(5 * 5, f.cells().length); assertEquals(Block.AIR, a.world.get(x, y + 3, z)); assertEquals(Block.AIR, a.world.get(x, y + 4, z + 1));
            run(s, 60, a); assertEquals(5, lying(a, Items.of(Block.LOG)) + a.bag.getOrDefault(Items.of(Block.LOG), 0));
        }
    }
    @Test void aTreeUnderAHouseAsksFirst() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); int x = o[0] + 7, y = o[1], z = o[2] + 4; World w = s.world(); int trunk = Shapes.NATURAL | Shapes.POST | 7 << 6;
            for (int i = 0; i < 4; i++) { w.set(x, y + i, z, Block.LOG, trunk | (i == 3 ? 1 : 3)); w.set(x + 1, y + i, z, Block.PLANKS); }
            a.link.send(new ToServer.Break(x, y, z)); run(s, 2, a); assertEquals(0, a.felled.size()); assertEquals(Block.LOG, w.get(x, y, z)); assertEquals(trunk | 3, w.shape(x, y + 1, z)); assertTrue(a.notes.stream().anyMatch(n -> n.contains("holds up")));
            for (int i = 0; i < 20; i++) { a.link.send(new ToServer.Break(x, y, z)); run(s, 4, a); } assertEquals(0, a.felled.size(), "holding the button is no answer");
            run(s, 22, a); a.link.send(new ToServer.Break(x, y, z)); run(s, 2, a); assertEquals(1, a.felled.size()); assertEquals(Block.PLANKS, w.get(x + 1, y + 2, z));
        }
    }
    @Test void aBlastLeavesNoTreeHanging() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); int x = o[0] + 7, y = o[1], z = o[2] + 4; World w = s.world(); int trunk = Shapes.NATURAL | Shapes.POST | 7 << 6;
            for (int side = 1; side < 3; side++) {
                for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) { w.set(x + dx, y - 1, z + dz, Block.DIRT); w.set(x + dx, y - 2, z + dz, Block.DIRT); }
                for (int i = 0; i < 9; i++) w.set(x, y + i, z, Block.LOG, trunk | (i == 8 ? 1 : 3));
                w.set(x + side, y, z, Block.TNT); a.link.send(new ToServer.Ignite(x + side, y, z)); run(s, 200, a);
                assertNotEquals(Block.DIRT, w.get(x, y - 1, z), "the blast took the ground"); for (int i = 0; i < 9; i++) assertEquals(Block.AIR, w.get(x, y + i, z), "wood left at " + i);
            }
        }
    }

    @Test void looseBlocksBreakOnSlabsAndStayOnFullTops() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); int x = o[0] + 2, y = o[1], z = o[2] + 2;
            a.link.send(new ToServer.Place(x, y, z, Block.STONE.id(), (byte) 1, false, 0x0F)); a.link.send(new ToServer.Place(x + 1, y, z, Block.STONE.id(), (byte) 1, false, 0xF0)); a.link.send(new ToServer.Place(x + 2, y + 2, z, Block.GRAVEL.id()));
            a.link.send(new ToServer.Place(x, y + 2, z, Block.SAND.id())); a.link.send(new ToServer.Place(x + 1, y + 2, z, Block.SAND.id())); run(s, 40, a);
            assertEquals(Block.AIR, a.world.get(x, y + 1, z)); assertEquals(Block.SAND, a.world.get(x + 1, y + 1, z)); assertEquals(Block.GRAVEL, a.world.get(x + 2, y, z)); assertEquals(1, lying(a, Items.of(Block.SAND)));
        }
    }

    @Test void cornersNeitherMakeNorLosePieces() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); Random r = new Random(5); int planks = Items.of(Block.PLANKS), bits = Items.pieces(Block.PLANKS); int[] stairs = {0xAF, 0x5F, 0xCF, 0x3F, Placing.ramp(2, 0, 2, 0), Placing.ramp(4, 0, 2, 0), Placing.ramp(3, 0, 2, 0), Placing.ramp(5, 0, 2, 0)};
            a.link.send(new ToServer.Give(planks, 40)); run(s, 1, a); int all = 320;
            for (int i = 0; i < 400; i++) { int x = o[0] + 5 + r.nextInt(3), z = o[2] + 6 + r.nextInt(3); a.link.send(s.world().get(x, o[1], z) == Block.AIR ? new ToServer.Place(x, o[1], z, Block.PLANKS.id(), (byte) 1, true, stairs[r.nextInt(8)]) : new ToServer.Break(x, o[1], z)); run(s, 1, a);
                int now = a.bag.getOrDefault(planks, 0) * 8 + a.bag.getOrDefault(bits, 0); for (Drop d : s.drops()) now += d.item == planks ? 8 * d.count : d.item == bits ? d.count : 0;
                for (int k = 0; k < 9; k++) { int bx = o[0] + 5 + k % 3, bz = o[2] + 6 + k / 3; if (s.world().get(bx, o[1], bz) == Block.PLANKS) now += Shapes.volume(s.world().shape(bx, o[1], bz)); } assertEquals(all, now, "after " + i); }
        }
    }
    @Test void sandInTheAirSurvivesACrashAndAQuit() throws Exception {
        int x, y, z; Path copy = dir.resolve("crash");
        GameServer s = new GameServer(dir.resolve("a"), 42);
        Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); x = o[0] + 2; y = o[1]; z = o[2] + 2;
        a.link.send(new ToServer.Place(x, y + 4, z, Block.PLANKS.id())); a.link.send(new ToServer.Place(x, y + 5, z, Block.SAND.id())); a.link.send(new ToServer.Break(x, y + 4, z)); run(s, 1, a); assertEquals(Block.SAND, s.world().get(x, y + 5, z), "still waiting"); s.close();
        s = new GameServer(dir.resolve("a"), 42); a = new Fake(s, "a"); ready(s, a); run(s, 40, a); assertNotEquals(Block.SAND, s.world().get(x, y + 5, z), "it falls after loading"); s.close();
        s = new GameServer(dir.resolve("b"), 42); a = new Fake(s, "a"); ready(s, a); o = room(s, a); a.link.send(new ToServer.Place(x, y + 5, z, Block.SAND.id())); run(s, 6, a); assertFalse(a.falling.isEmpty()); assertTrue(a.landed.isEmpty()); s.save();
        try (var files = java.nio.file.Files.walk(dir.resolve("b"))) { for (Path f : files.toList()) { Path to = copy.resolve(dir.resolve("b").relativize(f)); if (java.nio.file.Files.isDirectory(f)) java.nio.file.Files.createDirectories(to); else java.nio.file.Files.copy(f, to); } }
        s.close(); try (GameServer t = new GameServer(copy, 42)) { assertEquals(1, t.drops().stream().filter(d -> d.item == Items.of(Block.SAND)).mapToInt(d -> d.count).sum(), "after a crash it lies there"); }
    }
    @Test void theChiselMakesCobblestoneAndNeverStone() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); int x = o[0] + 5, y = o[1], z = o[2] + 5, stone = Items.of(Block.STONE), cobble = Items.of(Block.COBBLESTONE), chisel = Items.of(Items.Material.CHISEL), most = 48; Random r = new Random(8); Deque<int[]> done = new ArrayDeque<>();
            a.link.send(new ToServer.Give(stone, 6)); a.link.send(new ToServer.Give(chisel, 1)); run(s, 1, a);
            s.world().set(x, y, z, Block.STONE); a.link.send(new ToServer.Carve(x, y, z, 0, 0x7F, chisel, true)); run(s, 1, a); assertEquals(1, a.bag.get(Items.pieces(Block.COBBLESTONE)));
            a.link.send(new ToServer.Carve(x, y, z, 0x7F, 0, chisel, true)); run(s, 1, a); assertEquals(0, a.world.shape(x, y, z)); assertFalse(a.bag.containsKey(Items.pieces(Block.COBBLESTONE))); assertEquals(6, a.bag.get(stone), "undone with the same piece");
            a.link.send(new ToServer.Break(x, y, z)); run(s, 1, a); most = 48;
            // Old stone, cut and put back in every way: it may only come back from a cut just made, so all stone together never passes what was given less what was dug up whole.
            for (int i = 0; i < 2000; i++) {
                int px = x + r.nextInt(2), was = s.world().shape(px, y, z); boolean there = s.world().get(px, y, z) == Block.STONE;
                if (!there) { s.world().set(px, y, z, Block.STONE); most += 8; } else if (r.nextInt(12) == 0) { most -= Shapes.volume(was); a.link.send(new ToServer.Break(px, y, z)); }
                else if (r.nextInt(3) == 0 && !done.isEmpty()) { int[] u = done.pop(); a.link.send(new ToServer.Carve(u[0], y, z, u[2], u[1], chisel, true)); }
                else { int to = Shapes.normal(r.nextBoolean() ? Shapes.mask(was) & ~(1 << r.nextInt(8)) : Shapes.mask(was) | 1 << r.nextInt(8)); if (to >= 0 && to != was) { done.push(new int[]{px, was, to}); a.link.send(new ToServer.Carve(px, y, z, was, to, chisel, true)); } }
                run(s, 1, a); assertTrue(eighths(s, a, Block.STONE, x, y, z, 2) <= most, "stone grew at " + i);
            }
        }
    }
    /** Everything of one block in the bag, on the ground and in a row of cells, in eighths. */
    private static int eighths(GameServer s, Fake a, Block b, int x, int y, int z, int cells) {
        int now = 8 * a.bag.getOrDefault(Items.of(b), 0) + a.bag.getOrDefault(Items.pieces(b), 0); for (Drop d : s.drops()) now += d.item == Items.of(b) ? 8 * d.count : d.item == Items.pieces(b) ? d.count : 0;
        for (int k = 0; k < cells; k++) if (s.world().get(x + k, y, z) == b) now += Shapes.volume(s.world().shape(x + k, y, z)); return now;
    }
    @Test void oldStairsThatTurnIntoCornersGiveCobblestone() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); int x = o[0] + 5, y = o[1], z = o[2] + 5, seen = 0; int[] stairs = {0xAF, 0x5F, 0xCF, 0x3F};
            a.link.send(new ToServer.Give(Items.of(Block.STONE), 64)); run(s, 1, a);
            for (int old : stairs) for (int mine : stairs) for (int side = 0; side < 2; side++) {
                int nx = x + side, nz = z + 1 - side; s.world().set(x, y, z, Block.STONE, old); s.world().set(nx, y, nz, Block.AIR); int stone = eighths(s, a, Block.STONE, x, y, z, 0), rough = eighths(s, a, Block.COBBLESTONE, x, y, z, 0);
                a.link.send(new ToServer.Place(nx, y, nz, Block.STONE.id(), (byte) 1, true, mine)); run(s, 1, a); if (Shapes.volume(s.world().shape(x, y, z)) < 6) seen++; a.link.send(new ToServer.Break(nx, y, nz)); run(s, 1, a);
                assertTrue(eighths(s, a, Block.STONE, x, y, z, 0) <= stone, "stone out of old stairs"); if (Shapes.volume(s.world().shape(x, y, z)) < 6) assertTrue(eighths(s, a, Block.COBBLESTONE, x, y, z, 0) > rough);
                s.world().set(x, y, z, Block.AIR);
            }
            assertTrue(seen > 0, "no corner was made");
        }
    }
    @Test void whatWasJustLaidComesBackAsItself() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); int x = o[0] + 5, y = o[1], z = o[2] + 5, chisel = Items.of(Items.Material.CHISEL); Random r = new Random(3);
            a.link.send(new ToServer.Give(Items.of(Block.STONE), 12)); a.link.send(new ToServer.Give(chisel, 1)); run(s, 1, a);
            for (int i = 0; i < 400; i++) { // laid, cut and broken at once, nothing turns into cobblestone or is lost
                int px = x + r.nextInt(3), was = s.world().shape(px, y, z);
                if (s.world().get(px, y, z) == Block.AIR) a.link.send(new ToServer.Place(px, y, z, Block.STONE.id(), (byte) 1, true, r.nextBoolean() ? 0 : 0x0F)); else if (r.nextInt(3) > 0) a.link.send(new ToServer.Break(px, y, z)); else { int to = Shapes.normal(Shapes.mask(was) & ~(1 << r.nextInt(8))); if (to >= 0 && to != was) a.link.send(new ToServer.Carve(px, y, z, was, to, chisel, true)); }
                run(s, 1, a); assertEquals(96, eighths(s, a, Block.STONE, x, y, z, 3), "at " + i);
            }
            for (int k = 0; k < 3; k++) a.link.send(new ToServer.Break(x + k, y, z)); run(s, 40, a); a.link.send(new ToServer.Give(Items.of(Block.STONE), 1)); a.link.send(new ToServer.Place(x, y, z, Block.STONE.id(), (byte) 1, true, 0)); run(s, 1, a); assertEquals(Block.STONE, a.world.get(x, y, z)); run(s, Rules.TAKE_BACK_SECONDS * 20 + 5, a); a.link.send(new ToServer.Break(x, y, z)); run(s, 1, a); assertEquals(96, eighths(s, a, Block.STONE, x, y, z, 3), "too late: cobblestone"); assertEquals(8, eighths(s, a, Block.COBBLESTONE, x, y, z, 3));
            // Half of old stone and half of new is old.
            s.world().set(x, y, z, Block.STONE, 0x0F); a.link.send(new ToServer.Give(Items.of(Block.STONE), 1)); a.link.send(new ToServer.Place(x, y, z, Block.STONE.id(), (byte) 1, true, 0)); run(s, 1, a); a.link.send(new ToServer.Break(x, y, z)); run(s, 1, a); assertEquals(100, eighths(s, a, Block.STONE, x, y, z, 3)); assertEquals(16, eighths(s, a, Block.COBBLESTONE, x, y, z, 3));
        }
    }
    @Test void shapesCostWhatTheyHoldAndSurviveARestart() throws Exception {
        int x, y, z; int stone = Items.of(Block.STONE), bits = Items.pieces(Block.STONE), pick = Items.of(Items.Material.IRON_PICKAXE), chisel = Items.of(Items.Material.CHISEL);
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); x = o[0] + 2; y = o[1]; z = o[2] + 2;
            a.link.send(new ToServer.Give(stone, 2)); a.link.send(new ToServer.Place(x, y, z, Block.STONE.id(), (byte) 1, true, 0x0F)); run(s, 1, a); assertEquals(Map.of(stone, 1, bits, 4), a.bag); assertEquals(0x0F, a.world.shape(x, y, z));
            a.link.send(new ToServer.Place(x, y, z, Block.DIRT.id(), (byte) 1, false, 0)); run(s, 1, a); assertEquals(Block.STONE, a.world.get(x, y, z), "no mixing");
            a.link.send(new ToServer.Place(x, y, z, Block.STONE.id(), (byte) 1, true, 0)); run(s, 1, a); assertEquals(Map.of(stone, 1), a.bag, "two halves cost one block"); assertEquals(0, a.world.shape(x, y, z));
            a.link.send(new ToServer.Give(pick, 1)); a.link.send(new ToServer.Carve(x, y, z, 0, 0x7F, pick, true)); a.link.send(new ToServer.Carve(x, y, z, 0, 0x7F, chisel, true)); run(s, 1, a); assertEquals(0, a.world.shape(x, y, z), "a pickaxe only digs, and there is no chisel");
            a.link.send(new ToServer.Give(chisel, 1)); a.link.send(new ToServer.Carve(x, y, z, 0, 0x7F, chisel, true));
            a.link.send(new ToServer.Carve(x, y, z, 0, 0x3F, chisel, true)); run(s, 1, a); assertEquals(0x7F, a.world.shape(x, y, z), "the second asked about a shape that was gone"); assertEquals(1, a.bag.get(bits), "laid a moment ago, so still stone");
            a.link.send(new ToServer.Place(x + 1, y, z, Block.PLANKS.id(), (byte) 1, false, 0x1234)); run(s, 1, a); assertEquals(Block.AIR, a.world.get(x + 1, y, z), "no such shape");
        }
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); assertEquals(0x7F, a.world.shape(x, y, z)); a.link.send(new ToServer.Break(x, y, z)); run(s, 1, a);
            assertEquals(7, a.drops.values().stream().filter(d -> d.item() == Items.pieces(Block.COBBLESTONE)).mapToInt(ToClient.Drop::count).sum());
        }
    }

    @Test void tourTakesThePlayerThereAndPlantsNeedTheirGround() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); World w = s.world();
            int x = a.x() + 2, y = a.y() + 1, z = a.z(); w.set(x, y, z, Block.DIRT); w.set(x, y + 1, z, Block.AIR); w.set(x, y + 2, z, Block.AIR);
            a.link.send(new ToServer.Place(x, y + 1, z, Block.ROSE.id())); a.link.send(new ToServer.Place(x, y + 2, z, Block.ROSE.id())); run(s, 1, a);
            assertEquals(Block.ROSE, a.world.get(x, y + 1, z)); assertEquals(Block.AIR, a.world.get(x, y + 2, z), "a rose cannot stand on a rose");
            a.link.send(new ToServer.Break(x, y, z)); run(s, 1, a);
            assertEquals(Block.AIR, a.world.get(x, y + 1, z));
            a.link.send(new ToServer.Visit("no such place")); run(s, 1, a); assertNull(a.moved);
            a.link.send(new ToServer.Visit("OIL_GEYSER")); run(s, 60, a);
            assertEquals("OIL_GEYSER", a.moved.place()); assertNotNull(a.world.chunkAt((int) a.moved.x(), (int) a.moved.z()));
        }
    }

    @Test void machinesRunAreSharedAndSurviveARestart() throws Exception {
        int x, y, z;
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); x = a.x() + 1; y = a.y() + 3; z = a.z();
            for (int i = 0; i < 3; i++) s.world().set(x + i, y, z, Block.AIR);
            a.link.send(new ToServer.Place(x, y, z, Block.MOTOR.id(), (byte) 0)); a.link.send(new ToServer.Place(x + 1, y, z, Block.SHAFT.id(), (byte) 0)); run(s, 1, a);
            assertEquals(32f, a.speeds.get(Gears.key(x + 1, y, z)));
            a.link.send(new ToServer.Use(x, y, z, 0, false)); run(s, 1, a); assertEquals(64f, a.speeds.get(Gears.key(x + 1, y, z)));
        }
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); assertEquals(64f, a.speeds.get(Gears.key(x + 1, y, z)));
            a.link.send(new ToServer.Break(x, y, z)); run(s, 1, a); assertEquals(0f, a.speeds.get(Gears.key(x + 1, y, z)));
        }
    }

    private static final int INGOT = Items.of(Items.Material.IRON_INGOT), PLATE = Items.of(Items.Material.IRON_PLATE), CRUSHED = Items.of(Items.Material.CRUSHED_IRON);
    /** An empty stone room high in the air, with the player in a corner; returns its floor position. */
    private static int[] room(GameServer s, Fake a) throws Exception {
        int x = a.x() & ~15, z = a.z() & ~15, y = 100;
        for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) for (int k = -4; k < 12; k++) s.world().set(x + i, y + k, z + j, k < 0 ? Block.STONE : Block.AIR);
        a.link.send(new ToServer.Move(x + 4.5, y, z + 4.5, 0, 0)); run(s, 1, a);
        return new int[]{x, y, z};
    }
    private static void put(Fake a, int x, int y, int z, Block b, int axis) { a.link.send(new ToServer.Place(x, y, z, b.id(), (byte) axis)); }
    private static int lying(Fake a, int item) { return a.drops.values().stream().filter(d -> d.item() == item).mapToInt(ToClient.Drop::count).sum(); }

    @Test void diggingFillsTheBagAndTheBagEmptiesAndIsSaved() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); int x = o[0] + 5, y = o[1], z = o[2] + 4;
            a.link.send(new ToServer.Break(x, y - 1, z)); a.link.send(new ToServer.Break(x, y - 1, z + 1)); run(s, 1, a); assertEquals(2, lying(a, Items.of(Block.COBBLESTONE)));
            a.link.send(new ToServer.Move(x + .5, y - 1, z + 1, 0, 0)); run(s, 40, a);
            assertEquals(Map.of(Items.of(Block.COBBLESTONE), 2), a.bag); assertEquals(0, a.drops.size());
            a.link.send(new ToServer.Place(x + 2, y, z, Block.COBBLESTONE.id(), (byte) 1, true)); run(s, 1, a); assertEquals(1, a.bag.get(Items.of(Block.COBBLESTONE)));
            a.link.send(new ToServer.Place(x + 2, y + 1, z, Block.PLANKS.id(), (byte) 1, true)); run(s, 1, a); assertEquals(Block.AIR, s.world().get(x + 2, y + 1, z), "cannot place what is not in the bag");
            a.link.send(new ToServer.Throw(Items.of(Block.COBBLESTONE), 5, true)); run(s, 5, a); assertEquals(1, lying(a, Items.of(Block.COBBLESTONE))); assertTrue(a.bag.isEmpty());
            a.link.send(new ToServer.Move(x + .5, y - 1, z + 3, 0, 0)); a.link.send(new ToServer.Throw(9999, 1, false)); run(s, 1, a);
            a.link.send(new ToServer.Throw(INGOT, 3, false)); run(s, 100, a);
        }
        try (GameServer s = new GameServer(dir, 42)) { Fake a = new Fake(s, "a"); ready(s, a); run(s, 60, a); assertEquals(3, a.bag.getOrDefault(INGOT, 0) + lying(a, INGOT)); }
    }

    @Test void pressStampsOneIngotPerCycle() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); int x = o[0] + 4, y = o[1], z = o[2] + 1;
            put(a, x, y + 1, z, Block.PRESS, 0); a.link.send(new ToServer.Throw(INGOT, 2, false)); run(s, 1, a);
            Drop d = drop(s, INGOT); d.body.x = x + .5; d.body.y = y; d.body.z = z + .5; d.body.vx = d.body.vy = d.body.vz = 0;
            run(s, 80, a); assertEquals(0, a.cycles, "no power, no work"); assertEquals(2, lying(a, INGOT));
            put(a, x + 1, y + 1, z, Block.MOTOR, 0); run(s, 45, a); assertEquals(1, lying(a, PLATE)); assertEquals(1, lying(a, INGOT));
            run(s, 100, a); assertEquals(2, lying(a, PLATE)); assertEquals(0, lying(a, INGOT)); assertEquals(2, a.cycles);
        }
    }
    private static Drop drop(GameServer s, int item) { return s.drops().stream().filter(d -> d.item == item).findFirst().orElseThrow(); }

    @Test void crushingWheelsGrindOnlyWhenTurningInwards() throws Exception {
        for (int way : new int[]{1, -1}) try (GameServer s = new GameServer(dir.resolve("w" + way), 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); int x = o[0] + 3, y = o[1] + 1, z = o[2] + 2; int ore = Items.of(Block.IRON_ORE);
            put(a, x, y, z, Block.CRUSHING_WHEEL, 2); put(a, x + 2, y, z, Block.CRUSHING_WHEEL, 2); put(a, x, y, z + 1, Block.MOTOR, 2); put(a, x + 2, y, z + 1, Block.MOTOR, 2); run(s, 1, a);
            // 32 after placing; five clicks on give -64 (32, 64, 128, 0 are the steps before the reverse ones)
            int back = way == 1 ? x : x + 2; while (a.speeds.get(Gears.key(back, y, z)) != -32) { a.link.send(new ToServer.Use(back, y, z + 1, 0, false)); run(s, 1, a); }
            a.link.send(new ToServer.Throw(ore, 1, false)); run(s, 1, a); Drop d = drop(s, ore); d.body.x = x + 1.5; d.body.y = y + 1.5; d.body.z = z + .5; d.body.vx = d.body.vy = d.body.vz = 0; d.wait = 9999;
            run(s, 70, a);
            assertEquals(way == 1, lying(a, CRUSHED) > 0); assertEquals(way == 1 ? 0 : 1, lying(a, ore));
        }
    }

    @Test void crafterGridMakesTheShapeItIsBuiltIn() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); int x = o[0] + 3, y = o[1], z = o[2] + 2; int log = Items.of(Block.PLANKS), shaft = Items.of(Block.SHAFT);
            for (int i = 0; i < 3; i++) for (int k = 0; k < 3; k++) put(a, x + i, y + k, z, Block.CRAFTER, 2);
            put(a, x + 3, y, z, Block.COG, 2); put(a, x + 3, y, z + 1, Block.MOTOR, 2); run(s, 1, a); assertEquals(32, Math.abs(a.speeds.get(Gears.key(x, y, z))));
            for (int i = 0; i < 9; i++) { if (i == 8) { run(s, 80, a); assertEquals(0, a.cycles, "one slot is still empty"); } a.link.send(new ToServer.Use(x + i % 3, y + i / 3, z, i == 4 ? shaft : log, false)); }
            run(s, 90, a);
            assertEquals(1, lying(a, Items.of(Block.WATER_WHEEL)) + a.bag.getOrDefault(Items.of(Block.WATER_WHEEL), 0)); assertEquals(9, a.cycles);
            a.link.send(new ToServer.Use(x, y, z, log, false)); run(s, 1, a); a.link.send(new ToServer.Break(x, y, z)); run(s, 2, a);
            assertEquals(1, lying(a, log), "a broken crafter gives its item back"); assertEquals(1, lying(a, Items.of(Block.CRAFTER)));
        }
    }

    @Test void handCraftingFillingCraftersAndCommands() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); int log = Items.of(Block.LOG), plank = Items.of(Block.PLANKS), shaft = Items.of(Block.SHAFT);
            java.util.function.IntUnaryOperator make = item -> { for (int i = 0; i < Items.recipes().size(); i++) { var r = Items.recipes().get(i); if (r.method() == Items.Method.CRAFT && r.out().item() == item) return i; } return -1; };
            a.link.send(new ToServer.Say("/give log 3")); a.link.send(new ToServer.Craft(make.applyAsInt(plank), 2, false)); run(s, 1, a); assertEquals(Map.of(log, 1, plank, 8), a.bag);
            a.link.send(new ToServer.Craft(make.applyAsInt(Items.of(Block.WATER_WHEEL)), 1, false)); run(s, 1, a); assertEquals(8, a.bag.get(plank), "no shaft yet"); assertTrue(a.notes.getLast().contains("Not everything"));
            a.link.send(new ToServer.Say("/give shaft")); for (int i = 0; i < 9; i++) put(a, o[0] + 3 + i % 3, o[1] + i / 3, o[2] + 2, Block.CRAFTER, 2);
            a.link.send(new ToServer.Craft(make.applyAsInt(Items.of(Block.WATER_WHEEL)), 1, true)); run(s, 1, a); assertEquals(Map.of(log, 1), a.bag);
            put(a, o[0] + 6, o[1], o[2] + 2, Block.COG, 2); put(a, o[0] + 6, o[1], o[2] + 3, Block.MOTOR, 2); run(s, 80, a); assertEquals(9, a.cycles);
            a.link.send(new ToServer.Say("/give iron_ingot 40")); a.link.send(new ToServer.Craft(9999, 1, false)); a.link.send(new ToServer.Say("/tp 1 two 3")); run(s, 1, a); assertTrue(a.notes.getLast().contains("/tp X Y Z"));
            a.link.send(new ToServer.Say("/tp 10 90 -20")); run(s, 1, a); assertEquals(90, a.moved.y()); a.link.send(new ToServer.Say("hello")); run(s, 1, a); assertEquals("a: hello", a.notes.getLast());
        }
    }

    @Test void waterRunsDrainsAndCarriesThings() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); World w = s.world(); int x = o[0] + 1, y = o[1], z = o[2] + 4;
            // A gutter one block wide, so that everything goes one way.
            for (int i = 0; i < 12; i++) { w.set(x + i, y, z - 1, Block.STONE); w.set(x + i, y, z + 1, Block.STONE); } w.set(x - 1, y, z, Block.STONE);
            a.link.send(new ToServer.Move(x + 2.5, y + 2, z + .5, 0, 0)); put(a, x, y, z, Block.WATER, 1); run(s, 60, a);
            assertEquals(Block.WATER_7, w.get(x + 1, y, z)); assertEquals(Block.WATER_1, w.get(x + 7, y, z)); assertEquals(Block.AIR, w.get(x + 8, y, z));
            a.link.send(new ToServer.Throw(PLATE, 1, false)); run(s, 1, a); Drop d = drop(s, PLATE); d.wait = 9999; d.body.x = x + 1.5; d.body.y = y + .3; d.body.z = z + .5; d.body.vx = d.body.vz = 0; run(s, 100, a);
            assertTrue(d.body.x > x + 6, "carried only to " + (d.body.x - x));
            put(a, x, y, z, Block.STONE, 1); run(s, 80, a); for (int i = 1; i < 9; i++) assertEquals(Block.AIR, w.get(x + i, y, z), "left over at " + i);
        }
    }

    /** Chest, funnel out, belt under a press, funnel in, second chest. */
    @Test void aLineRunsByItselfFromChestToChest() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); int x = o[0] + 1, y = o[1], z = o[2] + 2;
            put(a, x, y + 1, z, Block.CHEST, 1); put(a, x + 1, y + 1, z, Block.FUNNEL_OUT, 1); for (int i = 2; i < 6; i++) put(a, x + i, y, z, Block.BELT, 2); put(a, x + 6, y + 1, z, Block.FUNNEL_IN, 1); put(a, x + 7, y + 1, z, Block.CHEST, 1);
            put(a, x + 4, y + 2, z, Block.PRESS, 2); put(a, x + 4, y + 2, z + 1, Block.MOTOR, 2); put(a, x + 3, y, z + 1, Block.MOTOR, 2); run(s, 1, a);
            while (a.speeds.get(Gears.key(x + 3, y, z)) != -64) { a.link.send(new ToServer.Use(x + 3, y, z + 1, 0, false)); run(s, 1, a); }
            a.link.send(new ToServer.Give(INGOT, 6)); a.link.send(new ToServer.Give(Items.of(Block.SAND), 2)); a.link.send(new ToServer.Use(x + 1, y + 1, z, INGOT, false)); a.link.send(new ToServer.Move(x + 2.5, y + 4, z + 2.5, 0, 0));
            a.link.send(new ToServer.Stow(x, y + 1, z, INGOT, 99, true)); a.link.send(new ToServer.Stow(x, y + 1, z, Items.of(Block.SAND), 99, true)); run(s, 500, a); assertTrue(a.bag.isEmpty(), "" + a.bag);
            a.link.send(new ToServer.Move(x + 5.5, y + 4, z + 2.5, 0, 0)); a.link.send(new ToServer.Use(x + 7, y + 1, z, 0, false)); run(s, 1, a); assertEquals(Map.of(PLATE, 6), a.chest);
            a.link.send(new ToServer.Stow(x + 7, y + 1, z, PLATE, 2, false)); run(s, 1, a); assertEquals(Map.of(PLATE, 2), a.bag); assertEquals(Map.of(PLATE, 4), a.chest);
        }
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int x = (a.x() & ~15) + 1, y = 100, z = (a.z() & ~15) + 2; a.link.send(new ToServer.Move(x + 5.5, y + 4, z + 2.5, 0, 0));
            a.link.send(new ToServer.Use(x + 7, y + 1, z, 0, false)); run(s, 1, a); assertEquals(Map.of(PLATE, 4), a.chest);
            a.link.send(new ToServer.Break(x + 7, y + 1, z)); run(s, 1, a); assertEquals(4, lying(a, PLATE));
        }
    }

    @Test void whatIsThatNamesTheStructure() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); a.link.send(new ToServer.Say("/what")); run(s, 1, a); assertTrue(a.notes.getLast().startsWith("No structure here. The nearest is a"), a.notes.getLast());
            a.link.send(new ToServer.Visit("SEA_PAGODA")); run(s, 80, a); a.link.send(new ToServer.Say("/wits")); run(s, 1, a); assertEquals("That is a sea pagoda", a.notes.getLast());
        }
    }

    @Test void lavaUnderABlockSmeltsAndLavaItselfBurns() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int[] o = room(s, a); int x = o[0] + 9, y = o[1], z = o[2] + 9; s.world().set(x, y - 2, z, Block.LAVA); s.world().set(x + 3, y - 1, z, Block.LAVA);
            for (int i = 0; i < 2; i++) { a.link.send(new ToServer.Throw(i == 0 ? CRUSHED : PLATE, 1, false)); run(s, 1, a); Drop d = drop(s, i == 0 ? CRUSHED : PLATE); d.body.x = x + i * 3 + .5; d.body.y = y + .2; d.body.z = z + .5; d.body.vx = d.body.vy = d.body.vz = 0; }
            run(s, 130, a); assertEquals(1, lying(a, INGOT)); assertEquals(0, lying(a, CRUSHED)); assertEquals(0, lying(a, PLATE));
        }
    }

    @Test void worldFromAnOlderVersionIsKeptAsideNotLost() throws Exception {
        Path world = dir.resolve("w"); java.nio.file.Files.createDirectories(world.resolve("chunks"));
        java.nio.file.Files.writeString(world.resolve("level.properties"), "seed=5\n"); java.nio.file.Files.writeString(world.resolve("chunks/0.0.bin"), "old");
        try (GameServer s = new GameServer(world, 42)) { Fake a = new Fake(s, "a"); ready(s, a); }
        assertEquals("old", java.nio.file.Files.readString(dir.resolve("w-old1/chunks/0.0.bin")));
        try (GameServer s = new GameServer(world, 9)) { Fake a = new Fake(s, "a"); ready(s, a); }
        assertFalse(java.nio.file.Files.exists(dir.resolve("w-old2")), "a current world must be left alone");
    }
    @Test void aFieldIsTilledSownGrownAndReaped() throws Exception {
        int hoe = Items.of(Items.Material.WOODEN_HOE), seeds = Items.of(Items.Material.WHEAT_SEEDS), wheat = Items.of(Items.Material.WHEAT), x, y, z;
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); x = a.x() + 2; y = a.y() + 3; z = a.z(); int top = y;
            for (int i = 0; i < 3; i++) { s.world().set(x + i, y, z, Block.DIRT); s.world().set(x + i, y + 1, z, Block.AIR); }
            a.link.send(new ToServer.Use(x, y, z, hoe, true)); run(s, 1, a); assertEquals(Block.DIRT, s.world().get(x, y, z), "no hoe in the bag");
            a.link.send(new ToServer.Give(hoe, 1)); a.link.send(new ToServer.Give(seeds, 2)); for (int i = 0; i < 2; i++) a.link.send(new ToServer.Use(x + i, y, z, hoe, true)); run(s, 1, a);
            assertTrue(a.world.get(x, y, z).farmland()); a.link.send(new ToServer.Use(x, y, z, seeds, true)); a.link.send(new ToServer.Use(x + 2, y, z, seeds, true)); run(s, 1, a);
            assertEquals(Block.WHEAT_CROP, a.world.get(x, y + 1, z)); assertEquals(Farming.STEPS, a.world.stage(x, y + 1, z)); assertEquals(0, a.world.shape(x, y + 1, z)); assertEquals(1, a.bag.get(seeds), "only one was sown: the other cell is plain dirt");
            a.link.send(new ToServer.Use(x, y + 1, z, hoe, true)); run(s, 1, a); assertEquals(Farming.STEPS, a.world.stage(x, y + 1, z), "not ripe yet");
        }
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); assertEquals(Farming.STEPS, a.world.stage(x, y + 1, z), "kept in the save");
            s.world().set(x, y - 1, z, Block.WATER); int n = 0; while (a.world.stage(x, y + 1, z) > 0 && n++ < 120_000) run(s, 1, a);
            assertEquals(0, a.world.stage(x, y + 1, z), "ripe after a while"); assertEquals(Block.WET_FARMLAND, a.world.get(x, y, z)); assertTrue(n > 400, "not at once: " + n);
            int before = s.drops().stream().filter(d -> d.item == wheat).mapToInt(d -> d.count).sum() + a.bag.getOrDefault(wheat, 0);
            a.link.send(new ToServer.Use(x, y + 1, z, hoe, true)); run(s, 1, a); assertEquals(Farming.STEPS, a.world.stage(x, y + 1, z), "sown again");
            assertEquals(before + 2, s.drops().stream().filter(d -> d.item == wheat).mapToInt(d -> d.count).sum() + a.bag.getOrDefault(wheat, 0));
            a.link.send(new ToServer.Break(x, y, z)); run(s, 1, a); assertEquals(Block.AIR, a.world.get(x, y + 1, z), "goes with its soil");
        }
    }
    @Test void aHoeMakesNoSoilAndBuildingOverACropLosesNothing() throws Exception {
        int hoe = Items.of(Items.Material.WOODEN_HOE), seeds = Items.of(Items.Material.BARLEY_SEEDS);
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int x = a.x() + 2, y = a.y() + 3, z = a.z(); World w = s.world();
            w.set(x, y, z, Block.DIRT, 0x0F); a.link.send(new ToServer.Use(x, y, z, hoe, false)); run(s, 1, a); assertEquals(Block.DIRT, w.get(x, y, z), "half a block is no field");
            w.set(x, y, z, Block.DIRT); a.link.send(new ToServer.Use(x, y, z, hoe, false)); a.link.send(new ToServer.Use(x, y, z, seeds, false)); run(s, 1, a); assertEquals(Block.BARLEY_CROP, w.get(x, y + 1, z));
            a.link.send(new ToServer.Place(x, y + 1, z, Block.PLANKS.id())); run(s, 1, a); assertEquals(Block.PLANKS, w.get(x, y + 1, z));
            assertEquals(1, s.drops().stream().filter(d -> d.item == seeds).mapToInt(d -> d.count).sum() + a.bag.getOrDefault(seeds, 0), "the seed comes back");
        }
    }
    @Test void beansClimbTheTrellisAndBearAgain() throws Exception {
        int beans = Items.of(Items.Material.BEANS), hoe = Items.of(Items.Material.WOODEN_HOE); Farming.Plant p = Farming.Plant.BEANS;
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int x = a.x() + 2, y = a.y() + 1, z = a.z(); World w = s.world(); for (int i = 0; i < 6; i++) w.set(x, y + i, z, Block.AIR);
            w.set(x, y, z, Block.DIRT); w.set(x, y - 1, z, Block.WATER); a.link.send(new ToServer.Use(x, y, z, hoe, false)); run(s, 1, a);
            a.link.send(new ToServer.Give(beans, 2)); for (int i = 1; i <= 4; i++) a.link.send(new ToServer.Place(x, y + i, z, Block.TRELLIS.id(), (byte) 2)); run(s, 1, a);
            for (int i = 1; i <= 3; i++) assertEquals(Block.TRELLIS, a.world.get(x, y + i, z)); assertEquals(Block.AIR, a.world.get(x, y + 4, z), "three high at most"); assertEquals(Farming.ALONG_Z, a.world.note(x, y + 2, z)); assertEquals(0, a.world.shape(x, y + 2, z));
            for (int i = 0; i < 2; i++) a.link.send(new ToServer.Use(x, y + 2, z, beans, true)); run(s, 1, a); assertEquals(Farming.ALONG_Z | p.note(3), a.world.note(x, y + 1, z), "planted at the foot"); assertEquals(1, a.bag.get(beans), "only once");
            int n = 0; while ((Farming.plant(a.world.note(x, y + 3, z)) != p || a.world.stage(x, y + 3, z) > 0 || a.world.stage(x, y + 1, z) > 0) && n++ < 200_000) run(s, 1, a);
            for (int i = 1; i <= 3; i++) { assertEquals(p, Farming.plant(a.world.note(x, y + i, z))); assertNotEquals(0, a.world.note(x, y + i, z) & Farming.ALONG_Z); } assertEquals(0, a.world.stage(x, y + 1, z));
            int had = beans(s, a, beans); a.link.send(new ToServer.Use(x, y + 1, z, 0, true)); a.link.send(new ToServer.Use(x, y + 1, z, 0, true)); run(s, 1, a); assertEquals(had + p.gives, beans(s, a, beans), "picked once"); assertEquals(p.again, a.world.stage(x, y + 1, z)); assertEquals(Block.TRELLIS, a.world.get(x, y + 1, z));
            had = beans(s, a, beans); a.link.send(new ToServer.Break(x, y + 1, z)); run(s, 1, a); for (int i = 1; i <= 3; i++) assertEquals(Block.AIR, a.world.get(x, y + i, z), "falls with its foot"); assertTrue(beans(s, a, beans) >= had + 1 + p.gives);
            assertEquals(3, beans(s, a, Items.of(Block.TRELLIS)), "every frame comes back");
        }
    }
    private static int beans(GameServer s, Fake a, int item) { return s.drops().stream().filter(d -> d.item == item).mapToInt(d -> d.count).sum() + a.bag.getOrDefault(item, 0); }
    @Test void aCabbageIsItsOwnSeed() throws Exception {
        int c = Items.of(Items.Material.CABBAGE), hoe = Items.of(Items.Material.WOODEN_HOE); Farming.Plant p = Farming.Plant.CABBAGE; int x, y, z;
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); x = a.x() + 2; y = a.y() + 3; z = a.z(); s.world().set(x, y, z, Block.DIRT); a.link.send(new ToServer.Give(c, 1));
            a.link.send(new ToServer.Use(x, y, z, hoe, false)); a.link.send(new ToServer.Use(x, y, z, Items.of(Items.Material.BEANS), false)); run(s, 1, a); assertEquals(Block.AIR, a.world.get(x, y + 1, z), "beans want a trellis");
            a.link.send(new ToServer.Use(x, y, z, c, true)); run(s, 1, a); assertEquals(p.note(3), a.world.note(x, y + 1, z)); assertFalse(a.bag.containsKey(c)); a.link.send(new ToServer.Break(x, y + 1, z)); run(s, 1, a); assertEquals(1, beans(s, a, c), "nothing lost");
            a.link.send(new ToServer.Use(x, y, z, c, false)); run(s, 1, a);
        }
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); assertEquals(p.note(3), a.world.note(x, y + 1, z), "kept in the save"); s.world().set(x, y + 1, z, Block.CROP, p.note(0)); int had = beans(s, a, c);
            a.link.send(new ToServer.Use(x, y + 1, z, hoe, false)); run(s, 1, a); assertEquals(p.note(3), a.world.note(x, y + 1, z)); assertEquals(had + p.gives, beans(s, a, c));
        }
    }
    @Test void diggingTheSoilAwayGivesThePlantedBeanBack() throws Exception {
        int beans = Items.of(Items.Material.BEANS); Farming.Plant p = Farming.Plant.BEANS;
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); int x = a.x() + 2, y = a.y() + 1, z = a.z(); World w = s.world();
            w.set(x, y, z, Block.FARMLAND); for (int i = 1; i <= 3; i++) w.set(x, y + i, z, Block.TRELLIS, p.note(2)); a.link.send(new ToServer.Break(x, y, z)); run(s, 1, a);
            for (int i = 1; i <= 3; i++) assertEquals(Block.AIR, w.get(x, y + i, z)); assertEquals(1, beans(s, a, beans), "one was planted, the rest climbed"); assertEquals(3, beans(s, a, Items.of(Block.TRELLIS)));
        }
    }
    @Test void litTntIsNotLostWhenTheGameIsClosed() throws Exception {
        int tnt = Items.of(Block.TNT); int[] p;
        try (GameServer s = new GameServer(dir, 42)) {
            Fake a = new Fake(s, "a"); ready(s, a); p = new int[]{a.x() + 3, a.y() + 1, a.z()}; for (int i = 0; i < 4; i++) s.world().set(p[0], p[1] + i, p[2], Block.AIR);
            a.link.send(new ToServer.Place(p[0], p[1], p[2], Block.TNT.id())); a.link.send(new ToServer.Ignite(p[0], p[1], p[2])); run(s, 5, a); assertEquals(Block.AIR, s.world().get(p[0], p[1], p[2]));
        }
        try (GameServer s = new GameServer(dir, 42)) { assertEquals(1, s.drops().stream().filter(d -> d.item == tnt).mapToInt(d -> d.count).sum()); }
    }
    @Test void thePastOfAPlaceIsKeptAndADamagedFileIsNoHarm() throws Exception {
        List<String> told = null; java.nio.file.Path f = dir.resolve("history.bin");
        for (int round = 0; round < 3; round++) {
            try (GameServer s = new GameServer(dir, 42)) {
                Fake a = new Fake(s, "a"); ready(s, a); a.notes.clear(); a.link.send(new ToServer.Say("/past")); run(s, 1, a); assertFalse(a.notes.isEmpty()); assertFalse(a.notes.get(0).startsWith("Unknown"));
                if (told != null) assertEquals(told, a.notes, "round " + round); told = List.copyOf(a.notes);
            }
            assertTrue(java.nio.file.Files.exists(f)); if (round == 1) java.nio.file.Files.write(f, new byte[]{9, 9, 9});
        }
        assertTrue(java.nio.file.Files.exists(dir.resolve("history.unreadable")));
    }
}
