package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/** Three by three with a hammer: what it takes, what it gives, how long it lasts, and taking it back. */
class HammerTest {
    @TempDir Path dir; private GameServer s; private GameServerTest.Fake a; private int x, y, z;
    private static final int IRON = Items.of(Items.Material.IRON_HAMMER), WOOD = Items.of(Items.Material.WOODEN_HAMMER), COBBLE = Items.of(Block.COBBLESTONE), STONE = Items.of(Block.STONE);
    /** A wall of stone in the air, one thick, with its middle at x, y, z; the player stands three blocks south of it. */
    @BeforeEach void open() throws Exception {
        s = new GameServer(dir, 42); a = new GameServerTest.Fake(s, "a"); run(80); x = (a.x() & ~15) + 8; z = (a.z() & ~15) + 6; y = 102;
        for (int i = -6; i <= 6; i++) for (int j = -4; j <= 7; j++) for (int h = -2; h <= 6; h++) s.world().set(x + i, y + h, z + j, h < -1 ? Block.STONE : Block.AIR); wall();
        a.link.send(new ToServer.Move(x + .5, y - 1, z + 3.5, 0, 0)); run(1); say("/give iron_hammer");
    }
    private void wall() { for (int i = -1; i <= 1; i++) for (int h = -1; h <= 1; h++) s.world().set(x + i, y + h, z, Block.STONE); }
    @AfterEach void close() throws Exception { s.close(); }
    private void run(int ticks) throws Exception { for (int i = 0; i < ticks; i++) { s.tick(); a.read(); } }
    private void say(String line) throws Exception { a.link.send(new ToServer.Say(line)); run(1); }
    private void crush(int item) { a.link.send(new ToServer.Crush(x, y, z, 2, item)); }
    private void restore(boolean bag) throws Exception { a.link.send(new ToServer.Restore(x, y, z, bag)); run(1); }
    private int left() { int n = 0; for (int i = -1; i <= 1; i++) for (int h = -1; h <= 1; h++) if (s.world().get(x + i, y + h, z) != Block.AIR) n++; return n; }
    /** Everything in the bag and lying about, without the hammer. */
    private Map<Integer, Integer> all() { Map<Integer, Integer> m = new TreeMap<>(a.bag); m.remove(IRON); m.remove(WOOD); for (Drop d : s.drops()) m.merge(d.item, d.count, Integer::sum); return m; }
    private void pick() throws Exception { for (Drop d : List.copyOf(s.drops())) { a.link.send(new ToServer.Give(d.item, d.count)); s.drops().remove(d); } run(1); }

