package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.core.Items.Material;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class EatingTest {
    @TempDir Path dir;
    private static final int BREAD = Items.of(Material.BREAD), STEW = Items.of(Material.HEARTY_STEW), JAM = Items.of(Material.JAM), SOUP = Items.of(Material.SOUP);
    private GameServer s; private GameServerTest.Fake a;
    private void run(int ticks) throws Exception { for (int i = 0; i < ticks; i++) { s.tick(); a.read(); } }
    @BeforeEach void open() throws Exception { s = new GameServer(dir, 42); a = new GameServerTest.Fake(s, "a"); run(3); }
    @AfterEach void close() throws Exception { s.close(); }
    private void say(String t) throws Exception { a.link.send(new ToServer.Say(t)); run(1); }
    private void give(int item, int n) throws Exception { a.link.send(new ToServer.Give(item, n)); run(1); }
    private void eat(int item, boolean bag) { a.link.send(new ToServer.Eat(item, bag)); }
    private int has(int item) { return a.bag.getOrDefault(item, 0); }

    @Test void oneBiteTakesOneThingInEveryMode() throws Exception {
        say("/creative"); give(BREAD, 10); for (String mode : new String[]{"/creative", "/survival"}) {
            say(mode); run(20); int had = has(BREAD), bites = a.bites; eat(BREAD, true); eat(BREAD, true); run(1); assertEquals(had - 1, has(BREAD), mode + ": two clicks in one tick"); eat(BREAD, true); run(1); assertEquals(had - 1, has(BREAD), "still chewing"); run(Meal.BITING); assertEquals(bites + 1, a.bites);
            eat(BREAD, true); run(1); assertEquals(had - 2, has(BREAD)); assertNull(a.fed.meal(), "bread is just nice"); run(20);
        }
        int had = has(BREAD); eat(BREAD, false); run(1); assertEquals(had - 1, has(BREAD), "in survival it always comes out of the bag"); run(20);
        say("/spectator"); int bites = a.bites; eat(BREAD, true); eat(BREAD, false); run(2); assertEquals(had - 1, has(BREAD)); assertEquals(bites, a.bites, "spectators do not eat");
        say("/creative"); run(20); eat(BREAD, false); run(1); assertEquals(had - 1, has(BREAD)); assertEquals(bites + 1, a.bites, "building for free is eating for free");
        run(20); eat(Items.of(Material.STICK), false); eat(0, true); eat(-7, true); eat(1 << 30, true); eat(SOUP, true); run(2); assertEquals(bites + 1, a.bites, "neither sticks nor what one does not have");
    }

    @Test void theBetterMealStaysAndEnds() throws Exception {
        say("/creative"); for (int i : new int[]{STEW, JAM, SOUP, BREAD}) give(i, 3); say("/survival");
        eat(JAM, true); run(20); assertEquals(Meal.JAM, a.fed.meal()); eat(SOUP, true); run(20); assertEquals(Meal.SOUP, a.fed.meal()); for (int weaker : new int[]{JAM, BREAD}) { int had = has(weaker); eat(weaker, true); run(20); assertEquals(had, has(weaker), "nothing is eaten for no use"); } assertTrue(a.notes.getLast().contains("full of soup"));
        eat(STEW, true); run(20); assertEquals(Meal.STEW, a.fed.meal()); run(100);
        s.close(); open(); assertEquals(Meal.STEW, a.fed.meal(), "still there after a restart"); assertFalse(a.fed.bite()); int left = a.fed.ticks(); assertTrue(left < Meal.STEW.ticks - 100 && left > Meal.STEW.ticks - 150, "and not longer: " + left);
        eat(STEW, true); run(1); assertEquals(1, has(STEW)); assertEquals(Meal.STEW.ticks, a.fed.ticks(), "the same again begins anew");
        run(Meal.STEW.ticks - 5); assertNotNull(a.fed.meal()); run(10); assertNull(a.fed.meal()); eat(BREAD, true); run(1); assertEquals(2, has(BREAD)); s.close(); open(); assertNull(a.fed, "nothing left to tell");
    }
}
