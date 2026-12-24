package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class RaftsTest {
    private static final int RAFT = Items.of(Items.Material.RAFT);
    @TempDir Path dir;

    private static void step(GameServer s, int ticks, GameServerTest.Fake... fakes) throws Exception { for (int i = 0; i < ticks; i++) { s.tick(); for (var f : fakes) f.read(); } }
    /** Players beside each other at a pond of their own, high in the air. */
    private static int[] pond(GameServer s, GameServerTest.Fake... fakes) throws Exception {
        for (int i = 0; i < 400; i++) { step(s, 1, fakes); if (Arrays.stream(fakes).allMatch(f -> f.world.chunks.size() == 49)) break; } int x = fakes[0].x(), z = fakes[0].z();
        for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) for (int y = 98; y <= 100; y++) s.world().set(x + dx, y, z + dz, y == 98 || Math.abs(dx) == 9 || Math.abs(dz) == 9 ? Block.STONE : Block.WATER);
        for (var f : fakes) at(f, x + .5, z + .5); step(s, 2, fakes); return new int[] { x, z };
    }
    private static void at(GameServerTest.Fake f, double x, double z) { f.link.send(new ToServer.Move(x, 100.2, z, 0, 0)); }
    private static int rafts(GameServer s, GameServerTest.Fake... fakes) { int n = s.rafts().all().size(); for (var f : fakes) n += f.bag.getOrDefault(RAFT, 0); for (Drop d : s.drops()) if (d.item == RAFT) n += d.count; return n; }

    @Test void placeRideAndPickUp() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); var b = new GameServerTest.Fake(s, "b"); int[] p = pond(s, a, b); a.link.send(new ToServer.Launch(p[0] + 2, 100, p[1], 0, true)); step(s, 3, a, b); assertTrue(b.rafts.isEmpty(), "nothing from an empty bag");
            a.link.send(new ToServer.Give(RAFT, 1)); a.link.send(new ToServer.Launch(p[0] + 2, 100, p[1], 90, true)); step(s, 3, a, b); assertEquals(1, b.rafts.size()); assertEquals(a.rafts, b.rafts); assertFalse(a.bag.containsKey(RAFT)); int id = b.rafts.keySet().iterator().next(); assertEquals(100.725, b.rafts.get(id).y(), .02);
            a.link.send(new ToServer.Board(id)); b.link.send(new ToServer.Board(id)); step(s, 2, a, b); assertEquals(a.me.playerId(), b.rafts.get(id).rider()); assertTrue(b.notes.contains("Somebody is on it.")); b.link.send(new ToServer.TakeRaft(id)); step(s, 2, a, b); assertEquals(1, b.rafts.size(), "not from under the rider");
            for (int i = 0; i < 40; i++) { a.link.send(new ToServer.Move(p[0] + 2.5, 100.725 + Raft.DECK, p[1] + .5 - i * .1, 0, 0)); step(s, 1, a, b); } step(s, 2, a, b); assertEquals(p[1] - 3.4, b.rafts.get(id).z(), .01); assertEquals(0, Math.IEEEremainder(b.rafts.get(id).yaw(), 360), 25);
            a.link.send(new ToServer.Leave()); step(s, 30, a, b); assertEquals(0, b.rafts.get(id).rider()); assertTrue(b.rafts.get(id).z() < p[1] - 4, "it drifts on"); a.link.send(new ToServer.TakeRaft(id)); b.link.send(new ToServer.TakeRaft(id)); at(b, p[0] + 2.5, p[1] - 5); step(s, 3, a, b); assertTrue(a.rafts.isEmpty() && b.rafts.isEmpty()); assertEquals(1, rafts(s, a, b));
        }
    }
    /** Two players do anything at any time, with blasts, saving and starting again in between: the number of rafts never changes. */
    @Test void neverMoreAndNeverFewer() throws Exception {
        Random r = new Random(12); int all = 6, launched = 0, both = 0; int[] p = null;
        for (int round = 0; round < 4; round++) try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); var b = new GameServerTest.Fake(s, "b"); if (p == null) { p = pond(s, a, b); a.link.send(new ToServer.Give(RAFT, 4)); b.link.send(new ToServer.Give(RAFT, 2)); step(s, 2, a, b); } else { pond(s, a, b); }
            assertEquals(all, rafts(s, a, b), "after start " + round);
            for (int i = 0; i < 700; i++) {
                for (var f : List.of(a, b)) { List<Integer> ids = new ArrayList<>(f.rafts.keySet()); int id = ids.isEmpty() ? 1 : ids.get(r.nextInt(ids.size()));
                    switch (r.nextInt(9)) { case 0, 1 -> f.link.send(new ToServer.Launch(p[0] + r.nextInt(9) - 4, 100, p[1] + r.nextInt(9) - 4, r.nextInt(360), true)); case 2 -> f.link.send(new ToServer.TakeRaft(id)); case 3 -> f.link.send(new ToServer.Board(id)); case 4 -> f.link.send(new ToServer.Leave());
                        case 5 -> f.link.send(new ToServer.Throw(RAFT, 1, true)); case 6 -> { if (r.nextInt(8) == 0) { f.link.send(new ToServer.Place(p[0] + 1, 101, p[1] + 1, Block.TNT.id())); f.link.send(new ToServer.Ignite(p[0] + 1, 101, p[1] + 1)); } } default -> at(f, p[0] + r.nextDouble() * 8 - 4, p[1] + r.nextDouble() * 8 - 4); } }
                if (r.nextInt(3) == 0) { int id = a.rafts.isEmpty() ? 1 : a.rafts.keySet().iterator().next(); int out = s.rafts().all().size(); a.link.send(new ToServer.TakeRaft(id)); b.link.send(new ToServer.TakeRaft(id)); step(s, 1, a, b); if (s.rafts().all().size() < out) both++; }
                step(s, 1, a, b); launched = Math.max(launched, s.rafts().all().size()); assertEquals(all, rafts(s, a, b), "round " + round + " step " + i); assertEquals(a.rafts.keySet(), b.rafts.keySet()); if (r.nextInt(200) == 0) s.save();
            }
        }
        assertTrue(launched >= 3 && both > 10, launched + " " + both);
    }
    private static void copy(Path from, Path to) throws IOException { try (var all = Files.walk(from)) { for (Path f : all.toList()) { Path t = to.resolve(from.relativize(f).toString()); if (Files.isDirectory(f)) Files.createDirectories(t); else Files.copy(f, t, StandardCopyOption.REPLACE_EXISTING); } } }
    private static int count(Path world) throws Exception { try (GameServer s = new GameServer(world, 1)) { var a = new GameServerTest.Fake(s, "a"); step(s, 30, a); return rafts(s, a) * 10 + s.rafts().all().size(); } }
    /** The game dies at every point of saving, just after a raft went from the bag onto the water and just after it came back. */
    @Test void aCrashWhileSavingNeverDoublesARaft() throws Exception {
        Path bag = dir.resolve("bag"), sea = dir.resolve("sea"), live = dir.resolve("live");
        try (GameServer s = new GameServer(live, 42)) { var a = new GameServerTest.Fake(s, "a"); int[] p = pond(s, a); a.link.send(new ToServer.Give(RAFT, 1)); step(s, 2, a); s.save(); copy(live, bag); a.link.send(new ToServer.Launch(p[0] + 2, 100, p[1], 0, true)); step(s, 2, a); s.save(); copy(live, sea); }
        assertEquals(List.of(10, 11), List.of(count(copyOf(bag)), count(copyOf(sea))));
        for (Path[] way : new Path[][] { { bag, sea }, { sea, bag } }) {
            List<Path> files; try (var all = Files.walk(way[1])) { files = all.filter(Files::isRegularFile).map(way[1]::relativize).toList(); } int before = way[0] == bag ? 10 : 11, after = 21 - before;
            for (int done = -1; done <= files.size(); done++) {
                Path w = copyOf(way[0]); for (int i = 0; i < files.size(); i++) { Path f = files.get(i); Files.createDirectories(w.resolve(f).getParent()); Files.copy(way[1].resolve(f), i < done ? w.resolve(f) : w.resolve(f + ".new"), StandardCopyOption.REPLACE_EXISTING); if (done < 0 && i > files.size() / 2) break; }
                if (done >= 0) Files.writeString(w.resolve("saving.txt"), String.join("\n", files.stream().map(f -> f.toString().replace('\\', '/')).toList())); assertEquals(done < 0 ? before : after, count(w), "after " + done + " of " + files.size()); assertFalse(Files.exists(w.resolve("saving.txt")));
            }
        }
    }
    /** One save fails, while writing or while putting the files in place; the game goes on, saves again, and nothing that was laid out of the bag is lost. */
    @Test void aSaveThatFailsLosesNothing() throws Exception {
        for (String broken : List.of("machines.bin.new", "furnaces.bin", "saving.txt.tmp")) {
            Path live = dir.resolve("live-" + broken); int[] p; int stone = Items.of(Block.STONE), bag;
            try (GameServer s = new GameServer(live, 42)) {
                var a = new GameServerTest.Fake(s, "a"); p = pond(s, a); a.link.send(new ToServer.Give(stone, 5)); step(s, 2, a); s.save(); bag = a.bag.get(stone);
                a.link.send(new ToServer.Place(p[0], 101, p[1] + 3, Block.STONE.id(), (byte) 0, true, 0)); step(s, 2, a); assertEquals(bag - 1, a.bag.get(stone));
                Path in = live.resolve(broken); byte[] was = Files.exists(in) ? Files.readAllBytes(in) : null; Files.deleteIfExists(in); Files.createDirectories(in.resolve("full")); assertThrows(IOException.class, s::save, broken);
                step(s, 3, a); assertThrows(IOException.class, s::save); Files.delete(in.resolve("full")); Files.delete(in); if (was != null) Files.write(in, was);
            } // closing saves again
            try (GameServer s = new GameServer(live, 1)) { var a = new GameServerTest.Fake(s, "a"); step(s, 60, a); assertEquals(bag - 1, a.bag.get(stone), broken); assertEquals(Block.STONE, a.world.get(p[0], 101, p[1] + 3), broken); assertFalse(Files.exists(live.resolve("saving.txt"))); }
        }
    }
    @Test void anUnfinishedListIsFinishedBeforeTheNextOne() throws Exception {
        Storage s = new Storage(dir); s.save("a", new byte[] { 1 }); s.save("b", new byte[] { 1 }); Files.delete(dir.resolve("b")); Files.createDirectories(dir.resolve("b/full"));
        assertThrows(IOException.class, () -> s.together(() -> { s.save("b", new byte[] { 2 }); s.save("a", new byte[] { 2 }); })); assertArrayEquals(new byte[] { 1 }, s.load("a")); Files.delete(dir.resolve("b/full")); Files.delete(dir.resolve("b"));
        s.together(() -> s.save("c", new byte[] { 3 })); assertArrayEquals(new byte[] { 2 }, s.load("a")); assertArrayEquals(new byte[] { 2 }, s.load("b")); assertArrayEquals(new byte[] { 3 }, s.load("c"));
    }
    @Test void everyModeMayDoWithRaftsWhatItMayDoElsewhere() throws Exception {
        for (Mode mode : Mode.values()) for (boolean owns : new boolean[] { false, true }) try (GameServer s = new GameServer(dir.resolve(mode + "" + owns), 42)) {
            var a = new GameServerTest.Fake(s, "a"); int[] p = pond(s, a); String what = mode + ", owns " + owns; if (owns) a.link.send(new ToServer.Give(RAFT, 1)); a.link.send(new ToServer.Say("/" + mode.name().toLowerCase())); step(s, 3, a); at(a, p[0] + .5, p[1] + .5); step(s, 1, a); assertEquals(mode, a.mode);
            a.link.send(new ToServer.Launch(p[0] + 2, 100, p[1], 0, false)); step(s, 3, a); boolean may = mode == Mode.CREATIVE || mode == Mode.SURVIVAL && owns; assertEquals(may ? 1 : 0, s.rafts().all().size(), what); if (mode == Mode.SURVIVAL) assertFalse(a.bag.containsKey(RAFT), "it always comes out of the bag");
            if (!may) s.rafts().launch(new Herds.Eye(77, p[0] + .5, 100, p[1] + .5, 0, Set.of(), m -> { }), p[0] + 2, 100, p[1], 0); step(s, 2, a); var c = s.rafts().all().iterator().next(); a.link.send(new ToServer.Board(c.id)); step(s, 2, a); assertEquals(mode == Mode.SPECTATOR ? 0 : a.me.playerId(), c.rider, what);
            a.link.send(new ToServer.Leave()); step(s, 2, a); assertEquals(0, c.rider); a.link.send(new ToServer.TakeRaft(c.id)); step(s, 2, a); assertEquals(mode == Mode.SPECTATOR ? 1 : 0, s.rafts().all().size(), what);
        }
    }
    @Test void whoeverBecomesASpectatorOrIsPutElsewhereGetsOff() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); int[] p = pond(s, a); a.link.send(new ToServer.Launch(p[0] + 2, 100, p[1], 0, false)); step(s, 3, a); var c = s.rafts().all().iterator().next(); a.link.send(new ToServer.Board(c.id)); step(s, 2, a); assertEquals(a.me.playerId(), c.rider);
            a.link.send(new ToServer.Say("/spectator")); step(s, 2, a); assertEquals(0, c.rider); assertEquals(0, a.rafts.get(c.id).rider(), "and is told so"); double x = c.body().x; at(a, p[0] - 2, p[1] + .5); step(s, 3, a); assertEquals(x, c.body().x, .8, "the raft stays, but for its drift");
            a.link.send(new ToServer.Board(c.id)); step(s, 2, a); assertEquals(0, c.rider);
        }
        try (GameServer s = new GameServer(dir, 42)) { var a = new GameServerTest.Fake(s, "a", null); step(s, 3, a); assertEquals(Mode.SPECTATOR, a.mode); assertEquals(0, s.rafts().all().iterator().next().rider); }
    }
    @Test void inSurvivalARaftIsGroundButNoWing() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); int[] p = pond(s, a); a.link.send(new ToServer.Launch(p[0] + 2, 100, p[1], 0, false)); step(s, 3, a); var c = s.rafts().all().iterator().next(); double deck = c.body().y + Raft.DECK, x = p[0] + 2.5, z = p[1] + .5; a.link.send(new ToServer.Move(x, deck, z, 0, 0)); a.link.send(new ToServer.Say("/survival")); step(s, 3, a); a.moved = null;
            for (int i = 0; i < 160; i++) { a.link.send(new ToServer.Move(x, deck, z, 0, 0)); step(s, 1, a); } assertNull(a.moved, "standing on it");
            a.link.send(new ToServer.Board(c.id)); for (int i = 0; i < 160; i++) { a.link.send(new ToServer.Move(x + 2 * Math.sin(i / 20.0), deck, z, 0, 0)); step(s, 1, a); } assertNull(a.moved, "riding"); assertEquals(a.me.playerId(), c.rider);
            for (int i = 0; i < 160 && a.moved == null; i++) { a.link.send(new ToServer.Move(x, deck + Math.min(i * .1, 9), z, 0, 0)); step(s, 1, a); } assertNotNull(a.moved, "a raft does not fly"); assertEquals(0, c.rider, "sent back without it");
        }
    }
    private int copies; private Path copyOf(Path from) throws IOException { Path to = dir.resolve("copy" + copies++); copy(from, to); return to; }

    @Test void savedInMidRideAndFoundAgain() throws Exception {
        double z;
        try (GameServer s = new GameServer(dir, 42)) { var a = new GameServerTest.Fake(s, "a"); int[] p = pond(s, a); a.link.send(new ToServer.Launch(p[0] + 2, 100, p[1], 0, false)); step(s, 3, a); int id = a.rafts.keySet().iterator().next(); a.link.send(new ToServer.Board(id)); for (int i = 0; i < 20; i++) { a.link.send(new ToServer.Move(p[0] + 2.5, 100.725 + Raft.DECK, p[1] + .5 - i * .1, 0, 0)); step(s, 1, a); } z = p[1] - 1.4;
            for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) { a.link.send(new ToServer.Say("x")); } step(s, 1, a); }
        try (GameServer s = new GameServer(dir, 42)) { assertEquals(1, s.rafts().all().size()); assertEquals(z, s.rafts().all().iterator().next().body().z, .01); var a = new GameServerTest.Fake(s, "a"); step(s, 1, a); assertEquals(a.me.playerId(), s.rafts().all().iterator().next().rider, "back on board"); }
        try (GameServer s = new GameServer(dir, 42)) { var b = new GameServerTest.Fake(s, "b"); step(s, 1, b); assertEquals(0, s.rafts().all().iterator().next().rider, "not somebody else"); }
    }
    @Test void aRiderWhoVanishesOrIsMovedAwayLeavesTheRaft() throws Exception {
        World w = new World(); for (int cx = -4; cx < 4; cx++) for (int cz = -4; cz < 4; cz++) { Chunk c = new Chunk(cx, cz); for (int i = 0; i < 256; i++) for (int y = 0; y < 10; y++) c.set(i & 15, y, i >> 4, y < 5 ? Block.STONE : Block.WATER); w.put(c); } w.set(1, 10, -6, Block.LILY_PAD);
        int[] ids = { 0 }; List<int[]> pads = new ArrayList<>(); Rafts r = new Rafts(w, () -> ++ids[0], (id, at) -> { pads.add(at); w.set(at[0], at[1], at[2], Block.AIR); }); Set<Long> known = new HashSet<>(w.chunks.keySet()); List<ToClient> told = new ArrayList<>(); var there = new Herds.Eye(8, 3, 10, 3, 0, known, told::add);
        var c = r.launch(new Herds.Eye(5, .5, 10, .5, 0, known, told::add), 0, 9, 0, 0); assertNotNull(c); assertNull(r.launch(there, 0, 9, 1, 0) == null ? null : "two in one place"); r.tick(0, List.of(there)); assertNull(r.board(new Herds.Eye(5, .5, 10, .5, 0, known, told::add), c.id));
        double z = .5; for (int i = 0; i < 40; i++) { z -= .15; r.tick(i, List.of(there, new Herds.Eye(5, .5, 9.725 + Raft.DECK, z, 0, known, told::add))); } assertEquals(5, c.rider); assertEquals(1, pads.size(), "the pad gave way");
        r.tick(41, List.of(there)); assertEquals(0, c.rider, "gone in mid-ride"); assertEquals(1, r.all().size()); r.tick(42, List.of(there)); assertTrue(c.body().z < z, "drifts"); for (int i = 0; i < 600; i++) r.tick(i, List.of(there)); assertEquals(9.725, c.body().y, .01);
        var e = new Herds.Eye(5, c.body().x, 10, c.body().z, 0, known, told::add); assertNull(r.board(e, c.id)); double at = c.body().x; r.tick(1, List.of(there, new Herds.Eye(5, at + 40, 60, 0, 0, known, told::add))); assertEquals(0, c.rider, "carried off"); assertEquals(at, c.body().x, .5, "the raft stays");
        assertTrue(told.stream().anyMatch(m -> m instanceof ToClient.RaftRider q && q.rider() == 5)); assertFalse(r.pick(new Herds.Eye(5, 40, 10, 40, 0, known, told::add), c.id), "too far"); byte[] data = r.save(Map.of()); assertThrows(IOException.class, () -> new Rafts(w, () -> 1, (i, j) -> { }).load(Arrays.copyOf(data, data.length - 3)));
    }
}
