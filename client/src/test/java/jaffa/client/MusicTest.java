package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import org.junit.jupiter.api.*;

class MusicTest {
    private record Note(String name, double at, double x) {}
    private final ClientWorld cw = new ClientWorld(); private final Player p = new Player(); private final List<Note> heard = new ArrayList<>(); private double now;
    private final Cues.Output out = new Cues.Output() {
        public void play(String n, double x, double y, double z, double l) { fail("music must be in tune: " + n); } public void here(String n) { fail(n); } public void loop(String n, double x, double y, double z, double l, double q) { fail(n); }
        public void note(String n, double x, double y, double z, double l) { assertTrue(Sounds.names().contains(n), n); heard.add(new Note(n, now, x)); }
    };
    MusicTest() { for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) cw.world.put(new Chunk(cx, cz)); p.body.y = 10; }
    @AfterEach void close() { cw.close(); }
    private void put(int x, int y, int z, Block b, int axis, float speed) { cw.set(x, y, z, b); cw.place(x, y, z, new ClientWorld.Machine(b, axis, speed, 0)); }
    /** A drum along z with pegs at these steps, all of one note. */
    private Tune drum(int x, float speed, int note, int... steps) { put(x, 10, 0, Block.PEG_DRUM, 2, speed); Tune t = new Tune(); for (int s : steps) t.flip(s, note); cw.music.tunes.put(Gears.key(x, 10, 0), t); return t; }
    private void listen(double seconds, int fps) { heard.clear(); for (int i = 0; i <= seconds * fps; i++) { now = i / (double) fps; cw.music.play(cw, p, now, out); } }

    @Test void oneRoundPlaysEveryPegOnceAndInTime() {
        drum(0, 15, 2, 0, 4, 8, 12); put(1, 10, 0, Block.CHIME, 2, 0); cw.world.set(1, 9, 0, Block.STONE);
        for (int fps : new int[]{10, 30, 60, 144}) { listen(8, fps); assertEquals(8, heard.size(), 1.01); for (int i = 1; i < heard.size(); i++) assertEquals(1, heard.get(i).at - heard.get(i - 1).at, 1.01 / fps); assertEquals("chime_stone_3", heard.getFirst().name); }
    }
    @Test void theFarSideAnswersHalfATurnLaterAndDrumsOnOneShaftStayTogether() {
        drum(0, 15, 0, 5); put(1, 10, 0, Block.CHIME, 2, 0); put(-1, 10, 0, Block.CHIME, 2, 0); listen(4, 60); assertEquals(2, heard.size()); assertEquals(2, Math.abs(heard.get(1).at - heard.get(0).at), .05);
        cw.set(-1, 10, 0, Block.AIR); put(5, 10, 0, Block.PEG_DRUM, 2, 15); cw.music.tunes.put(Gears.key(5, 10, 0), new Tune(cw.music.tunes.get(Gears.key(0, 10, 0)).pegs, 0)); put(6, 10, 0, Block.CHIME, 2, 0);
        listen(400, 20); assertTrue(heard.size() >= 198); for (int i = 0; i < heard.size(); i += 2) assertEquals(heard.get(i).at, heard.get(i + 1).at, "in time after minutes");
    }
    @Test void turnedTheOtherWayTheTuneRunsBackwards() {
        Tune t = drum(0, 15, 0, 1); t.flip(3, 1); t.flip(8, 2); put(1, 10, 0, Block.CHIME, 2, 0); listen(8, 60); String on = order(); drum(0, -15, 0, 1); cw.music.tunes.put(Gears.key(0, 10, 0), t); listen(8, 60); String back = order();
        assertTrue((on + on).contains("123"), on); assertTrue((back + back).contains("321"), back);
    }
    private String order() { StringBuilder s = new StringBuilder(); for (Note n : heard) s.append(n.name.charAt(n.name.length() - 1)); return s.toString(); }
    @Test void silentWhenTooFastStandingStillCrookedOrEmpty() {
        drum(0, Tune.TOO_FAST + 1, 0, 1); put(1, 10, 0, Block.CHIME, 2, 0); listen(3, 60); assertEquals(0, heard.size()); drum(0, 0, 0, 1); listen(3, 60); assertEquals(0, heard.size()); drum(0, 15, 0); listen(5, 60); assertEquals(0, heard.size());
        drum(0, 15, 0, 1); put(1, 10, 0, Block.CHIME, 0, 0); listen(5, 60); assertEquals(0, heard.size()); put(1, 10, 0, Block.CHIME, 2, 0); listen(5, 60); assertFalse(heard.isEmpty()); p.body.x = 200; listen(5, 60); assertEquals(0, heard.size());
    }
    @Test void whatItStandsOnGivesTheVoice() {
        assertEquals("wood", Music.voice(Block.PLANKS)); assertEquals("stone", Music.voice(Block.STONE)); assertEquals("metal", Music.voice(Block.GEARBOX)); assertEquals("slime", Music.voice(Block.CONGEALED_SLIME)); assertEquals("glass", Music.voice(Block.AIR_CRYSTAL)); assertEquals("wood", Music.voice(Block.SAND)); assertTrue(Music.loud(Block.SAND) < 1); assertEquals(1, Music.loud(Block.STONE)); assertEquals(1, Music.loud(Block.CONGEALED_SLIME));
    }
    /** The hole that is pointed at must be the one whose peg passes a chime on that side. */
    @Test void theHoleInViewIsTheOneThatPlaysThere() {
        for (int axis = 0; axis < 3; axis += 2) for (double turned : new double[]{0, 22.5, 90, 200, -67.5}) for (int side = -1; side <= 1; side += 2) {
            put(0, 10, 0, Block.PEG_DRUM, axis, 0); double dx = axis == 2 ? side : 0, dz = axis == 0 ? side : 0; p.body.x = .5 + dx * 2; p.body.z = .5 + dz * 2; p.body.y = 10.5 - Rules.EYE; p.pitch = 0; p.yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            World.Hit t = cw.world.raycast(p.body.x, p.eyeY(), p.body.z, p.lookX(), p.lookY(), p.lookZ(), Rules.REACH); assertNotNull(t); Music.Hole h = Music.aim(p, t, axis, turned); assertEquals(2, h.note());
            assertEquals(Math.floorMod(Math.round(Music.step(axis, dx, 0, dz, turned)), Tune.STEPS), h.step(), "axis " + axis + " turned " + turned + " side " + side);
        }
        p.body.x = .5; p.body.z = 2.5; p.yaw = 0; put(0, 10, 0, Block.PEG_DRUM, 2, 0); assertEquals(-1, Music.aim(p, cw.world.raycast(p.body.x, p.eyeY(), p.body.z, 0, 0, -1, 5), 2, 0).note(), "the flat end");
    }
    /** Pegs must be drawn where they play. */
    @Test void pegsAreDrawnWhereTheyPlay() {
        for (int step = 0; step < Tune.STEPS; step++) for (int note = 0; note < Tune.NOTES; note++) { float[] v = Models.pegOf(step, note); double x = 0, y = 0, z = 0; int n = v.length / Mesher.FLOATS; for (int i = 0; i < n; i++) { x += v[i * Mesher.FLOATS] / n; y += v[i * Mesher.FLOATS + 1] / n; z += v[i * Mesher.FLOATS + 2] / n; }
            assertEquals(step, Math.floorMod(Math.round(Music.step(1, x, y, z, 0)), Tune.STEPS)); assertEquals((note - 2) * Music.APART, y, 1e-4); }
    }
}
