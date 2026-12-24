package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.core.dungeon.Dungeon;
import jaffa.core.dungeon.Dungeon.*;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/** The old works played through from the lid to the heart, with the world closed and opened again in between. */
class SealsTest {
    @TempDir Path dir;
    private static final int PICK = Items.of(Items.Material.IRON_PICKAXE); private static final long SEED = 42;
    private final Terrain land = new Terrain(SEED); private final Dungeon d = land.works.dungeon();
    private static void run(GameServer s, int ticks, GameServerTest.Fake... all) throws Exception { for (int i = 0; i < ticks; i++) { s.tick(); for (GameServerTest.Fake f : all) f.read(); } }
    private GameServerTest.Fake enter(GameServer s) throws Exception { var a = new GameServerTest.Fake(s, "a"); run(s, 3, a); return a; }
    /** Puts the player there, with no rights but those of survival. */
    private void at(GameServer s, GameServerTest.Fake a, double x, double y, double z) throws Exception { a.link.send(new ToServer.Say("/creative")); a.link.send(new ToServer.Say("/tp " + x + " " + y + " " + z)); run(s, 60, a); a.link.send(new ToServer.Say("/survival")); run(s, 2, a); a.notes.clear(); }
    private void use(GameServer s, GameServerTest.Fake a, int x, int y, int z) throws Exception { at(s, a, x + .5, y - 1, z + .5); a.link.send(new ToServer.Use(x, y, z, 0, true)); run(s, 3, a); }
    private void hit(GameServer s, GameServerTest.Fake a, int x, int y, int z) throws Exception { at(s, a, x + .5, y, z + .5); a.link.send(new ToServer.Dig(x, y, z)); a.link.send(new ToServer.Break(x, y, z, PICK)); run(s, 90, a); }
    private Feature one(What w, int floor) { return d.features().stream().filter(f -> f.what() == w && d.rooms().get(f.room()).floor() == floor).findFirst().orElseThrow(); }
    private Feature heart() { return d.features().stream().filter(f -> f.what() == What.CHEST && d.rooms().get(f.room()).role() == Role.HEART).findFirst().orElseThrow(); }
    private boolean open(GameServer s, Box g) { for (int x = g.x0(); x <= g.x1(); x++) for (int y = g.y0(); y <= g.y1(); y++) for (int z = g.z0(); z <= g.z1(); z++) if (s.world().get(x, y, z) != Block.AIR) return false; return true; }

