package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.core.Items.Material;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/** Furnace, light, doors, ladders, bed, buckets. */
class EverydayTest {
    @TempDir Path dir;
    private static final int COAL = Items.of(Material.COAL), LUMP = Items.of(Material.COPPER_LUMP), INGOT = Items.of(Material.COPPER_INGOT);
    private GameServer s; private GameServerTest.Fake a; private int x, y, z;

    private void run(int ticks) throws Exception { for (int i = 0; i < ticks; i++) { s.tick(); a.read(); } }
    private void open() throws Exception { s = new GameServer(dir, 42); a = new GameServerTest.Fake(s, "a"); for (int i = 0; i < 400 && a.world.chunks.size() != 49; i++) run(1); }
    /** A stone floor high in the air with the player on it; x, y, z is a free cell three blocks away. */
    @BeforeEach void room() throws Exception {
        open(); x = (a.x() & ~15) + 8; z = (a.z() & ~15) + 8; y = 101;
        for (int i = -7; i < 7; i++) for (int j = -7; j < 7; j++) for (int k = -1; k < 6; k++) s.world().set(x + i, y + k, z + j, k < 0 ? Block.STONE : Block.AIR);
        stand();
    }
    private void stand() throws Exception { a.link.send(new ToServer.Move(x - 2.5, y, z + .5, 0, 0)); run(1); }
    @AfterEach void close() throws Exception { s.close(); }
    private void give(int item, int n) throws Exception { a.link.send(new ToServer.Give(item, n)); run(1); }
    private void place(int px, int py, int pz, Block b, int shape) throws Exception { a.link.send(new ToServer.Place(px, py, pz, b.id(), (byte) 1, true, shape)); run(1); }
    private void use(int px, int py, int pz, int item) throws Exception { a.link.send(new ToServer.Use(px, py, pz, item, true)); run(1); }
    private void stow(int item, int n, boolean in) throws Exception { a.link.send(new ToServer.Stow(x, y, z, item, n, in)); run(1); }
    private int has(int item) { return a.bag.getOrDefault(item, 0); }
    /** Everything of a kind in the bag and on the ground. */
    private int total(int item) { return has(item) + s.drops().stream().filter(d -> d.item == item).mapToInt(d -> d.count).sum(); }
    private static final int COLD = Fittings.of(Block.FURNACE, 3);
    private boolean lit() { return (a.world.shape(x, y, z) & Fittings.LIT) != 0; }

    @Test void aFurnaceSmeltsWithFuelOnlyAndUsesEachFuelFully() throws Exception {
        give(Items.of(Block.FURNACE), 1); give(LUMP, 10); give(COAL, 2); place(x, y, z, Block.FURNACE, COLD); assertEquals(COLD, a.world.shape(x, y, z));
        stow(LUMP, 10, true); run(200); assertFalse(lit(), "no fuel, no fire"); use(x, y, z, 0); assertTrue(a.furnace.open()); assertArrayEquals(new int[]{10, 0, 0}, a.furnace.counts());
        stow(COAL, 2, true); run(2); assertTrue(lit()); assertEquals(1, a.furnace.counts()[1], "one coal is burning");
        run(Items.SMELT_TICKS * 8); assertEquals(8, a.furnace.counts()[2], "a coal is good for eight"); run(Items.SMELT_TICKS * 2 + 5); assertArrayEquals(new int[]{0, 0, 10}, a.furnace.counts());
        assertTrue(lit()); run(Items.SMELT_TICKS * 8); assertFalse(lit()); stow(INGOT, 64, false); assertEquals(10, has(INGOT)); assertEquals(0, total(LUMP) + total(COAL));
    }

    @Test void theFurnaceIsSavedInMidWorkAndWorksWithNobodyNear() throws Exception {
        give(Items.of(Block.FURNACE), 1); give(LUMP, 5); give(COAL, 1); place(x, y, z, Block.FURNACE, COLD); stow(LUMP, 5, true); stow(COAL, 1, true); run(Items.SMELT_TICKS + 40); assertTrue(lit());
        s.close(); open(); stand(); use(x, y, z, 0); assertTrue(lit()); assertArrayEquals(new int[]{4, 0, 1}, a.furnace.counts()); assertTrue(a.furnace.done() > .2, "the piece in work is kept too");
        a.link.send(new ToServer.Move(x + 3000, y, z, 0, 0)); run(Items.SMELT_TICKS * 8 + 200); assertNull(s.world().chunkAt(x, z) == null ? null : a.world.chunkAt(x, z));
        a.link.send(new ToServer.Move(x - 2.5, y, z + .5, 0, 0)); for (int i = 0; i < 400 && a.world.chunkAt(x, z) == null; i++) run(1); run(5); use(x, y, z, 0);
        assertArrayEquals(new int[]{0, 0, 5}, a.furnace.counts()); assertFalse(lit(), "it went out while the land was away");
    }

