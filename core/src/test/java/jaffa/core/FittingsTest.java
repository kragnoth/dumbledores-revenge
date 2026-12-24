package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.Items.Material;
import java.util.*;
import org.junit.jupiter.api.Test;

class FittingsTest {
    private static World room() {
        World w = new World(); w.put(new Chunk(0, 0));
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) { w.set(x, 10, z, Block.STONE); w.set(x, 15, z, Block.STONE); }
        for (int y = 11; y < 15; y++) for (int i = 0; i < 16; i++) { w.set(0, y, i, Block.STONE); w.set(15, y, i, Block.STONE); w.set(i, y, 0, Block.STONE); w.set(i, y, 15, Block.STONE); }
        return w;
    }
    private static World.Hit floor(int x, int z) { return new World.Hit(x, 10, z, 0, 1, 0); }
    private static void put(World w, Placing.Plan p, Block b) { w.set(p.x(), p.y(), p.z(), b, p.shape()); int[] d = Fittings.partner(p.shape()); if (d != null) w.set(p.x() + d[0], p.y() + d[1], p.z() + d[2], b, p.shape() | Fittings.FAR); }

    @Test void theyGoWhereTheyWereClicked() {
        World w = room();
        assertEquals(Fittings.of(Block.TORCH, 0), Fittings.plan(w, floor(5, 5), 0, -1, Block.TORCH).shape());
        Placing.Plan wall = Fittings.plan(w, new World.Hit(0, 12, 5, 1, 0, 0), -1, 0, Block.TORCH); assertEquals(1, wall.x()); assertEquals(3, Fittings.side(wall.shape()));
        assertEquals(1, Fittings.side(Fittings.plan(w, new World.Hit(5, 15, 5, 0, -1, 0), 0, -1, Block.LANTERN).shape()), "a lantern hangs from the ceiling");
        assertNull(Fittings.plan(w, floor(7, 7), 0, -1, Block.LADDER), "nothing to lean on"); assertEquals(5, Fittings.side(Fittings.plan(w, new World.Hit(5, 12, 0, 0, 0, 1), 0, -1, Block.LADDER).shape()));
        assertEquals(4, Fittings.side(Fittings.plan(w, floor(5, 5), 0, -1, Block.FURNACE).shape()), "it looks at the player, who looks north");
        assertNull(Fittings.plan(w, new World.Hit(5, 13, 0, 0, 0, 1), 0, -1, Block.DOOR), "no floor and no room");
        // Two doors side by side open away from each other.
        Placing.Plan a = Fittings.plan(w, floor(5, 5), 0, -1, Block.DOOR); put(w, a, Block.DOOR); Placing.Plan b = Fittings.plan(w, floor(6, 5), 0, -1, Block.DOOR); put(w, b, Block.DOOR);
        assertEquals(4, Fittings.panel(a.shape())); assertEquals(3, Fittings.panel(a.shape() | Fittings.OPEN)); assertEquals(2, Fittings.panel(b.shape() | Fittings.OPEN));
        assertTrue(Fittings.holds(w, 5, 11, 5) && Fittings.holds(w, 5, 12, 5)); w.set(5, 12, 5, Block.AIR); assertFalse(Fittings.holds(w, 5, 11, 5));
    }

    @Test void aClosedDoorStopsAndAnOpenOneLetsThrough() {
        World w = room(); Placing.Plan p = Fittings.plan(w, floor(5, 5), 0, -1, Block.DOOR);
        for (int x = 1; x < 15; x++) if (x != 5) for (int y = 11; y < 15; y++) w.set(x, y, 5, Block.STONE);
        for (int y = 13; y < 15; y++) w.set(5, y, 5, Block.STONE);
        for (int open : new int[]{0, Fittings.OPEN}) {
            for (int far : new int[]{0, Fittings.FAR}) w.set(5, far == 0 ? 11 : 12, 5, Block.DOOR, p.shape() | far | open);
            Body b = new Body(.6, 1.8); b.x = 5.5; b.y = 11; b.z = 8; b.step = .55; b.onGround = true; for (int i = 0; i < 120; i++) { b.vz = -4; b.vy = -1; b.move(w, 1 / 60.0); }
            assertEquals(open != 0, b.z < 5, "open " + open + ", ended at " + b.z);
        }
    }

    @Test void onlyRealWaysOfStandingAreLegalAndShapesCopeWithAll() {
        for (Block b : Block.values()) { int n = 0; for (int s = 0; s <= 0x3FFF; s++) if (Fittings.legal(b, s)) { n++; assertFalse(Shapes.legal(s), "not for cut blocks"); assertTrue(Shapes.boxes(s).length > 0); assertEquals(s, Shapes.turn(s, 1, true)); assertEquals("", Shapes.name(s)); for (int side = 0; side < 6; side++) Shapes.cover(s, side); } assertEquals(switch (b) { case TORCH -> 5; case LANTERN -> 2; case LADDER -> 4; case DOOR -> 32; case BED, FURNACE -> 8; default -> 0; }, n, b.name()); }
        int cold = Fittings.of(Block.FURNACE, 4); assertEquals(15, Shapes.cover(cold, 4)); assertEquals(0, Shapes.cover(cold | Fittings.LIT, 4)); assertEquals(15, Shapes.cover(cold | Fittings.LIT, 1));
        assertEquals(0, Fittings.light(Block.FURNACE, cold)); assertTrue(Fittings.light(Block.FURNACE, cold | Fittings.LIT) > 0);
        assertTrue(Block.values().length <= Items.FIRST_MATERIAL, "a block number must fit below the materials");
    }

    @Test void noTwoRecipesLookAlikeAndEverythingNewCanBeGot() {
        List<Items.Recipe> all = Items.recipes().stream().filter(r -> r.method() == Items.Method.CRAFT).toList(); Set<String> seen = new HashSet<>();
        for (Items.Recipe r : all) { int[][] m = Arrays.stream(r.grid()).map(row -> { int[] q = new int[row.length]; for (int i = 0; i < q.length; i++) q[i] = row[q.length - 1 - i]; return q; }).toArray(int[][]::new); assertTrue(seen.add(Arrays.deepToString(r.grid())), "twice: " + Items.name(r.out().item())); if (!Arrays.deepEquals(m, r.grid())) assertTrue(seen.add(Arrays.deepToString(m)), "mirrored: " + Items.name(r.out().item())); assertEquals(r.out(), Items.craft(r.grid())); }
        Set<Integer> made = new HashSet<>(); for (Items.Recipe r : Items.recipes()) made.add(r.out().item());
        List<Integer> want = new ArrayList<>(); for (Block b : new Block[]{Block.FURNACE, Block.TORCH, Block.LANTERN, Block.DOOR, Block.LADDER, Block.BED, Block.GLASS}) want.add(Items.of(b));
        for (Material m : Material.values()) if (m.ordinal() >= Material.COPPER_LUMP.ordinal()) want.add(Items.of(m));
        // Cooked meat waits for animals to give some, wool is shorn; full buckets are filled in the world, and dishes are cooked.
        for (Material m : new Material[]{Material.COOKED_MEAT, Material.WOOL, Material.BUCKET_WATER, Material.BUCKET_LAVA, Material.BAKED_APPLE, Material.GOLDEN_BAKED_APPLE, Material.JAM, Material.PORRIDGE, Material.SOUP, Material.ODD_BROTH, Material.HEARTY_STEW, Material.FRIED_GREENS, Material.GOLDEN_GREENS}) want.remove((Integer) Items.of(m));
        for (int i : want) { assertTrue(Items.valid(i)); assertTrue(Items.all().contains(i)); assertTrue(made.contains(i), "no way to get " + Items.name(i)); }
    }

    @Test void newToolsKnowWhatTheyAreAndOldOnesDidNotChange() {
        assertEquals(List.of(1, 2, 3, 3, 4), java.util.stream.Stream.of(Material.WOODEN_AXE, Material.STONE_AXE, Material.IRON_AXE, Material.BRONZE_AXE, Material.DIAMOND_AXE).map(m -> Items.tier(Items.of(m))).toList());
        for (Material m : Material.values()) { String n = m.name(); Items.Tool t = Items.tool(Items.of(m)), want = Items.Tool.NONE; for (Items.Tool k : Items.Tool.values()) if (n.endsWith("_" + k)) want = k; assertEquals(want, t, n); assertEquals(t == Items.Tool.NONE, Items.tier(Items.of(m)) == 0, n); }
    }

    @Test void oresLieAtTheirDepthsAndTheRestOfTheLandStayed() {
        Terrain t = new Terrain(42); Map<Block, int[]> n = new EnumMap<>(Block.class);
        for (int cx = 40; cx < 56; cx++) for (int cz = 40; cz < 56; cz++) { Chunk c = t.generate(cx, cz); for (int i = 0; i < Chunk.VOLUME; i++) { int y = i >> 8; int[] v = n.computeIfAbsent(Block.of(c.blocks[i]), k -> new int[]{0, 999, 0}); v[0]++; v[1] = Math.min(v[1], y); v[2] = Math.max(v[2], y); } }
        int coal = n.get(Block.COAL_ORE)[0], copper = n.get(Block.COPPER_ORE)[0], tin = n.get(Block.TIN_ORE)[0], diamond = n.get(Block.DIAMOND_ORE)[0];
        assertTrue(coal > copper && copper > tin && tin > diamond * 3 && diamond > 256, coal + " " + copper + " " + tin + " " + diamond); assertTrue(n.get(Block.DIAMOND_ORE)[2] <= 22, "diamond lies deep");
    }

    @Test void fittingsNeverCountAsWholeBlocksAndPlacedLeavesAlwaysDo() {
        assertTrue(Shapes.whole(Shapes.PLACED)); assertFalse(Shapes.fitting(Shapes.PLACED)); assertEquals(8, Shapes.volume(Shapes.PLACED)); assertArrayEquals(new float[]{0, 0, 0, 1, 1, 1}, Shapes.boxes(Shapes.PLACED)[0]);
        for (int side = 0; side < 6; side++) assertEquals(15, Shapes.cover(Shapes.PLACED, side));
        for (Block b : Block.values()) for (int s = 0; s <= 0x7FFF; s++) if (Fittings.legal(b, s)) {
            assertTrue(Shapes.fitting(s) && !Shapes.whole(s) && !Shapes.grown(s) && !Shapes.ground(s) && !Shapes.slope(s) && !Shapes.post(s), b + " " + Integer.toHexString(s));
            assertArrayEquals(Fittings.boxes(s), Shapes.boxes(s)); if (b != Block.FURNACE) for (int side = 0; side < 6; side++) assertEquals(0, Shapes.cover(s, side), b + " hides nothing");
        }
        for (int s = 0; s <= 0x7FFF; s++) assertFalse(Shapes.whole(s) && Shapes.fitting(s));
    }
    @Test void aTorchStandsOnlyOnTheFlatAndFullSidesOfANaturalSlope() {
        World w = room(); int rise = Placing.ramp(2, 0, 2, 0) | Shapes.NATURAL; w.set(6, 11, 6, Block.GRASS, rise); assertTrue(Shapes.ground(rise)); int floor = Fittings.of(Block.TORCH, 0);
        assertFalse(Fittings.fits(w, 6, 12, 6, Block.TORCH, floor), "not on the slant");
        assertTrue(Fittings.fits(w, 7, 11, 6, Block.TORCH, Fittings.of(Block.TORCH, 3)), "on its high side"); assertFalse(Fittings.fits(w, 5, 11, 6, Block.TORCH, Fittings.of(Block.TORCH, 2)), "not on its low side"); assertFalse(Fittings.fits(w, 6, 11, 7, Block.TORCH, Fittings.of(Block.TORCH, 5)), "nor on the slanting one");
        assertTrue(Fittings.fits(w, 5, 11, 6, Block.TORCH, floor), "beside it, on the stone"); w.set(6, 11, 6, Block.LEAVES, Shapes.PLACED); assertTrue(Fittings.fits(w, 6, 12, 6, Block.TORCH, floor), "a leaf somebody laid is a block");
    }

    @Test void toolsAndBlocksKeepTheirDiggingTimes() {
        int[] pick = java.util.stream.Stream.of(Material.WOODEN_PICKAXE, Material.STONE_PICKAXE, Material.IRON_PICKAXE, Material.BRONZE_PICKAXE, Material.DIAMOND_PICKAXE).mapToInt(m -> Items.of(m)).toArray();
        for (Block b : Block.values()) {
            int[] n = Arrays.stream(pick).map(i -> Digging.swings(b, Items.tool(i), Items.tier(i))).toArray(); assertTrue(n[0] >= n[1] && n[1] >= n[2] && n[2] == n[3] && n[3] >= n[4], b + " " + Arrays.toString(n)); assertEquals(b.breakable(), n[4] > 0, b.name());
        }
        assertEquals(Digging.swings(Block.STONE, Items.Tool.PICKAXE, 2), Digging.swings(Block.COPPER_ORE, Items.Tool.PICKAXE, 2)); assertEquals(Digging.swings(Block.IRON_ORE, Items.Tool.PICKAXE, 2), Digging.swings(Block.DIAMOND_ORE, Items.Tool.PICKAXE, 2));
        assertTrue(Digging.swings(Block.OBSIDIAN, Items.Tool.PICKAXE, 4) < Digging.swings(Block.OBSIDIAN, Items.Tool.PICKAXE, 3)); assertEquals(1, Digging.swings(Block.TORCH, Items.Tool.NONE, 0)); assertEquals(1, Digging.swings(Block.GLASS, Items.Tool.NONE, 0));
        assertEquals(List.of(1, 2, 3), java.util.stream.Stream.of(Material.WOODEN_HOE, Material.STONE_HOE, Material.IRON_HOE).map(m -> Items.tier(Items.of(m))).toList());
        int bronze = Items.of(Material.BRONZE_INGOT), diamond = Items.of(Material.DIAMOND), wheat = Items.of(Material.WHEAT); for (Items.Recipe r : Items.recipes()) if (r.needs().containsKey(bronze) || r.needs().containsKey(diamond)) assertTrue(r.out().item() < Items.of(Material.WOODEN_HOE) || r.out().item() > Items.of(Material.BREAD), "metal does not turn into " + Items.name(r.out().item()));
        assertEquals(2, Items.recipes().stream().filter(r -> r.out().item() == Items.of(Material.BREAD)).count()); assertTrue(wheat > 0);
    }
    @Test void cropsHaveNoShapeAndALitFurnaceHelpsThemGrow() {
        World w = room(); w.set(5, 10, 5, Block.FARMLAND); w.set(5, 11, 5, Block.WHEAT_CROP, 2); assertEquals(0, w.shape(5, 11, 5)); assertEquals(2, w.stage(5, 11, 5));
        for (int side = 0; side < 6; side++) assertFalse(side != 0 && Fittings.fits(w, 5, 11, 5, Block.TORCH, Fittings.of(Block.TORCH, side))); assertTrue(Fittings.fits(w, 5, 11, 5, Block.TORCH, Fittings.of(Block.TORCH, 0)), "a crop can be built over");
        assertFalse(Farming.lit(w, 5, 11, 5)); int cold = Fittings.of(Block.FURNACE, 3); w.set(7, 11, 5, Block.FURNACE, cold); assertFalse(Farming.lit(w, 5, 11, 5)); w.set(7, 11, 5, Block.FURNACE, cold | Fittings.LIT); assertTrue(Farming.lit(w, 5, 11, 5));
    }
}
