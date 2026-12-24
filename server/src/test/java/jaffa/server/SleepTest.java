package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/** Beds: when all who play lie in one, it is dawn, and nothing else has moved on. */
class SleepTest {
    @TempDir Path dir; private GameServer s; private int x, y, z;
    /** Beds in a row on a stone floor in the air, the foot of each at x + 2 i. */
    @BeforeEach void open() throws Exception {
        s = new GameServer(dir, 42); var a = new GameServerTest.Fake(s, "builder"); for (int i = 0; i < 80; i++) { s.tick(); a.read(); } x = (a.x() & ~15) + 4; y = 101; z = (a.z() & ~15) + 8; int bed = Fittings.of(Block.BED, 4);
        for (int i = -3; i < 11; i++) for (int j = -5; j < 6; j++) for (int h = -1; h < 5; h++) s.world().set(x + i, y + h, z + j, h < 0 ? Block.STONE : Block.AIR);
        for (int i = 0; i < 4; i++) { s.world().set(x + 2 * i, y, z, Block.BED, bed); s.world().set(x + 2 * i, y, z + 1, Block.BED, bed | Fittings.FAR); }
        say(a, "/time set 22:00"); say(a, "/weather off"); say(a, "/spectator"); a.read();
    }
    @AfterEach void close() throws Exception { s.close(); }
    private void say(GameServerTest.Fake a, String line) throws Exception { a.link.send(new ToServer.Say(line)); s.tick(); a.read(); }
    /** Everybody reports where they are, as a real client does. */
    private void run(int ticks, GameServerTest.Fake... all) throws Exception { for (int i = 0; i < ticks; i++) { for (var f : all) if (f.moved != null) f.link.send(new ToServer.Move(f.moved.x(), f.moved.y(), f.moved.z(), 0, 0)); s.tick(); for (var f : all) f.read(); } }
    private GameServerTest.Fake player(String name, Mode mode) throws Exception { var f = new GameServerTest.Fake(s, name, mode); run(1, f); f.moved = new ToClient.Teleport("", x + 1.5, y, z - 1.5, 0, 0); run(1, f); return f; }
    private void lie(GameServerTest.Fake f, int bed) throws Exception { f.link.send(new ToServer.Use(x + 2 * bed, y, z, 0, true)); run(1, f); }
    private boolean night() { return s.time() > 20 * Sky.HOUR; }

