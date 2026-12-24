package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import org.junit.jupiter.api.*;

class CuesTest {
    /** Writes down what was asked for, and lets no wrong name pass. */
    private static final class Paper implements Cues.Output {
        final List<String> once = new ArrayList<>(); final List<Double> loud = new ArrayList<>(); final Map<String, double[]> loops = new HashMap<>();
        public void play(String n, double x, double y, double z, double l) { assertTrue(Sounds.names().contains(n) || (n.endsWith("_step") || n.endsWith("_call") || n.endsWith("_")) && Sounds.names().contains(n + 1), n); assertFalse(Sounds.LOOPS.contains(n), n); once.add(n); loud.add(l); }
        public void note(String n, double x, double y, double z, double l) { play(n, x, y, z, l); }
        public void here(String n) { play(n, 0, 0, 0, 1); }
        public void loop(String n, double x, double y, double z, double l, double p) { assertTrue(Sounds.LOOPS.contains(n), n); loops.put(n, new double[]{x, y, z, l, p}); }
        List<String> heard() { List<String> h = List.copyOf(once); once.clear(); return h; }
    }
    private final Paper paper = new Paper(); private final Cues cues = new Cues(paper); private final ClientWorld cw = new ClientWorld(); private final Player p = new Player();
    CuesTest() {
        for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) { Chunk c = new Chunk(cx, cz); for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) c.set(x, 9, z, Block.PLANKS); cw.world.put(c); }
        p.body.x = p.body.z = .5; p.body.y = 10;
    }
    @AfterEach void close() { cw.close(); }
    private void go(double seconds, Player.Wish wish) { for (double t = 0; t < seconds; t += 1 / 60.0) { p.update(cw.world, wish, 1 / 60.0); cues.moved(cw.world, p, 1 / 60.0); } }
    private static Player.Wish wish(double forward, boolean jump, boolean run) { return new Player.Wish(forward, 0, jump, run, false); }

    @Test void buildingUsesTheMaterialOfTheBlock() {
        cues.broke(Block.STONE, 1, 2, 3); cues.placed(Block.LOG, 1, 2, 3); cues.chiselled(Block.MARBLE, 1, 2, 3); cues.placed(Block.WATER, 1, 2, 3); cues.broke(Block.PRESS, 1, 2, 3);
        assertEquals(List.of("stone_break", "wood_place", "stone_dig", "metal_break"), paper.heard());
    }
    /** Ten seconds of holding the button; returns the number of contacts. */
    private int swing(Swing.Kind k, int fps, boolean atBlock) { Swing s = new Swing(); cues.swung(s, false, false, p); int n = 0; for (int i = 0; i < fps * 10; i++) { boolean c = s.update(1.0 / fps, true, k, atBlock ? .3 : 0); if (c) n++; cues.swung(s, c, atBlock, p); if (c && atBlock) cues.struck(Block.STONE, 0, 0, 0); } return n; }
    @Test void everyBlowIsHeardOnceAtAnyFrameRate() {
        for (int fps : new int[]{8, 15, 30, 60, 144, 300}) {
            int n = swing(Swing.Kind.PICKAXE, fps, true); assertTrue(n >= 28 && n <= 34, fps + " fps: " + n); assertEquals(Collections.nCopies(n, "stone_dig"), paper.heard());
            for (Swing.Kind k : List.of(Swing.Kind.HAMMER, Swing.Kind.SWORD, Swing.Kind.HAND)) { n = swing(k, fps, false); List<String> h = paper.heard(); assertEquals(Set.of(k == Swing.Kind.HAMMER ? "swing_heavy" : "swing_light"), Set.copyOf(h)); assertTrue(h.size() == n || h.size() == n + 1, fps + " fps, " + k + ": " + n + " strokes, " + h.size() + " heard"); }
        }
        assertTrue(paper.loud.stream().allMatch(l -> l == 1 || l <= .5), "the whoosh is soft"); Swing s = new Swing(); s.tap(Swing.Kind.CHISEL); for (int i = 0; i < 60; i++) cues.swung(s, s.update(1 / 60.0, false, Swing.Kind.CHISEL, 0), false, p); assertEquals(List.of(), paper.heard());
    }
    @Test void blastsAndFallingSand() {
        cues.exploded(new ToClient.Explosion(1, 0, 0, 0, 4)); ClientWorld.Fall f = new ClientWorld.Fall(); f.block = Block.SAND; f.landed = 5; cues.landed(f); f.landed = 50; cues.landed(f);
        assertEquals(List.of("explosion", "land_sand", "land_sand"), paper.heard()); assertEquals(.5, paper.loud.get(1), 1e-9); assertEquals(1, paper.loud.get(2));
    }
    @Test void aChestOpensOnceAndClosesOnce() {
        cues.closed(); cues.opened(new ToClient.Chest(1, 2, 3, new int[0], new int[0], true)); cues.opened(new ToClient.Chest(1, 2, 3, new int[0], new int[0], false)); cues.closed(); cues.closed();
        assertEquals(List.of("chest_open", "chest_close"), paper.heard());
    }
    @Test void onlyThingsFromTheGroundArePickedUp() {
        int coal = Items.of(Items.Material.COAL); bag(coal, 1); bag(coal, 5); assertEquals(List.of(), paper.heard(), "crafted or given");
        ClientWorld.Pile l = new ClientWorld.Pile(); l.item = coal; l.x = l.z = 1; l.y = 10; cw.taken.add(l); bag(coal, 6); assertEquals(List.of("pickup"), paper.heard());
        cues.picked(cw, p, 1); cw.taken.clear(); bag(coal, 7); cw.taken.add(l); cues.picked(cw, p, .05); assertEquals(List.of("pickup"), paper.heard(), "a frame later");
        cw.taken.clear(); cues.picked(cw, p, 1); l.x = 9; cw.taken.add(l); bag(coal, 8); assertEquals(List.of(), paper.heard(), "too far away");
    }
    private void bag(int item, int n) { cw.bagItems = new int[]{item}; cw.bagCounts = new int[]{n}; cues.bag(cw); cues.picked(cw, p, .01); }
    @Test void onlyAPressStamps() {
        cw.place(1, 11, 1, new ClientWorld.Machine(Block.PRESS, 0, 32, 0)); cw.place(2, 11, 1, new ClientWorld.Machine(Block.CRAFTER, 0, 32, 0));
        cues.worked(cw, new ToClient.Work(1, 11, 1)); cues.worked(cw, new ToClient.Work(2, 11, 1)); cues.worked(cw, new ToClient.Work(3, 11, 1)); assertEquals(List.of("press"), paper.heard());
    }
    @Test void feetSoundLikeTheFloorAndKeepTime() {
        go(.2, wish(0, false, false)); p.body.x = p.body.z = 20; go(3, wish(1, false, false)); List<String> h = paper.heard();
        assertEquals(Set.of("wood_step"), Set.copyOf(h)); assertTrue(h.size() >= 8 && h.size() <= 9, "steps in three seconds: " + h.size());
        go(1, wish(0, false, false)); assertEquals(List.of(), paper.heard()); p.fly = true; go(1, wish(1, false, false)); assertEquals(List.of(), paper.heard());
    }
    @Test void landingsGrowWithTheFall() {
        go(.2, wish(0, false, false)); go(.05, wish(0, true, false)); go(1, wish(0, false, false)); assertEquals(List.of("land_soft"), paper.heard());
        p.body.y = 18; go(1.5, wish(0, false, false)); assertEquals(List.of("land_hard"), paper.heard());
        p.body.y = 10.3; go(.5, wish(0, false, false)); assertEquals(List.of(), paper.heard(), "a small step down");
    }
    @Test void surroundingsKeepTheirLoops() {
        cues.around(cw, p, 1); assertTrue(paper.loops.isEmpty());
        cw.world.set(3, 10, 0, Block.WATER); cw.world.set(5, 10, 0, Block.WATER_3); cw.world.set(-6, 10, 0, Block.LAVA); cw.place(-3, 11, -2, new ClientWorld.Machine(Block.COG, 0, -64, 0)); cw.place(1, 11, 0, new ClientWorld.Machine(Block.COG, 0, 0, 0));
        ClientWorld.Tnt t = new ClientWorld.Tnt(); t.x = 2; t.y = 10; cw.tnt.put(1, t); cues.around(cw, p, 1);
        assertEquals(Set.of("water", "lava", "cog", "fuse"), paper.loops.keySet()); assertEquals(5.5, paper.loops.get("water")[0], "running water is louder than still water");
        assertArrayEquals(new double[]{-2.5, 11.5, -1.5, .5, 2}, paper.loops.get("cog"), 1e-6);
        paper.loops.clear(); cw.tnt.clear(); cues.around(cw, p, .01); assertFalse(paper.loops.containsKey("fuse")); p.body.x = 40; paper.loops.clear(); cues.around(cw, p, 1); assertTrue(paper.loops.isEmpty(), "out of earshot");
    }
    @Test void animalsCallNowAndThenAndAtOnceWhenFrightened() {
        cw.receiveAll(new ToClient.Animal(1, (byte) 1, (byte) 0, (byte) 0, 2, 10, 2, 0), new ToClient.Animal(2, (byte) 3, (byte) 0, (byte) 0, 4, 10, 2, 0));
        for (int i = 0; i < 60 * 60; i++) { cw.herd.update(1 / 60.0); cues.animals(cw.herd, 1 / 60.0); } List<String> h = paper.heard(); assertEquals(Set.of("sheep_call", "chicken_call"), Set.copyOf(h)); assertTrue(h.size() >= 3 && h.size() <= 18, "calls in a minute: " + h.size());
        cw.receiveAll(new ToClient.AnimalPose(1, (byte) 4, (byte) 0)); double z = 2;
        for (int i = 0; i < 60; i++) { if (i % 6 == 0) cw.receiveAll(new ToClient.AnimalMove(1, 2, 10, z += .48, 180)); cw.herd.update(1 / 60.0); cues.animals(cw.herd, 1 / 60.0); }
        h = paper.heard(); assertEquals(1, Collections.frequency(h, "sheep_call")); int hooves = Collections.frequency(h, "hoof_"); assertTrue(hooves >= 3 && hooves <= 7, "hooves in a second: " + hooves);
    }
    @Test void menusClickOnlyWhereSomethingIs() {
        int[] n = {0}; Screen s = new Screen(new ClientWorld(), new int[4][9], m -> { }); s.clicked = () -> n[0]++;
        s.draw(new Ui() { public float width() { return 398; } public float height() { return 224; } public void layer() { } public void fill(float x, float y, float w, float h, int c) { } public void text(String t, float x, float y, int c) { } public void icon(int i, float x, float y, float z, float a) { } });
        s.mouse(200, 222); s.click(0, false); assertEquals(0, n[0]); s.mouse(40, 10); s.click(0, false); assertEquals(1, n[0]);
    }
}
