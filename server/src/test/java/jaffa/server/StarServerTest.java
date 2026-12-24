package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class StarServerTest {
    @TempDir Path dir;
    private static void run(GameServer s, int ticks, GameServerTest.Fake... all) throws Exception { for (int i = 0; i < ticks; i++) { s.tick(); for (GameServerTest.Fake f : all) f.read(); } }
    private static List<int[]> of(World w, ToClient.Star m, Block b) { List<int[]> out = new ArrayList<>(); for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = m.y() - 6; y <= m.y() + 3; y++) if (w.get(m.x() + x, y, m.z() + z) == b) out.add(new int[]{m.x() + x, y, m.z() + z}); return out; }

    @Test void twoPlayersSeeTheSameStarAndTheStoneCoolsWhileTheGameIsClosedAndOpened() throws Exception {
        ToClient.Star star; int stones;
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); var b = new GameServerTest.Fake(s, "b"); run(s, 2, a, b); a.link.send(new ToServer.Say("/star off")); a.link.send(new ToServer.Say("/star")); run(s, 1, a, b);
            assertTrue(a.notes.getLast().startsWith("Look up!"), a.notes.getLast()); assertEquals(1, a.stars.size()); assertEquals(a.stars, b.stars); assertFalse(a.stars.getFirst().landed());
            run(s, Stars.FLIGHT, a, b); assertEquals(2, a.stars.size()); assertEquals(a.stars, b.stars); star = a.stars.getLast(); assertTrue(star.landed()); assertEquals(a.stars.getFirst().x(), star.x());
            List<int[]> hot = of(s.world(), star, Block.HOT_METEOR); stones = hot.size(); assertTrue(stones >= Stars.FEWEST && stones <= Stars.MOST);
            // Too hot to dig: it stays and gives nothing.
            int[] h = hot.getLast(); a.link.send(new ToServer.Move(h[0] + .5, h[1] + 2, h[2] + .5, 0, 0)); a.link.send(new ToServer.Break(h[0], h[1], h[2])); run(s, 3, a, b); assertEquals(Block.HOT_METEOR, s.world().get(h[0], h[1], h[2])); assertTrue(s.drops().isEmpty());
            var late = new GameServerTest.Fake(s, "c"); run(s, 1, a, b, late); assertEquals(1, late.stars.size()); assertTrue(late.stars.getFirst().landed()); assertTrue(late.stars.getFirst().age() > 5);
            a.link.send(new ToServer.Move(0, 80, 0, 0, 0)); run(s, 3 * 60 * 20, a, b, late); assertEquals(stones, of(s.world(), star, Block.HOT_METEOR).size() + (s.world().chunkAt(star.x(), star.z()) == null ? stones : 0), "not cold yet");
        }
        try (GameServer s = new GameServer(dir, 42)) { // nobody goes near it, so the land is not even loaded for anyone
            var a = new GameServerTest.Fake(s, "a"); run(s, 5 * 60 * 20, a); assertEquals(1, a.stars.size());
        }
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); run(s, 1, a); a.link.send(new ToServer.Move(star.x() + .5, star.y(), star.z() + .5, 0, 0)); run(s, 40, a); assertEquals(0, of(s.world(), star, Block.HOT_METEOR).size()); assertEquals(stones, of(s.world(), star, Block.METEOR).size());
            int[] m = of(s.world(), star, Block.METEOR).getLast(); a.link.send(new ToServer.Move(m[0] + .5, m[1] + 2, m[2] + 2.5, 0, 0)); a.link.send(new ToServer.Break(m[0], m[1], m[2])); run(s, 1, a); assertEquals(1, s.drops().stream().filter(d -> d.item == Items.of(Block.METEOR)).mapToInt(d -> d.count).sum(), "cold, it gives what the stone gives");
        }
    }
    /** Whoever reads "Look up!" sees one come down, wherever they stand. */
    @Test void aPromisedStarLands() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); run(s, 2, a); a.link.send(new ToServer.Say("/star off")); int promised = 0;
            for (int i = 0; i < 24; i++) {
                a.link.send(new ToServer.Say("/tp " + (i % 6 * 130 - 325) + " 100 " + (i / 6 * 130 - 195))); run(s, 25, a); a.stars.clear(); a.link.send(new ToServer.Say("/star")); run(s, 1, a); if (a.stars.isEmpty()) continue; promised++; ToClient.Star first = a.stars.getFirst();
                run(s, Stars.FLIGHT + 1, a); assertTrue(a.stars.stream().anyMatch(t -> t.id() == first.id() && t.landed()), "never came down at " + first.x() + " " + first.z());
            }
            assertTrue(promised > 12, promised + " promised");
        }
    }
    /** After a crash the list of glowing stones may be older than the land. */
    @Test void aForgottenHotStoneIsColdWhenItIsSeenAgain() throws Exception {
        ToClient.Star star;
        try (GameServer s = new GameServer(dir, 42)) { var a = new GameServerTest.Fake(s, "a"); run(s, 2, a); a.link.send(new ToServer.Say("/star")); run(s, Stars.FLIGHT + 2, a); star = a.stars.getLast(); assertTrue(star.landed()); }
        Files.delete(dir.resolve("sky.properties"));
        try (GameServer s = new GameServer(dir, 42)) { var a = new GameServerTest.Fake(s, "a"); run(s, 1, a); a.link.send(new ToServer.Move(star.x() + .5, star.y(), star.z() + .5, 0, 0)); run(s, 40, a); assertEquals(0, of(s.world(), star, Block.HOT_METEOR).size()); assertTrue(of(s.world(), star, Block.METEOR).size() >= Stars.FEWEST); }
    }
    @Test void aBuiltUpPlaceIsLeftAlone() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); run(s, 60, a); Set<Long> built = new HashSet<>();
            for (int i = 0; i < 60; i++) { double an = i * .7, d = 60 + i * 4; int x = (int) (Math.cos(an) * d), z = (int) (Math.sin(an) * d); a.link.send(new ToServer.Move(x + .5, 90, z + .5, 0, 0)); run(s, 1, a); a.link.send(new ToServer.Place(x, 92, z, Block.PLANKS.id())); run(s, 1, a); if (s.world().get(x, 92, z) == Block.PLANKS) built.add(Chunk.key(x >> 4, z >> 4)); }
            assertTrue(built.size() > 30, "only " + built.size()); s.save(); a.link.send(new ToServer.Move(.5, 90, .5, 0, 0)); run(s, 1, a);
            for (int i = 0; i < 25; i++) { a.stars.clear(); a.link.send(new ToServer.Say("/star")); run(s, Stars.FLIGHT + 2, a); for (ToClient.Star m : a.stars) for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) assertFalse(built.contains(Chunk.key((m.x() >> 4) + cx, (m.z() >> 4) + cz))); }
        }
    }
}