    @Test void breakingAFurnaceLosesAndGainsNothing() throws Exception {
        give(Items.of(Block.FURNACE), 1); give(LUMP, 7); give(Items.of(Block.PLANKS), 3); place(x, y, z, Block.FURNACE, COLD); stow(LUMP, 7, true); stow(Items.of(Block.PLANKS), 3, true); run(3);
        a.link.send(new ToServer.Break(x, y, z)); run(1); assertEquals(1, total(Items.of(Block.FURNACE))); assertEquals(7, total(LUMP)); assertEquals(2, total(Items.of(Block.PLANKS)), "one was already burning");
        run(60); assertEquals(Block.AIR, a.world.get(x, y, z));
    }

    @Test void funnelsFeedAFurnaceAndTakeOnlyWhatIsDone() throws Exception {
        s.world().set(x, y, z, Block.AIR); give(Items.of(Block.FURNACE), 1); place(x, y, z, Block.FURNACE, COLD); give(LUMP, 1); give(COAL, 1); give(Items.of(Block.FUNNEL_IN), 1); give(Items.of(Block.FUNNEL_OUT), 1);
        place(x, y + 1, z, Block.FUNNEL_IN, 0); place(x, y, z + 1, Block.FUNNEL_OUT, 0);
        for (int item : new int[]{LUMP, COAL}) { Drop d = new Drop(-item, item, 1); d.body.x = x + .5; d.body.y = y + 2.1; d.body.z = z + .5; d.wait = 999; s.drops().add(d); }
        run(Items.SMELT_TICKS + 60); assertEquals(1, s.drops().stream().filter(d -> d.item == INGOT).mapToInt(d -> d.count).sum(), "out came one ingot"); assertEquals(1, total(LUMP) + total(COAL) - 1, "what was not fed is still in the bag");
    }

    @Test void doorsOpenWithBothHalvesAndFallAsOne() throws Exception {
        int door = Items.of(Block.DOOR), shape = Fittings.of(Block.DOOR, 3); give(door, 1); place(x, y, z, Block.DOOR, shape);
        assertEquals(0, has(door)); assertEquals(Block.DOOR, a.world.get(x, y + 1, z)); assertEquals(shape | Fittings.FAR, a.world.shape(x, y + 1, z));
        for (int half = 0; half < 2; half++) { use(x, y + half, z, 0); for (int k = 0; k < 2; k++) assertEquals(half == 0, (a.world.shape(x, y + k, z) & Fittings.OPEN) != 0); }
        a.link.send(new ToServer.Break(x, y + 1, z)); run(1); assertEquals(Block.AIR, a.world.get(x, y, z)); assertEquals(1, total(door), "one door, whichever half was dug"); run(60);
        a.link.send(new ToServer.Give(door, 1)); run(1); int had = total(door); place(x, y, z, Block.DOOR, shape); a.link.send(new ToServer.Break(x, y - 1, z)); run(1);
        assertEquals(Block.AIR, a.world.get(x, y, z)); assertEquals(Block.AIR, a.world.get(x, y + 1, z)); assertEquals(had, total(door), "the ground went, the door dropped once");
    }

