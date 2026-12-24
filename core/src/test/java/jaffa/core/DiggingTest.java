package jaffa.core;

import static jaffa.core.Items.Tool.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class DiggingTest {
    /** Seconds with a bare hand, then with wood, stone and iron. */
    private static void takes(Block b, Items.Tool right, double... seconds) {
        assertEquals(right, b.tool()); assertEquals(seconds[0], Digging.seconds(b, NONE, 0), 1e-9, b + " by hand");
        for (int tier = 1; tier <= 3; tier++) assertEquals(seconds[tier], Digging.seconds(b, right, tier), 1e-9, b + " tier " + tier);
    }
    @Test void commonBlocksTakeTheirTime() {
        takes(Block.STONE, PICKAXE, 3.6, 1.5, .9, .6); takes(Block.IRON_ORE, PICKAXE, 4.8, 2.4, 1.5, .9); takes(Block.OBSIDIAN, PICKAXE, 18, 12, 7.5, 3.6);
        takes(Block.DIRT, SHOVEL, .9, .6, .6, .3); takes(Block.GRAVEL, SHOVEL, 1.2, .9, .6, .3); takes(Block.LOG, AXE, 3, 1.8, 1.2, .6); takes(Block.PLANKS, AXE, 1.8, 1.2, .9, .6);
        takes(Block.LEAVES, HOE, .6, .3, .3, .3);
        for (Block b : new Block[]{Block.ROSE, Block.VINES, Block.LILY_PAD, Block.FIRE_CRYSTAL, Block.TNT}) assertEquals(.3, Digging.seconds(b, NONE, 0), 1e-9, b.name());
    }
    @Test void everythingBreaksByHandInWholeSwingsExceptWhatNeverBreaks() {
        for (Block b : Block.values()) {
            double s = Digging.seconds(b, NONE, 0); if (!b.breakable()) { assertEquals(Double.POSITIVE_INFINITY, s, b.name()); assertEquals(0, Digging.swings(b, PICKAXE, 3)); continue; }
            assertTrue(s >= .3 - 1e-9 && s <= 18 + 1e-9, b + " takes " + s); assertEquals(Math.rint(s / .3), s / .3, 1e-9, b.name());
        }
        for (Block b : new Block[]{Block.AIR, Block.WATER, Block.LAVA_2, Block.BEDROCK}) assertEquals(0, Digging.swings(b, NONE, 0));
    }
    @Test void aBetterToolIsNeverSlowerAndTheWrongOneIsLikeAHand() {
        for (Block b : Block.values()) if (b.breakable()) for (Items.Tool t : Items.Tool.values()) {
            int before = Digging.swings(b, NONE, 0), hand = before;
            for (int tier = 0; tier <= 3; tier++) { int n = Digging.swings(b, t, tier); if (!Digging.matter(b).suits(t)) assertEquals(hand, n, b + " with " + t); else assertTrue(n >= Digging.swings(b, b.tool(), tier), b + ": nothing beats the right tool"); assertTrue(n <= before, b + " with " + t + " " + tier); before = n; }
            if (t != NONE && t == b.tool() && hand > 1) assertTrue(Digging.swings(b, t, 1) < hand, b + ": even a wooden " + t + " helps");
        }
    }
    @Test void aNewPlayerGetsToAStonePickaxeInHalfAMinuteOfDigging() {
        double wood = 3 * Digging.seconds(Block.LOG, NONE, 0), stone = 3 * Digging.seconds(Block.STONE, Items.of(Items.Material.WOODEN_PICKAXE)); assertTrue(wood + stone < 30, wood + " + " + stone);
        assertTrue(Digging.seconds(Block.STONE, NONE, 0) < 5, "buried without tools");
    }
    @Test void aHammerIsForNineAndAPickaxeForOne() {
        World w = new World(); w.put(new Chunk(0, 0)); for (int x = 0; x < 9; x++) for (int y = 0; y < 9; y++) for (int z = 0; z < 9; z++) w.set(x, y, z, Block.STONE);
        Items.Material[] picks = {Items.Material.WOODEN_PICKAXE, Items.Material.STONE_PICKAXE, Items.Material.IRON_PICKAXE, Items.Material.DIAMOND_PICKAXE}, hammers = {Items.Material.WOODEN_HAMMER, Items.Material.STONE_HAMMER, Items.Material.IRON_HAMMER, Items.Material.DIAMOND_HAMMER};
        for (int i = 0; i < 4; i++) {
            double pick = Digging.seconds(Block.STONE, Items.of(picks[i])), one = Digging.seconds(Block.STONE, Items.of(hammers[i])); assertTrue(one > pick && one <= 2 * pick, "one block: " + one);
            for (int axis = 0; axis < 3; axis++) { var c = Hammer.cells(w, 4, 4, 4, axis); assertEquals(9, c.size()); assertArrayEquals(new int[]{4, 4, 4}, c.getFirst()); for (int[] o : c) assertEquals(4, o[axis]); assertEquals(3 * pick, Hammer.blows(w, c, Items.of(hammers[i]), k -> false) * Digging.SWING, 1e-9); }
        }
        // The slowest of them sets the pace, and what is no rock stays out of it.
        w.set(5, 5, 4, Block.IRON_ORE); assertEquals(9, Hammer.blows(w, Hammer.cells(w, 4, 4, 4, 2), Items.of(Items.Material.IRON_HAMMER), k -> false));
        Block[] no = {Block.DIRT, Block.LOG, Block.PLANKS, Block.CHEST, Block.FURNACE, Block.OBSIDIAN, Block.CLOUD, Block.HOT_METEOR}; for (int i = 0; i < 8; i++) { int k = i < 4 ? i : i + 1; w.set(3 + k % 3, 3 + k / 3, 4, no[i]); } assertEquals(1, Hammer.cells(w, 4, 4, 4, 2).size());
        assertFalse(Hammer.crushes(Block.BEDROCK));
        for (Block b : no) { w.set(4, 4, 4, b); assertTrue(Hammer.cells(w, 4, 4, 4, 2).isEmpty(), b.name()); }
    }
    @Test void itemsAndOddTiersAreUnderstood() {
        assertEquals(.6, Digging.seconds(Block.STONE, Items.of(Items.Material.IRON_PICKAXE)), 1e-9); assertEquals(1.2, Digging.seconds(Block.LOG, Items.of(Items.Material.STONE_AXE)), 1e-9);
        for (int item : new int[]{0, Items.of(Block.DIRT), Items.of(Items.Material.CHISEL)}) assertEquals(3.6, Digging.seconds(Block.STONE, item), 1e-9);
        assertEquals(Digging.swings(Block.STONE, PICKAXE, 4), Digging.swings(Block.STONE, PICKAXE, 9), "beyond the best known it stays the best"); assertEquals(2, Digging.swings(Block.STONE, PICKAXE, 3)); assertEquals(12, Digging.swings(Block.STONE, PICKAXE, -1));
    }
    @Test void thePauseIsAFifthWithinLimits() {
        assertEquals(.06, Digging.pause(.3), 1e-9); assertEquals(.18, Digging.pause(.9), 1e-9); assertEquals(.3, Digging.pause(3), 1e-9); assertEquals(.05, Digging.pause(.1), 1e-9); assertEquals(.3, Digging.pause(18), 1e-9);
    }
    @Test void toolsWorkOnWhatTheyAreMadeFor() {
        for (Block b : new Block[]{Block.LOG, Block.PLANKS, Block.CHEST, Block.WATER_WHEEL, Block.LEAVES, Block.CACTUS}) assertTrue(Digging.seconds(b, AXE, 2) < Digging.seconds(b, NONE, 0), "axe on " + b);
        for (Block b : new Block[]{Block.STONE, Block.IRON_ORE, Block.PRESS, Block.GRAVEL}) assertTrue(Digging.seconds(b, PICKAXE, 2) < Digging.seconds(b, NONE, 0), "pickaxe on " + b);
        for (Block b : new Block[]{Block.DIRT, Block.SAND, Block.SNOW, Block.GRAVEL, Block.FARMLAND}) assertTrue(Digging.seconds(b, SHOVEL, 2) < Digging.seconds(b, NONE, 0), "shovel on " + b);
        assertTrue(Digging.swings(Block.GRAVEL, SHOVEL, 3) < Digging.swings(Block.GRAVEL, PICKAXE, 3), "a pickaxe only helps in gravel"); assertEquals(HOE, Block.LEAVES.tool()); assertEquals(AXE, Block.COG.tool());
        assertEquals(12, Digging.swings(Block.STONE, AXE, 3)); assertEquals(10, Digging.swings(Block.LOG, PICKAXE, 3)); assertEquals(3, Items.tier(Items.of(Items.Material.IRON_HOE)));
        for (Block b : Block.values()) assertEquals(b.breakable(), Digging.matter(b) != Digging.Matter.NONE, b.name());
    }
    @Test void onlyTheRightToolGetsMoreAndOnlyOutOfNaturalOre() {
        Set<String> two = Set.of("stone_pickaxe", "iron_pickaxe", "bronze_pickaxe", "diamond_pickaxe", "stone_hammer", "iron_hammer", "bronze_hammer", "diamond_hammer"); int more = 0;
        for (Block b : Block.values()) for (int item : Items.all()) {
            int[] hand = Digging.gives(b, 0, 0), with = Digging.gives(b, 0, item), laid = Digging.gives(b, Shapes.PLACED, item); String what = b + " with " + Items.name(item);
            if (hand == null) { assertNull(with, what); continue; }
            assertEquals(Items.dugUp(b), with[0], what); assertEquals(1, hand[1], what); boolean rich = (b == Block.COAL_ORE || b == Block.COPPER_ORE || b == Block.TIN_ORE || b == Block.DIAMOND_ORE) && two.contains(Items.name(item));
            assertEquals(rich ? 2 : 1, with[1], what); assertEquals(1, laid[1], what); if (rich) more++;
        }
        assertEquals(32, more); assertArrayEquals(new int[]{Items.pieces(Block.COBBLESTONE), 4}, Digging.gives(Block.STONE, 0x0F, Items.of(Items.Material.IRON_PICKAXE)));
        assertArrayEquals(new int[]{Items.of(Block.COPPER_ORE), 1}, Digging.returns(Block.COPPER_ORE, Shapes.PLACED)); assertArrayEquals(new int[]{Items.pieces(Block.STONE), 4}, Digging.returns(Block.STONE, 0x0F));
    }
    /** Else laying and digging would never end. */
    @Test void nothingMakesOreOutOfLumps() { for (Items.Recipe r : Items.recipes()) assertFalse(Digging.lumpy(Items.block(r.out().item())), Items.name(r.out().item())); }
}
