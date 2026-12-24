package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.core.history.HistoryBook;
import jaffa.core.loot.*;
import jaffa.core.loot.Gear.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/** Graded pieces in bags, chests and on the ground: none is ever lost, doubled or wished into being. */
class ArmouryTest {
    @TempDir Path dir;
    private static void run(GameServer s, int ticks, GameServerTest.Fake... all) throws Exception { for (int i = 0; i < ticks; i++) { s.tick(); for (GameServerTest.Fake f : all) f.read(); } }
    private static int pickaxe(GameServer s, long seed) { return s.armoury().found(Base.IRON_PICKAXE, seed, 2, Grade.JOURNEYMAN, HistoryBook.origin(272, -7), false); }

    @Test void aPieceGoesThroughBagChestGroundAndSavingAsOneAndTheSame() throws Exception {
        int pick, x, y, z; Piece was;
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); run(s, 60, a); x = a.x(); y = a.y(); z = a.z(); pick = pickaxe(s, 5); was = s.armoury().get(pick); assertFalse(was.has(Gear.UNAPPRAISED));
            s.throwDown(pick, 1, x + .5, y + .5, z + .5); run(s, 20, a); assertEquals(1, a.bag.get(pick)); ToClient.Gear told = a.gear.get(pick); assertEquals(was.shown(), told.piece()); assertEquals(0, told.piece().seed(), "no client learns the seed"); assertTrue(told.story().length > 0 && String.join(" ", told.story()).contains("you"), Arrays.toString(told.story()));
            for (int i = 0; i < 3; i++) for (int k = 0; k < 3; k++) s.world().set(x + 1 + i, y + k, z, Block.AIR); s.world().set(x + 1, y - 1, z, Block.STONE);
            a.link.send(new ToServer.Place(x + 1, y, z, Block.CHEST.id())); a.link.send(new ToServer.Stow(x + 1, y, z, pick, 1, true)); run(s, 3, a); assertFalse(a.bag.containsKey(pick)); a.link.send(new ToServer.Use(x + 1, y, z, 0, true)); run(s, 2, a); assertEquals(Map.of(pick, 1), a.chest);
        }
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); run(s, 60, a); assertEquals(was, s.armoury().get(pick)); a.link.send(new ToServer.Break(x + 1, y, z)); run(s, 1, a); a.link.send(new ToServer.Move(x + 1.5, y, z + .5, 0, 0)); run(s, 40, a); assertEquals(1, a.bag.get(pick), "out of the broken chest");
            a.link.send(new ToServer.Throw(pick, 5, false)); run(s, 2, a); assertFalse(a.bag.containsKey(pick)); assertEquals(1, s.drops().stream().filter(d -> d.item == pick).mapToInt(d -> d.count).sum(), "also when building for free it comes from the bag");
            Drop d = s.drops().stream().filter(o -> o.item == pick).findFirst().orElseThrow(); a.link.send(new ToServer.Move(x + 1.5, y + 9, z + .5, 0, 0)); run(s, Drop.LIFE + 50, a); assertTrue(s.drops().contains(d), "it waits");
        }
        try (GameServer s = new GameServer(dir, 42)) { assertEquals(1, s.drops().stream().filter(d -> d.item == pick).count()); int next = pickaxe(s, 6); assertTrue(next > pick); }
    }
    @Test void noClientMakesAPiece() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); run(s, 60, a); int x = a.x(), y = a.y(), z = a.z(), pick = pickaxe(s, 5);
            for (int i = 0; i < 2; i++) {
                a.link.send(new ToServer.Give(pick, 1)); a.link.send(new ToServer.Throw(pick, 1, false)); a.link.send(new ToServer.Hold(pick)); for (int dy = 0; dy < 3; dy++) s.world().set(x + 1, y + dy, z, Block.AIR); s.world().set(x + 1, y - 1, z, Block.STONE);
                a.link.send(new ToServer.Place(x + 1, y, z, i == 0 ? Block.CHEST.id() : Block.CRAFTER.id())); a.link.send(new ToServer.Stow(x + 1, y, z, pick, 1, true)); a.link.send(new ToServer.Stow(x + 1, y, z, pick, 1, false)); a.link.send(new ToServer.Use(x + 1, y, z, pick, false)); a.link.send(new ToServer.Use(x + 1, y, z, pick, false)); run(s, 40, a);
                assertFalse(a.bag.containsKey(pick)); assertTrue(s.drops().stream().noneMatch(d -> Items.gear(d.item))); a.link.send(new ToServer.Break(x + 1, y, z)); run(s, 5, a);
            }
            assertTrue(a.gear.isEmpty(), "nobody is told about what they have not seen");
        }
    }
    @Test void aGoodPieceDigsFasterAndTheServerCountsTheSameTimeAsTheClient() {
        for (long seed = 0; seed < 200; seed++) {
            Piece p = Loot.find(seed, Gear.FIRST + Base.IRON_PICKAXE.ordinal(), Base.IRON_PICKAXE, new Loot.Find(4, Grade.JOURNEYMAN, false, null, Set.of(), false, Armoury.READY)).appraised(); double swing = Sums.swing(p, Block.STONE, 20);
            assertTrue(swing >= Digging.SWING / 2 - 1e-9 && swing < Digging.SWING * 1.2, "" + swing); assertEquals(Digging.SWING, Sums.swing(p, Block.DIRT, 20), "a pickaxe is no shovel");
            for (Roll r : p.affixes()) assertTrue(Set.of(Stat.DIGGING, Stat.DEEP, Stat.SWING, Stat.REACH, Stat.PICKUP).contains(r.affix().stat), r.affix() + " does nothing yet");
        }
    }
    @Test void aDamagedBookIsNotSavedOver() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) { run(s, 1); pickaxe(s, 1); }
        Path f = dir.resolve("gear.bin"); byte[] all = Files.readAllBytes(f); Files.write(f, Arrays.copyOf(all, all.length - 9)); assertThrows(IOException.class, () -> new GameServer(dir, 42)); byte[] newer = all.clone(); newer[3] = 9; Files.write(f, newer); assertThrows(IOException.class, () -> new GameServer(dir, 42)); Files.write(f, all); new GameServer(dir, 42).close();
    }
}
