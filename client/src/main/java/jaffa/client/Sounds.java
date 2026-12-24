package jaffa.client;

import static org.lwjgl.openal.AL11.*;
import static org.lwjgl.openal.ALC11.*;
import static org.lwjgl.system.MemoryUtil.NULL;
import jaffa.core.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import org.lwjgl.openal.*;
import org.lwjgl.system.MemoryUtil;

/** Plays the sounds of art/sounds (made by tools/make_sounds.py) at places in the world. Without a sound device every call still works and does nothing.
 *  Use it from the window thread only. */
final class Sounds implements Cues.Output, AutoCloseable {
    static final List<String> MATERIALS = List.of("stone", "wood", "earth", "sand", "leaves", "metal", "glass");
    /** These run round and round, see {@link #loop}. */
    static final List<String> LOOPS = List.of("fuse", "cog", "water", "lava", "rain", "rain_water", "rain_inside", "rain_roof", "wind", "sand_wind", "crickets");
    private static final List<String> ONCE = List.of("land_soft", "land_hard", "land_sand", "tree_creak", "trunk_crash", "leaves_rush", "swing_light", "swing_heavy", "hoof_1", "hoof_2", "hoof_3", "pickup", "chest_open", "chest_close", "explosion", "press", "click", "thunder_near", "thunder_far1", "thunder_far2", "bird_1", "bird_2", "bird_3", "spring_1", "spring_2", "spring_3", "spring_4");
    static final List<String> CALLERS = List.of("cow", "sheep", "pig", "chicken");
    static final int VOICES = 24, SAME = 4, STEPS = 3;
    private static final double EASE = .15;
    private static final Path SETTING = Path.of("config", "volume.txt");

    /** One of the sounds that can be heard at the same time. */
    static final class Voice { int source; String name; double loud, x, y, z, now; boolean loop, asked; long since; }

    final Voice[] voices = new Voice[VOICES];
    private final Map<String, Integer> buffers = new HashMap<>(); private final Map<String, Integer> lastStep = new HashMap<>(); private final Random random = new Random();
    private final Path setting; private double volume = .7, earX, earY, earZ; private long heardAt;
    private long device, context;

    Sounds() { this(SETTING); }
    Sounds(Path setting) { this.setting = setting; for (int i = 0; i < VOICES; i++) voices[i] = new Voice(); }

    /** Every file there should be. */
    static List<String> names() {
        List<String> n = new ArrayList<>(LOOPS); n.addAll(ONCE);
        for (String m : MATERIALS) { for (String k : List.of("dig", "break", "place")) n.add(m + "_" + k); for (int i = 1; i <= STEPS; i++) n.add(m + "_step" + i); }
        for (String v : Music.VOICES) for (int i = 1; i <= Tune.NOTES; i++) n.add("chime_" + v + "_" + i);
        for (String a : CALLERS) for (int i = 1; i <= STEPS; i++) n.add(a + "_call" + i);
        return n;
    }
    /** What a block sounds like: with "_dig", "_break", "_place" or "_step" behind it, a name for {@link #play}. */
    static String material(Block b) {
        return switch (b) {
            case SAND, GRAVEL, SNOW -> "sand";
            case DIRT, GRASS, SNOWY_GRASS, SLIMY_GRASS, SLIME_DIRT, CONGEALED_SLIME, TNT -> "earth";
            case SHAFT, COG, LARGE_COG, WATER_WHEEL, CRAFTER, PEG_DRUM, CHIME -> "wood";
            case AIR_CRYSTAL, FIRE_CRYSTAL, WATER_CRYSTAL, EARTH_CRYSTAL -> "glass";
            default -> b.machine() ? "metal" : b.leafy() || b.shape == Block.Shape.CROSS || b.shape == Block.Shape.PAD || b.shape == Block.Shape.VINE ? "leaves" : b.tool() == Items.Tool.AXE ? "wood" : "stone";
        };
    }

