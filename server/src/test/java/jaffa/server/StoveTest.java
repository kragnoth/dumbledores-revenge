package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.core.Items.Material;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/** Pan and pot on a real furnace in a real world. */
class StoveTest {
    @TempDir Path dir;
    private static final int COAL = Items.of(Material.COAL), PAN = Items.of(Material.PAN), POT = Items.of(Material.POT), APPLE = Items.of(Material.APPLE), WHEAT = Items.of(Material.WHEAT), TOMATO = Items.of(Material.TOMATO), BEANS = Items.of(Material.BEANS), STEW = Items.of(Material.HEARTY_STEW);
    private GameServer s; private GameServerTest.Fake a; private int x, y, z;

    private void run(int ticks) throws Exception { for (int i = 0; i < ticks; i++) { s.tick(); a.read(); } }
    private void open() throws Exception { s = new GameServer(dir, 42); a = new GameServerTest.Fake(s, "a"); for (int i = 0; i < 400 && a.world.chunks.size() != 49; i++) run(1); stand(a); }
    private void stand(GameServerTest.Fake who) throws Exception { who.link.send(new ToServer.Move(x - 2.5, y, z + .5, 90, 0)); run(1); }
    /** A furnace high in the air on a stone floor, with the player looking east at it. */
    @BeforeEach void kitchen() throws Exception {
        open(); x = (a.x() & ~15) + 8; z = (a.z() & ~15) + 8; y = 101;
        for (int i = -7; i < 7; i++) for (int j = -7; j < 7; j++) for (int k = -1; k < 6; k++) s.world().set(x + i, y + k, z + j, k < 0 ? Block.STONE : Block.AIR);
        stand(a); give(Items.of(Block.FURNACE), 1); a.link.send(new ToServer.Place(x, y, z, Block.FURNACE.id(), (byte) 1, true, Fittings.of(Block.FURNACE, 3))); run(1); assertEquals(Block.FURNACE, a.world.get(x, y, z));
    }
    @AfterEach void close() throws Exception { s.close(); }
    private void give(int item, int n) throws Exception { a.link.send(new ToServer.Give(item, n)); run(1); }
    private void use(int up, int item) throws Exception { a.link.send(new ToServer.Use(x, y + up, z, item, true)); run(1); }
    private void coal(int n) throws Exception { give(COAL, n); a.link.send(new ToServer.Stow(x, y, z, COAL, n, true)); run(1); }
    private int has(int item) { return a.bag.getOrDefault(item, 0); }
    private int total(int item) { return has(item) + s.drops().stream().filter(d -> d.item == item).mapToInt(d -> d.count).sum(); }
    private int note() { return a.world.note(x, y + 1, z); }
    private int fuel() throws Exception { use(0, 0); return a.furnace.counts()[1]; }

    @Test void aPotIsPutDownFilledCookedAndEmptied() throws Exception {
        give(POT, 1); give(TOMATO, 2); give(BEANS, 1); coal(2); use(0, POT); assertEquals(Block.COOKWARE, a.world.get(x, y + 1, z)); assertEquals(0, has(POT)); assertEquals(Cookware.Kind.POT, Cookware.kind(note())); assertEquals(1, Cookware.way(note()), "handle to the west, where the cook stands");
        use(1, TOMATO); assertNull(Cookware.dish(note())); run(200); assertEquals(2, fuel(), "one thing is no work"); use(1, BEANS); assertEquals(Cooking.Dish.HEARTY_STEW, Cookware.dish(note()), "its name can be read before it starts"); use(1, TOMATO); assertEquals(3, Cookware.count(note())); assertEquals(0, has(TOMATO) + has(BEANS));
        run(Cookware.WAIT + 2); assertTrue(Cookware.working(note())); assertTrue((a.world.shape(x, y, z) & Fittings.LIT) != 0); assertEquals(1, fuel()); give(APPLE, 1); use(1, APPLE); assertEquals(1, has(APPLE), "too late, and not taken away");
        run(Cookware.BOIL); assertTrue(Cookware.done(note())); assertFalse(Cookware.working(note())); for (int i = 1; i <= 5; i++) { use(1, 0); assertEquals(Math.min(i, 3), has(STEW)); } assertEquals(0, Cookware.count(note())); assertFalse(Cookware.done(note()));
        run(2000); assertEquals(1, fuel(), "no second coal for an empty pot"); use(1, APPLE); assertEquals(1, Cookware.count(note()), "ready for the next meal");
    }

