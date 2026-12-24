package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class SkyTest {
    private static final List<double[]> HERE = List.of(new double[]{0, 0});
    private static String[] words(String s) { return s.split(" "); }

    @Test void aDayTakesTwentyMinutesAndTheClockCanStop() {
        Sky s = new Sky(); double start = s.time; Random r = new Random(1);
        for (int i = 0; i < 20 * 60 * Rules.TICKS_PER_SECOND; i++) s.tick(r, List.of()); assertEquals(start, s.time, 1e-6);
        assertEquals("It is 18:30.", s.command(words("/time set 18:30"), r, 0, 0)); s.command(words("/time stop"), r, 0, 0); s.tick(r, HERE); assertEquals(18500, s.time, 1e-6);
        s.command(words("/time run"), r, 0, 0); s.tick(r, HERE); assertEquals(18501, s.time, 1e-6);
        s.command(words("/time set noon"), r, 0, 0); assertEquals("12:00", Sky.clock(s.time)); assertEquals("0:00", Sky.clock(Sky.parse("24")));
        for (String bad : new String[]{"/time set 25", "/time set 7:61", "/time set soon", "/time back", "/weather hail"}) assertThrows(NumberFormatException.class, () -> s.command(words(bad), r, 0, 0), bad);
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> s.command(words("/time set"), r, 0, 0)); assertEquals("12:00", Sky.clock(s.time), "a wrong command changes nothing");
    }
    @Test void lightRisesAndFallsSmoothlyAndNightsStayUsable() {
        assertEquals(1, Sky.light(12 * Sky.HOUR), 1e-9); assertEquals(Sky.NIGHT, Sky.light(0), 1e-9); double last = Sky.light(Sky.DAY - 1);
        for (int t = 0; t < Sky.DAY; t++) {
            double[] s = Sky.shares(t); assertEquals(1, s[0] + s[1] + s[2], 1e-9); for (double v : s) assertTrue(v >= -1e-9 && v <= 1 + 1e-9);
            double l = Sky.light(t); assertTrue(l >= Sky.NIGHT - 1e-9 && l <= 1 + 1e-9); assertTrue(Math.abs(l - last) < .002, "jump at " + Sky.clock(t)); last = l;
            if (t > 0 && t < Sky.DAY / 2) assertEquals(l, Sky.light(Sky.DAY - t), 1e-9, "evening mirrors morning");
        }
        assertTrue(Sky.NIGHT >= .5); assertEquals(1, Sky.shares(6 * Sky.HOUR)[1], .01, "dawn"); assertEquals(1, Sky.shares(18 * Sky.HOUR)[1], .01, "dusk"); assertEquals(1, Sky.shares(9 * Sky.HOUR)[0], .01);
    }
    @Test void aStormIsSeenComingPassesAndGoes() {
        Sky s = new Sky(); Random r = new Random(5); int t = 0; while (s.storm == null) { s.tick(r, HERE); assertTrue(t++ < 8 * 60 * 20, "it never rains"); }
        assertEquals(-Sky.SEEN, s.storm.behind(0, 0), 1); assertFalse(s.storm.over(0, 0)); int before = 0, during = 0, after = 0;
        while (s.storm != null) { double b = s.storm.behind(0, 0); if (b <= 0) before++; else if (s.storm.over(0, 0)) during++; else after++; s.tick(r, HERE); assertTrue(before + during + after < 40000, "it never ends"); }
        assertEquals(Sky.SEEN / Sky.SPEED, before / 20.0, 1); assertTrue(during >= 3 * 60 * 20 - 40 && during <= 6 * 60 * 20 + 40, "rained for " + during); assertEquals(Sky.SEEN / Sky.SPEED, after / 20.0, 1);
        for (int i = 0; i < 7 * 60 * 20; i++) s.tick(r, HERE); assertNull(s.storm, "a pause between two");
    }
    @Test void aStormWaitsForTheFirstPlayer() { Sky s = new Sky(); Random r = new Random(1); s.command(words("/weather rain"), r, 0, 0); for (int i = 0; i < 200; i++) s.tick(r, List.of()); assertNotNull(s.storm); }
    @Test void aStormNobodyWillEverMeetIsDropped() { Sky s = new Sky(); Random r = new Random(1); s.command(words("/weather rain"), r, 0, 0); Sky.Storm m = s.storm; s.tick(r, List.of(new double[]{m.dx() * 1e5, m.dz() * 1e5})); assertNull(s.storm); }
    @Test void weatherObeysCommandsAndTheSwitch() {
        Sky s = new Sky(); Random r = new Random(3); assertEquals("Rain is coming, 240 blocks off.", s.command(words("/weather rain"), r, 50, -80)); assertEquals(-240, s.storm.behind(50, -80), 1e-6);
        assertEquals("Rain is overhead.", s.command(words("/weather rain now"), r, 50, -80)); assertTrue(s.storm.over(50, -80)); assertEquals("The sky is clear.", s.command(words("/weather clear"), r, 0, 0)); assertNull(s.storm);
        s.command(words("/weather off"), r, 0, 0); for (int i = 0; i < 40 * 60 * 20; i++) { s.tick(r, HERE); assertNull(s.storm); }
        s.command(words("/weather on"), r, 0, 0); for (int i = 0; i < 10 * 60 * 20; i++) s.tick(r, HERE); assertNotNull(s.storm, "it may rain again");
    }
    @Test void everythingIsSavedAndOldWorldsStartInTheMorning() {
        Sky a = new Sky(), b = new Sky(); Random r = new Random(9); a.command(words("/time set 21:15"), r, 0, 0); a.command(words("/time stop"), r, 0, 0); a.command(words("/weather rain"), r, 3, 4); b.load(a.save());
        assertEquals(a.time, b.time); assertFalse(b.clockRuns); assertEquals(a.storm, b.storm); assertTrue(b.weather); a.command(words("/weather off"), r, 0, 0); b.load(a.save()); assertNull(b.storm); assertFalse(b.weather);
        b = new Sky(); b.load(new Properties()); assertEquals("8:00", Sky.clock(b.time)); assertTrue(b.clockRuns && b.weather);
    }
    @Test void aClientRunsOnSmoothlyBetweenMessages() {
        Sky server = new Sky(), client = new Sky(); Random r = new Random(2); server.command(words("/time set 23:59"), r, 0, 0); server.command(words("/weather rain"), r, 0, 0); client.hear(server.message()); assertEquals(server.time, client.time);
        double was = client.time;
        for (int i = 0; i < 4000; i++) {
            if (server.tick(r, HERE)) client.hear(server.message());
            for (int k = 0; k < 3; k++) { client.run(.98 / 60); double step = (client.time - was + Sky.DAY) % Sky.DAY; assertTrue(step > 0 && step < 1, "jumped by " + step); was = client.time; } // its clock is two percent slow
            if (i > 100) { double off = (server.time - client.time + Sky.DAY * 1.5) % Sky.DAY - Sky.DAY / 2.0; assertEquals(0, off, 5); assertEquals(server.storm.lead(), client.storm.lead(), 3); }
        }
        assertEquals(1, client.strength); server.command(words("/weather clear"), r, 0, 0); client.hear(server.message()); client.run(1); assertNotNull(client.storm, "it fades"); assertTrue(client.strength < 1); client.run(3); assertNull(client.storm);
        server.command(words("/time set noon"), r, 0, 0); client.hear(server.message()); assertEquals(server.time, client.time, "a jump is a jump");
    }
    @Test void cloudsComeBeforeTheRain() {
        Sky s = new Sky(); s.storm = new Sky.Storm(1, 0, 0, 2000); s.strength = 1; assertEquals(0, s.rain(10, 0)); assertTrue(s.clouds(10, 0) > .5); assertEquals(0, s.clouds(100, 0)); assertEquals(1, s.rain(-500, 7)); assertEquals(1, s.clouds(-500, 7)); assertEquals(0, s.rain(-2001, 0)); assertEquals(0, s.clouds(-2100, 0));
    }
    @Test void rainFallsOnlyWhereTheSkyIsOpen() {
        World w = new World(); w.put(new Chunk(0, 0)); for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) w.set(x, 10, z, Block.STONE);
        assertEquals(11, Sky.floor(w, 3, 3)); for (int x = 2; x < 9; x++) for (int z = 2; z < 9; z++) w.set(x, 15, z, Block.PLANKS); assertEquals(16, Sky.floor(w, 5, 5));
        w.set(5, 15, 5, Block.AIR); assertEquals(11, Sky.floor(w, 5, 5), "through the hole"); assertEquals(16, Sky.floor(w, 5, 6));
        w.set(5, 15, 5, Block.STONE, 0x0F); assertEquals(16, Sky.floor(w, 5, 5), "a slab closes it"); w.set(5, 15, 5, Block.LEAVES); assertEquals(16, Sky.floor(w, 5, 5));
        w.set(12, 11, 12, Block.WATER); assertEquals(12, Sky.floor(w, 12, 12)); w.set(13, 11, 13, Block.TALL_GRASS); assertEquals(11, Sky.floor(w, 13, 13)); assertEquals(Chunk.HEIGHT, Sky.floor(w, 99, 99), "nothing falls on land that has not arrived");
        assertEquals(Sky.Falls.SNOW, Sky.falls(Biome.SNOWY)); assertEquals(Sky.Falls.WIND, Sky.falls(Biome.DESERT)); for (Biome b : Biome.values()) if (b != Biome.SNOWY && b != Biome.DESERT) assertEquals(Sky.Falls.RAIN, Sky.falls(b));
    }
}
