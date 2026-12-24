package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.nio.file.Path;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class CloudTest {
    private static final int CLOUD = Items.of(Block.CLOUD);
    @TempDir Path dir;
    private static void step(GameServer s, int ticks, GameServerTest.Fake a) throws Exception { for (int i = 0; i < ticks; i++) { s.tick(); a.read(); } }
    private static int clouds(GameServer s, GameServerTest.Fake a) { int n = a.bag.getOrDefault(CLOUD, 0); for (Drop d : s.drops()) if (d.item == CLOUD) n += d.count; return n; }

    @Test void oneBlockIsOneItemAndSandFallsThrough() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); for (int i = 0; i < 400 && a.world.chunks.size() < 49; i++) step(s, 1, a); int x = a.x() + 2, z = a.z(), floor = 100; for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) s.world().set(x + dx, floor, z + dz, Block.STONE);
            a.link.send(new ToServer.Move(x - 1.5, floor + 1, z + .5, 0, 0)); a.link.send(new ToServer.Give(CLOUD, 3)); step(s, 2, a);
            a.link.send(new ToServer.Place(x, floor + 3, z, Block.CLOUD.id(), (byte) 1, true)); step(s, 2, a); assertEquals(Block.CLOUD, a.world.get(x, floor + 3, z)); assertEquals(2, a.bag.get(CLOUD));
            a.link.send(new ToServer.Place(x, floor + 3, z, Block.PLANKS.id())); step(s, 2, a); assertEquals(Block.CLOUD, a.world.get(x, floor + 3, z), "it is not built over");
            a.link.send(new ToServer.Place(x, floor + 4, z, Block.SAND.id())); step(s, 40, a); assertEquals(Block.CLOUD, a.world.get(x, floor + 3, z)); assertEquals(Block.AIR, a.world.get(x, floor + 4, z)); assertEquals(Block.SAND, a.world.get(x, floor + 1, z), "through the cloud onto the floor");
            a.link.send(new ToServer.Break(x, floor + 3, z)); step(s, 60, a); assertEquals(3, clouds(s, a));
            a.link.send(new ToServer.Place(x + 1, floor + 1, z, Block.CLOUD.id(), (byte) 1, true)); a.link.send(new ToServer.Place(x + 1, floor + 4, z, Block.SAND.id())); step(s, 60, a); assertEquals(Block.SAND, a.world.get(x + 1, floor + 1, z), "it takes the place of a cloud on the floor"); assertEquals(3, clouds(s, a), "and the cloud is not lost");
            a.link.send(new ToServer.Place(x - 2, floor + 1, z, Block.CLOUD.id(), (byte) 1, true)); step(s, 2, a); assertEquals(Block.CLOUD, a.world.get(x - 2, floor + 1, z), "even where one stands");
        }
    }
}