    /** Opens the usual sound device, or stays silent and says why. */
    void start() { start(null); }
    boolean start(String name) {
        try {
            device = alcOpenDevice(name);
            if (device == NULL) return silent("no sound device");
            context = alcCreateContext(device, (IntBuffer) null);
            if (context == NULL || !alcMakeContextCurrent(context)) return silent("the sound device refused");
            AL.createCapabilities(ALC.createCapabilities(device));
            alDistanceModel(AL_NONE); // loudness by distance is worked out here, see heard()
            for (String n : names()) buffers.put(n, load(n));
            for (Voice v : voices) v.source = alGenSources();
            if (alGetError() != AL_NO_ERROR) return silent("the sound device has too little room");
            if (Files.exists(setting)) volume = clamp(Double.parseDouble(Files.readString(setting).trim()) / 100);
        } catch (NumberFormatException e) { System.err.println("Ignored " + setting + ": it should hold a number from 0 to 100");
        } catch (IOException | LinkageError | IllegalStateException e) { return silent(e.toString()); }
        return true;
    }
    private boolean silent(String why) { System.err.println("Playing without sound: " + why); close(); return false; }
    boolean on() { return context != NULL; }

    private static int load(String name) throws IOException {
        ShortBuffer s; int rate;
        try (InputStream in = Sounds.class.getResourceAsStream("/sounds/" + name + ".wav")) {
            if (in == null) throw new FileNotFoundException(name + ".wav");
            ByteBuffer b = ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
            rate = b.getInt(24); s = MemoryUtil.memAllocShort((b.capacity() - 44) / 2); s.put(b.position(44).slice().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()).flip();
        }
        try { int id = alGenBuffers(); alBufferData(id, AL_FORMAT_MONO16, s, rate); return id; } finally { MemoryUtil.memFree(s); }
    }

    double volume() { return volume; }
    /** From 0 to 1; remembered for the next game. */
    void volume(double v) {
        volume = clamp(v);
        try { if (setting.getParent() != null) Files.createDirectories(setting.getParent()); Files.writeString(setting, Math.round(volume * 100) + "\n"); } catch (IOException e) { System.err.println("Could not write " + setting + ": " + e.getMessage()); }
    }
    private static double clamp(double v) { return Math.max(0, Math.min(1, v)); }

    /** How far away a sound can still be heard. */
    static double reach(String name) { return switch (name) { case "explosion", "thunder_near", "thunder_far1", "thunder_far2" -> 120; case "trunk_crash" -> 72; case "tree_creak", "leaves_rush" -> 40; case "water", "lava", "fuse", "cog" -> 16; default -> name.startsWith("chime") || name.contains("_call") ? 36 : 28; }; }
    /** Loudness from 1 close by to 0 at the edge of its reach. */
    static double heard(String name, double distance) { double k = Math.max(0, 1 - Math.max(0, distance - 1) / reach(name)); return k * k; }

    /** Plays a sound once at a place. A name ending in "_step", "_call" or "hoof_" takes one of three, never the same twice running. */
    void play(String name, double x, double y, double z) { play(name, x, y, z, 1); }
    @Override public void play(String name, double x, double y, double z, double loud) { emit(name, x, y, z, loud, .94 + random.nextDouble() * .12, false); }
    @Override public void note(String name, double x, double y, double z, double loud) { emit(name, x, y, z, loud, 1, false); }
    /** Plays a sound at the player's own ears, always at the same pitch: menus and picking things up. */
    @Override public void here(String name) { emit(name, earX, earY, earZ, 1, 1, true); }
    private void emit(String name, double x, double y, double z, double loud, double pitch, boolean own) {
        if (name.endsWith("_step") || name.endsWith("_call") || name.endsWith("_")) { int was = lastStep.getOrDefault(name, 0), i = 1 + (was + random.nextInt(STEPS - (was == 0 ? 0 : 1))) % STEPS; lastStep.put(name, i); name += i; }
        if (LOOPS.contains(name)) throw new IllegalArgumentException(name + " is a loop"); check(name);
        double heard = loud * heard(name, distance(x, y, z)); if (!on() || heard < .004) return;
        refresh(); Voice v = pick(voices, name, heard); if (v == null) return;
        begin(v, name, x, y, z, false); v.loud = heard; alSourcei(v.source, AL_SOURCE_RELATIVE, own ? AL_TRUE : AL_FALSE);
        if (own) alSource3f(v.source, AL_POSITION, 0, 0, 0); alSourcef(v.source, AL_PITCH, (float) pitch); alSourcef(v.source, AL_GAIN, (float) Math.min(1, heard * volume)); alSourcePlay(v.source);
    }
    /** Keeps one steady sound going. Ask again before every {@link #listen}; when nobody asks it fades out. One voice per name, so hand over the nearest source. */
    @Override public void loop(String name, double x, double y, double z, double loud, double pitch) {
        if (!LOOPS.contains(name)) throw new IllegalArgumentException(name + " is not a loop");
        double heard = loud * heard(name, distance(x, y, z)); if (!on()) return;
        Voice v = null; for (Voice o : voices) if (o.loop && name.equals(o.name)) v = o;
        if (v == null) {
            if (heard < .004) return;
            refresh(); v = pick(voices, name, heard); if (v == null) return;
            begin(v, name, x, y, z, true); alSourcei(v.source, AL_SOURCE_RELATIVE, AL_FALSE); alSourcef(v.source, AL_GAIN, 0); v.now = 0; alSourcePlay(v.source);
        }
        v.x = x; v.y = y; v.z = z; v.loud = heard; v.asked = true;
        alSource3f(v.source, AL_POSITION, (float) x, (float) y, (float) z); alSourcef(v.source, AL_PITCH, (float) Math.max(.5, Math.min(2, pitch)));
    }
    private void begin(Voice v, String name, double x, double y, double z, boolean loop) {
        alSourceStop(v.source); alSourcei(v.source, AL_BUFFER, buffers.get(name)); alSourcei(v.source, AL_LOOPING, loop ? AL_TRUE : AL_FALSE); alSource3f(v.source, AL_POSITION, (float) x, (float) y, (float) z);
        v.name = name; v.loop = loop; v.x = x; v.y = y; v.z = z; v.since = System.nanoTime();
    }
    private static final Set<String> KNOWN = Set.copyOf(names());
    /** Also without a device, so that a wrong name shows up in every test. */
    private static void check(String name) { if (!KNOWN.contains(name)) throw new IllegalArgumentException("no sound called " + name); }
    private double distance(double x, double y, double z) { return Math.sqrt((x - earX) * (x - earX) + (y - earY) * (y - earY) + (z - earZ) * (z - earZ)); }
    /** Frees the voices that have finished. */
    private void refresh() { for (Voice v : voices) if (v.name != null && alGetSourcei(v.source, AL_SOURCE_STATE) == AL_STOPPED) { v.name = null; v.loop = false; } }

