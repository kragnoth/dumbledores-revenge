package jaffa.server;

import jaffa.core.*;
import jaffa.core.history.HistoryBook;
import jaffa.core.loot.*;
import jaffa.core.loot.Gear.*;
import java.io.*;
import java.util.*;
import java.util.function.*;

/** The graded pieces of a world: what each of them is, where it was found and since when a player has it. Only the server makes them. */
final class Armoury {
    private static final int VERSION = 1;
    /** What the game has by now; affixes that need more are not rolled. */
    static final Set<Need> READY = EnumSet.of(Need.DIGGING, Need.SWING);
    /** @param origin see {@link HistoryBook#origin}  @param taken the year in which a player took it, or 0 */
    private record Past(int origin, int taken) {}
    private final GearBook book; private final Map<Integer, Past> past = new TreeMap<>(); private final HistoryBook history;

    /** Refuses a file it does not understand, so that nobody's things are lost by saving over it. */
    Armoury(byte[] saved, HistoryBook history) throws IOException {
        this.history = history; if (saved == null) { book = new GearBook(); return; }
        var in = new DataInputStream(new ByteArrayInputStream(saved)); int v = in.readInt(); if (v != VERSION) throw new IOException("gear.bin has unknown version " + v);
        for (int n = in.readInt(); n > 0; n--) past.put(in.readInt(), new Past(in.readInt(), in.readInt()));
        book = GearBook.read(in);
    }
    byte[] save() throws IOException {
        var bytes = new ByteArrayOutputStream(); var out = new DataOutputStream(bytes); out.writeInt(VERSION); out.writeInt(past.size());
        for (var e : past.entrySet()) { out.writeInt(e.getKey()); out.writeInt(e.getValue().origin); out.writeInt(e.getValue().taken); }
        book.write(out); return bytes.toByteArray();
    }

    /** Something to be found at this place. A relic that lies there brings the name it had. Returns its number. */
    int found(Base base, long seed, double danger, Grade atLeast, int origin) {
        var relic = history.relic(origin); var find = new Loot.Find(danger, atLeast, false, null, Set.of(), false, READY);
        Piece p = book.make(id -> { Piece q = Loot.find(seed, id, base, find).appraised(); return relic == null ? q : q.named(relic.title()); });
        past.put(p.id(), new Past(origin, 0)); return p.id();
    }
    Piece get(int item) { return Items.gear(item) ? book.get(item) : null; }
    void destroy(int item) { book.destroy(item); past.remove(item); }
    /** Seconds for one swing with this in hand. */
    double swing(int item, Block at, int y) { return Sums.swing(get(item), at, y); }
    /** What the thing in hand adds to one number. */
    double more(int item, Stat s) { Piece p = get(item); return p == null ? 0 : new Sums(p, List.of()).get(s); }

    /** Tells a client what the numbers are that it is about to see. @param has whether these are now the player's own @param told what this client knows already */
    void tell(Collection<Integer> items, boolean has, Set<Integer> told, Consumer<ToClient> send) {
        for (int i : items) {
            Piece p = get(i); if (p == null) continue; Past w = past.getOrDefault(i, new Past(HistoryBook.NONE, 0));
            if (has && w.taken == 0) { past.put(i, w = new Past(w.origin, history.today())); told.remove(i); }
            if (told.add(i)) send.accept(new ToClient.Gear(p.shown(), history.lines(w.origin, p.seed(), w.taken).toArray(String[]::new)));
        }
    }
}