    @Test void whatHangsOnSomethingPopsOffOnceAndComesBackAsItself() throws Exception {
        for (int i = 0; i < 4; i++) s.world().set(x, y + i, z, Block.STONE);
        Block[] kinds = {Block.TORCH, Block.LADDER, Block.LANTERN, Block.BED}; int[] shapes = {Fittings.of(Block.TORCH, 2), Fittings.of(Block.LADDER, 2), Fittings.of(Block.LANTERN, 0), Fittings.of(Block.BED, 4)}; int[][] at = {{x - 1, y + 1, z, x, y + 1, z}, {x - 1, y + 2, z, x, y + 2, z}, {x, y, z - 2, x, y - 1, z - 2}, {x + 1, y, z + 1, x + 1, y - 1, z + 2}};
        for (int i = 0; i < 4; i++) {
            int item = Items.of(kinds[i]); give(item, 1); place(at[i][0], at[i][1], at[i][2], kinds[i], shapes[i]); assertEquals(kinds[i], a.world.get(at[i][0], at[i][1], at[i][2]), kinds[i].name()); assertEquals(0, has(item));
            a.link.send(new ToServer.Break(at[i][3], at[i][4], at[i][5])); run(1); assertEquals(Block.AIR, a.world.get(at[i][0], at[i][1], at[i][2]), kinds[i] + " still hangs there"); assertEquals(1, total(item), kinds[i].name());
        }
        assertEquals(Block.AIR, a.world.get(x + 1, y, z + 2), "the head of the bed too");
        // Nothing is left behind for something that never stood.
        give(Items.of(Block.TORCH), 1); int torches = total(Items.of(Block.TORCH)); place(x + 3, y + 3, z + 3, Block.TORCH, Fittings.of(Block.TORCH, 0)); assertEquals(Block.AIR, a.world.get(x + 3, y + 3, z + 3)); assertEquals(torches, total(Items.of(Block.TORCH)));
        place(x + 2, y, z - 2, Block.TORCH, Fittings.of(Block.LADDER, 0)); place(x + 2, y, z - 2, Block.TORCH, 0); place(x + 2, y, z - 2, Block.TORCH, 0x0F); assertEquals(Block.AIR, a.world.get(x + 2, y, z - 2));
    }

    @Test void takenBackAtOnceEveryNewBlockIsItselfAgainAndLaterOresAreLumps() throws Exception {
        Map<Block, Integer> ways = new LinkedHashMap<>(); for (Block b : new Block[]{Block.GLASS, Block.COPPER_ORE, Block.TIN_ORE, Block.DIAMOND_ORE}) ways.put(b, 0); ways.put(Block.FURNACE, COLD); ways.put(Block.TORCH, Fittings.of(Block.TORCH, 0)); ways.put(Block.LANTERN, Fittings.of(Block.LANTERN, 0)); ways.put(Block.DOOR, Fittings.of(Block.DOOR, 3)); ways.put(Block.BED, Fittings.of(Block.BED, 4));
        for (var e : ways.entrySet()) { int item = Items.of(e.getKey()); give(item, 1); int had = total(item); place(x, y, z, e.getKey(), e.getValue()); assertEquals(had - 1, total(item)); a.link.send(new ToServer.Break(x, y, z)); run(1); assertEquals(had, total(item), e.getKey().name()); s.drops().clear(); }
        give(Items.of(Block.COPPER_ORE), 1); place(x, y, z, Block.COPPER_ORE, 0); run(Rules.TAKE_BACK_SECONDS * Rules.TICKS_PER_SECOND + 5); a.link.send(new ToServer.Break(x, y, z)); run(1); assertEquals(1, total(LUMP));
    }

    @Test void bucketsMoveWaterWithoutMakingBuckets() throws Exception {
        int empty = Items.of(Material.BUCKET), full = Items.of(Material.BUCKET_WATER); give(empty, 2); s.world().set(x, y - 1, z, Block.WATER); use(x, y - 1, z, empty); assertEquals(1, has(empty)); assertEquals(1, has(full)); assertEquals(Block.AIR, s.world().get(x, y - 1, z));
        use(x, y - 1, z, empty); assertEquals(1, has(empty), "nothing there to fill it with"); use(x, y - 1, z, full); assertEquals(Block.WATER, s.world().get(x, y - 1, z)); assertEquals(2, has(empty)); assertEquals(0, has(full));
        use(x, y - 1, z, full); assertEquals(2, has(empty), "there was no full one"); use(x + 1, y - 1, z, Items.of(Material.BUCKET_LAVA)); assertEquals(Block.STONE, s.world().get(x + 1, y - 1, z));
    }

    @Test void theBedIsWhereYouComeBack() throws Exception {
        give(Items.of(Block.BED), 1); place(x, y, z, Block.BED, Fittings.of(Block.BED, 4)); use(x, y, z + 1, 0); s.close(); open();
        a.link.send(new ToServer.Move(x + 40, y, z, 0, 0)); a.link.send(new ToServer.Say("/home")); run(2); assertEquals(x + .5, a.moved.x()); assertEquals(z + 1.5, a.moved.z());
        stand(); a.link.send(new ToServer.Break(x, y, z)); run(1); a.link.send(new ToServer.Say("/home")); run(2); assertNotEquals(x + .5, a.moved.x(), "the bed is gone"); assertTrue(a.notes.stream().anyMatch(n -> n.contains("gone")));
    }

