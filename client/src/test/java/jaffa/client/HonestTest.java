package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/** The real client's arm and legs against the checks of the server: nobody honest may be held up, at any frame rate and with a bad connection. */
class HonestTest {
    static final int[] RATES = {8, 10, 15, 20, 30, 60, 100, 144, 240};
    /** Uneven delay: messages keep their order, and now and then all wait for a while. */
    private static final class Line { final Random r; final double uneven, hitch; double free = 0; Line(long seed, double uneven, double hitch) { r = new Random(seed); this.uneven = uneven; this.hitch = hitch; }
        double arrives(double sent) { double at = sent + .03 + r.nextDouble() * uneven + (hitch > 0 && r.nextInt(400) == 0 ? hitch : 0); free = Math.max(free, at); return Math.ceil(free * 20) / 20; } } // the server looks twenty times a second

    /** Digs a row of blocks with the button held; returns the longest that any break had to wait. */
    private static double dig(int fps, long seed, double uneven, double hitch, boolean clicks) {
        Random r = new Random(seed); Line line = new Line(seed, uneven, hitch); Swing swing = new Swing(); Mining mining = new Mining(); Toil toil = new Toil(); double now = 0, longest = 0, dt; int cell = 0, broken = 0;
        Block[] all = Arrays.stream(Block.values()).filter(Block::breakable).toArray(Block[]::new); int[] tools = {0, Items.of(Items.Material.WOODEN_PICKAXE), Items.of(Items.Material.STONE_AXE), Items.of(Items.Material.IRON_PICKAXE), Items.of(Items.Material.IRON_SHOVEL), Items.of(Items.Material.IRON_AXE), Items.of(Items.Material.DIAMOND_PICKAXE)};
        Block b = Block.DIRT; int tool = 0; swing.press();
        for (int frame = 0; now < 90; frame++) {
            double real = 1.0 / fps * (.6 + .8 * r.nextDouble()) + (r.nextInt(300) == 0 ? .4 : 0); now += real; dt = Math.min(.1, real); // as in Main
            if (r.nextInt(fps * 4) == 0) tool = tools[r.nextInt(tools.length)]; // changes tools in the middle of a block, too
            boolean down = !clicks || frame % 4 < 2; if (clicks && frame % 4 == 0) swing.press();
            if (!swing.update(dt, down, Swing.Kind.of(tool), Digging.SWING)) continue;
            if (!mining.blow(cell, 1, 0, b, tool, false, now)) { if (mining.began()) toil.begin(Gears.key(cell, 1, 0), b, line.arrives(now)); continue; }
            swing.rest(Digging.pause(mining.blows() * Digging.SWING)); double at = line.arrives(now); longest = Math.max(longest, toil.due(Gears.key(cell, 1, 0), b, Digging.swings(b, Items.tool(tool), Items.tier(tool)), at) - at); broken++;
            cell++; b = r.nextInt(3) == 0 ? Block.LEAVES : all[r.nextInt(all.length)]; if (Digging.swings(b, Items.Tool.NONE, 0) > 20) b = Block.STONE;
        }
        assertTrue(broken > 10); return longest;
    }
    @Test void digsAreNotHeldUpOnAGoodLine() { for (int fps : RATES) for (boolean clicks : new boolean[]{false, true}) for (int seed = 0; seed < 6; seed++) assertEquals(0, dig(fps, seed, .02, 0, clicks), 1e-6, fps + " fps, seed " + seed + (clicks ? ", clicking" : "")); }
    @Test void aBadLineCostsAMomentAndNoBlock() { double worst = 0; for (int fps : RATES) for (int seed = 0; seed < 6; seed++) worst = Math.max(worst, dig(fps, seed, .25, .8, false)); assertTrue(worst < 1, "waited " + worst); }

