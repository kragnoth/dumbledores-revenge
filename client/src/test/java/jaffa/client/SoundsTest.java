package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class SoundsTest {
    private static final Path FILES = Files.isDirectory(Path.of("art/sounds")) ? Path.of("art/sounds") : Path.of("../art/sounds");
    @TempDir Path dir;
    private static ByteBuffer file(String name) throws IOException { return ByteBuffer.wrap(Files.readAllBytes(FILES.resolve(name + ".wav"))).order(ByteOrder.LITTLE_ENDIAN); }
    private Sounds quiet() { return new Sounds(dir.resolve("volume.txt")); }

    @Test void everySoundHasAFileAndEveryFileASound() throws IOException {
        try (Stream<Path> s = Files.list(FILES)) { assertEquals(new TreeSet<>(Sounds.names()), s.map(p -> p.getFileName().toString().replace(".wav", "")).collect(Collectors.toCollection(TreeSet::new))); }
        assertEquals(117, Sounds.names().size());
    }
    @Test void filesAreShortMonoLoudEnoughAndNeverClip() throws IOException {
        for (String n : Sounds.names()) {
            ByteBuffer b = file(n);
            assertEquals(0x46464952, b.getInt(0), n + " RIFF"); assertEquals(16, b.getInt(16), n + " header"); assertEquals(1, b.getShort(20), n + " plain samples"); assertEquals(1, b.getShort(22), n + " mono");
            assertEquals(22050, b.getInt(24), n + " rate"); assertEquals(16, b.getShort(34), n + " bits"); assertEquals(0x61746164, b.getInt(36), n + " data"); assertEquals(b.capacity() - 44, b.getInt(40), n + " size");
            short[] x = new short[(b.capacity() - 44) / 2]; b.position(44).slice().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(x);
            double seconds = x.length / 22050.0, most = n.endsWith("_dig") || n.contains("_step") ? .25 : Sounds.LOOPS.contains(n) ? 6 : n.startsWith("thunder") ? 5 : 2.3; assertTrue(seconds >= .05 && seconds <= most, n + " lasts " + seconds);
            int peak = 0; for (short v : x) peak = Math.max(peak, Math.abs(v)); assertTrue(peak < 29500, n + " peaks at " + peak);
            int w = 1102; double sum = 0, best = 0; for (int i = 0; i < x.length; i++) { sum += (double) x[i] * x[i]; if (i >= w) sum -= (double) x[i - w] * x[i - w]; best = Math.max(best, sum); }
            double loud = Math.sqrt(best / w) / 32768; assertTrue(loud > .06 && loud < .5, n + " is as loud as " + loud);
            // Where a loop starts again, the step must be one that occurs inside it too.
            // The cog is left out: one of its teeth strikes right there.
            if (Sounds.LOOPS.contains(n) && !n.equals("cog")) { int[] steps = new int[x.length - 1]; for (int i = 0; i < steps.length; i++) steps[i] = Math.abs(x[i + 1] - x[i]); Arrays.sort(steps); assertTrue(Math.abs(x[0] - x[x.length - 1]) <= steps[steps.length - 3], n + " clicks at the seam"); }
            if (!Sounds.LOOPS.contains(n)) { assertTrue(Math.abs(x[0]) < 400 && Math.abs(x[x.length - 1]) < 400, n + " starts or ends with a click"); if (!n.startsWith("swing") && !n.startsWith("thunder_far") && !n.startsWith("bird") && !n.contains("_call") && !n.equals("leaves_rush") && !n.equals("press") && !n.equals("tree_creak")) { int early = 0; for (int i = 0; i < 220; i++) early = Math.max(early, Math.abs(x[i])); assertTrue(early > peak / 6, n + " starts late"); } }
        }
    }
    @Test void withoutADeviceEverythingStaysSilentAndNothingBreaks() {
        try (Sounds s = quiet()) { all(s); assertFalse(s.start("there is no such device")); assertFalse(s.on()); all(s); }
    }
    /** The build sets a device that swallows everything, so this needs no sound card. */
    @Test void withADeviceVoicesAreLimitedAndLoopsFade() throws InterruptedException {
        try (Sounds s = quiet()) { assertTrue(s.start(null)); all(s); assertTrue(Arrays.stream(s.voices).allMatch(v -> v.name != null), "a full house"); }
        try (Sounds s = quiet()) {
            assertTrue(s.start(null)); Player p = new Player(); s.listen(p);
            for (int i = 0; i < 100; i++) s.play("stone_break", 1, 0, 0);
            assertEquals(Sounds.SAME, Arrays.stream(s.voices).filter(v -> "stone_break".equals(v.name)).count());
            s.loop("water", 3, 0, 0, 1, 1); s.listen(p); assertTrue(Arrays.stream(s.voices).anyMatch(v -> v.loop));
            for (int i = 0; i < 60 && Arrays.stream(s.voices).anyMatch(v -> v.loop); i++) { Thread.sleep(25); s.listen(p); }
            assertTrue(Arrays.stream(s.voices).noneMatch(v -> v.loop)); s.play("stone_dig", 5000, 0, 0); assertTrue(Arrays.stream(s.voices).noneMatch(v -> "stone_dig".equals(v.name) && v.x == 5000));
            assertEquals(org.lwjgl.openal.AL10.AL_NO_ERROR, org.lwjgl.openal.AL10.alGetError());
        }
    }
    private static void all(Sounds s) {
        s.listen(new Player());
        for (String n : Sounds.names()) if (Sounds.LOOPS.contains(n)) s.loop(n, 1, 2, 3, 1, 1); else { s.play(n, 1, 2, 3); s.here(n); }
        for (Block b : Block.values()) if (b.target()) for (String k : List.of("_dig", "_break", "_place", "_step")) s.play(Sounds.material(b) + k, 0, 0, 0, .5);
        assertThrows(IllegalArgumentException.class, () -> s.play("nonsense", 0, 0, 0)); assertThrows(IllegalArgumentException.class, () -> s.play("water", 0, 0, 0)); assertThrows(IllegalArgumentException.class, () -> s.loop("click", 0, 0, 0, 1, 1));
    }
    @Test void aFullHouseGivesTheQuietestVoiceAway() {
        Sounds.Voice[] v = new Sounds.Voice[3]; for (int i = 0; i < 3; i++) { v[i] = new Sounds.Voice(); v[i].name = "n" + i; v[i].loud = .2 + i * .2; } v[0].loop = true;
        assertSame(v[1], Sounds.pick(v, "new", .5)); assertNull(Sounds.pick(v, "new", .3)); v[2].name = null; assertSame(v[2], Sounds.pick(v, "new", .01));
    }
    @Test void soundsFadeWithDistanceAndTheVolumeIsRemembered() {
        assertEquals(1, Sounds.heard("explosion", 0)); assertEquals(0, Sounds.heard("stone_dig", 40)); assertTrue(Sounds.heard("stone_dig", 5) > Sounds.heard("stone_dig", 10)); assertTrue(Sounds.heard("explosion", 60) > 0);
        try (Sounds s = quiet()) { s.volume(.4); s.volume(7); assertEquals(1, s.volume()); s.volume(.25); }
        try (Sounds s = quiet()) { assertTrue(s.start(null)); assertEquals(.25, s.volume()); }
    }
    @Test void blocksSoundLikeWhatTheyAre() {
        assertEquals("wood", Sounds.material(Block.LOG)); assertEquals("stone", Sounds.material(Block.IRON_ORE)); assertEquals("leaves", Sounds.material(Block.ROSE)); assertEquals("glass", Sounds.material(Block.FIRE_CRYSTAL)); assertEquals("metal", Sounds.material(Block.PRESS)); assertEquals("sand", Sounds.material(Block.GRAVEL));
    }
}