    /** Which voice may take a new sound. At most SAME of a kind: a fifth takes over the oldest. With all voices busy the quietest gives way, unless the new one is quieter still; loops never do. */
    static Voice pick(Voice[] voices, String name, double loud) {
        Voice free = null, oldest = null, quietest = null; int same = 0;
        for (Voice v : voices) {
            if (v.name == null) { if (free == null) free = v; continue; }
            if (v.loop) continue;
            if (v.name.equals(name)) { same++; if (oldest == null || v.since < oldest.since) oldest = v; }
            if (quietest == null || v.loud < quietest.loud) quietest = v;
        }
        return same >= SAME ? oldest : free != null ? free : quietest != null && quietest.loud <= loud ? quietest : null;
    }

    /** Once a frame: puts the ears where the player's eyes are and eases the loops. */
    void listen(Player p) {
        earX = p.body.x; earY = p.eyeY(); earZ = p.body.z; if (!on()) return;
        double yaw = Math.toRadians(p.yaw), pitch = Math.toRadians(p.pitch); long now = System.nanoTime(); double ease = heardAt == 0 ? 0 : 1 - Math.exp(-(now - heardAt) / 1e9 / EASE); heardAt = now;
        alListener3f(AL_POSITION, (float) earX, (float) earY, (float) earZ);
        alListenerfv(AL_ORIENTATION, new float[]{(float) p.lookX(), (float) p.lookY(), (float) p.lookZ(), (float) (Math.sin(yaw) * Math.sin(pitch)), (float) Math.cos(pitch), (float) (-Math.cos(yaw) * Math.sin(pitch))});
        for (Voice v : voices) {
            if (!v.loop) continue;
            if (!v.asked) v.loud = 0;
            v.asked = false; v.now += (v.loud - v.now) * ease; alSourcef(v.source, AL_GAIN, (float) Math.min(1, v.now * volume));
            if (v.loud == 0 && v.now < .004) { alSourceStop(v.source); v.name = null; v.loop = false; }
        }
    }

    @Override public void close() {
        if (context != NULL) {
            if (alcGetCurrentContext() == context) { for (Voice v : voices) if (v.source != 0) alDeleteSources(v.source); for (int b : buffers.values()) alDeleteBuffers(b); }
            alcMakeContextCurrent(NULL); alcDestroyContext(context); context = NULL;
        }
        if (device != NULL) { alcCloseDevice(device); device = NULL; }
        buffers.clear(); for (Voice v : voices) { v.source = 0; v.name = null; v.loop = false; }
    }
}
