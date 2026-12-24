package jaffa.server;

import jaffa.core.*;
import jaffa.core.dungeon.Dungeon;
import jaffa.core.dungeon.Dungeon.*;
import jaffa.core.history.*;
import java.io.*;
import java.util.*;
import java.util.function.Consumer;

/**
 * How far the old works have been opened: the lid over the stair, a hand wheel and a gate for each floor, and the heart, after which nothing holds any more.
 * Wheels are not things in a bag but bits here, so none can be lost, and what one player has opened is open for all.
 */
final class Seals {
    private static final int VERSION = 1, LID = 1, HEART = 2, WHEELS = 2, GATES = 10;
    /** What this needs from the world. */
    interface Hands { void set(int x, int y, int z, Block b, int shape); void part(Gears.Part p); void load(int cx, int cz) throws IOException; void say(String text); }
    private final OldWorks works; private final Hands hands; private int bits; private int[] choice = {};

    Seals(OldWorks works, byte[] saved, Hands hands) throws IOException {
        this.works = works; this.hands = hands; if (saved == null) return;
        var in = new DataInputStream(new ByteArrayInputStream(saved)); int v = in.readInt(); if (v != VERSION) throw new IOException("works.bin has unknown version " + v);
        bits = in.readInt(); choice = new int[in.readUnsignedByte()]; for (int i = 0; i < choice.length; i++) choice[i] = in.readInt();
    }
    byte[] save() throws IOException {
        var bytes = new ByteArrayOutputStream(); var out = new DataOutputStream(bytes); out.writeInt(VERSION); out.writeInt(bits); out.writeByte(choice.length); for (int c : choice) out.writeInt(c); return bytes.toByteArray();
    }
    private boolean has(int bit) { return (bits & bit) != 0; }
    boolean lidOpen() { return has(LID); }
    boolean wheel(int floor) { return has(1 << WHEELS + floor); }
    boolean gateOpen(int floor) { return has(1 << GATES + floor); }
    /** Nothing is held any more. */
    boolean over() { return has(HEART); }

    /** Whether the works hold this block, so that nobody can dig, cut or blast it. */
    boolean holds(int x, int y, int z) {
        Landmark m = works.seep(); if (over() || Math.abs(x - m.x()) > Dungeon.REACH || Math.abs(z - m.z()) > Dungeon.REACH) return false; Dungeon d = works.dungeon(); if (d == null || y > d.mouth()[1] + 1) return false;
        for (int f = 1; f <= d.site().floors(); f++) if (d.gate(f).has(x, y, z)) return !gateOpen(f);
        if (d.sealed(x, y, z)) return true;
        // The stair, as long as it is closed, or one could dig in beside the lid.
        if (!has(LID)) { int[] h = works.hatch(); if (Math.abs(x - h[0]) < 3 && Math.abs(z - h[2]) < 3 && (y <= h[1] - 1 && d.at(x, y, z) != null || x == h[0] && y == h[1] && z == h[2])) return true; }
        for (Feature f : d.features()) if (f.x() == x && f.z() == z) switch (f.what()) {
            case KEY -> { if ((y == f.y() || y == f.y() + 1) && !wheel(floor(d, f))) return true; }
            case SPINDLE -> { if (y == f.y() && !gateOpen(floor(d, f))) return true; }
            case CHEST -> { if (y == f.y() && d.rooms().get(f.room()).role() == Role.HEART) return true; }
            default -> { }
        }
        return false;
    }
    private static int floor(Dungeon d, Feature f) { return d.rooms().get(f.room()).floor(); }

