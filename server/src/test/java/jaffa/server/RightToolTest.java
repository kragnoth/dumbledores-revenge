package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/** Two lumps for the right tool, one for the hand, and no way to gain by laying and digging. */
class RightToolTest {
    @TempDir Path dir; private GameServer s; private GameServerTest.Fake a; private int x, y, z;
    private static final int PICK = Items.of(Items.Material.STONE_PICKAXE), WOOD = Items.of(Items.Material.WOODEN_PICKAXE), HAMMER = Items.of(Items.Material.STONE_HAMMER), SHOVEL = Items.of(Items.Material.IRON_SHOVEL), ORE = Items.of(Block.COPPER_ORE), LUMP = Items.of(Items.Material.COPPER_LUMP), LATER = Rules.TAKE_BACK_SECONDS * Rules.TICKS_PER_SECOND + 5;
    @BeforeEach void open() throws Exception {
        start(); x = (a.x() & ~15) + 8; z = (a.z() & ~15) + 8; y = 102; for (int i = -5; i <= 5; i++) for (int j = -5; j <= 5; j++) for (int h = -2; h <= 5; h++) s.world().set(x + i, y + h, z + j, h == -2 ? Block.STONE : Block.AIR); stand();
    }
    private void start() throws Exception { s = new GameServer(dir, 42); a = new GameServerTest.Fake(s, "a"); run(80); }
    private void stand() throws Exception { a.link.send(new ToServer.Move(x + .5, y - 1, z + 3.5, 0, 0)); run(1); }
    @AfterEach void close() throws Exception { s.close(); }
    private void run(int ticks) throws Exception { for (int i = 0; i < ticks; i++) { s.tick(); a.read(); } }
    private void say(String... lines) throws Exception { for (String l : lines) a.link.send(new ToServer.Say(l)); run(1); }
    private void survivalWith(String... things) throws Exception { say("/creative", "/clear"); for (String t : things) say("/give " + t); say("/survival"); run(5); }
    /** Everything there is of a thing, in the bag and lying about. */
    private int all(int item) { return a.bag.getOrDefault(item, 0) + s.drops().stream().filter(d -> d.item == item).mapToInt(d -> d.count).sum(); }
    private void natural(Block b) { s.world().set(x, y, z, b); }
    private void dig(int item) throws Exception { a.link.send(new ToServer.Dig(x, y, z)); a.link.send(new ToServer.Break(x, y, z, item)); gone(); }
    private void crush(int item) throws Exception { a.link.send(new ToServer.Dig(x, y, z)); a.link.send(new ToServer.Crush(x, y, z, 2, item)); gone(); }
    private void gone() throws Exception { for (int t = 0; s.world().get(x, y, z) != Block.AIR; t++) { run(1); assertTrue(t < 400, "never broke"); } run(1); }
    private void lay() throws Exception { a.link.send(new ToServer.Place(x, y, z, Block.COPPER_ORE.id(), (byte) 1, true)); run(1); assertEquals(Block.COPPER_ORE, s.world().get(x, y, z)); }
    /** Whatever lies about goes into the bag, wherever it fell. */
    private void pick() throws Exception { for (Drop d : s.drops()) { d.wait = 0; d.body.x = x + .5; d.body.y = y - .9; d.body.z = z + 3.5; } run(30); assertTrue(s.drops().isEmpty()); }