    private static World land(long seed) {
        World w = new World(); Random r = new Random(seed); int[] shapes = {0, 0x0F, 0xAF, 0xCF, 0x3F, Shapes.slope(0, 2, 2, 0, 0), Shapes.slope(0, 0, 2, 0, 2), Shapes.POST | Shapes.FENCE};
        for (int cx = -3; cx < 3; cx++) for (int cz = -3; cz < 3; cz++) w.put(new Chunk(cx, cz));
        for (int x = -48; x < 48; x++) for (int z = -48; z < 48; z++) {
            int h = 20 + (int) (4 * Math.sin(x * .3) + 4 * Math.cos(z * .23)) + (r.nextInt(12) == 0 ? 2 : 0) - (x / 9 % 4 == 0 && z / 7 % 3 == 0 ? 14 : 0);
            for (int y = 1; y <= h; y++) w.set(x, y, z, Block.STONE); if (r.nextInt(5) == 0) w.set(x, h + 1, z, Block.STONE, shapes[r.nextInt(shapes.length)]); else if (h < 14) for (int y = h + 1; y < 13; y++) w.set(x, y, z, Block.WATER);
        }
        return w;
    }
    /** Runs, jumps, falls and swims about; every move must be allowed. */
    private static void roam(int fps, long seed, double uneven, double hitch, boolean blasts) {
        World w = land(seed); Random r = new Random(seed + 99); Line line = new Line(seed, uneven, hitch); Player p = new Player(); p.body.x = r.nextInt(60) - 30 + .5; p.body.z = r.nextInt(60) - 30 + .5; p.body.y = 40; Footing f = new Footing(); f.reset(p.body.x, p.body.y, p.body.z, 0);
        double now = 0; Player.Wish wish = new Player.Wish(1, 0, true, true, false); int aloft = 0; double top = 0;
        while (now < 45) {
            double real = 1.0 / fps * (.6 + .8 * r.nextDouble()) + (r.nextInt(300) == 0 ? 1.2 : 0); now += real; double dt = Math.min(.1, real);
            if (r.nextInt(fps) == 0) { p.yaw = r.nextInt(360); wish = new Player.Wish(r.nextInt(3) - .5, r.nextInt(3) - 1, r.nextInt(3) > 0, r.nextBoolean(), false); }
            if (Math.abs(p.body.x) > 40 || Math.abs(p.body.z) > 40) p.yaw = (float) Math.toDegrees(Math.atan2(-p.body.x, p.body.z));
            if (blasts && r.nextInt(fps * 3) == 0) { p.push(new ToClient.Explosion(1, p.body.x + r.nextDouble() - .5, p.body.y - .3, p.body.z + r.nextDouble() - .5, Rules.TNT_POWER)); f.blast(); }
            // As hard as the strongest spring pad.
            if (blasts && p.body.onGround && r.nextInt(fps * 2) == 0) { p.body.vy = Math.sqrt(2 * Rules.GRAVITY * 20); p.body.vx = 23 * Math.sin(now); p.body.vz = 23 * Math.cos(now); p.body.onGround = false; }
            for (double left = dt; left > 0; left -= 1 / 60.0) p.update(w, wish, Math.min(left, 1 / 60.0));
            double was = p.body.y; if (!p.body.onGround) aloft++; top = Math.max(top, p.body.vy);
            assertTrue(f.allows(w, p.body.x, p.body.y, p.body.z, line.arrives(now), w.chunkAt((int) Math.floor(p.body.x), (int) Math.floor(p.body.z)) != null, cell -> false), fps + " fps, seed " + seed + ": sent back at " + p.body.x + " " + was + " " + p.body.z + " after " + now + " s, last foothold " + f.x + " " + f.y + " " + f.z + ", speed " + p.body.vy + " ground " + p.body.onGround + " " + w.get((int) Math.floor(p.body.x), (int) Math.floor(p.body.y), (int) Math.floor(p.body.z)));
        }
        assertTrue(aloft > 30); if (blasts) assertTrue(top > 15, "no blast threw it");
    }
    @Test void nobodyIsSentBackFromACloud() {
        World w = new World(); for (int cx = -5; cx <= 5; cx++) for (int cz = -5; cz <= 5; cz++) { Chunk c = new Chunk(cx, cz); for (int i = 0; i < 256; i++) for (int y : new int[]{10, 70, 71}) c.set(i & 15, y, i >> 4, y == 10 ? Block.STONE : (i >> 4 & 7) < 7 ? Block.CLOUD : Block.AIR); w.put(c); }
        for (int fps : RATES) {
            Player p = new Player(); p.body.x = .5; p.body.z = .5; p.body.y = 74; Footing f = new Footing(); f.reset(.5, 74, .5, 0); double now = 0;
            for (int i = 0; i < 20 * fps; i++) { now += 1.0 / fps; p.yaw = (float) (i * 90.0 / fps); p.update(w, new Player.Wish(1, 0, true, false, false), 1.0 / fps); assertTrue(p.body.y > 69, fps + " fps: it hops"); assertTrue(f.allows(w, p.body.x, p.body.y, p.body.z, now, true, cell -> false), fps + " fps, at " + p.body.y + " after " + now); }
            for (int i = 0; i < 8 * fps; i++) { now += 1.0 / fps; f.allows(w, .5, 90, .5, now, true, cell -> false); } assertFalse(f.allows(w, .5, 90, .5, now + .1, true, cell -> false), "high above it nothing holds");
        }
    }
    @Test void walkersAndJumpersAreNeverSentBack() { for (int fps : RATES) for (int seed = 0; seed < 8; seed++) roam(fps, seed, .02, 0, false); }
    @Test void norOnABadLine() { for (int fps : RATES) for (int seed = 0; seed < 8; seed++) roam(fps, seed, .25, .8, false); }
    @Test void norWhenABlastThrowsThem() { for (int fps : RATES) for (int seed = 0; seed < 8; seed++) roam(fps, seed, .1, .5, true); }