    /** A hand on something. False if it is nothing of ours. */
    boolean use(int x, int y, int z, HistoryBook history, Consumer<String> note) {
        Dungeon d = over() || !holds(x, y, z) ? null : works.dungeon(); if (d == null) return false;
        if (!has(LID) && y >= d.mouth()[1]) {
            int[] h = works.hatch(); bits |= LID; for (int[] p : works.lid()) hands.set(p[0], p[1], p[2], Block.AIR, 0); hands.set(h[0], h[1], h[2], Block.AIR, 0);
            note.accept("The wheel turns, and the lid falls open. A stair goes down."); for (String s : Tale.place(history.at(x, z), HistoryBook.cell(x, z))) note.accept(s); return true;
        }
        for (Feature f : d.features()) if (f.x() == x && f.z() == z) {
            int floor = floor(d, f);
            if (f.what() == What.KEY && y >= f.y()) { bits |= 1 << WHEELS + floor; hands.set(x, f.y() + 1, z, Block.AIR, 0); note.accept("You have the hand wheel of floor " + floor + ". Its shaft is beside the gate."); return true; }
            if (f.what() == What.SPINDLE && y == f.y()) {
                if (!wheel(floor)) { note.accept("The hand wheel for this gate is missing. It must be on this floor."); return true; }
                bits |= 1 << GATES + floor; Box g = d.gate(floor); for (int gy = g.y1(); gy >= g.y0(); gy--) for (int gz = g.z0(); gz <= g.z1(); gz++) for (int gx = g.x0(); gx <= g.x1(); gx++) hands.set(gx, gy, gz, Block.AIR, 0);
                hands.set(x, y, z, Block.AIR, 0); hands.set(x, y, z, Block.COG, 0); hands.part(new Gears.Part(x, y, z, Block.COG, facesX(d, f) ? 0 : 2));
                hands.say("The wheel bites, and the gate of floor " + floor + " slides away."); return true;
            }
        }
        return false;
    }
    /** Whether the wall that this shaft comes out of looks east or west. */
    private static boolean facesX(Dungeon d, Feature f) { return d.sealed(f.x() + 1, f.y(), f.z()) || d.sealed(f.x() - 1, f.y(), f.z()); }

    // ---- the heart ----

    /** What there is to choose from has been put into its chest. */
    void offer(int[] pieces) { choice = pieces; }
    /** Ties the pieces in the chest at the heart together: once one is taken the others are gone. */
    void watch(int x, int y, int z, Chest c) {
        if (over() || choice.length == 0 || works.dungeon() == null) return;
        for (Feature f : works.dungeon().features()) if (f.what() == What.CHEST && f.x() == x && f.y() == y && f.z() == z && works.dungeon().rooms().get(f.room()).role() == Role.HEART) c.oneOf(choice);
    }
    /** Once one has been taken. Returns those that are gone for good. */
    int[] chosen(Collection<Chest> all) throws IOException {
        if (over() || choice.length == 0) return new int[0]; Chest c = all.stream().filter(o -> o.took != 0).findFirst().orElse(null); if (c == null) return new int[0];
        int took = c.took; int[] gone = Arrays.stream(choice).filter(i -> i != took).toArray(); c.took = 0; bits |= HEART | LID; choice = new int[0]; dark(); return gone;
    }
    /** The plates that held the walls go out; from now on this is a place like any other. */
    private void dark() throws IOException {
        Dungeon d = works.dungeon(); int x0 = d.site().x() - Dungeon.REACH, z0 = d.site().z() - Dungeon.REACH;
        for (int cz = z0 >> 4; cz <= z0 + 2 * Dungeon.REACH >> 4; cz++) for (int cx = x0 >> 4; cx <= x0 + 2 * Dungeon.REACH >> 4; cx++) hands.load(cx, cz);
        for (int y = 1; y < d.site().ground(); y++) for (int z = z0; z < z0 + 2 * Dungeon.REACH; z++) for (int x = x0; x < x0 + 2 * Dungeon.REACH; x++) if (d.sealed(x, y, z) && d.at(x, y, z) == Block.RUNE) hands.set(x, y, z, Block.STONE, 0);
        hands.say("Something under the floor stops humming. The plates go dark, and nothing holds the walls any more.");
    }
}
