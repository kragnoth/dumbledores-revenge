package jaffa.core.loot;

import jaffa.core.loot.Gear.*;
import java.io.*;
import java.util.*;
import java.util.function.IntFunction;

/** Every single piece of gear in a world. Numbers are never used twice, also not after a piece is gone. For one thread. */
public final class GearBook {
    private static final int VERSION = 1;
    private final Map<Integer, Piece> all = new TreeMap<>(); // sorted, so that the same book is always the same bytes
    private int next = Gear.FIRST;

    /** Gives out the next number that fits what is made, see {@link Gear#base(int)}, and keeps it. The maker is asked twice and must make the same thing with either number. */
    public Piece make(IntFunction<Piece> maker) {
        if (next > Integer.MAX_VALUE - 2 * Gear.BASES) throw new IllegalStateException("out of gear numbers");
        Base base = maker.apply(next).base(); int id = next + Math.floorMod(base.ordinal() - next, Gear.BASES); Piece p = maker.apply(id); if (p.id() != id || p.base() != base) throw new IllegalArgumentException("made with another number, or as something else");
        next = id + 1; all.put(id, p); return p;
    }
    /** Null if there is no such piece. */
    public Piece get(int id) { return all.get(id); }
    /** A piece in a new state. */
    public void replace(Piece p) { if (all.replace(p.id(), p) == null) throw new IllegalArgumentException("no piece " + p.id()); }
    public void destroy(int id) { all.remove(id); }
    /** Forgets every piece that is not named here; returns how many. Read all players first, also those who are away. */
    public int keepOnly(Set<Integer> named) { int before = all.size(); all.keySet().retainAll(named); return before - all.size(); }
    public int size() { return all.size(); }
    public Collection<Piece> pieces() { return Collections.unmodifiableCollection(all.values()); }

    public void write(OutputStream to) throws IOException {
        var out = new DataOutputStream(new BufferedOutputStream(to)); out.writeInt(VERSION); out.writeInt(next); out.writeInt(all.size());
        for (Piece p : all.values()) {
            out.writeInt(p.id()); out.writeShort(p.base().ordinal()); out.writeByte(p.grade().ordinal()); out.writeByte(p.flags()); out.writeShort(p.wear()); out.writeByte(p.rerolls());
            out.writeShort(p.special()); out.writeInt(p.title()); out.writeLong(p.seed());
            out.writeByte(p.work().size()); for (int w : p.work()) out.writeByte(w);
            out.writeByte(p.affixes().size()); for (Roll r : p.affixes()) { out.writeShort(r.affix().ordinal()); out.writeByte(r.amount()); }
        }
        out.flush();
    }
    /** Refuses what it does not understand, so that a newer world is not quietly emptied. Do not save over the file after that. */
    public static GearBook read(InputStream from) throws IOException {
        var in = new DataInputStream(from); int v = in.readInt(); if (v != VERSION) throw new IOException("gear book has unknown version " + v);
        GearBook b = new GearBook(); b.next = in.readInt(); int count = in.readInt();
        if (b.next < Gear.FIRST || count < 0 || count > b.next - Gear.FIRST) throw new IOException("gear book is damaged");
        try {
            for (; count > 0; count--) {
                int id = in.readInt(); Base base = Base.values()[in.readUnsignedShort()]; if (Gear.base(id) != base) throw new IOException("gear number " + id + " belongs to another kind of thing"); Grade grade = Grade.values()[in.readUnsignedByte()];
                int flags = in.readUnsignedByte(), wear = in.readUnsignedShort(), rerolls = in.readUnsignedByte(), special = in.readShort(), title = in.readInt(); long seed = in.readLong();
                List<Integer> work = new ArrayList<>(); for (int n = in.readUnsignedByte(); n > 0; n--) work.add(in.readUnsignedByte());
                List<Roll> list = new ArrayList<>(); for (int n = in.readUnsignedByte(); n > 0; n--) list.add(new Roll(Affix.values()[in.readUnsignedShort()], in.readUnsignedByte()));
                if (id >= b.next || b.all.put(id, new Piece(id, base, grade, flags, wear, rerolls, special, title, seed, work, list)) != null) throw new IOException("gear number " + id + " is used twice or was never given out");
            }
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) { throw new IOException("gear book is damaged or from a newer game: " + e.getMessage(), e); }
        return b;
    }
}
