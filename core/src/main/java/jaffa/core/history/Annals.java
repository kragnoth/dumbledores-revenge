package jaffa.core.history;

import jaffa.core.Biome;
import java.io.*;
import java.util.*;

/**
 * What happened in one square of the world before the players came: 11 x 11 cells of 320 blocks. Nothing here ever changes.
 * Nations, cells and relics are named by their number in the lists; -1 means none.
 */
public final class Annals {
    public static final int CELL = 320, SPAN = 11, CELLS = SPAN * SPAN, SIZE = SPAN * CELL;
    static final int MOST_RELICS = 40, WORDS = 20;

    /** All that history needs to know of the land; {@code terrain::biome} will do. */
    public interface Land { Biome at(int x, int z); }
    /** The order is saved: only ever append. */
    public enum What { FOUNDED, ROAD, WORK, WAR, SACK, PLAGUE, FIRE, STAR, FORGED, TAKEN, BURIED, LEFT, END, LOST }
    /** @param nation who did it or whom it met; in a war the winner  @param other the loser */
    public record Event(int year, What what, int nation, int other, int cell, int relic) {}
    /** @param seat its last seat */
    public record Nation(Way way, String name, int seat, int from, int until) {}
    /**
     * A cell and who lived there last.
     * @param held when the last holder came; the same as built if they built it  @param end LEFT, SACK, PLAGUE, FIRE or STAR  @param work who raised a great work here
     */
    public record Place(int builder, int built, int holder, int held, int left, What end, int work) {
        static final Place WILD = new Place(-1, 0, -1, 0, 0, null, -1);
        public boolean lived() { return holder >= 0; }
    }
    public record Owner(int nation, int year) {}
    /** @param title its two words, as {@code Piece.title} has them  @param owners the maker first  @param cell where it lies  @param end how it got there */
    public record Relic(int title, List<Owner> owners, int lost, int cell, What end) { public Relic { owners = List.copyOf(owners); } }

    /** The year in which the players arrive; the same in the whole world. */
    public final int today;
    public final List<Nation> nations;
    public final List<Place> places;
    public final List<Relic> relics;
    public final List<Event> events;

    /** Refuses a history that cannot have been. */
    Annals(int today, List<Nation> nations, List<Place> places, List<Relic> relics, List<Event> events) {
        this.today = today; this.nations = List.copyOf(nations); this.places = List.copyOf(places); this.relics = List.copyOf(relics); this.events = List.copyOf(events);
        need(today > 0 && nations.size() <= 100 && places.size() == CELLS && relics.size() <= MOST_RELICS);
        for (Nation n : nations) need(cell(n.seat) && 0 <= n.from && n.from <= n.until && n.until <= today);
        for (Place p : places) {
            need(p.work >= -1 && p.work < nations.size()); if (!p.lived()) { need(p.holder == -1); continue; }
            need(alive(p.builder, p.built) && alive(p.holder, p.held) && alive(p.holder, p.left) && p.built <= p.held && p.held <= p.left && p.end != null);
        }
        for (Relic q : relics) {
            need(!q.owners.isEmpty() && cell(q.cell) && q.end != null && q.title >= 0 && q.title >> 16 < WORDS && (q.title & 0xFFFF) < WORDS); int year = 0;
            for (Owner o : q.owners) { need(alive(o.nation, o.year) && o.year >= year); year = o.year; }
            need(q.lost >= year && alive(q.owners.getLast().nation, q.lost));
        }
        int year = 0; for (Event e : events) { need(e.year >= year && e.year <= today && e.what != null && cell(e.cell) && known(e.nation, nations) && known(e.other, nations) && known(e.relic, relics)); year = e.year; }
    }
    private static void need(boolean b) { if (!b) throw new IllegalArgumentException("impossible history"); }
    private static boolean cell(int c) { return c >= 0 && c < CELLS; }
    private static boolean known(int i, List<?> in) { return i >= -1 && i < in.size(); }
    private boolean alive(int nation, int year) { return nation >= 0 && nation < nations.size() && nations.get(nation).from <= year && year <= nations.get(nation).until; }