    @Test void itTakesThreeTimesThePickaxeAndALiarGainsNothing() throws Exception {
        say("/survival"); run(100); crush(IRON); int t = 0; while (left() > 0) { run(1); assertTrue(++t < 200); } assertEquals(3 * .6 - Toil.SLACK - .3, t / 20.0, .16, "six blows, from the first to the last"); assertEquals(Map.of(COBBLE, 9), all());
        // No such hammer in the bag, no hammer at all, too far off, no such way.
        wall(); run(100); for (int item : new int[]{WOOD, Items.of(Items.Material.DIAMOND_HAMMER), STONE, 0}) { crush(item); run(100); assertEquals(9, left()); }
        a.link.send(new ToServer.Crush(x, y, z, 7, IRON)); run(60); assertEquals(9, left()); a.link.send(new ToServer.Move(x + .5, y - 1, z + 7.9, 0, 0)); run(1); crush(IRON); run(60); assertEquals(9, left()); assertEquals(Block.STONE, a.world.get(x + 1, y, z), "and is shown what is there");
        say("/spectator"); crush(IRON); run(60); assertEquals(9, left());
    }
    @Test void aRowOfWallsTakesTheTimeOfAll() throws Exception {
        say("/survival"); run(100); for (int j = -4; j <= 0; j++) for (int i = -1; i <= 1; i++) for (int h = -1; h <= 1; h++) s.world().set(x + i, y + h, z + j, Block.STONE); for (int j = 0; j >= -2; j--) a.link.send(new ToServer.Crush(x, y, z + j, 2, IRON));
        run(60); assertNotEquals(Block.AIR, s.world().get(x, y, z - 2), "three seconds are not enough for three"); run(80); assertEquals(Block.AIR, s.world().get(x, y, z - 2));
    }
    @Test void everyBlockGivesWhatItGivesAloneAndWhatIsNoRockStays() throws Exception {
        Block[] kinds = {Block.COAL_ORE, Block.IRON_ORE, Block.MARBLE, Block.DIRT, Block.STONE, Block.CHEST, Block.COPPER_ORE, Block.FURNACE, Block.STONE}; int[] shapes = {0, 0, 0x0F, 0, 0, 0, 0, Fittings.of(Block.FURNACE, 4), 0xCF};
        Map<Integer, Integer> alone = new TreeMap<>(); for (int k = 0; k < 9; k++) if (k != 3 && k != 5 && k != 7) { s.world().set(x + 4, y, z, kinds[k], shapes[k]); a.link.send(new ToServer.Break(x + 4, y, z)); run(1); all().forEach((i, n) -> alone.merge(i, n, Integer::sum)); s.drops().clear(); }
        for (int k = 0; k < 9; k++) s.world().set(x + k % 3 - 1, y + k / 3 - 1, z, kinds[k], shapes[k]); crush(IRON); run(1); assertEquals(3, left()); assertEquals(alone, all()); for (int k : new int[]{3, 5, 7}) assertEquals(kinds[k], s.world().get(x + k % 3 - 1, y + k / 3 - 1, z));
    }
    @Test void allNineComeBackAsTheyWereForWhatTheyGave() throws Exception {
        s.world().set(x - 1, y, z, Block.COAL_ORE); s.world().set(x + 1, y, z, Block.STONE, 0x0F); say("/survival"); run(100); crush(IRON); run(60); assertEquals(0, left()); restore(false); assertEquals(0, left(), "nothing picked up yet, and it says that it is free"); assertTrue(a.notes.getLast().contains("everything that came out"));
        say("/creative"); pick(); say("/survival"); restore(true); assertEquals(0, left(), "not after a change of mode");
        a.bag.clear(); say("/creative"); say("/clear"); say("/give iron_hammer"); wall(); s.world().set(x - 1, y, z, Block.COAL_ORE); s.world().set(x + 1, y, z, Block.STONE, 0x0F); run(1); crush(IRON); run(1); assertEquals(0, left()); pick(); Map<Integer, Integer> had = all();
        s.world().set(x, y + 1, z, Block.PLANKS); restore(true); assertEquals(1, left(), "something stands there"); s.world().set(x, y + 1, z, Block.AIR);
        restore(true); assertEquals(9, left()); assertEquals(Block.COAL_ORE, s.world().get(x - 1, y, z)); assertEquals(0x0F, s.world().shape(x + 1, y, z)); assertEquals(Block.STONE, a.world.get(x, y, z)); assertEquals(Map.of(), all(), "all of it is paid"); assertEquals(1, a.bag.get(IRON));
        restore(true); assertEquals(9, left()); assertTrue(a.notes.getLast().contains("too late"));
        // Again and again gives no more than once.
        for (int i = 0; i < 5; i++) { crush(IRON); run(1); pick(); assertEquals(had, all()); if (i < 4) { restore(true); assertEquals(9, left()); } }
    }
    @Test void aCloudInTheMiddleOrAtTheSideStays() throws Exception {
        s.world().set(x + 1, y, z, Block.CLOUD); crush(IRON); run(1); assertEquals(1, left()); assertEquals(Block.CLOUD, a.world.get(x + 1, y, z)); assertEquals(Map.of(COBBLE, 8), all()); pick(); restore(true); assertEquals(9, left()); assertEquals(Block.CLOUD, s.world().get(x + 1, y, z)); assertEquals(Map.of(), all());
        s.world().set(x, y, z, Block.CLOUD); crush(IRON); run(60); assertEquals(9, left(), "no rock was struck");
    }
    @Test void thirtySecondsLaterItIsTooLate() throws Exception { crush(IRON); run(1); pick(); run(31 * 20); restore(true); assertEquals(0, left()); assertEquals(Map.of(COBBLE, 9), all()); }
    @Test void whatWasLaidAMomentAgoComesOffAsItWas() throws Exception {
        for (int i = -1; i <= 1; i++) for (int h = -1; h <= 1; h++) s.world().set(x + i, y + h, z, Block.AIR); say("/give stone 9"); say("/survival"); for (int h = -1; h <= 1; h++) for (int i = -1; i <= 1; i++) a.link.send(new ToServer.Place(x + i, y + h, z, Block.STONE.id(), (byte) 1, true)); run(100); assertEquals(9, left()); assertEquals(Map.of(), all());
        crush(IRON); run(15); assertEquals(0, left(), "three light blows"); assertEquals(Map.of(STONE, 9), all());
    }
}
