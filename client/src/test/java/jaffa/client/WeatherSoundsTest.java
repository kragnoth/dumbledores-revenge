package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import org.junit.jupiter.api.*;

class WeatherSoundsTest {
    private record Heard(String name, double at, double loud) {}
    private final World w = new World(); private final Sky sky = new Sky(); private final Player p = new Player(); private final Map<String, Double> loops = new TreeMap<>(); private final List<Heard> once = new ArrayList<>(); private double now;
    private final WeatherSounds ears = new WeatherSounds(new Cues.Output() {
        public void note(String n, double x, double y, double z, double l) { fail(n); }
        public void play(String n, double x, double y, double z, double l) { assertTrue(Sounds.names().contains(n) && !Sounds.LOOPS.contains(n), n); assertTrue(l >= 0 && l <= 1, n + " " + l); once.add(new Heard(n, now, l)); }
        public void here(String n) { fail(n); }
        public void loop(String n, double x, double y, double z, double l, double q) { assertTrue(Sounds.LOOPS.contains(n), n); assertTrue(l >= 0 && l <= 1, n + " " + l); assertEquals(p.eyeY(), y, 0, "all around, not from one side"); loops.put(n, l); }
    }, new Random(4));
    WeatherSoundsTest() { land(Biome.PLAINS); p.body.y = 40; sky.time = 12 * Sky.HOUR; }
    private void land(Biome b) { for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) { byte[] lands = new byte[256]; Arrays.fill(lands, (byte) b.ordinal()); Chunk c = new Chunk(cx, cz, new byte[Chunk.VOLUME], lands); for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 40; y++) c.set(x, y, z, Block.STONE); w.put(c); } }
    /** A storm whose front edge has passed the player by this many blocks, less if it is still on its way. */
    private void storm(double behind) { sky.hear(new ToClient.Sky(sky.time, false, 1, 0, behind, 1500)); sky.strength = 1; }
    private void listen(double seconds, int fps) { for (int i = 0; i < seconds * fps; i++) { now += 1.0 / fps; loops.clear(); ears.update(w, sky, p, 1.0 / fps); } }
    private double loud(String n) { return loops.getOrDefault(n, 0.0); }
    private void roof(int y, int r) { for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) w.set(x, y, z, Block.PLANKS); }

    @Test void rainIsLoudOutsideSoftUnderARoofAndGoneDeepDown() {
        storm(300); listen(5, 30); double outside = loud("rain"); assertEquals(1, outside, .02); assertEquals(0, loud("rain_inside")); assertEquals(0, loud("rain_roof"));
        roof(43, 1); listen(5, 30); double porch = loud("rain"); assertTrue(porch < .6 && porch > .2, "an open side is near: " + porch); assertTrue(loud("rain_roof") > .4);
        roof(43, 20); listen(5, 30); assertEquals(0, loud("rain"), .01, "no opening near"); assertTrue(loud("rain_inside") > .3); double low = loud("rain_roof"); for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) w.set(x, 43, z, Block.AIR); roof(46, 20); listen(5, 30); assertTrue(loud("rain_roof") < low - .2, "a high roof is softer");
        p.body.y = 25; listen(5, 30); double cellar = loud("rain_inside"); assertTrue(cellar < .1, "" + cellar); p.body.y = 8; listen(8, 30); assertTrue(loops.isEmpty(), "nothing of it deep down: " + loops);
    }
    @Test void windGoesBeforeTheRainAndWaterMakesItBrighter() {
        listen(3, 30); assertTrue(loops.isEmpty()); storm(-20); listen(5, 30); assertTrue(loud("wind") > .3, "" + loops); assertEquals(0, loud("rain")); storm(300); listen(5, 30); assertTrue(loud("wind") < .05); assertEquals(0, loud("rain_water"));
        for (int x = -10; x <= 10; x++) for (int z = 2; z <= 10; z++) w.set(x, 39, z, Block.WATER); listen(5, 30); assertTrue(loud("rain_water") > .25); assertTrue(loud("rain") > .6);
    }
    @Test void snowIsNearlySilentAndTheDesertHasSandInTheWind() {
        land(Biome.SNOWY); storm(300); listen(5, 30); assertEquals(Set.of("wind"), loops.keySet()); assertTrue(loud("wind") < .4); land(Biome.DESERT); listen(8, 30); assertEquals(1, loud("sand_wind"), .02); assertEquals(0, loud("rain")); assertTrue(loud("wind") < .01);
    }
    @Test void cricketsAtNightBirdsAtDawnAndBothKeepQuietInTheRain() {
        sky.time = 0; listen(5, 30); assertTrue(loud("crickets") > .4); assertTrue(once.isEmpty()); storm(300); listen(5, 30); assertTrue(loud("crickets") < .01);
        sky.hear(new ToClient.Sky(0, false, 0, 0, 0, 0)); sky.storm = null; sky.time = 6 * Sky.HOUR; once.clear(); listen(30, 30); int dawn = once.size(); assertTrue(dawn >= 10 && dawn <= 60, "" + dawn); assertTrue(once.stream().allMatch(h -> h.name.startsWith("bird"))); once.clear(); sky.time = 12 * Sky.HOUR; listen(30, 30); assertTrue(once.size() < dawn / 3, "" + once.size());
        sky.time = 6 * Sky.HOUR; storm(300); once.clear(); listen(30, 30); assertTrue(once.stream().noneMatch(h -> h.name.startsWith("bird")));
    }
    @Test void thunderComesLaterSofterAndDullerFromFurtherAway() {
        for (int fps : new int[]{10, 60, 240}) {
            once.clear(); double from = now; ears.bolt(p, 60, 0); ears.bolt(p, 0, 340); ears.bolt(p, -600, 0); ears.bolt(p, 900, 0); listen(4, fps); assertEquals(3, once.size(), "one is too far to be heard");
            assertEquals("thunder_near", once.get(0).name); assertTrue(once.get(1).name.startsWith("thunder_far")); double[] after = {60 / 340.0, 1, 600 / 340.0}; for (int i = 0; i < 3; i++) assertEquals(after[i], once.get(i).at - from, 1.01 / fps); assertTrue(once.get(0).loud > once.get(1).loud && once.get(1).loud > once.get(2).loud);
        }
        double open = once.getFirst().loud; roof(43, 20); listen(1, 30); once.clear(); ears.bolt(p, 60, 0); listen(1, 30); assertTrue(once.getFirst().loud < open); p.body.y = 8; listen(1, 30); once.clear(); ears.bolt(p, 60, 0); listen(1, 30); assertTrue(once.getFirst().loud < open * .3);
    }
    @Test void aStormRumblesNowAndThenWhileItIsNear() {
        storm(-350); listen(120, 20); long far = once.stream().filter(h -> h.name.startsWith("thunder")).count(); assertTrue(far >= 3 && far <= 14, "" + far); once.clear(); storm(300); listen(120, 20); assertTrue(once.stream().filter(h -> h.name.startsWith("thunder")).count() >= 4); once.clear(); storm(-2000); listen(120, 20); assertEquals(0, once.stream().filter(h -> h.name.startsWith("thunder")).count());
    }
}