    /** Up a high ladder, holding on for long in the middle, sliding down, jumping off. */
    @Test void ladderClimbersAreNeverSentBack() {
        for (int fps : RATES) for (int seed = 0; seed < 4; seed++) {
            World w = new World(); for (int cx = -1; cx < 1; cx++) for (int cz = -1; cz < 1; cz++) w.put(new Chunk(cx, cz)); for (int x = -16; x < 16; x++) for (int z = -16; z < 16; z++) w.set(x, 9, z, Block.STONE);
            for (int y = 10; y < 50; y++) { w.set(0, y, -1, Block.STONE); w.set(0, y, 0, Block.LADDER, Fittings.of(Block.LADDER, 5)); }
            Random r = new Random(seed); Line line = new Line(seed, .25, .8); Player p = new Player(); p.body.x = p.body.z = .5; p.body.y = 10; Footing f = new Footing(); f.reset(.5, 10, .5, 0); double now = 0, high = 0;
            while (now < 40) {
                double real = 1.0 / fps * (.6 + .8 * r.nextDouble()); now += real; Player.Wish wish = now < 8 ? new Player.Wish(1, 0, false, false, false) : now < 18 ? new Player.Wish(0, 0, false, false, true) : now < 21 ? new Player.Wish(0, 0, false, false, false) : now < 25 ? new Player.Wish(0, 0, true, false, false) : new Player.Wish(-1, 0, false, false, false);
                for (double left = Math.min(.1, real); left > 0; left -= 1 / 60.0) p.update(w, wish, Math.min(left, 1 / 60.0)); high = Math.max(high, p.body.y);
                assertTrue(f.allows(w, p.body.x, p.body.y, p.body.z, line.arrives(now), true, cell -> false), fps + " fps, sent back at " + p.body.y + " after " + now + " s");
            }
            assertTrue(high > 25, "only climbed to " + high); assertTrue(p.body.y < 11, "still up at " + p.body.y);
        }
    }