    @Test void theRightClickInTimeMakesItGolden() throws Exception {
        give(PAN, 1); give(APPLE, 1); give(TOMATO, 1); coal(1); use(0, PAN);
        use(1, APPLE); run(Cookware.FLIP_FROM + 5); assertEquals(Cookware.FLIP_NOW, Cookware.look(note()), "it shows when"); use(1, 0); assertEquals(Cookware.GOLDEN, Cookware.look(note())); run(Cookware.FRY); use(1, 0); assertEquals(1, has(Items.of(Material.GOLDEN_BAKED_APPLE)));
        use(1, TOMATO); assertTrue(Cookware.greens(note())); run(Cookware.FLIP_TO + 10); use(1, 0); run(Cookware.FRY); use(1, 0); assertEquals(1, has(Items.of(Material.FRIED_GREENS)), "too late is only plain"); assertEquals(0, has(TOMATO));
    }

    @Test void whateverTakesItOffEverythingComesBackOnce() throws Exception {
        for (int way = 0; way < 4; way++) for (boolean cooked : new boolean[]{false, true}) {
            if (s.world().get(x, y, z) != Block.FURNACE) s.world().set(x, y, z, Block.FURNACE, Fittings.of(Block.FURNACE, 3)); s.drops().clear(); a.link.send(new ToServer.Say("/clear")); run(1);
            give(POT, 1); give(WHEAT, 2); if (cooked) { use(0, 0); coal(3); } use(0, POT); use(1, WHEAT); use(1, WHEAT); run(cooked ? 500 : 100); assertEquals(cooked, Cookware.done(note())); int food = cooked ? Items.of(Material.PORRIDGE) : WHEAT, other = cooked ? WHEAT : Items.of(Material.PORRIDGE); String how = "way " + way + (cooked ? " cooked" : " raw");
            switch (way) {
                case 0 -> { a.link.send(new ToServer.Break(x, y + 1, z)); a.link.send(new ToServer.Break(x, y + 1, z)); }
                case 1 -> a.link.send(new ToServer.Break(x, y, z));
                case 2 -> { give(Items.of(Material.BUCKET_WATER), 1); a.link.send(new ToServer.Use(x, y + 1, z, Items.of(Material.BUCKET_WATER), true)); run(1); assertEquals(Block.COOKWARE, s.world().get(x, y + 1, z), "water does not wash it away"); a.link.send(new ToServer.Place(x, y + 1, z, Block.STONE.id(), (byte) 1)); run(1); assertEquals(Block.COOKWARE, a.world.get(x, y + 1, z), "nothing is built into it"); a.link.send(new ToServer.Break(x, y + 1, z)); }
                default -> { for (Block b : new Block[]{Block.COOKWARE}) { a.link.send(new ToServer.Place(x + 1, y, z, b.id(), (byte) 1)); run(1); assertEquals(Block.AIR, a.world.get(x + 1, y, z), "cannot be made out of nothing"); } a.link.send(new ToServer.Break(x, y, z)); }
            }
            run(3); assertEquals(Block.AIR, a.world.get(x, y + 1, z), how); assertEquals(1, total(POT), how); assertEquals(2, total(food), how); assertEquals(0, total(other), how); run(30); assertEquals(2, total(food), how);
        }
    }

    @Test void aRestartInTheMiddleAndNobodyNear() throws Exception {
        give(POT, 1); give(WHEAT, 3); coal(2); use(0, POT); for (int i = 0; i < 3; i++) use(1, WHEAT); run(Cookware.WAIT + 200); int before = note(); assertTrue(Cookware.working(before));
        s.close(); open(); assertEquals(before, note()); a.link.send(new ToServer.Move(x + 3000, y, z, 0, 0)); run(300); assertNull(a.world.chunkAt(x, z));
        stand(a); for (int i = 0; i < 400 && a.world.chunkAt(x, z) == null; i++) run(1); run(3); assertTrue(Cookware.done(note()), "200 before and 300 after"); assertEquals(3, Cookware.count(note())); for (int i = 0; i < 5; i++) use(1, 0); assertEquals(3, has(Items.of(Material.PORRIDGE))); assertEquals(0, total(WHEAT)); assertEquals(0, total(POT));
    }

    @Test void twoHandsAtOneBowlAndOtherThings() throws Exception {
        GameServerTest.Fake b = new GameServerTest.Fake(s, "b"); run(200); b.read(); stand(b); give(PAN, 2); give(APPLE, 1); give(COAL, 1); coal(1); use(0, PAN); use(0, PAN); assertEquals(1, has(PAN), "only one fits"); use(1, COAL); assertEquals(1, has(COAL), "no coal in the pan"); assertEquals(0, Cookware.count(note()));
        use(1, WHEAT); assertEquals(0, Cookware.count(note()), "not without having it"); use(1, APPLE); run(200); for (GameServerTest.Fake f : List.of(a, b)) f.link.send(new ToServer.Use(x, y + 1, z, 0, true)); run(2); b.read();
        int baked = Items.of(Material.BAKED_APPLE); assertEquals(1, has(baked) + b.bag.getOrDefault(baked, 0));
        // A crop's clock must not run in a pan.
        int was = note(); run(1200); assertEquals(was, note());
    }
}