    static double far(int a, int b) { int x = a % SPAN - b % SPAN, z = a / SPAN - b / SPAN; return Math.sqrt(x * x + z * z); }
    /** Whose things lie in this cell: its last holder, else the nation with the nearest seat; -1 if the whole square was always empty. */
    public int owner(int cell) {
        if (places.get(cell).lived()) return places.get(cell).holder;
        int best = -1; for (int i = 0; i < nations.size(); i++) if (best < 0 || far(cell, nations.get(i).seat) < far(cell, nations.get(best).seat)) best = i; return best;
    }
    /** Whether the holder of this cell ruled from here. */
    public boolean seat(int cell) { Place p = places.get(cell); return p.lived() && nations.get(p.holder).seat == cell; }

    void write(DataOutputStream out) throws IOException {
        out.writeShort(today); out.writeByte(nations.size());
        for (Nation n : nations) { out.writeByte(n.way.ordinal()); out.writeUTF(n.name); out.writeByte(n.seat); out.writeShort(n.from); out.writeShort(n.until); }
        for (Place p : places) { out.writeByte(p.holder); out.writeByte(p.work); if (p.lived()) { out.writeByte(p.builder); out.writeShort(p.built); out.writeShort(p.held); out.writeShort(p.left); out.writeByte(p.end.ordinal()); } }
        out.writeByte(relics.size());
        for (Relic q : relics) { out.writeInt(q.title); out.writeShort(q.lost); out.writeByte(q.cell); out.writeByte(q.end.ordinal()); out.writeByte(q.owners.size()); for (Owner o : q.owners) { out.writeByte(o.nation); out.writeShort(o.year); } }
        out.writeShort(events.size());
        for (Event e : events) { out.writeShort(e.year); out.writeByte(e.what.ordinal()); out.writeByte(e.nation); out.writeByte(e.other); out.writeByte(e.cell); out.writeByte(e.relic); }
    }
    /** Version 1. If the form changes, keep this and add another beside it. */
    static Annals read(DataInputStream in) throws IOException {
        try {
            What[] what = What.values(); int today = in.readUnsignedShort(); List<Nation> nations = new ArrayList<>(); List<Place> places = new ArrayList<>(); List<Relic> relics = new ArrayList<>(); List<Event> events = new ArrayList<>();
            for (int n = in.readUnsignedByte(); n > 0; n--) nations.add(new Nation(Way.values()[in.readUnsignedByte()], in.readUTF(), in.readByte(), in.readUnsignedShort(), in.readUnsignedShort()));
            for (int i = 0; i < CELLS; i++) {
                int holder = in.readByte(), work = in.readByte();
                places.add(holder < 0 ? new Place(-1, 0, holder, 0, 0, null, work) : new Place(in.readByte(), in.readUnsignedShort(), holder, in.readUnsignedShort(), in.readUnsignedShort(), what[in.readUnsignedByte()], work));
            }
            for (int n = in.readUnsignedByte(); n > 0; n--) {
                int title = in.readInt(), lost = in.readUnsignedShort(), cell = in.readByte(); What end = what[in.readUnsignedByte()]; List<Owner> owners = new ArrayList<>();
                for (int k = in.readUnsignedByte(); k > 0; k--) owners.add(new Owner(in.readByte(), in.readUnsignedShort())); relics.add(new Relic(title, owners, lost, cell, end));
            }
            for (int n = in.readUnsignedShort(); n > 0; n--) events.add(new Event(in.readUnsignedShort(), what[in.readUnsignedByte()], in.readByte(), in.readByte(), in.readByte(), in.readByte()));
            return new Annals(today, nations, places, relics, events);
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) { throw new IOException("history is damaged or from a newer game: " + e.getMessage(), e); }
    }
}