    /** The strongest pads, straight up again and again and far across a valley. */
    @Test void whoeverAPadThrowsIsNeverSentBack() {
        for (int fps : RATES) for (int facing : new int[]{Springs.UP, Springs.EAST}) for (int seed = 0; seed < 3; seed++) {
            World w = new World(); for (int cx = -1; cx < 5; cx++) for (int cz = -1; cz < 1; cz++) w.put(new Chunk(cx, cz)); for (int x = -16; x < 80; x++) for (int z = -16; z < 16; z++) w.set(x, x < 3 ? 59 : 9, z, Block.STONE); w.set(0, 60, 0, Block.SPRING_PAD);
            Player p = new Player(); int item = Springs.item(facing, 3); p.pads = (x, y, z) -> item; p.body.x = p.body.z = .5; p.body.y = 60.6; Footing f = new Footing(); f.reset(.5, 60.6, .5, 0); Random r = new Random(seed); Line line = new Line(seed, .25, .8); double now = 0, high = 0;
            while (now < 20) { double real = 1.0 / fps * (.6 + .8 * r.nextDouble()); now += real; for (double left = Math.min(.1, real); left > 0; left -= 1 / 60.0) p.update(w, new Player.Wish(0, 0, false, false, false), Math.min(left, 1 / 60.0)); high = Math.max(high, p.body.y); assertTrue(f.allows(w, p.body.x, p.body.y, p.body.z, line.arrives(now), true, cell -> false), fps + " fps, sent back at " + p.body.y); }
            assertTrue(high > 68, "thrown to " + high); if (facing == Springs.EAST) assertTrue(p.body.x > 30, "flew to " + p.body.x);
        }
    }
    @Test void padsDoNotThrowGhostsAndAFlightEndsWhenLetGo() {
        World w = land(1); for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) w.set(x, 59, z, Block.STONE); w.set(0, 60, 0, Block.SPRING_PAD); Player.Wish still = new Player.Wish(0, 0, false, false, false); int up = Springs.item(Springs.UP, 3);
        Player p = new Player(); p.pads = (x, y, z) -> up; p.body.x = p.body.z = .5; p.body.y = 60.6; for (int i = 0; i < 40; i++) p.update(w, still, 1 / 60.0); assertTrue(p.thrown()); double high = p.body.y; p.body.vx = p.body.vy = p.body.vz = 0; p.letGo(); assertFalse(p.thrown());
        p.body.x = 1.5; for (int i = 0; i < 20; i++) p.update(w, still, 1 / 60.0); assertTrue(p.body.y < high, "falls"); assertFalse(p.thrown());
        Player g = new Player(); g.pads = p.pads; g.ghost = true; g.body.x = g.body.z = .5; g.body.y = 60.5; g.body.onGround = true; g.update(w, still, 1 / 60.0); assertFalse(g.thrown()); assertNull(g.sprung);
    }
    /** Nine by nine through mixed rock with the real arm, against the clock of the server. */
    @Test void aHammerIsNotHeldUpEither() {
        Items.Material[] all = {Items.Material.WOODEN_HAMMER, Items.Material.STONE_HAMMER, Items.Material.IRON_HAMMER, Items.Material.DIAMOND_HAMMER};
        for (int fps : RATES) for (boolean bad : new boolean[]{false, true}) for (int seed = 0; seed < 4; seed++) {
            World w = new World(); for (int cx = 0; cx < 8; cx++) w.put(new Chunk(cx, 0)); Random r = new Random(seed); for (int x = 0; x < 128; x++) for (int y = 0; y < 3; y++) for (int z = 0; z < 3; z++) w.set(x, 9 + y, z, r.nextInt(8) == 0 ? Block.IRON_ORE : Block.STONE);
            Line line = new Line(seed, bad ? .25 : .02, bad ? .8 : 0); Swing swing = new Swing(); Mining mining = new Mining(); Toil toil = new Toil(); double now = 0, longest = 0; int x = 0, item = Items.of(all[seed]); swing.press();
            while (now < 60 && x < 128) {
                double real = 1.0 / fps * (.6 + .8 * r.nextDouble()); now += real; if (!swing.update(Math.min(.1, real), true, Swing.Kind.of(item), Digging.SWING)) continue; var c = Hammer.cells(w, x, 10, 1, 0); assertEquals(9, c.size()); int blows = Hammer.blows(w, c, item, k -> false); long k = Gears.key(x, 10, 1);
                if (!mining.blow(w, c, 0, item, false, now)) { if (mining.began()) toil.begin(k, w.get(x, 10, 1), line.arrives(now)); continue; }
                swing.rest(Digging.pause(mining.blows() * Digging.SWING)); double at = line.arrives(now); longest = Math.max(longest, toil.due(k, w.get(x, 10, 1), blows, at) - at); x++;
            }
            assertTrue(x > 5, "only " + x); assertTrue(longest < (bad ? 1 : 1e-6), fps + " fps, waited " + longest);
        }
    }
    /** Cuts of all sizes, stroke by stroke, against the clock of the server. */
    @Test void aChiselIsNotHeldUpEither() {
        Block[] all = {Block.DIRT, Block.PLANKS, Block.STONE, Block.OBSIDIAN};
        for (int fps : RATES) for (boolean bad : new boolean[]{false, true}) for (int seed = 0; seed < 4; seed++) {
            World w = new World(); w.put(new Chunk(0, 0)); Random r = new Random(seed); Line line = new Line(seed, bad ? .25 : .02, bad ? .8 : 0); Cutting cut = new Cutting(); Toil toil = new Toil(); double now = 0, longest = 0; int done = 0; long k = Gears.key(5, 9, 5);
            while (now < 60) {
                now += 1.0 / fps * (.6 + .8 * r.nextDouble()); if (!cut.busy()) { Block b = all[r.nextInt(4)]; int off = 1 + r.nextInt(7); w.set(5, 9, 5, b); cut.start(5, 9, 5, b, 0, 0xFF >> off, 1, Digging.strokes(b, off)); }
                switch (cut.beat(w, true, now)) {
                    case STROKE -> { if (cut.began()) toil.begin(k, cut.block, line.arrives(now)); }
                    case DONE -> { double at = line.arrives(now); longest = Math.max(longest, toil.due(k, cut.block, Digging.strokes(cut.block, 8 - Shapes.volume(cut.after)), at) - at); done++; cut.stop(); }
                    case NONE -> { }
                }
            }
            assertTrue(done > 5, "only " + done); assertTrue(longest < (bad ? 1 : 1e-6), fps + " fps, waited " + longest);
        }
    }
    @Test void aCutEndsWhenThePlayerLooksAwayOrTheBlockChanges() {
        World w = new World(); w.put(new Chunk(0, 0)); w.set(5, 9, 5, Block.STONE); Cutting c = new Cutting(); c.start(5, 9, 5, Block.STONE, 0, 0x0F, 1, 3); assertEquals(Cutting.Beat.STROKE, c.beat(w, true, 1)); assertTrue(c.began()); assertTrue(c.cracks() > 0); assertEquals(Cutting.Beat.NONE, c.beat(w, true, 1.1), "an arm needs its time"); assertEquals(Cutting.Beat.NONE, c.beat(w, false, 2)); assertFalse(c.busy());
        c.start(5, 9, 5, Block.STONE, 0, 0x0F, 1, 3); w.set(5, 9, 5, Block.DIRT); assertEquals(Cutting.Beat.NONE, c.beat(w, true, 3)); assertFalse(c.busy());
    }
    @Test void onlyCreativeBuildsForFree() { for (Mode m : Mode.values()) assertEquals(m == Mode.CREATIVE, m.free()); assertTrue(Mode.SURVIVAL.says.contains("/creative")); }
    @Test void aGhostGoesThroughWallsAndNothingMovesIt() {
        World w = land(1); Player p = new Player(); p.ghost = p.fly = true; p.body.x = p.body.z = .5; p.body.y = 10; p.yaw = 90; Player.Wish go = new Player.Wish(1, 0, false, false, false); boolean inside = false;
        for (int i = 0; i < 120; i++) { p.update(w, go, 1 / 60.0); inside |= p.eyesIn(w).solid(); } assertTrue(p.body.x > 20); assertTrue(inside); assertEquals(10, p.body.y, 1e-9); p.push(new ToClient.Explosion(1, p.body.x, 9, p.body.z, 4)); assertEquals(0, p.body.vy, 1e-9);
    }
    @Test void aHeldStrokeHitsNothingAfterCalm() {
        Swing s = new Swing(); s.press(); s.update(.01, true, Swing.Kind.HAND, .3); s.calm(); for (int i = 0; i < 100; i++) assertFalse(s.update(.01, false, Swing.Kind.HAND, .3)); s.press(); boolean hit = false; for (int i = 0; i < 40; i++) hit |= s.update(.01, false, Swing.Kind.HAND, .3); assertTrue(hit);
    }
    @Test void whatFellFromItsPlaceIsNoLongerJustLaid() {
        World w = land(1); Mining m = new Mining(); w.set(0, 40, 0, Block.SAND); m.laid(0, 40, 0, Block.SAND, 0); m.look(w); assertEquals(1, m.need(Gears.key(0, 40, 0), Block.SAND, 0, false, 1)); w.set(0, 40, 0, Block.AIR); m.look(w); w.set(0, 40, 0, Block.SAND); assertEquals(3, m.need(Gears.key(0, 40, 0), Block.SAND, 0, false, 2));
    }
}
