package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RuinsServerTest {
    @TempDir Path dir;
    private static void run(GameServer s, int ticks, GameServerTest.Fake a) throws Exception { for (int i = 0; i < ticks; i++) { s.tick(); a.read(); } }
    /** Goes there and waits until the land around has come. */
    private static void go(GameServer s, GameServerTest.Fake a, double x, double y, double z) throws Exception {
        a.link.send(new ToServer.Move(x, y, z, 0, 0)); int cx = (int) Math.floor(x) >> 4, cz = (int) Math.floor(z) >> 4;
        for (int i = 0; i < 400; i++) { run(s, 1, a); boolean all = true; for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) all &= a.world.chunk(cx + dx, cz + dz) != null; if (all) return; }
        fail("chunks never arrived");
    }
    private static Map<String, byte[]> files(Path d) throws Exception { Map<String, byte[]> m = new TreeMap<>(); try (var l = Files.list(d)) { for (Path p : l.toList()) m.put(p.getFileName().toString(), Files.readAllBytes(p)); } return m; }

    @Test void aShaftFromAPlayerStartsTheMillAlsoAfterTheGameWasClosed() throws Exception {
        Ruins.Site m = new Terrain(42).ruins.mill();
        for (int round = 0; round < 2; round++) try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); go(s, a, m.x + 4.5, m.y + 1, m.z + 7.5); long wheel = Gears.key(m.x + 3, m.y + 1, m.z + 7);
            assertEquals(round == 0, a.speeds.get(wheel) == 0, "round " + round); assertNotEquals(0, a.speeds.get(Gears.key(m.x + 3, m.y + 1, m.z + 1)));
            if (round == 0) { a.link.send(new ToServer.Place(m.x + 3, m.y + 1, m.z + 4, Block.SHAFT.id(), (byte) 2)); run(s, 2, a); assertNotEquals(0, a.speeds.get(wheel)); }
        }
    }

    @Test void aChestIsFilledOnceAndStaysAsItWasLeft() throws Exception {
        Ruins.Site m = new Terrain(42).ruins.mill(); int shaft = Items.of(Block.SHAFT), wheat = Items.of(Items.Material.WHEAT), x = m.x + 1, y = m.y + 1, z = m.z + 9; int[] left = new int[1];
        for (int round = 0; round < 2; round++) try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a", null); go(s, a, x + 2.5, y, z - .5);
            for (int visit = 0; visit < 2; visit++) {
                a.link.send(new ToServer.Use(x, y, z, 0, false)); run(s, 2, a); boolean first = round == 0 && visit == 0; assertEquals(first ? 1 : null, a.chest.get(shaft), "round " + round + ", visit " + visit);
                if (first) { left[0] = a.chest.get(wheat) - 2; a.link.send(new ToServer.Stow(x, y, z, shaft, 1, false)); a.link.send(new ToServer.Stow(x, y, z, wheat, 2, false)); run(s, 2, a); assertEquals(1, a.bag.get(shaft)); }
                assertEquals(left[0], a.chest.get(wheat));
                if (visit == 0) { go(s, a, x + 400, 110, z); run(s, 120, a); go(s, a, x + 2.5, y, z - .5); } // long enough away for the land to be forgotten
            }
        }
    }
    @Test void whatChestsHoldIsModestAndNeverNothing() {
        int chests = 0; for (long seed = 1; seed <= 3; seed++) {
            Terrain t = new Terrain(seed); for (Ruins.Site s : t.ruins.in(-800, -800, 800, 800, 0)) for (int cx = s.x >> 4; cx <= s.x + s.wide - 1 >> 4; cx++) for (int cz = s.z >> 4; cz <= s.z + s.deep - 1 >> 4; cz++) for (Ruins.Find f : t.ruins.finds(cx, cz)) {
                chests++; assertEquals(Block.CHEST, t.generate(cx, cz).get(f.x() & 15, f.y(), f.z() & 15), s.ruin.name()); assertFalse(f.items().isEmpty()); assertEquals(f, t.ruins.finds(cx, cz).stream().filter(q -> q.x() == f.x() && q.y() == f.y() && q.z() == f.z()).findFirst().orElseThrow());
                assertTrue(f.items().values().stream().mapToInt(n -> n).sum() <= 40, s.ruin.name());
            }
        }
        assertTrue(chests > 30, chests + " chests");
    }

    /** A world as the version before ruins left it: its chunks stay, and what is new keeps away from them. */
    @Test void aWorldOfTheVersionBeforeOpensAsItIs() throws Exception {
        Ruins.Site m = new Terrain(42).ruins.mill();
        for (boolean near : new boolean[]{false, true}) {
            Path w = dir.resolve("w" + near); int x = near ? (m.x + m.wide + 15 >> 4) * 16 + 2 : 5, z = near ? m.z : 5;
            Files.createDirectories(w); Files.writeString(w.resolve("level.properties"), "seed=42\nterrain=" + Terrain.VERSION + "\n");
            // A chunk without any ruin is what the version before saved.
            try (GameServer s = new GameServer(w, 1)) { var a = new GameServerTest.Fake(s, "a"); go(s, a, x, 110, z); for (int i = 0; i < 3; i++) s.world().set(x + i, 100, z, Block.MARBLE); a.link.send(new ToServer.Place(x + 3, 107, z, Block.PLANKS.id(), (byte) 0)); a.link.send(new ToServer.Place(x + 3, 107, z + 1, Block.PLANKS.id(), (byte) 0)); run(s, 2, a); s.save(); }
            try (var l = Files.list(w.resolve("chunks"))) { for (Path p : l.toList()) if (!p.getFileName().toString().equals((x + 3 >> 4) + "." + (z >> 4) + ".bin")) Files.delete(p); }
            Files.writeString(w.resolve("level.properties"), "seed=42\nterrain=3\n"); Files.deleteIfExists(w.resolve("machines.bin")); Files.delete(w.resolve("players/a.properties"));
            Map<String, byte[]> before = files(w.resolve("chunks")); assertEquals(1, before.size()); assertTrue(new Worlds(dir).list().stream().allMatch(Worlds.World::fits));
            for (int round = 0; round < 2; round++) try (GameServer s = new GameServer(w, 1)) {
                assertFalse(Files.exists(dir.resolve("w" + near + "-old1"))); var a = new GameServerTest.Fake(s, "a"); go(s, a, m.x + 4.5, m.y + 12, m.z + 5.5);
                assertEquals(near ? 0 : 1, s.world().get(m.x + 3, m.y + 1, m.z + 1) == Block.WATER_WHEEL ? 1 : 0); assertEquals(near, a.speeds.isEmpty()); s.save();
                for (var e : before.entrySet()) assertArrayEquals(e.getValue(), files(w.resolve("chunks")).get(e.getKey()), e.getKey());
            }
            assertEquals("" + Terrain.VERSION, Storage.read(w.resolve("level.properties")).getProperty("terrain"));
        }
    }
    @Test void visitFindsARuinByItsName() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); run(s, 2, a);
            for (String name : List.of("mill_still_turning", "Old_Bridge", "dry_well")) {
                int x = (int) Math.floor(a.moved == null ? a.me.x() : a.moved.x()), z = (int) Math.floor(a.moved == null ? a.me.z() : a.moved.z());
                Ruins.Site r = new Terrain(42).ruins.find(name, x, z); a.link.send(new ToServer.Say("/visit " + name)); run(s, 2, a);
                assertEquals(r.x + r.wide / 2 + .5, a.moved.x(), name); assertEquals(r.z + r.deep + 7.5, a.moved.z(), name); assertTrue(a.notes.stream().noneMatch(n -> n.startsWith("No such")), name);
            }
            a.link.send(new ToServer.Say("/visit nowhere_ruin")); run(s, 2, a); assertTrue(a.notes.getLast().startsWith("No such place"));
        }
    }
    @Test void worldsThatDoNotFitAreStillPutAside() {
        assertFalse(Terrain.fits(2)); assertTrue(Terrain.fits(3)); assertTrue(Terrain.fits(Terrain.VERSION)); assertFalse(Terrain.fits(Terrain.VERSION + 1));
    }
}
