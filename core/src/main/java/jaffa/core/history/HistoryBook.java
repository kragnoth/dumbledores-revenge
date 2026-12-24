package jaffa.core.history;

import jaffa.core.history.Annals.*;
import java.io.*;
import java.util.*;

/** The history of a world. A square is made when it is first asked for and then saved, so that later rules do not rewrite the past. For one thread. */
public final class HistoryBook {
    /** 1: the first. A reader for every older version stays. */
    static final int VERSION = 1;
    /** The origin of a thing that was made by a player, or that lies too far out for a number. */
    public static final int NONE = -1;
    private static final int HALF = Annals.SPAN / 2, REACH = 1024, RELICS = 128;
    private record Square(int x, int z) implements Comparable<Square> { public int compareTo(Square o) { return x != o.x ? Integer.compare(x, o.x) : Integer.compare(z, o.z); } }

    private final long seed; private final Land land;
    private final Map<Square, Annals> all = new TreeMap<>(); // sorted, so that the same book is always the same bytes
    private boolean changed;

    public HistoryBook(long seed, Land land) { this.seed = seed; this.land = land; }

    private static Square square(int x, int z) { return new Square(Math.floorDiv(x + HALF * Annals.CELL, Annals.SIZE), Math.floorDiv(z + HALF * Annals.CELL, Annals.SIZE)); }
    private Annals get(Square q) { return all.computeIfAbsent(q, k -> { changed = true; return Chronicler.write(seed, k.x, k.z, land); }); }
    /** The square around this block. */
    public Annals at(int x, int z) { return get(square(x, z)); }
    /** The number of the cell in its square. */
    public static int cell(int x, int z) { return Math.floorMod(Math.floorDiv(z, Annals.CELL) + HALF, Annals.SPAN) * Annals.SPAN + Math.floorMod(Math.floorDiv(x, Annals.CELL) + HALF, Annals.SPAN); }
    public Place place(int x, int z) { return at(x, z).places.get(cell(x, z)); }
    /** The year in which the players arrive. */
    public int today() { return Chronicler.today(seed); }

    /** What to keep with a thing that is found here. */
    public static int origin(int x, int z) { return pack(square(x, z), cell(x, z)); }
    /** The same for the relics that lie in this cell. */
    public List<Integer> relics(int x, int z) {
        Annals h = at(x, z); int c = cell(x, z); List<Integer> out = new ArrayList<>(); for (int i = 0; i < h.relics.size(); i++) if (h.relics.get(i).cell() == c) out.add(pack(square(x, z), RELICS + i)); return out;
    }
    private static int pack(Square q, int index) { return q.x < -REACH || q.x >= REACH || q.z < -REACH || q.z >= REACH ? NONE : (q.x + REACH) << 19 | (q.z + REACH) << 8 | index; }
    private Annals of(int origin) { return get(new Square((origin >> 19) - REACH, (origin >> 8 & 2 * REACH - 1) - REACH)); }
    /** Null unless this is the origin of a relic. */
    public Relic relic(int origin) { int i = (origin & 255) - RELICS; if (origin < 0 || i < 0) return null; Annals h = of(origin); return i < h.relics.size() ? h.relics.get(i) : null; }

    /** The story of a thing, oldest first. Do not show it before the piece is appraised. @param seed of the piece  @param yours the year in which the player took it, or 0 */
    public List<String> lines(int origin, long seed, int yours) {
        if (origin < 0) return List.of(); int i = origin & 255;
        if (i >= RELICS) return relic(origin) == null ? List.of() : Tale.relic(of(origin), i - RELICS, yours);
        return i < Annals.CELLS ? Tale.thing(of(origin), i, seed, yours) : List.of();
    }

    public int squares() { return all.size(); }
    /** Whether there is something new to save. */
    public boolean changed() { return changed; }
    public void write(OutputStream to) throws IOException {
        var out = new DataOutputStream(new BufferedOutputStream(to)); out.writeInt(VERSION); out.writeInt(all.size());
        for (var e : all.entrySet()) { out.writeInt(e.getKey().x); out.writeInt(e.getKey().z); e.getValue().write(out); }
        out.flush(); changed = false;
    }
    /** Refuses what it does not understand. Do not save over the file after that. */
    public static HistoryBook read(InputStream from, long seed, Land land) throws IOException {
        var in = new DataInputStream(new BufferedInputStream(from)); int v = in.readInt(); if (v != 1) throw new IOException("history has unknown version " + v);
        HistoryBook b = new HistoryBook(seed, land); int n = in.readInt(); if (n < 0) throw new IOException("history is damaged");
        for (; n > 0; n--) { Square q = new Square(in.readInt(), in.readInt()); if (b.all.put(q, Annals.read(in)) != null) throw new IOException("history has a square twice"); }
        return b;
    }
}