    @Test void explosionsAndWaterLeaveNoHalvesAndNoExtras() throws Exception {
        int door = Items.of(Block.DOOR); give(door, 1); place(x, y, z, Block.DOOR, Fittings.of(Block.DOOR, 3)); s.world().set(x + 1, y, z, Block.TNT); a.link.send(new ToServer.Ignite(x + 1, y, z)); run(Rules.FUSE_TICKS + 5);
        for (int i = 0; i < 2; i++) assertEquals(Block.AIR, a.world.get(x, y + i, z)); assertTrue(total(door) <= 1);
        int torch = Items.of(Block.TORCH); give(torch, 1); int px = x - 3, pz = z - 3; a.link.send(new ToServer.Move(px + 1.5, y, pz + 1.5, 0, 0)); run(1); place(px, y, pz, Block.TORCH, Fittings.of(Block.TORCH, 0)); assertEquals(Block.TORCH, a.world.get(px, y, pz));
        use(px, y + 1, pz, 0); a.link.send(new ToServer.Place(px, y + 1, pz, Block.WATER.id())); run(40); assertEquals(Block.WATER, a.world.get(px, y, pz).fluid()); assertEquals(1, total(torch), "the water washed it off");
    }

    @Test void aPlacedLeafStaysWhenTheTreeBesideItGoes() throws Exception {
        for (int i = 0; i < 4; i++) s.world().set(x, y + i, z, Block.LOG); s.world().set(x + 1, y + 3, z, Block.LEAVES); give(Items.of(Block.LEAVES), 1); place(x, y + 3, z + 1, Block.LEAVES, 0);
        assertEquals(Shapes.PLACED, a.world.shape(x, y + 3, z + 1)); a.link.send(new ToServer.Break(x, y, z)); run(100); assertEquals(Block.LEAVES, a.world.get(x, y + 3, z + 1), "what a player laid stays");
    }

    @Test void aTorchOnTheFrontOfAFurnaceStaysWhenItLights() throws Exception {
        give(Items.of(Block.FURNACE), 1); give(Items.of(Block.TORCH), 1); give(LUMP, 1); give(COAL, 1); place(x, y, z, Block.FURNACE, COLD); place(x - 1, y, z, Block.TORCH, Fittings.of(Block.TORCH, 2)); assertEquals(Block.TORCH, a.world.get(x - 1, y, z));
        stow(LUMP, 1, true); stow(COAL, 1, true); run(5); assertTrue(lit()); assertEquals(Block.TORCH, a.world.get(x - 1, y, z)); run(Items.SMELT_TICKS * 8 + 10); assertFalse(lit()); assertEquals(Block.TORCH, a.world.get(x - 1, y, z)); assertEquals(0, total(Items.of(Block.TORCH)));
    }

    @Test void whateverTakesThePlaceOfACropLeavesWhatItWasWorth() throws Exception {
        int wheat = Items.of(Material.WHEAT), seeds = Items.of(Material.WHEAT_SEEDS); give(Items.of(Block.TORCH), 9); give(Items.of(Block.DOOR), 9); give(Items.of(Material.BUCKET_WATER), 9);
        for (int way = 0; way < 3; way++) for (int left : new int[]{0, 2}) {
            for (int k = 0; k < 3; k++) s.world().set(x, y + k, z, Block.AIR); s.drops().clear(); s.world().set(x, y - 1, z, Block.FARMLAND); s.world().set(x, y, z, Block.WHEAT_CROP, left); int grain = has(wheat), seed = has(seeds);
            if (way == 0) place(x, y, z, Block.TORCH, Fittings.of(Block.TORCH, 0)); else if (way == 1) place(x, y, z, Block.DOOR, Fittings.of(Block.DOOR, 3)); else use(x, y, z, Items.of(Material.BUCKET_WATER));
            assertFalse(s.world().get(x, y, z).crop(), "way " + way); assertEquals(left == 0 ? 2 : 0, total(wheat) - grain, "way " + way + ", " + left + " steps left"); int got = total(seeds) - seed; assertTrue(left == 0 ? got >= 1 && got <= 3 : got == 1, "seeds " + got);
        }
    }
}