    @Test void theToolThatIsReallyInTheBagCounts() throws Exception {
        Object[][] ways = {{0, 1}, {WOOD, 1}, {SHOVEL, 1}, {PICK, 2}, {HAMMER, 2}};
        for (var w : ways) { survivalWith("stone_pickaxe", "wooden_pickaxe", "stone_hammer", "iron_shovel"); s.drops().clear(); natural(Block.COPPER_ORE); dig((int) w[0]); assertEquals(w[1], all(LUMP), Items.name((int) w[0])); s.drops().clear(); }
        survivalWith("wooden_pickaxe"); for (int lie : new int[]{PICK, HAMMER, Items.of(Items.Material.DIAMOND_PICKAXE), 12345, -7}) { natural(Block.COPPER_ORE); dig(lie); assertEquals(1, all(LUMP), "says it has " + lie); s.drops().clear(); }
        survivalWith("stone_pickaxe"); for (Block b : new Block[]{Block.COAL_ORE, Block.TIN_ORE, Block.DIAMOND_ORE}) { natural(b); dig(PICK); assertEquals(2, all(Items.dugUp(b)), b.name()); } natural(Block.IRON_ORE); dig(PICK); assertEquals(1, all(Items.of(Block.IRON_ORE)));
        say("/creative", "/clear", "/give stone_pickaxe"); s.drops().clear(); natural(Block.COPPER_ORE); dig(PICK); assertEquals(1, all(LUMP), "creative stays as it was");
    }
    @Test void laidOreNeverGivesMoreThanItCostNotEvenAfterARestart() throws Exception {
        survivalWith("stone_pickaxe", "stone_hammer", "copper_ore 5");
        lay(); dig(PICK); assertEquals(5, all(ORE), "a moment later it is itself again"); pick(); lay(); crush(HAMMER); assertEquals(5, all(ORE)); pick(); assertEquals(0, all(LUMP));
        lay(); run(LATER); dig(PICK); assertEquals(1, all(LUMP)); pick(); lay(); run(LATER); crush(HAMMER); assertEquals(2, all(LUMP)); pick();
        // Laid while building for free, dug in survival.
        say("/creative"); a.link.send(new ToServer.Place(x, y, z, Block.COPPER_ORE.id())); run(1); say("/survival"); run(5); dig(PICK); assertEquals(3, all(LUMP)); pick();
        lay(); run(LATER); s.close(); start(); stand(); assertEquals(Block.COPPER_ORE, s.world().get(x, y, z)); assertEquals(3, all(LUMP)); dig(PICK); assertEquals(4, all(LUMP)); assertEquals(2, all(ORE));
    }
    @Test void puttingBackCostsExactlyWhatCameOut() throws Exception {
        survivalWith("stone_pickaxe", "stone_hammer", "wooden_hammer"); natural(Block.COPPER_ORE); s.world().set(x + 1, y, z, Block.COAL_ORE); int coal = Items.of(Items.Material.COAL);
        for (int i = 0; i < 4; i++) { crush(HAMMER); assertEquals(2, all(LUMP)); assertEquals(2, all(coal)); if (i == 0) { restore(); assertEquals(Block.AIR, s.world().get(x, y, z), "nothing picked up yet"); } pick(); restore(); assertEquals(Block.COPPER_ORE, s.world().get(x, y, z)); assertEquals(0, all(LUMP)); assertEquals(0, all(coal)); }
        // With one lump missing it stays away.
        crush(HAMMER); pick(); a.link.send(new ToServer.Throw(LUMP, 1, true)); run(1); s.drops().clear(); restore(); assertEquals(Block.AIR, s.world().get(x, y, z)); assertEquals(1, all(LUMP)); assertEquals(2, all(coal));
        // Out with the worse tool, back, and out with the better one: two in all, as if it had been the better one at once.
        survivalWith("stone_pickaxe", "wooden_hammer"); s.drops().clear(); natural(Block.COPPER_ORE); crush(Items.of(Items.Material.WOODEN_HAMMER)); assertEquals(1, all(LUMP)); pick(); restore(); assertEquals(0, all(LUMP)); dig(PICK); assertEquals(2, all(LUMP));
    }
    private void restore() throws Exception { a.link.send(new ToServer.Restore(x, y, z, true)); run(2); }
    @Test void puttingBackLaidOreLeavesItLaid() throws Exception {
        survivalWith("stone_pickaxe", "stone_hammer", "copper_ore 1"); lay(); run(LATER); crush(HAMMER); assertEquals(1, all(LUMP)); pick(); restore(); assertEquals(0, all(LUMP)); assertEquals(Block.COPPER_ORE, s.world().get(x, y, z)); dig(PICK); assertEquals(1, all(LUMP)); assertEquals(0, all(ORE));
    }
    @Test void aBlastGivesNoMoreThanBefore() throws Exception {
        survivalWith("stone_pickaxe"); natural(Block.COPPER_ORE); a.link.send(new ToServer.Hold(PICK)); s.world().set(x, y + 1, z, Block.TNT); a.link.send(new ToServer.Ignite(x, y + 1, z)); run(Rules.FUSE_TICKS + 20); assertEquals(Block.AIR, s.world().get(x, y, z)); assertEquals(0, all(LUMP));
    }
}
