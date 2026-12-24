package jaffa.server;

import jaffa.core.Chunk;
import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.nio.file.*;
import jaffa.core.Terrain;
import jaffa.core.TravelBook;
import jaffa.core.history.*;
import java.util.Properties;
import java.util.zip.*;

/** Reads and writes one world folder. Only chunks that players changed are stored; the rest is regenerated from the seed. */
final class Storage {
    private static final int VERSION = 3;
    private final Path dir;

    Storage(Path dir) throws IOException {
        this.dir = dir; finish(); setAsideIfOutdated();
        Files.createDirectories(dir.resolve("chunks")); Files.createDirectories(dir.resolve("players")); adopt();
    }

    /** Which land a world has. */
    static int version(Properties level) { try { return Integer.parseInt(level.getProperty("terrain", "1").trim()); } catch (NumberFormatException e) { return 0; } }

    /** Chunks saved by older versions, and by which. New land keeps clear of them. */
    private final Map<Long, Integer> older = new HashMap<>();
    int made(long chunk) { return older.getOrDefault(chunk, Terrain.VERSION); }
    /**
     * Takes over a world of an older version whose land still fits: notes every chunk saved until now with the version that made it, and only then
     * raises the version, so that nothing is lost if the game stops in between. The place where a player stands counts as saved too.
     */
    private void adopt() throws IOException {
        Path f = dir.resolve("older.bin"), l = dir.resolve("level.properties");
        if (Files.exists(f)) try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(f)))) { for (int n = in.readInt(); n > 0; n--) { long k = in.readLong(); older.put(k, in.readInt()); } }
        Properties p = read(l); int v = version(p); if (!p.containsKey("seed") || v == Terrain.VERSION) return;
        try (var all = Files.newDirectoryStream(dir.resolve("chunks"), "*.bin")) {
            for (Path c : all) { var m = java.util.regex.Pattern.compile("(-?\\d+)\\.(-?\\d+)\\.bin").matcher(c.getFileName().toString()); if (m.matches()) older.putIfAbsent(Chunk.key(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))), v); }
        }
        try (var all = Files.newDirectoryStream(dir.resolve("players"), "*.properties")) {
            for (Path c : all) try { String[] at = read(c).getProperty("position", "").trim().split(" "); if (at.length > 2) older.putIfAbsent(Chunk.key((int) Math.floor(Double.parseDouble(at[0])) >> 4, (int) Math.floor(Double.parseDouble(at[2])) >> 4), v); } catch (IOException | NumberFormatException e) { /* a damaged player must not keep the world shut */ }
        }
        var bytes = new ByteArrayOutputStream(); var out = new DataOutputStream(bytes); out.writeInt(older.size()); for (var e : older.entrySet()) { out.writeLong(e.getKey()); out.writeInt(e.getValue()); }
        replace(f, bytes.toByteArray()); p.setProperty("terrain", "" + Terrain.VERSION); write(l, p);
    }

    /** Much older land does not fit the new land, so such a world is renamed and a new one starts. */
    private void setAsideIfOutdated() throws IOException {
        Properties p = read(dir.resolve("level.properties"));
        if (!p.containsKey("seed") || Terrain.fits(version(p))) return;
        Path to; int n = 1;
        do to = dir.resolveSibling(dir.getFileName() + "-old" + n++); while (Files.exists(to));
        Files.move(dir, to);
        System.out.println("The world in " + dir + " was made by an older version. It is kept in " + to + "; a new one starts now.");
    }

    /** The stored seed, or the given one if this is a new world. */
    long seed(long ifNew) throws IOException {
        Properties p = read(dir.resolve("level.properties"));
        if (p.containsKey("seed")) return Long.parseLong(p.getProperty("seed"));
        p.setProperty("seed", Long.toString(ifNew)); p.setProperty("terrain", "" + Terrain.VERSION);
        write(dir.resolve("level.properties"), p);
        return ifNew;
    }

    /** Whether anything in this chunk was ever changed and saved. */
    boolean stored(int cx, int cz) { return Files.exists(chunkFile(cx, cz)); }
    /** The history follows from the seed, so a file that cannot be read is put aside and written anew. */
    HistoryBook loadHistory(long seed, Annals.Land land) throws IOException {
        Path f = dir.resolve("history.bin"); if (!Files.exists(f)) return new HistoryBook(seed, land);
        try (var in = Files.newInputStream(f)) { return HistoryBook.read(in, seed, land); }
        catch (IOException e) { Files.move(f, dir.resolve("history.unreadable"), StandardCopyOption.REPLACE_EXISTING); return new HistoryBook(seed, land); }
    }
    void saveHistory(HistoryBook b) throws IOException { if (!b.changed()) return; var out = new ByteArrayOutputStream(); b.write(out); replace(dir.resolve("history.bin"), out.toByteArray()); }

    Properties loadSky() throws IOException { return read(dir.resolve("sky.properties")); }
    void saveSky(Properties p) throws IOException { write(dir.resolve("sky.properties"), p); }

    Chunk loadChunk(int cx, int cz) throws IOException {
        Path f = chunkFile(cx, cz);
        if (!Files.exists(f)) return null;
        try (var in = new DataInputStream(new InflaterInputStream(new BufferedInputStream(Files.newInputStream(f))))) {
            int v = in.readInt();
            if (v != VERSION && v != 2) throw new IOException(f + " has unknown version " + v);
            Chunk c = new Chunk(cx, cz, in.readNBytes(Chunk.VOLUME), in.readNBytes(Chunk.SIZE * Chunk.SIZE));
            if (v > 2) { int[] s = new int[in.readInt()]; for (int i = 0; i < s.length; i++) s[i] = in.readInt(); c.unpack(s); }
            return c;
        }
    }

    void saveChunk(Chunk c) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(new DeflaterOutputStream(bytes))) { out.writeInt(VERSION); out.write(c.blocks); out.write(c.biomes); int[] s = c.packed(); out.writeInt(s.length); for (int p : s) out.writeInt(p); }
        replace(chunkFile(c.cx, c.cz), bytes.toByteArray());
    }

    void loadMachines(jaffa.core.Gears g, java.util.Collection<Drop> drops, java.util.Map<Long, Chest> chests) throws IOException {
        Path f = dir.resolve("machines.bin"); if (!Files.exists(f)) return;
        try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(f)))) {
            int v = in.readInt(); boolean items = v <= -2; // the first format had no items and started with the count
            for (int n = items ? in.readInt() : v; n > 0; n--) { var p = new jaffa.core.Gears.Part(in.readInt(), in.readInt(), in.readInt(), jaffa.core.Block.of(in.readByte()), in.readByte()); p.drive = in.readFloat(); if (items) p.item = in.readInt(); g.add(p); }
            if (items) for (int n = in.readInt(); n > 0; n--) { Drop d = new Drop(-n, in.readInt(), in.readInt()); d.body.x = in.readDouble(); d.body.y = in.readDouble(); d.body.z = in.readDouble(); drops.add(d); }
            if (v <= -3) for (int n = in.readInt(); n > 0; n--) { Chest c = new Chest(); chests.put(in.readLong(), c); for (int k = in.readInt(); k > 0; k--) c.items.put(in.readInt(), in.readInt()); }
        }
    }
    void saveMachines(jaffa.core.Gears g, java.util.Collection<Drop> drops, java.util.Map<Long, Chest> chests) throws IOException {
        var bytes = new ByteArrayOutputStream(); var out = new DataOutputStream(bytes); out.writeInt(-3); out.writeInt(g.all().size());
        for (var p : g.all()) { out.writeInt(p.x); out.writeInt(p.y); out.writeInt(p.z); out.writeByte(p.kind.id()); out.writeByte(p.axis); out.writeFloat(p.drive); out.writeInt(p.item); }
        out.writeInt(drops.size());
        for (Drop d : drops) { out.writeInt(d.item); out.writeInt(d.count); out.writeDouble(d.body.x); out.writeDouble(d.body.y); out.writeDouble(d.body.z); }
        out.writeInt(chests.size());
        for (var c : chests.entrySet()) { out.writeLong(c.getKey()); out.writeInt(c.getValue().items.size()); for (var e : c.getValue().items.entrySet()) { out.writeInt(e.getKey()); out.writeInt(e.getValue()); } }
        replace(dir.resolve("machines.bin"), bytes.toByteArray());
    }

    java.util.Map<Long, Furnace> loadFurnaces() throws IOException {
        var out = new java.util.HashMap<Long, Furnace>(); Path f = dir.resolve("furnaces.bin"); if (!Files.exists(f)) return out;
        try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(f)))) {
            int v = in.readInt(); if (v != 1) throw new IOException(f + " has unknown version " + v);
            for (int n = in.readInt(); n > 0; n--) { Furnace o = new Furnace(); out.put(in.readLong(), o); for (int i = 0; i < 3; i++) { o.item[i] = in.readInt(); o.count[i] = in.readInt(); } o.fire = in.readInt(); o.full = in.readInt(); o.done = in.readInt(); }
        }
        return out;
    }
    void saveFurnaces(java.util.Map<Long, Furnace> all) throws IOException {
        var bytes = new ByteArrayOutputStream(); var out = new DataOutputStream(bytes); out.writeInt(1); out.writeInt(all.size());
        for (var e : all.entrySet()) { Furnace o = e.getValue(); out.writeLong(e.getKey()); for (int i = 0; i < 3; i++) { out.writeInt(o.item[i]); out.writeInt(o.count[i]); } out.writeInt(o.fire); out.writeInt(o.full); out.writeInt(o.done); }
        replace(dir.resolve("furnaces.bin"), bytes.toByteArray());
    }

    java.util.Map<Long, jaffa.core.Cookware> loadCookware() throws IOException {
        var out = new java.util.HashMap<Long, jaffa.core.Cookware>(); Path f = dir.resolve("cookware.bin"); if (!Files.exists(f)) return out;
        try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(f)))) {
            int v = in.readInt(); if (v != 1) throw new IOException(f + " has unknown version " + v);
            for (int n = in.readInt(); n > 0; n--) out.put(in.readLong(), jaffa.core.Cookware.read(in));
        }
        return out;
    }
    void saveCookware(java.util.Map<Long, jaffa.core.Cookware> all) throws IOException {
        var bytes = new ByteArrayOutputStream(); var out = new DataOutputStream(bytes); out.writeInt(1); out.writeInt(all.size());
        for (var e : all.entrySet()) { out.writeLong(e.getKey()); e.getValue().write(out); }
        replace(dir.resolve("cookware.bin"), bytes.toByteArray());
    }

    TravelBook loadBook(String name) throws IOException { return TravelBook.load(read(playerFile(name)).getProperty("book")); }
    /** The bed of a player as x, y, z, or null. */
    int[] loadBed(String name) throws IOException {
        String s = read(playerFile(name)).getProperty("bed"); return s == null ? null : java.util.Arrays.stream(s.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    /** x, y, z, yaw, pitch, or null for someone new. */
    double[] loadPlayer(String name) throws IOException {
        Properties p = read(playerFile(name));
        if (!p.containsKey("position")) return null;
        String[] s = p.getProperty("position").split(" ");
        double[] v = new double[5];
        for (int i = 0; i < 5; i++) v[i] = Double.parseDouble(s[i]);
        return v;
    }

    java.util.Map<Integer, Integer> loadBag(String name) throws IOException {
        var bag = new java.util.LinkedHashMap<Integer, Integer>();
        for (String s : read(playerFile(name)).getProperty("bag", "").split(" ")) if (!s.isEmpty()) { String[] kv = s.split("x"); int item = Integer.parseInt(kv[0]); if (jaffa.core.Items.valid(item) || jaffa.core.Items.gear(item)) bag.put(item, Integer.parseInt(kv[1])); }
        return bag;
    }

    /** Survival for new players, creative for those saved before there were modes. */
    jaffa.core.Mode loadMode(String name) throws IOException { if (!Files.exists(playerFile(name))) return jaffa.core.Mode.SURVIVAL; return mode(read(playerFile(name))); }
    boolean knows(String name) { return Files.exists(playerFile(name)); }
    /** Creative if there is no word about it, as before there were modes; a word that is damaged gives nobody more than survival, and neither does an empty file. */
    static jaffa.core.Mode mode(Properties p) { String s = p.getProperty("mode"); if (s == null && !p.isEmpty()) return jaffa.core.Mode.CREATIVE; jaffa.core.Mode m = jaffa.core.Mode.named(s); return m == null ? jaffa.core.Mode.SURVIVAL : m; }

    /** The hotbars and what is known, or null if they were never kept. */
    String[] loadBars(String name) throws IOException { Properties p = read(playerFile(name)); return p.containsKey("bars") ? new String[]{p.getProperty("bars"), p.getProperty("known", "")} : null; }

    /** What they had last and the ticks left of it, or null. */
    java.util.Map.Entry<jaffa.core.Meal, Integer> loadMeal(String name) throws IOException {
        String s = read(playerFile(name)).getProperty("meal"); if (s == null) return null; String[] w = s.split(" ");
        for (jaffa.core.Meal m : jaffa.core.Meal.values()) if (m.name().equals(w[0])) return java.util.Map.entry(m, Math.min(m.ticks, Integer.parseInt(w[1]))); return null;
    }

    void savePlayer(String name, java.util.Map<Integer, Integer> bag, jaffa.core.Mode mode, int[] bed, String[] bars, TravelBook book, jaffa.core.Meal meal, int full, double... v) throws IOException {
        Properties p = new Properties(); p.setProperty("mode", mode.name());
        var s = new StringBuilder(); bag.forEach((item, n) -> s.append(item).append('x').append(n).append(' ')); p.setProperty("bag", s.toString().trim());
        p.setProperty("book", book.save());
        if (bed != null) p.setProperty("bed", bed[0] + " " + bed[1] + " " + bed[2]);
        if (bars != null) { p.setProperty("bars", bars[0]); p.setProperty("known", bars[1]); }
        if (meal != null) p.setProperty("meal", meal + " " + full);
        p.setProperty("position", v[0] + " " + v[1] + " " + v[2] + " " + v[3] + " " + v[4]);
        write(playerFile(name), p);
    }

    private Path chunkFile(int cx, int cz) { return dir.resolve("chunks").resolve(cx + "." + cz + ".bin"); }
    private Path playerFile(String name) { return dir.resolve("players").resolve(name.replaceAll("[^A-Za-z0-9_-]", "_") + ".properties"); }

    static Properties read(Path f) throws IOException {
        Properties p = new Properties();
        if (Files.exists(f)) try (var r = Files.newBufferedReader(f)) { p.load(r); } catch (IllegalArgumentException e) { throw new IOException(f + " is damaged", e); }
        return p;
    }
    private void write(Path f, Properties p) throws IOException {
        var w = new StringWriter(); p.store(w, null); replace(f, w.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    /** A file of its own for a part of the game that writes its own format; null if there is none yet. */
    byte[] load(String name) throws IOException { Path f = dir.resolve(name); return Files.exists(f) ? Files.readAllBytes(f) : null; }
    void save(String name, byte[] data) throws IOException { replace(dir.resolve(name), data); }

    interface Work { void run() throws IOException; }
    /** Files of a save that is not complete yet; null outside of one. */
    private java.util.Map<Path, byte[]> waiting;
    /**
     * Everything written in here reaches the disk as a whole or not at all, so that nothing is in two places after a crash, or in none.
     * First all files are written beside the old ones, then a list of them; from the moment the list is there they count.
     */
    void together(Work work) throws IOException {
        finish(); // a list that was not worked off to the end comes first, or its files would be mixed with the new ones
        waiting = new java.util.LinkedHashMap<>(); java.util.Map<Path, byte[]> files = waiting; try { work.run(); } finally { waiting = null; }
        for (var e : files.entrySet()) Files.write(fresh(e.getKey()), e.getValue());
        replace(dir.resolve(LIST), String.join("\n", files.keySet().stream().map(f -> dir.relativize(f).toString().replace('\\', '/')).toList()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        finish();
    }
    private static final String LIST = "saving.txt";
    private static Path fresh(Path f) { return f.resolveSibling(f.getFileName() + ".new"); }
    /** Puts the files of a finished list in place; also after a crash in the middle of that. */
    private void finish() throws IOException {
        Path list = dir.resolve(LIST); if (!Files.exists(list)) return;
        for (String s : Files.readAllLines(list)) { Path f = dir.resolve(s); if (!s.isEmpty() && Files.exists(fresh(f))) Files.move(fresh(f), f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        Files.delete(list);
    }
    /** Writes beside the old file and swaps, so a crash never leaves half a file. */
    private void replace(Path f, byte[] data) throws IOException {
        if (waiting != null) { waiting.put(f, data); return; }
        Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
        Files.write(tmp, data);
        Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
