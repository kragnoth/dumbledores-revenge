package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.core.Items.Material;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FurnaceTest {
    private static final int COAL = Items.of(Material.COAL), APPLE = Items.of(Material.APPLE), WHEAT = Items.of(Material.WHEAT);

    @Test void itBurnsForCookwareAboveAndNotForNothing() {
        Furnace f = new Furnace(); f.put(COAL, 2); for (int i = 0; i < 500; i++) f.tick(false); assertFalse(f.lit()); assertEquals(2, f.count[Furnace.FUEL], "no smelting and no pan: no fuel used");
        Cookware pan = new Cookware(Cookware.Kind.PAN); for (int i = 0; i < 200; i++) { f.tick(pan.works()); pan.tick(f.lit()); } assertEquals(2, f.count[Furnace.FUEL], "an empty pan is no work");
        pan.put(APPLE); int n = 0; while (!pan.done() && n++ < 1000) { f.tick(pan.works()); pan.tick(f.lit()); } assertEquals(Cookware.FRY, n, 1); assertEquals(1, f.count[Furnace.FUEL]);
        for (int i = 0; i < 2000; i++) f.tick(pan.works()); assertFalse(f.lit()); assertEquals(1, f.count[Furnace.FUEL], "done: the fire goes out and no new coal is taken");
    }
    /** Stopped at every moment of its life and started again, it ends like one that was never stopped. */
    @Test void aRestartChangesNothing(@TempDir Path dir) throws Exception {
        assertEquals(Map.of(), new Storage(dir).loadCookware()); Map<Long, Cookware> all = new HashMap<>(), same = new HashMap<>();
        for (int i = 0; i < 90; i++) for (Map<Long, Cookware> m : List.of(all, same)) {
            Cookware c = new Cookware(i % 2 == 0 ? Cookware.Kind.PAN : Cookware.Kind.POT); m.put(i - 45L, c); if (i < 2) continue; // empty ones too
            c.put(APPLE); c.put(i % 2 == 0 ? APPLE : WHEAT); for (int t = 0; t < i * 5; t++) { c.tick(true); if (t == 100 && i % 4 == 0) c.flip(); }
        }
        new Storage(dir).saveCookware(all); Map<Long, Cookware> back = new Storage(dir).loadCookware(); assertEquals(all.keySet(), back.keySet());
        for (long k : back.keySet()) {
            Cookware a = same.get(k), b = back.get(k); int ticks = 0;
            do { assertEquals(a.kind, b.kind); assertEquals(a.contents(), b.contents()); assertEquals(a.done(), b.done()); assertEquals(a.golden(), b.golden()); assertEquals(a.progress(), b.progress()); assertEquals(a.works(), b.works()); a.tick(true); b.tick(true); } while (ticks++ < 500);
            for (int n = 0; n < 5; n++) assertEquals(a.take(), b.take());
        }
    }
    @Test void oneCoalCooksTwoPotsAndSmeltingGoesOnBeside() {
        Furnace f = new Furnace(); f.put(COAL, 1); f.put(Items.of(Material.COPPER_LUMP), 8);
        for (int k = 0; k < 2; k++) { Cookware pot = new Cookware(Cookware.Kind.POT); pot.put(WHEAT); pot.put(WHEAT); int n = 0; while (!pot.done() && n++ < 1000) { f.tick(pot.works()); pot.tick(f.lit()); } assertTrue(pot.done(), "pot " + k); }
        for (int i = 0; i < 200; i++) f.tick(false); assertEquals(8, f.count[Furnace.OUT], "the same fire did both");
    }
}