    @Test void aloneItTakesAMomentAndTheBedIsStillHome() throws Exception {
        for (Mode m : new Mode[]{Mode.SURVIVAL, Mode.CREATIVE}) {
            var a = player("a" + m, m); lie(a, 0); assertTrue(a.lies); assertEquals(y + .6, a.moved.y()); run(40, a); assertTrue(night(), "not at once"); run(40, a); assertEquals(6 * Sky.HOUR, s.time(), 100); assertFalse(a.lies); assertEquals(6 * Sky.HOUR, a.sky.time(), 100); assertEquals("Good morning.", a.notes.getLast());
            // By day the bed only is the place to come back to.
            a.notes.clear(); lie(a, 0); run(100, a); assertFalse(a.lies); assertTrue(s.time() < 7 * Sky.HOUR); assertTrue(a.notes.toString().contains("come back here")); a.link.send(new ToServer.Say("/spectator")); a.moved = null; run(1, a); var b = new GameServerTest.Fake(s, "clock"); b.link.send(new ToServer.Say("/time set 22:00")); run(1, b); run(220);
        }
    }
    @Test void itTakesEverybodyAndNobodyIsForced() throws Exception {
        var a = player("a", Mode.SURVIVAL); var b = player("b", Mode.SURVIVAL); lie(a, 0); run(200, a, b); assertTrue(night(), "b is up"); assertTrue(a.lies); assertTrue(b.notes.contains("1 of 2 players are in bed."));
        lie(b, 0); run(5, a, b); assertFalse(b.lies, "the bed is taken"); lie(b, 1); run(30, a, b); assertTrue(b.lies);
        // One gets up again: the wait begins anew.
        a.moved = new ToClient.Teleport("", x + 1.5, y, z - 1.5, 0, 0); run(200, a, b); assertFalse(a.lies); assertTrue(b.lies); assertTrue(night()); lie(a, 0); run(70, a, b); assertFalse(night());
    }
    @Test void spectatorsAndThoseWhoLeftDoNotCount() throws Exception {
        var a = player("a", Mode.SURVIVAL); var ghost = player("ghost", Mode.SPECTATOR); var gone = player("gone", Mode.SURVIVAL); lie(ghost, 2); assertFalse(ghost.lies);
        lie(a, 0); run(100, a, ghost, gone); assertTrue(night(), "gone is still here"); run(290, a, ghost); assertFalse(night(), "gone has gone");
    }
    @Test void workingWalkingOffAndLosingTheBedWakeOneUp() throws Exception {
        var a = player("a", Mode.CREATIVE); lie(a, 0); run(10, a); a.link.send(new ToServer.Place(x + 1, y, z - 1, Block.STONE.id())); run(1, a); assertFalse(a.lies);
        lie(a, 0); run(10, a); assertTrue(a.lies); s.world().set(x, y, z, Block.AIR); run(1, a); assertFalse(a.lies);
        lie(a, 1); run(10, a); a.link.send(new ToServer.Say("/spectator")); run(1, a); assertFalse(a.lies); run(100, a); assertTrue(night());
        // A place reported from before the client heard that it lies does not count as walking off.
        a.link.send(new ToServer.Say("/creative")); run(1, a); a.moved = new ToClient.Teleport("", x + 1.5, y, z - 1.5, 0, 0); run(25, a); a.link.send(new ToServer.Use(x + 2, y, z, 0, true)); a.link.send(new ToServer.Move(x + 1.5, y, z - 1.5, 0, 0)); s.tick(); a.read(); assertTrue(a.lies); run(80, a); assertFalse(night());
    }
    @Test void aLowRoofAndAStandingClock() throws Exception {
        var a = player("a", Mode.CREATIVE); s.world().set(x, y + 2, z, Block.STONE); lie(a, 0); assertFalse(a.lies); assertTrue(a.notes.contains("There is no room to lie down.")); say(a, "/time stop"); lie(a, 1); assertTrue(a.lies); run(200, a); assertTrue(night(), "the clock stands"); say(a, "/time run"); run(5, a); assertFalse(night());
    }
    /** From a raft into bed: the raft stays behind without a rider. And from bed onto the raft: whoever boards is up. */
    @Test void aRaftStaysWhereItsRiderWentToBed() throws Exception {
        for (int i = -3; i < 6; i++) for (int j = 2; j < 11; j++) for (int h = -2; h < 5; h++) s.world().set(x + i, y + h, z + j, h == -2 || h == -1 && (i == -3 || i == 5 || j == 2 || j == 10) ? Block.STONE : h == -1 ? Block.WATER : Block.AIR);
        int raft = Items.of(Items.Material.RAFT);
        for (Mode m : new Mode[]{Mode.SURVIVAL, Mode.CREATIVE}) {
            var a = player("a" + m, Mode.CREATIVE); a.moved = new ToClient.Teleport("", x + 1.5, y, z + 2.5, 0, 0); a.link.send(new ToServer.Give(raft, 1)); run(2, a); say(a, "/" + m.name().toLowerCase(Locale.ROOT));
            a.link.send(new ToServer.Launch(x + 1, y - 1, z + 5, 0, true)); run(3, a); assertEquals(1, a.rafts.size(), a.notes.toString()); int id = a.rafts.keySet().iterator().next(); a.link.send(new ToServer.Board(id)); run(1, a); var r = a.rafts.get(id); assertEquals(a.me.playerId(), r.rider());
            var deck = new ToServer.Move(r.x(), r.y() + Raft.DECK, r.z(), 0, 0); a.moved = new ToClient.Teleport("", deck.x(), deck.y(), deck.z(), 0, 0); run(5, a); assertEquals(a.me.playerId(), a.rafts.get(id).rider());
            // The client does not know yet that it lies, and goes on telling where the raft is.
            a.link.send(new ToServer.Use(x, y, z + 1, 0, true)); for (int i = 0; i < 6; i++) a.link.send(deck); s.tick(); var bed = a.moved; a.read(); assertNotSame(bed, a.moved); assertTrue(a.lies, a.notes.toString()); a.link.send(new ToServer.Leave()); run(20, a);
            assertTrue(a.lies, "getting off the raft is not getting up"); assertEquals(0, a.rafts.get(id).rider()); assertTrue(Math.hypot(a.rafts.get(id).x() - r.x(), a.rafts.get(id).z() - r.z()) < 1, "it does not come along to bed");
            a.link.send(new ToServer.Board(id)); run(1, a); assertFalse(a.lies); assertEquals(a.me.playerId(), a.rafts.get(id).rider()); assertTrue(night()); a.moved = new ToClient.Teleport("", a.rafts.get(id).x(), a.rafts.get(id).y() + Raft.DECK, a.rafts.get(id).z(), 0, 0); run(80, a); assertTrue(night(), "nobody sleeps on a raft");
            a.link.send(new ToServer.Use(x, y, z + 1, 0, true)); run(80, a); assertFalse(night()); assertFalse(a.lies); assertEquals(1, a.rafts.size());
            a.link.send(new ToServer.TakeRaft(id)); run(2, a); assertTrue(a.rafts.isEmpty()); say(a, "/creative"); say(a, "/time set 22:00"); say(a, "/spectator"); a.moved = null; run(1, a);
        }
    }
    /** The hours of the night are not lived through: what counts ticks has only seen the few that passed. */
    @Test void nothingElseMovesOn() throws Exception {
        var a = player("a", Mode.CREATIVE); int coal = Items.of(Items.Material.COAL), lump = Items.of(Items.Material.COPPER_LUMP), fx = x + 1, fz = z - 3; long furnace = Fittings.of(Block.FURNACE, 3);
        s.world().set(x + 5, y - 1, z - 3, Block.WET_FARMLAND); s.world().set(x + 5, y, z - 3, Block.WHEAT_CROP, 3); say(a, "/give coal 1"); say(a, "/give copper_lump 5"); say(a, "/weather on"); say(a, "/weather rain now");
        a.link.send(new ToServer.Place(fx, y, fz, Block.FURNACE.id(), (byte) 1, false, (int) furnace)); run(1, a); a.link.send(new ToServer.Use(fx, y, fz, 0, false)); run(1, a); a.link.send(new ToServer.Stow(fx, y, fz, lump, 5, true)); a.link.send(new ToServer.Stow(fx, y, fz, coal, 1, true)); run(2, a); float before = a.furnace.done(); double lead = a.sky.lead(); int smelted = a.furnace.counts()[2];
        lie(a, 0); int ticks = 0; while (night()) { run(1, a); assertTrue(++ticks < 100); } run(6, a);
        a.link.send(new ToServer.Use(fx, y, fz, 0, false)); run(1, a); assertEquals(before + (ticks + 8) / (float) Items.SMELT_TICKS, a.furnace.done() + a.furnace.counts()[2] - smelted, .08, "the furnace"); assertEquals(lead + (ticks + 8) * Sky.SPEED / 20, a.sky.lead(), 4, "the storm walks on from where it was"); assertTrue(a.sky.length() > 0);
        assertTrue(s.world().stage(x + 5, y, z - 3) >= 2, "no crop ripens in a moment");
    }
}
