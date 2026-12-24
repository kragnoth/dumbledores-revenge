package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/** Each mode against a client that lies. */
class ModeTest {
    @TempDir Path dir;
    private static final int PICK = Items.of(Items.Material.IRON_PICKAXE), STONE = Items.of(Block.STONE), COBBLE = Items.of(Block.COBBLESTONE), CHISEL = Items.of(Items.Material.CHISEL);
    private static void run(GameServer s, int ticks, GameServerTest.Fake... all) throws Exception { for (int i = 0; i < ticks; i++) { s.tick(); for (GameServerTest.Fake f : all) f.read(); } }
    private int x, y, z;
    /** A stone floor in the air with walls of nothing, and the player on it. */
    private GameServerTest.Fake on(GameServer s, String name) throws Exception {
        var a = new GameServerTest.Fake(s, name); run(s, 80, a); x = a.x(); y = 100; z = a.z(); for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) for (int dy = 0; dy < 12; dy++) s.world().set(x + dx, y - 1 + dy, z + dz, dy == 0 ? Block.STONE : Block.AIR);
        stand(a, 0, 0); run(s, 1, a); return a;
    }
    private void stand(GameServerTest.Fake a, int dx, int dz) { a.link.send(new ToServer.Move(x + dx + .5, y, z + dz + .5, 0, 0)); }
    private static void say(GameServer s, GameServerTest.Fake a, String... lines) throws Exception { for (String l : lines) a.link.send(new ToServer.Say(l)); run(s, 1, a); }
    private void block(GameServer s, GameServerTest.Fake a, int dx, int dy, int dz, Block b) { s.world().set(x + dx, y + dy, z + dz, b); a.world.set(x + dx, y + dy, z + dz, b); }
    private Block at(GameServer s, int dx, int dy, int dz) { return s.world().get(x + dx, y + dy, z + dz); }
    private int ticksUntilGone(GameServer s, GameServerTest.Fake a, int dx, int dy, int dz) throws Exception { int t = 0; while (at(s, dx, dy, dz) != Block.AIR) { run(s, 1, a); if (++t > 2000) return -1; } return t; }

    @Test void theModeBelongsToThePlayerAndIsKept() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); var b = new GameServerTest.Fake(s, "b", null); run(s, 2, a, b); assertEquals(Mode.CREATIVE, a.mode); say(s, a, "/give stone 5"); say(s, a, "/spectator"); assertEquals(Mode.SPECTATOR, a.mode); b.read(); assertEquals(Mode.SURVIVAL, b.mode); assertEquals(Map.of(STONE, 5), a.bag);
        }
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a", null); var b = new GameServerTest.Fake(s, "b", null); run(s, 2, a, b); assertEquals(Mode.SPECTATOR, a.mode); assertEquals(Mode.SURVIVAL, b.mode); assertEquals(Map.of(STONE, 5), a.bag);
            for (String m : new String[]{"/spectator", "/creative", "/survival", "/spectator", "/survival"}) { say(s, a, m); assertEquals(Map.of(STONE, 5), a.bag, "the bag stays as it is"); assertEquals(a.mode.says, a.notes.getLast()); }
        }
    }
    @Test void newPlayersStartInSurvivalAndOldOnesKeepCreativeAndAllAreTold() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "new", null); run(s, 2, a); assertEquals(Mode.SURVIVAL, a.mode); assertEquals(List.of(Mode.SURVIVAL.says), a.notes);
            assertTrue(Mode.SURVIVAL.says.contains("/creative")); assertTrue(Mode.CREATIVE.says.contains("/survival"));
        }
        java.nio.file.Path file = dir.resolve("players/new.properties"); java.nio.file.Files.write(file, java.nio.file.Files.readAllLines(file).stream().filter(l -> !l.startsWith("mode")).toList());
        try (GameServer s = new GameServer(dir, 42)) { var a = new GameServerTest.Fake(s, "new", null); run(s, 2, a); assertEquals(Mode.CREATIVE, a.mode); assertEquals(List.of(Mode.CREATIVE.says), a.notes); }
    }
    @Test void theBarsOfSurvivalAreKeptInTheWorld() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "new", null); run(s, 2, a); assertEquals(new ToClient.Bars("", ""), a.bars); a.link.send(new ToServer.Bars("log nothing", "log +planks")); a.link.send(new ToServer.Bars("x".repeat(5000), "")); run(s, 1, a);
        }
        try (GameServer s = new GameServer(dir, 42)) { var a = new GameServerTest.Fake(s, "new", null); run(s, 2, a); assertEquals(new ToClient.Bars("log nothing", "log +planks"), a.bars); }
        java.nio.file.Path file = dir.resolve("players/new.properties"); java.nio.file.Files.write(file, java.nio.file.Files.readAllLines(file).stream().filter(l -> !l.startsWith("bars")).toList());
        try (GameServer s = new GameServer(dir, 42)) { var a = new GameServerTest.Fake(s, "new", null); run(s, 2, a); assertNull(a.bars, "an older player keeps the bars they had"); }
    }
    @Test void tooFastDiggingGainsNothing() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); say(s, a, "/survival"); run(s, 100, a);
            block(s, a, 1, 0, 0, Block.STONE); a.link.send(new ToServer.Break(x + 1, y, z)); assertEquals(3.3 - Toil.SLACK, ticksUntilGone(s, a, 1, 0, 0) / 20.0, .11, "stone by hand");
            // Claims a pickaxe it does not have.
            block(s, a, 1, 0, 0, Block.STONE); run(s, 100, a); a.link.send(new ToServer.Break(x + 1, y, z, PICK)); assertTrue(ticksUntilGone(s, a, 1, 0, 0) > 55);
            s.world(); say(s, a, "/creative", "/give iron_pickaxe", "/survival"); run(s, 100, a); block(s, a, 1, 0, 0, Block.STONE); a.link.send(new ToServer.Break(x + 1, y, z, PICK)); assertTrue(ticksUntilGone(s, a, 1, 0, 0) <= 5, "with a real one two blows are enough");
            // Says that it began on many blocks at once.
            for (int i = -2; i <= 2; i++) block(s, a, i, 0, 2, Block.STONE); run(s, 100, a); for (int i = -2; i <= 2; i++) a.link.send(new ToServer.Dig(x + i, y, z + 2)); run(s, 80, a); for (int i = -2; i <= 2; i++) a.link.send(new ToServer.Break(x + i, y, z + 2)); run(s, 3 * 66, a);
            int left = 0; for (int i = -2; i <= 2; i++) if (at(s, i, 0, 2) != Block.AIR) left++; assertTrue(left >= 2, "only " + left + " left");
        }
    }
    @Test void aRushOfQuickBlocksGoesAtTheSpeedOfAnArm() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); say(s, a, "/survival"); run(s, 100, a); List<int[]> all = new ArrayList<>(); for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = 0; dy < 2; dy++) if (dx != 0 || dz != 0) { block(s, a, dx, dy, dz, Block.VINES); all.add(new int[]{dx, dy, dz}); }
            for (int[] c : all) a.link.send(new ToServer.Break(x + c[0], y + c[1], z + c[2])); run(s, 60, a); long gone = all.stream().filter(c -> at(s, c[0], c[1], c[2]) == Block.AIR).count(); assertTrue(gone >= 9 && gone <= (3 + Toil.BANK) / Digging.SWING + 2, gone + " in three seconds"); run(s, 15 * 20, a); assertTrue(all.stream().allMatch(c -> at(s, c[0], c[1], c[2]) == Block.AIR), "an honest rush after a hiccup loses nothing");
        }
    }
    @Test void honestDiggingIsDoneAtOnceAndInOrder() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); say(s, a, "/give dirt 5", "/survival"); run(s, 60, a); block(s, a, 1, 0, 0, Block.STONE); a.link.send(new ToServer.Dig(x + 1, y, z)); run(s, 66, a); a.link.send(new ToServer.Break(x + 1, y, z)); run(s, 1, a); assertEquals(Block.AIR, at(s, 1, 0, 0));
            // Breaks early after a hiccup and builds there at once: the block comes first, then the new one, and nothing is lost.
            block(s, a, 1, 0, 0, Block.STONE); a.link.send(new ToServer.Dig(x + 1, y, z)); run(s, 60, a); a.link.send(new ToServer.Break(x + 1, y, z)); a.link.send(new ToServer.Place(x + 1, y, z, Block.DIRT.id(), (byte) 1, true)); run(s, 1, a); assertEquals(Block.STONE, at(s, 1, 0, 0)); run(s, 8, a); assertEquals(Block.DIRT, at(s, 1, 0, 0)); assertEquals(Block.DIRT, a.world.get(x + 1, y, z)); assertEquals(4, a.bag.get(Items.of(Block.DIRT)));
        }
    }
    @Test void survivalBuildsOnlyFromTheBag() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); say(s, a, "/give planks 1", "/survival"); int planks = Items.of(Block.PLANKS); run(s, 5, a);
            a.link.send(new ToServer.Place(x + 1, y, z, Block.OBSIDIAN.id())); a.link.send(new ToServer.Place(x + 2, y, z, Block.STONE.id(), (byte) 1, true)); run(s, 1, a); assertEquals(Block.AIR, at(s, 1, 0, 0)); assertEquals(Block.AIR, at(s, 2, 0, 0)); assertEquals(Block.AIR, a.world.get(x + 1, y, z));
            a.link.send(new ToServer.Place(x + 1, y, z, Block.PLANKS.id())); a.link.send(new ToServer.Place(x + 2, y, z, Block.PLANKS.id())); run(s, 1, a); assertEquals(Block.PLANKS, at(s, 1, 0, 0), "said it was free"); assertEquals(Block.AIR, at(s, 2, 0, 0)); assertTrue(a.bag.isEmpty());
            a.link.send(new ToServer.Give(STONE, 64)); a.link.send(new ToServer.Throw(STONE, 64, false)); say(s, a, "/give iron_pickaxe"); run(s, 60, a); assertTrue(a.bag.isEmpty()); assertTrue(s.drops().isEmpty()); assertFalse(a.bag.containsKey(planks));
            block(s, a, 3, 0, 0, Block.CRAFTER); a.link.send(new ToServer.Use(x + 3, y, z, STONE, false)); a.link.send(new ToServer.Carve(x + 1, y, z, 0, 0x0F, CHISEL, false)); run(s, 1, a); assertEquals(0, s.world().shape(x + 1, y, z), "cut without a chisel");
        }
    }
    /** A cut takes the strokes of what comes off, however many are asked for at once, and none is lost. */
    @Test void aChiselIsNoFasterThanAHand() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); say(s, a, "/give chisel", "/survival"); run(s, 100, a); int each = Digging.strokes(Block.STONE, 1), blocks = 9; double work = 0;
            for (int n = 0; n < blocks; n++) { int dx = n % 3 - 1, dz = 1 + n / 3; block(s, a, dx, 0, dz, Block.STONE); int was = 0; for (int i = 0; i < 7; i++) { int to = Shapes.mask(was) & ~(1 << i); a.link.send(new ToServer.Carve(x + dx, y, z + dz, was, to, CHISEL, true)); was = to; work += each * Digging.SWING; } }
            run(s, 100, a); int off = 0; for (int n = 0; n < blocks; n++) off += 8 - Shapes.volume(s.world().shape(x + n % 3 - 1, y, z + 1 + n / 3)); assertTrue(off * each <= (5 + Toil.BANK) / Digging.SWING + 2, off + " pieces in five seconds"); assertTrue(off > 0);
            run(s, (int) (work * 20), a); for (int n = 0; n < blocks; n++) assertEquals(1, Shapes.volume(s.world().shape(x + n % 3 - 1, y, z + 1 + n / 3)), "none is lost");
        }
    }
    @Test void aLargeCutInHardRockTakesLongAndAnHonestOneIsNotHeldUp() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); say(s, a, "/give chisel", "/survival"); run(s, 100, a); int n = Digging.strokes(Block.OBSIDIAN, 7);
            block(s, a, 1, 0, 0, Block.OBSIDIAN); a.link.send(new ToServer.Carve(x + 1, y, z, 0, 1, CHISEL, true)); int t = 0; while (s.world().shape(x + 1, y, z) != 1 && t++ < 600) run(s, 1, a); assertEquals(10, t / 20.0, 2.5, "seven eighths of obsidian"); assertEquals(1, a.world.shape(x + 1, y, z));
            run(s, 40, a); block(s, a, 1, 0, 0, Block.OBSIDIAN); a.link.send(new ToServer.Dig(x + 1, y, z)); run(s, (int) Math.ceil((n - 1) * Digging.SWING * 20), a); assertEquals(0, s.world().shape(x + 1, y, z)); a.link.send(new ToServer.Carve(x + 1, y, z, 0, 1, CHISEL, true)); run(s, 1, a); assertEquals(1, s.world().shape(x + 1, y, z));
        }
        try (GameServer s = new GameServer(dir.resolve("free"), 42)) { var a = on(s, "a"); block(s, a, 1, 0, 0, Block.OBSIDIAN); a.link.send(new ToServer.Carve(x + 1, y, z, 0, 1, CHISEL, false)); run(s, 1, a); assertEquals(1, s.world().shape(x + 1, y, z), "building for free is at once"); }
    }
    /** One step up and then not a word: the server notices by its own clock. */
    @Test void silenceInTheAirIsNoticed() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); say(s, a, "/survival"); run(s, 3, a); a.moved = null; run(s, 400, a); assertNull(a.moved, "stands still on the ground");
            a.link.send(new ToServer.Move(x + .5, y + 5, z + .5, 0, 0)); run(s, (int) (Footing.PATIENCE * 20) - 40, a); assertNull(a.moved, "a bad line is forgiven"); run(s, 80, a); assertNotNull(a.moved, "hangs there"); assertEquals(y, a.moved.y(), 1);
            // The ground is dug away under somebody who says nothing.
            stand(a, 0, 0); run(s, 40, a); a.moved = null; for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) block(s, a, dx, -1, dz, Block.AIR); run(s, (int) (Footing.PATIENCE * 20) + 60, a); assertNotNull(a.moved, "nothing under the feet");
            // In creative nobody minds.
            say(s, a, "/creative"); a.moved = null; a.link.send(new ToServer.Move(x + .5, y + 5, z + .5, 0, 0)); run(s, 400, a); assertNull(a.moved);
        }
        // A pause: one tick after an hour counts as a short one.
        World w = new World(); w.put(new Chunk(0, 0)); Footing f = new Footing(); f.reset(8, 50, 8, 0); assertTrue(f.allows(w, 8, 50, 8, .05, true, c -> false)); for (int i = 0; i < 20; i++) assertTrue(f.waits(w, 8, 50, 8, true, false, 3600));
    }
    @Test void spectatorsLeaveTheStarsAlone() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); say(s, a, "/spectator"); a.stars.clear(); a.notes.clear(); say(s, a, "/star"); assertTrue(a.stars.isEmpty()); assertTrue(a.notes.getLast().startsWith("Spectators"), a.notes + "");
            a.sky = null; say(s, a, "/time set 20"); assertNotNull(a.sky, "the time may be set"); a.sky = null; say(s, a, "/weather rain"); assertNotNull(a.sky, "and the weather");
        }
    }
    @Test void aDamagedModeGivesNothingAway() {
        Properties p = new Properties(); assertEquals(Mode.SURVIVAL, Storage.mode(p), "an empty file"); p.setProperty("x", "1"); assertEquals(Mode.CREATIVE, Storage.mode(p), "from before there were modes");
        for (String s : new String[]{"", "CREATIV", "\0\0", "7"}) { p.setProperty("mode", s); assertEquals(Mode.SURVIVAL, Storage.mode(p), s); }
    }
    /** The first mode comes with the join: said once, and kept even if the game dies at once. */
    @Test void theFirstModeIsSaidOnceAndSavedAtOnce() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var p = Link.pair(); s.connect(p.server()); p.client().send(new ToServer.Join("c", 2, Mode.CREATIVE)); s.tick(); s.tick(); int notes = 0, modes = 0;
            for (ToClient m; (m = p.client().poll()) != null; ) if (m instanceof ToClient.Note n && n.text().equals(Mode.CREATIVE.says)) notes++; else if (m instanceof ToClient.Mode n) { modes++; assertEquals(Mode.CREATIVE, n.mode()); }
            assertEquals(1, notes); assertEquals(1, modes);
            Properties kept = new Properties(); try (var in = java.nio.file.Files.newInputStream(dir.resolve("players/c.properties"))) { kept.load(in); } assertEquals(Mode.CREATIVE, Storage.mode(kept), "before any other save");
        }
    }
    @Test void nobodyFliesInSurvival() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); say(s, a, "/survival"); run(s, 3, a);
            // Straight up, slowly.
            a.moved = null; double top = y; for (int i = 0; i < 160 && a.moved == null; i++) { a.link.send(new ToServer.Move(x + .5, y + i * .15, z + .5, 0, 0)); run(s, 1, a); top = y + i * .15; } assertNotNull(a.moved, "nobody noticed"); assertTrue(top < y + 18, "rose to " + (top - y)); assertEquals(y, a.moved.y(), 1);
            stand(a, 0, 0); run(s, 40, a); assertBuilds(s, a, 1); // back on the ground all is well
            // Hangs in the air beside the floor, one step up; and sinks too slowly for a fall.
            a.moved = null; for (int i = 0; i < 130; i++) { a.link.send(new ToServer.Move(x + 9.5, y + .5, z + .5, 0, 0)); run(s, 1, a); } assertNotNull(a.moved, "hovering"); assertTrue(a.moved.x() < x + 9, "put back where it stood");
            stand(a, 0, 0); run(s, 40, a); a.moved = null; for (int i = 0; i < 130; i++) { a.link.send(new ToServer.Move(x + .5, y + 20 - i * .02, z + .5, 0, 0)); run(s, 1, a); } assertNotNull(a.moved, "sinking slowly");
        }
    }
    @Test void nobodyWalksThroughRockInSurvival() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); for (int dx = 1; dx <= 5; dx++) for (int dy = 0; dy < 2; dy++) block(s, a, dx, dy, 0, Block.STONE); say(s, a, "/survival"); run(s, 3, a); a.moved = null; double far = 0;
            for (int i = 0; i < 30 && a.moved == null; i++) { a.link.send(new ToServer.Move(far = x + .5 + i * .2, y, z + .5, 0, 0)); run(s, 1, a); } assertNotNull(a.moved, "went through a wall"); assertTrue(far < x + 5); assertTrue(a.moved.x() < x + 1.5, "put back in front of it");
        }
        // Whoever has dug it away already, and only waits for the server, may go on.
        World w = new World(); w.put(new Chunk(0, 0)); for (int i = 0; i < 9; i++) for (int h = 0; h < 4; h++) w.set(i, h + 9, 0, Block.STONE);
        for (boolean open : new boolean[]{false, true}) { Footing f = new Footing(); f.reset(.5, 10, .5, 0); boolean all = true; for (int i = 0; i < 40; i++) all &= f.allows(w, .5 + i * .2, 10, .5, i * .05, true, cell -> open); assertEquals(open, all); }
    }
    private void assertBuilds(GameServer s, GameServerTest.Fake a, int dz) throws Exception { Items.gain(new HashMap<>(), STONE, 1); block(s, a, 0, 0, dz, Block.VINES); a.link.send(new ToServer.Break(x, y, z + dz)); run(s, 8, a); assertEquals(Block.AIR, at(s, 0, 0, dz)); }
    @Test void walkingJumpingTravellingAndFallingAreFine() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); say(s, a, "/survival"); run(s, 3, a); a.moved = null; double v = Rules.JUMP_SPEED, h = 0; for (int i = 0; i < 12; i++) { a.link.send(new ToServer.Move(x + .5 + i * .2, y + h, z + .5, 0, 0)); run(s, 1, a); h = Math.max(0, h + v * .05 - 13 * .0025); v -= 26 * .05; } assertNull(a.moved);
            say(s, a, "/creative", "/tp " + (x + 2) + " " + (y + 40) + " " + z, "/survival"); assertNotNull(a.moved); a.moved = null; double fy = y + 40; v = 0; while (fy > y) { v = Math.min(55, v + 1.3); fy = Math.max(y, fy - v * .05); a.link.send(new ToServer.Move(x + 2, fy, z, 0, 0)); run(s, 1, a); } assertNull(a.moved, "a long fall is no flight");
        }
    }
    @Test void laddersCarryAndNothingElseDoes() throws Exception {
        for (boolean ladder : new boolean[]{true, false}) try (GameServer s = new GameServer(dir.resolve("l" + ladder), 42)) {
            var a = on(s, "a"); for (int dy = 0; dy < 20; dy++) { block(s, a, 0, dy, -1, Block.STONE); if (ladder) { s.world().set(x, y + dy, z, Block.LADDER, Fittings.of(Block.LADDER, 5)); a.world.set(x, y + dy, z, Block.LADDER, Fittings.of(Block.LADDER, 5)); } } say(s, a, "/survival"); run(s, 3, a); a.moved = null;
            for (int i = 0; i < 260; i++) { a.link.send(new ToServer.Move(x + .5, y + Math.min(10, i * .15), z + .5, 0, 0)); run(s, 1, a); } assertEquals(ladder, a.moved == null, "ten seconds in the middle of a wall");
        }
    }
    /** Buckets, doors, furnaces, beds, ladders and trellises. The client always says that things are free and that it holds them. */
    @Test void everydayThingsKeepToTheMode() throws Exception {
        int bucket = Items.of(Items.Material.BUCKET), water = Items.of(Items.Material.BUCKET_WATER), coal = Items.of(Items.Material.COAL), door = Items.of(Block.DOOR), trellis = Items.of(Block.TRELLIS), shape = Fittings.of(Block.DOOR, 3), cold = Fittings.of(Block.FURNACE, 3);
        for (Mode mode : Mode.values()) for (boolean owns : new boolean[]{false, true}) try (GameServer s = new GameServer(dir.resolve(mode.name() + owns), 42)) {
            String at = mode + (owns ? ", has it all" : ", has nothing"); var a = on(s, "a"); boolean touches = mode != Mode.SPECTATOR, builds = mode == Mode.CREATIVE || touches && owns, pays = mode == Mode.SURVIVAL && owns;
            for (int dy = 0; dy < 2; dy++) { s.world().set(x + 2, y + dy, z - 2, Block.DOOR, shape | (dy == 1 ? Fittings.FAR : 0)); } s.world().set(x + 2, y, z - 3, Block.FURNACE, cold); block(s, a, -2, 0, -2, Block.WATER); block(s, a, -2, -1, 3, Block.FARMLAND);
            for (int[] d : new int[][]{{-3, -2}, {-1, -2}, {-2, -3}, {-2, -1}}) block(s, a, d[0], 0, d[1], Block.STONE);
            if (owns) say(s, a, "/give bucket", "/give door", "/give trellis", "/give coal 3"); say(s, a, "/" + mode.name().toLowerCase(Locale.ROOT)); run(s, 5, a); Map<Integer, Integer> had = new HashMap<>(a.bag);
            a.link.send(new ToServer.Place(x + 2, y, z + 2, Block.DOOR.id(), (byte) 1, false, shape)); a.link.send(new ToServer.Place(x - 2, y, z + 3, Block.TRELLIS.id(), (byte) 0, false)); run(s, 2, a);
            assertEquals(builds ? Block.DOOR : Block.AIR, at(s, 2, 0, 2), at); assertEquals(builds ? Block.DOOR : Block.AIR, at(s, 2, 1, 2), at); assertEquals(builds ? Block.TRELLIS : Block.AIR, at(s, -2, 0, 3), at); assertEquals(at(s, 2, 1, 2), a.world.get(x + 2, y + 1, z + 2), at + ": the client sees the same");
            a.link.send(new ToServer.Use(x - 2, y, z - 2, bucket, false)); run(s, 1, a); assertEquals(builds, at(s, -2, 0, -2) != Block.WATER, at + ": fills a bucket");
            Map<Integer, Integer> now = new HashMap<>(had); if (pays) { now.remove(door); now.remove(trellis); now.remove(bucket); now.put(water, 1); } assertEquals(now, a.bag, at);
            a.link.send(new ToServer.Use(x - 2, y, z - 2, water, false)); run(s, 1, a); assertEquals(builds || !touches || !owns, at(s, -2, 0, -2) == Block.WATER, at + ": empties a bucket"); if (pays) { now.remove(water); now.put(bucket, 1); } assertEquals(now, a.bag, at);
            // Opening things costs nothing, but a spectator cannot.
            a.link.send(new ToServer.Use(x + 2, y, z - 2, 0, false)); run(s, 1, a); assertEquals(touches, (s.world().shape(x + 2, y + 1, z - 2) & Fittings.OPEN) != 0, at + ": opens a door");
            a.link.send(new ToServer.Use(x + 2, y, z - 3, 0, false)); run(s, 1, a); assertEquals(touches, a.furnace != null && a.furnace.open(), at); a.link.send(new ToServer.Stow(x + 2, y, z - 3, coal, 64, true)); run(s, 1, a); if (touches) { assertEquals(owns ? 3 : 0, a.furnace.counts()[1], at + ": no more coal than there is"); now.remove(coal); } assertEquals(now, a.bag, at);
            a.link.send(new ToServer.Stow(x + 2, y, z - 3, coal, 64, false)); run(s, 1, a); if (touches && owns) now.put(coal, 3); assertEquals(now, a.bag, at);
            // Dug again at once: both halves of the door are gone, and one door comes back at most.
            a.link.send(new ToServer.Break(x + 2, y + 1, z + 2)); run(s, 30, a); assertEquals(Block.AIR, at(s, 2, 0, 2), at); int doors = a.bag.getOrDefault(door, 0) + s.drops().stream().filter(d -> d.item == door).mapToInt(d -> d.count).sum(); if (mode != Mode.CREATIVE) assertEquals(owns ? 1 : 0, doors, at);
        }
    }
    @Test void onlyLivingWoodFallsAtTheSecondWarnedBlow() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); int trunk = Shapes.NATURAL | Shapes.POST | 7 << 6; for (int i = 0; i < 4; i++) { s.world().set(x + 1, y + i, z, Block.LOG, trunk | (i == 3 ? 1 : 3)); s.world().set(x + 2, y + i, z, Block.PLANKS); } say(s, a, "/survival"); run(s, 100, a);
            a.link.send(new ToServer.Break(x + 1, y, z)); int t = 0; while (a.notes.stream().noneMatch(n -> n.contains("holds up")) && t++ < 400) run(s, 1, a); assertTrue(t < 400, "no warning"); run(s, 30, a);
            block(s, a, 1, 0, 0, Block.STONE); a.link.send(new ToServer.Break(x + 1, y, z)); assertTrue(ticksUntilGone(s, a, 1, 0, 0) > 40, "stone put in its place takes its time");
        }
    }
    @Test void padsAreSetOnlyWithARealHammer() throws Exception {
        for (Mode mode : new Mode[]{Mode.SURVIVAL, Mode.SPECTATOR}) for (boolean owns : new boolean[]{false, true}) try (GameServer s = new GameServer(dir.resolve("p" + mode + owns), 42)) {
            var a = on(s, "a"); int hammer = Items.all().stream().filter(i -> Items.tool(i) == Items.Tool.HAMMER).findFirst().orElseThrow(); a.link.send(new ToServer.Place(x + 2, y, z, Block.SPRING_PAD.id(), (byte) 0)); if (owns) a.link.send(new ToServer.Give(hammer, 1)); run(s, 2, a); long key = Gears.key(x + 2, y, z); int was = a.items.get(key);
            say(s, a, "/" + mode.name().toLowerCase(Locale.ROOT)); a.link.send(new ToServer.Use(x + 2, y, z, hammer, false)); run(s, 1, a); boolean may = owns && mode == Mode.SURVIVAL; assertEquals(may ? Springs.stronger(was) : was, a.items.get(key), mode + " " + owns);
            was = a.items.get(key); a.link.send(new ToServer.Turn(x + 2, y, z)); run(s, 1, a); assertEquals(may ? Springs.turned(was) : was, a.items.get(key), mode + " " + owns);
        }
    }
    @Test void anybodyButASpectatorSetsPegs() throws Exception {
        for (Mode mode : Mode.values()) try (GameServer s = new GameServer(dir.resolve("d" + mode), 42)) {
            var a = on(s, "a"); a.link.send(new ToServer.Place(x + 2, y, z, Block.PEG_DRUM.id(), (byte) 0)); run(s, 2, a); say(s, a, "/" + mode.name().toLowerCase(Locale.ROOT)); boolean may = mode != Mode.SPECTATOR;
            a.link.send(new ToServer.Peg(x + 2, y, z, (byte) 3, (byte) 4)); a.link.send(new ToServer.Crank(x + 2, y, z)); run(s, 2, a); Tune t = a.tunes.get(Gears.key(x + 2, y, z)); assertEquals(may, t.has(3, 4), mode + ""); assertEquals(may ? 1 : 0, t.turn, mode + "");
        }
    }
    @Test void aSpectatorTouchesNothing() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); say(s, a, "/give stone 10", "/give log 10", "/give chisel"); block(s, a, 1, 0, 0, Block.STONE); a.link.send(new ToServer.Place(x + 2, y, z, Block.CHEST.id())); a.link.send(new ToServer.Place(x + 3, y, z, Block.TNT.id())); a.link.send(new ToServer.Place(x + 2, y, z + 1, Block.MOTOR.id(), (byte) 0)); run(s, 2, a); float speed = a.speeds.get(Gears.key(x + 2, y, z + 1));
            say(s, a, "/spectator"); Map<Integer, Integer> bag = new HashMap<>(a.bag); a.chest = null; int recipe = 0; while (Items.recipes().get(recipe).out().item() != Items.of(Block.PLANKS)) recipe++;
            for (ToServer m : new ToServer[]{new ToServer.Break(x + 1, y, z), new ToServer.Dig(x + 1, y, z), new ToServer.Place(x - 1, y, z, Block.STONE.id()), new ToServer.Place(x - 1, y, z, Block.STONE.id(), (byte) 1, true), new ToServer.Carve(x + 1, y, z, 0, 0x0F, CHISEL, false), new ToServer.Use(x + 2, y, z, 0, false), new ToServer.Use(x + 2, y, z + 1, 0, false),
                new ToServer.Stow(x + 2, y, z, STONE, 5, true), new ToServer.Throw(STONE, 5, true), new ToServer.Throw(STONE, 5, false), new ToServer.Craft(recipe, 1, false), new ToServer.Give(STONE, 5), new ToServer.Ignite(x + 3, y, z), new ToServer.Say("/give stone 5")}) a.link.send(m);
            a.world.set(x + 1, y, z, Block.AIR); a.link.send(new ToServer.Break(x + 1, y, z)); run(s, 100, a);
            assertEquals(Block.STONE, at(s, 1, 0, 0)); assertEquals(Block.STONE, a.world.get(x + 1, y, z), "it is shown the truth"); assertEquals(0, s.world().shape(x + 1, y, z)); assertEquals(Block.AIR, at(s, -1, 0, 0)); assertEquals(Block.TNT, at(s, 3, 0, 0)); assertEquals(bag, a.bag); assertNull(a.chest); assertTrue(s.drops().isEmpty()); assertEquals(speed, a.speeds.get(Gears.key(x + 2, y, z + 1)));
            // Picks nothing up and stands in nobody's way.
            var b = new GameServerTest.Fake(s, "b"); run(s, 80, a, b); b.link.send(new ToServer.Move(x + .5, y, z - 2.5, 180, 40)); b.link.send(new ToServer.Throw(COBBLE, 3, false)); run(s, 80, a, b); assertEquals(bag, a.bag); b.link.send(new ToServer.Place(x, y, z, Block.PLANKS.id())); run(s, 1, a, b); assertEquals(Block.PLANKS, at(s, 0, 0, 0));
            // Through the ground, unhindered.
            a.moved = null; for (int i = 0; i < 60; i++) { a.link.send(new ToServer.Move(x + .5, y - i, z + .5, 0, 0)); run(s, 1, a, b); } assertNull(a.moved);
        }
    }
    @Test void comingOutOfARockEndsInAFreePlace() throws Exception {
        for (Mode to : new Mode[]{Mode.SURVIVAL, Mode.CREATIVE}) try (GameServer s = new GameServer(dir.resolve(to.name()), 42)) {
            var a = on(s, "a"); for (int dx = -5; dx <= 5; dx++) for (int dy = 0; dy < 9; dy++) for (int dz = -5; dz <= 5; dz++) block(s, a, dx, dy, dz, Block.STONE); block(s, a, 3, 4, 0, Block.AIR); block(s, a, 3, 5, 0, Block.AIR); block(s, a, 1, 4, 0, Block.AIR); // one hole is high enough, a nearer one is not
            say(s, a, "/spectator"); a.link.send(new ToServer.Move(x + .5, y + 4.2, z + .5, 0, 0)); run(s, 1, a); a.moved = null; say(s, a, "/" + to.name().toLowerCase(Locale.ROOT)); assertEquals(to, a.mode); assertNotNull(a.moved); assertEquals(x + 3.5, a.moved.x()); assertEquals(y + 4, a.moved.y()); assertEquals(z + .5, a.moved.z());
            // What was sent before it knew does not put it back into the rock.
            a.link.send(new ToServer.Move(x - 4.5, y + 4.2, z + .5, 0, 0)); run(s, 1, a); a.link.send(new ToServer.Move(x + 3.5, y + 4, z + .5, 0, 0)); a.link.send(new ToServer.Say("/where")); run(s, 1, a); assertTrue(a.notes.getLast().startsWith(String.format(Locale.ROOT, "%.0f ", x + 3.5)), a.notes.getLast());
        }
    }
    @Test void whatWasFreeCannotBeTakenBackAsMore() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); say(s, a, "/give stone 1", "/give chisel"); a.link.send(new ToServer.Place(x + 1, y, z, Block.STONE.id())); a.link.send(new ToServer.Place(x + 2, y, z, Block.STONE.id(), (byte) 1, true)); a.link.send(new ToServer.Carve(x + 1, y, z, 0, 0x0F, CHISEL, false)); run(s, 1, a); assertNull(a.bag.get(STONE));
            say(s, a, "/survival"); run(s, 100, a); for (int i = 1; i <= 2; i++) { a.link.send(new ToServer.Break(x + i, y, z)); run(s, 5, a); assertEquals(Block.STONE, at(s, i, 0, 0), "dug in one blow"); run(s, 70, a); assertEquals(Block.AIR, at(s, i, 0, 0)); stand(a, i, 0); run(s, 60, a); stand(a, 0, 0); }
            assertNull(a.bag.get(STONE), "stone came back as stone: " + a.bag); assertEquals(1, a.bag.get(COBBLE));
            // In survival itself taking back works as before.
            say(s, a, "/creative", "/give stone 1", "/survival"); run(s, 100, a); a.link.send(new ToServer.Place(x + 1, y, z, Block.STONE.id(), (byte) 1, true)); run(s, 20, a); a.link.send(new ToServer.Break(x + 1, y, z)); run(s, 2, a); assertEquals(Block.AIR, at(s, 1, 0, 0)); stand(a, 1, 0); run(s, 60, a); assertEquals(1, a.bag.get(STONE));
        }
    }
    @Test void aBreakThatWaitsIsDroppedWithTheMode() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); say(s, a, "/survival"); run(s, 60, a); block(s, a, 1, 0, 0, Block.STONE); a.world.set(x + 1, y, z, Block.AIR); a.link.send(new ToServer.Break(x + 1, y, z)); run(s, 2, a); say(s, a, "/spectator"); run(s, 200, a); assertEquals(Block.STONE, at(s, 1, 0, 0)); assertEquals(Block.STONE, a.world.get(x + 1, y, z));
        }
    }
    @Test void survivalWalksAndWaits() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = on(s, "a"); say(s, a, "/survival"); a.moved = null;
            for (String c : List.of("/tp 10 90 -20", "/visit volcano", "/time set 3", "/weather rain", "/star")) { say(s, a, c); assertTrue(a.notes.getLast().startsWith("Not in survival"), c); }
            a.link.send(new ToServer.Visit("OIL_GEYSER")); run(s, 2, a); assertNull(a.moved);
            say(s, a, "/time"); assertTrue(a.notes.getLast().startsWith("It is")); say(s, a, "/creative"); say(s, a, "/tp 10 90 -20"); assertNotNull(a.moved);
        }
    }
    @Test void aNewPlayerLooksAtTheGeyser() throws Exception {
        for (long seed : new long[]{42, 7, 1234}) try (GameServer s = new GameServer(dir.resolve("w" + seed), seed)) {
            var a = new GameServerTest.Fake(s, "a", null); run(s, 2, a); Landmark l = new Terrain(seed).find("OIL_GEYSER", 0, 0); double yaw = Math.toRadians(a.me.yaw()), dx = l.x() - a.me.x(), dz = l.z() - a.me.z();
            assertTrue((Math.sin(yaw) * dx - Math.cos(yaw) * dz) / Math.hypot(dx, dz) > .999, "seed " + seed + " looks elsewhere");
            assertTrue(s.hidden(new double[]{a.me.x(), a.me.y(), a.me.z()}, l) < 78, "seed " + seed + ": the geyser, 80 high, is hidden");
        }
    }
}
