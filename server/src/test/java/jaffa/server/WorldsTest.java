package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class WorldsTest {
    @TempDir Path dir;

    private void world(String name, int terrain, String mode, long at) throws IOException {
        Path d = Files.createDirectories(dir.resolve(name).resolve("players")).getParent(); Files.writeString(d.resolve("level.properties"), "seed=7\nterrain=" + terrain + "\n");
        if (mode != null) Files.writeString(d.resolve("players/player.properties"), mode);
        for (Path f : List.of(d.resolve("level.properties"), d.resolve("players/player.properties"))) if (Files.exists(f)) Files.setLastModifiedTime(f, java.nio.file.attribute.FileTime.fromMillis(at));
    }

    @Test void theWorldPlayedLastComesFirst() throws IOException {
        assertEquals(List.of(), new Worlds(dir.resolve("none")).list());
        world("a", Terrain.VERSION, "mode=SURVIVAL\n", 1000); world("b", Terrain.VERSION, "x=1\n", 3000); world("c", 1, null, 2000); Files.createDirectories(dir.resolve("no-world")); Files.writeString(dir.resolve("file"), "");
        assertEquals(List.of(new Worlds.World("b", Mode.CREATIVE, 3000, true), new Worlds.World("c", null, 2000, false), new Worlds.World("a", Mode.SURVIVAL, 1000, true)), new Worlds(dir).list());
    }
    @Test void aNewWorldNeverGetsTheFolderOfAnother() throws IOException {
        Worlds w = new Worlds(dir); assertEquals("My_house", w.free("  My  house ")); assertEquals("world", w.free(" ?! ")); assertEquals("up", w.free("../up")); assertEquals("con_", w.free("con"));
        world("My_House", 3, null, 1); assertEquals("my_house-2", w.free("my house")); world("my_house-2", 3, null, 1); assertEquals("my_house-3", w.free("my house"));
        assertTrue(Worlds.named(w.free("x".repeat(99)))); assertEquals(Worlds.LONGEST, w.free("x".repeat(99)).length());
    }
    @Test void aSeedIsANumberOrAWord() {
        assertEquals(-42, Worlds.seed(" -42 ")); assertEquals(Worlds.seed("hello"), Worlds.seed("hello")); assertNotEquals(Worlds.seed("hello"), Worlds.seed("Hello")); assertNotEquals(Worlds.seed(""), Worlds.seed(""));
    }
    @Test void onlyTheChosenWorldIsDeletedAndNothingALinkLeadsTo() throws IOException {
        world("a", 3, "", 1); world("b", 3, "", 1); Path other = Files.createDirectories(dir.resolve("outside")), kept = Files.writeString(other.resolve("kept"), "x");
        try { Files.createSymbolicLink(dir.resolve("a/link"), other); } catch (IOException | UnsupportedOperationException e) { /* not every system lets us */ }
        Worlds w = new Worlds(dir); w.delete("a"); assertEquals(List.of("b"), w.list().stream().map(Worlds.World::folder).toList()); assertTrue(Files.exists(kept));
        try (var left = Files.list(dir)) { assertEquals(2, left.count()); }
        for (String bad : List.of("a", "outside", "..", ".", "", "b/players")) assertThrows(IOException.class, () -> w.delete(bad)); assertTrue(Files.exists(dir.resolve("b/level.properties")));
    }

    @Test @Timeout(60) void aHeldWorldStandsStillButCanBeSaved() throws Exception {
        try (GameServer s = new GameServer(dir.resolve("w"), 42)) {
            s.start(); s.saveNow().get(); s.hold(true); Thread.sleep(200); double t = s.time(); Thread.sleep(400); assertEquals(t, s.time());
            s.saveNow().get(); t = s.time(); Thread.sleep(200); assertEquals(t, s.time()); s.hold(false); Thread.sleep(300); assertTrue(s.time() > t);
        }
    }
    @Test @Timeout(60) void aSaveThatFailsStopsNothingAndCanBeTriedAgain() throws Exception {
        Path d = dir.resolve("w"), sky = d.resolve("sky.properties");
        try (GameServer s = new GameServer(d, 42)) {
            s.start(); s.saveNow().get(); Files.delete(sky); Files.createDirectories(sky.resolve("in-the-way"));
            assertInstanceOf(IOException.class, assertThrows(ExecutionException.class, () -> s.saveNow().get()).getCause()); assertNull(s.failure());
            Files.delete(sky.resolve("in-the-way")); Files.delete(sky); s.saveNow().get(); assertTrue(Files.isRegularFile(sky));
            Files.delete(sky); s.abandon();
        }
        assertFalse(Files.exists(sky), "leaving without saving saves nothing");
    }
    @Test @Timeout(60) void nobodyWaitsForeverForAServerThatHasStopped() throws Exception {
        GameServer s = new GameServer(dir.resolve("w"), 42); s.start(); s.close(); assertThrows(ExecutionException.class, () -> s.saveNow().get());
    }
    @Test void aDamagedWorldHidesNoOther() throws IOException {
        world("good", Terrain.VERSION, "mode=SURVIVAL\n", 1000); world("words", Terrain.VERSION, null, 2000); world("bytes", Terrain.VERSION, null, 3000); world("player", Terrain.VERSION, "mode=\\u12\n", 4000);
        Files.writeString(dir.resolve("words/level.properties"), "seed=\\uZZ\n"); Files.write(dir.resolve("bytes/level.properties"), new byte[]{(byte) 0xC3, 0x28, (byte) 0xFF});
        Worlds w = new Worlds(dir); assertEquals(List.of("good"), w.list().stream().map(Worlds.World::folder).toList());
        assertEquals("words-2", w.free("words")); assertTrue(Files.exists(dir.resolve("words/level.properties")));
    }
}
