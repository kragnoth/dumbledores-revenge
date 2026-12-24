package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.core.Items.Material;
import org.junit.jupiter.api.Test;

class FurnaceTest {
    private static final int COAL = Items.of(Material.COAL), APPLE = Items.of(Material.APPLE), WHEAT = Items.of(Material.WHEAT);

    @Test void itBurnsForCookwareAboveAndNotForNothing() {
        Furnace f = new Furnace(); f.put(COAL, 2); for (int i = 0; i < 500; i++) f.tick(false); assertFalse(f.lit()); assertEquals(2, f.count[Furnace.FUEL], "no smelting and no pan: no fuel used");
        Cookware pan = new Cookware(Cookware.Kind.PAN); for (int i = 0; i < 200; i++) { f.tick(pan.works()); pan.tick(f.lit()); } assertEquals(2, f.count[Furnace.FUEL], "an empty pan is no work");
        pan.put(APPLE); int n = 0; while (!pan.done() && n++ < 1000) { f.tick(pan.works()); pan.tick(f.lit()); } assertEquals(Cookware.FRY, n, 1); assertEquals(1, f.count[Furnace.FUEL]);
        for (int i = 0; i < 2000; i++) f.tick(pan.works()); assertFalse(f.lit()); assertEquals(1, f.count[Furnace.FUEL], "done: the fire goes out and no new coal is taken");
    }
    @Test void oneCoalCooksTwoPotsAndSmeltingGoesOnBeside() {
        Furnace f = new Furnace(); f.put(COAL, 1); f.put(Items.of(Material.COPPER_LUMP), 8);
        for (int k = 0; k < 2; k++) { Cookware pot = new Cookware(Cookware.Kind.POT); pot.put(WHEAT); pot.put(WHEAT); int n = 0; while (!pot.done() && n++ < 1000) { f.tick(pot.works()); pot.tick(f.lit()); } assertTrue(pot.done(), "pot " + k); }
        for (int i = 0; i < 200; i++) f.tick(false); assertEquals(8, f.count[Furnace.OUT], "the same fire did both");
    }
}