    @Test void fromTheLidToTheHeart() throws Exception {
        int[] h = land.works.hatch(), lid = land.works.lid().getFirst(); Box first = d.gate(1); Set<Integer> given = new TreeSet<>();
        try (GameServer s = new GameServer(dir, SEED)) {
            var a = enter(s); a.link.send(new ToServer.Give(PICK, 1)); hit(s, a, lid[0], lid[1], lid[2]); assertEquals(Block.PLANKS, s.world().get(lid[0], lid[1], lid[2])); assertEquals(Block.PLANKS, a.world.get(lid[0], lid[1], lid[2])); assertTrue(a.notes.stream().anyMatch(n -> n.contains("thud")), "" + a.notes);
            hit(s, a, h[0], h[1], h[2]); assertEquals(Block.COG, s.world().get(h[0], h[1], h[2])); use(s, a, h[0], h[1], h[2]); assertEquals(Block.AIR, s.world().get(lid[0], lid[1], lid[2])); assertTrue(s.seals().lidOpen()); assertTrue(a.notes.getFirst().contains("lid"));
            // The gate does not open without its wheel, nor by force.
            Feature turn = one(What.SPINDLE, 1), key = one(What.KEY, 1); use(s, a, turn.x(), turn.y(), turn.z()); assertTrue(a.notes.getLast().contains("missing")); assertFalse(open(s, first));
            hit(s, a, first.x0(), first.y0(), first.z0()); hit(s, a, turn.x(), turn.y(), turn.z()); hit(s, a, key.x(), key.y() + 1, key.z()); hit(s, a, key.x(), key.y(), key.z());
            assertEquals(d.site().theme().gate, s.world().get(first.x0(), first.y0(), first.z0())); assertEquals(Block.SHAFT, s.world().get(turn.x(), turn.y(), turn.z())); assertEquals(Block.COG, s.world().get(key.x(), key.y() + 1, key.z()));
            use(s, a, key.x(), key.y() + 1, key.z()); assertTrue(s.seals().wheel(1)); assertEquals(Block.AIR, s.world().get(key.x(), key.y() + 1, key.z())); assertFalse(s.seals().wheel(2)); assertEquals(Set.of(PICK), a.bag.keySet(), "the wheel is no thing that could be lost");
        }
        try (GameServer s = new GameServer(dir, SEED)) {
            var a = enter(s); assertTrue(s.seals().wheel(1) && s.seals().lidOpen()); Feature turn = one(What.SPINDLE, 1); use(s, a, turn.x(), turn.y(), turn.z()); assertTrue(open(s, first)); assertEquals(Block.COG, s.world().get(turn.x(), turn.y(), turn.z())); assertFalse(open(s, d.gate(2)));
            for (int f = 2; f <= 3; f++) { Feature k = one(What.KEY, f), t = one(What.SPINDLE, f); use(s, a, k.x(), k.y() + 1, k.z()); use(s, a, t.x(), t.y(), t.z()); assertTrue(open(s, d.gate(f))); }
            for (OldWorks.Store c : land.works.all()) { a.chest = null; use(s, a, c.x(), c.y(), c.z()); assertNotNull(a.chest); assertTrue(a.notes.getLast().startsWith("Ledger: ")); assertEquals(c.items().size() + c.prizes().size(), a.chest.size()); a.chest.keySet().stream().filter(Items::gear).forEach(given::add); }
            assertEquals(7, given.size()); assertEquals(given, a.gear.keySet()); for (ToClient.Gear g : a.gear.values()) assertTrue(g.story().length > 0, "every tool has a story");
            Feature c = heart(); hit(s, a, c.x(), c.y(), c.z()); assertEquals(Block.CHEST, s.world().get(c.x(), c.y(), c.z())); assertFalse(s.seals().over());
        }
        try (GameServer s = new GameServer(dir, SEED)) {
            var a = enter(s); assertFalse(s.seals().over()); assertTrue(open(s, d.gate(3))); Feature c = heart(); use(s, a, c.x(), c.y(), c.z()); Map<Integer, Integer> all = Map.copyOf(a.chest); List<Integer> three = all.keySet().stream().filter(Items::gear).toList(); assertEquals(3, three.size());
            // All at once, as a click on "take all" does it.
            all.forEach((i, n) -> a.link.send(new ToServer.Stow(c.x(), c.y(), c.z(), i, n, false))); run(s, 5, a);
            assertEquals(1, three.stream().filter(a.bag::containsKey).count(), "one of three"); assertTrue(a.chest.isEmpty()); assertTrue(s.seals().over()); assertEquals(5, given.stream().filter(i -> s.armoury().get(i) != null).count());
            // Now it is a place like any other.
            int runes = 0, x0 = d.site().x() - 30, z0 = d.site().z() - 30; for (int y = 1; y < 60; y++) for (int z = z0; z < z0 + 60; z++) for (int x = x0; x < x0 + 60; x++) if (d.sealed(x, y, z) && s.world().chunkAt(x, z) != null && s.world().get(x, y, z) == Block.RUNE) runes++; assertEquals(0, runes);
            Room r = d.rooms().get(c.room()); int wx = x0 + r.cx() * 12, wz = z0 + r.cz() * 12 + 2; assertTrue(d.sealed(wx, c.y(), wz)); hit(s, a, wx, c.y(), wz); assertEquals(Block.AIR, s.world().get(wx, c.y(), wz));
        }
        try (GameServer s = new GameServer(dir, SEED)) { var a = enter(s); assertTrue(s.seals().over()); Feature c = heart(); use(s, a, c.x(), c.y(), c.z()); assertTrue(a.chest.isEmpty(), "it is not filled again"); assertEquals(1, a.bag.keySet().stream().filter(Items::gear).count()); }
    }
    /** Whatever the hammer reaches, the held blocks stay and the others may go. */
    @Test void aHammerLeavesTheWallsToo() throws Exception {
        try (GameServer s = new GameServer(dir, SEED)) {
            var a = enter(s); int hammer = Items.of(Items.Material.DIAMOND_HAMMER); a.link.send(new ToServer.Say("/creative")); a.link.send(new ToServer.Give(hammer, 1)); a.link.send(new ToServer.Say("/survival")); run(s, 2, a); assertTrue(a.bag.containsKey(hammer));
            int[] wall = null;
            for (Room r : d.rooms()) { int x = d.site().x() - 30 + r.cx() * 12, z0 = d.site().z() - 30 + r.cz() * 12, y = d.site().ground() - 5 - 8 * r.floor() + 4; for (int z = z0 + 2; z < z0 + 10 && wall == null; z++) if (d.sealed(x, y, z) && Hammer.crushes(d.at(x, y, z)) && d.at(x + 1, y, z) == Block.AIR && d.at(x + 2, y, z) == Block.AIR) wall = new int[]{x, y, z}; }
            assertNotNull(wall); int x0 = wall[0];
            at(s, a, x0 + 2, wall[1], wall[2] + .5); a.notes.clear(); a.link.send(new ToServer.Crush(wall[0], wall[1], wall[2], 0, hammer)); run(s, 400, a); assertTrue(a.notes.stream().anyMatch(n -> n.contains("thud")), a.notes + "");
            for (int y = wall[1] - 1; y <= wall[1] + 1; y++) for (int z = wall[2] - 1; z <= wall[2] + 1; z++) if (d.sealed(x0, y, z)) { assertEquals(d.at(x0, y, z), s.world().get(x0, y, z)); assertEquals(d.at(x0, y, z), a.world.get(x0, y, z), "the client sees it, too"); }
        }
    }
    @Test void blastsLeaveTheWallsAndOpenTheWeakOnes() throws Exception {
        try (GameServer s = new GameServer(dir, SEED)) {
            var a = enter(s); Room r = d.rooms().get(d.joins().stream().filter(j -> j.kind() == Kind.WEAK).findFirst().orElseThrow().a()); int x0 = d.site().x() - 30 + r.cx() * 12, z0 = d.site().z() - 30 + r.cz() * 12, y0 = d.site().ground() - 5 - 8 * r.floor() + 1;
            at(s, a, x0 + 6, y0 + 3, z0 + 6); a.link.send(new ToServer.Say("/creative")); run(s, 2, a);
            for (int i = 1; i < 11; i += 3) for (int k = 1; k < 11; k += 3) { s.world().set(x0 + i, y0 + 3, z0 + k, Block.TNT); a.link.send(new ToServer.Ignite(x0 + i, y0 + 3, z0 + k)); } run(s, 200, a); assertFalse(a.bangs.isEmpty()); boolean weak = false;
            for (int x = x0 - 1; x <= x0 + 12; x++) for (int z = z0 - 1; z <= z0 + 12; z++) for (int y = y0; y < y0 + 8; y++) if (d.sealed(x, y, z)) assertEquals(d.at(x, y, z), s.world().get(x, y, z), x + " " + y + " " + z); else if (d.at(x, y, z) == d.site().theme().weak && s.world().get(x, y, z) == Block.AIR) weak = true;
            assertTrue(weak, "a weak wall falls");
        }
    }
}
