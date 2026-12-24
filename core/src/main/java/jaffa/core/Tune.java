package jaffa.core;

import java.io.*;
import java.util.*;

/** The pegs of one peg drum: sixteen steps round it, five notes along it. */
public final class Tune {
    public static final int STEPS = 16, NOTES = 5;
    /** A drum that turns faster than this only rattles. */
    public static final float TOO_FAST = 64;
    /** One bit for each note of a step. */
    public final byte[] pegs = new byte[STEPS];
    /** Quarter turns it was moved by hand against the shaft. */
    public int turn;

    public Tune() {}
    public Tune(byte[] pegs, int turn) { System.arraycopy(pegs, 0, this.pegs, 0, STEPS); this.turn = turn & 3; }
    public boolean has(int step, int note) { return (pegs[Math.floorMod(step, STEPS)] >> note & 1) != 0; }
    /** Puts a peg in or takes it out. Returns false if there is no such hole. */
    public boolean flip(int step, int note) { if (step < 0 || step >= STEPS || note < 0 || note >= NOTES) return false; pegs[step] ^= (byte) (1 << note); return true; }
    public boolean empty() { for (byte b : pegs) if (b != 0) return false; return true; }

    private static final int VERSION = 1;
    /** All drums of a world, by place. */
    public static byte[] save(Map<Long, Tune> all) throws IOException {
        var bytes = new ByteArrayOutputStream(); var out = new DataOutputStream(bytes); out.writeInt(VERSION); out.writeInt(all.size());
        for (var e : all.entrySet()) { out.writeLong(e.getKey()); out.write(e.getValue().pegs); out.writeByte(e.getValue().turn); }
        return bytes.toByteArray();
    }
    /** @param data null for a world that has none */
    public static Map<Long, Tune> load(byte[] data) throws IOException {
        Map<Long, Tune> all = new HashMap<>(); if (data == null) return all;
        var in = new DataInputStream(new ByteArrayInputStream(data)); int v = in.readInt(); if (v != VERSION) throw new IOException("the peg drums have unknown version " + v);
        for (int n = in.readInt(); n > 0; n--) { long at = in.readLong(); byte[] pegs = new byte[STEPS]; in.readFully(pegs); all.put(at, new Tune(pegs, in.readByte())); }
        return all;
    }
}
