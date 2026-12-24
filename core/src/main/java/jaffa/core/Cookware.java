package jaffa.core;

import java.io.*;
import java.util.*;

/**
 * A pan or pot and what is in it. Everything that goes in comes out exactly once: as food when it is done, or as itself before that. Times are in ticks.
 * It knows nothing of where it stands; somebody else says whether the fire below burns.
 */
public final class Cookware {
    public enum Kind { PAN, POT }
    public static final int MOST = 4, LEAST = 2, FRY = 160, FLIP_FROM = 80, FLIP_TO = 120, WAIT = 40, BOIL = 400;
    public final Kind kind;
    /** What went in and is not food yet, or the food itself once it is done. */
    private final List<Integer> in = new ArrayList<>(MOST);
    /** Ticks on the fire, and for a pot since the last thing went in. */
    private int cooked, waited; private boolean golden, done;
    public Cookware(Kind kind) { this.kind = kind; }

    public List<Integer> contents() { return Collections.unmodifiableList(in); }
    public boolean done() { return done; }
    public boolean golden() { return golden; }
    /** 0 to 1 */
    public float progress() { return done ? 1 : cooked / (float) (kind == Kind.PAN ? FRY : BOIL); }
    /** What the pot will be if nothing else goes in, or null. */
    public Cooking.Dish dish() { return kind != Kind.POT || done || in.size() < LEAST ? null : Cooking.dish(in.stream().map(Cooking::type).toList()); }

    /** Whether it wants fire now. A furnace burns fuel for this even with nothing to smelt. */
    public boolean works() { return !done && (kind == Kind.PAN ? !in.isEmpty() : in.size() >= LEAST && waited >= WAIT); }

    /** One more thing. False, taking nothing, if it does not belong here or comes too late. */
    public boolean put(int item) {
        if (done || in.size() >= MOST || golden) return false;
        if (kind == Kind.PAN ? Cooking.fried(item, false) == 0 : Cooking.type(item) == null || cooked > 0) return false;
        in.add(item); waited = 0;
        if (kind == Kind.PAN) cooked = 0; // the last piece needs its time too
        // Nothing may go in that could only become something we do not have.
        if (kind == Kind.POT && in.size() >= LEAST && Cooking.bowl(dish()) == 0) { in.removeLast(); return false; }
        return true;
    }
    /** Flips what is in the pan. True if it was the right moment; otherwise nothing happens, and nothing burns. */
    public boolean flip() { return kind == Kind.PAN && !done && !golden && cooked >= FLIP_FROM && cooked <= FLIP_TO && (golden = true); }

    /** @param hot whether the fire below burns. True if something changed that can be seen. */
    public boolean tick(boolean hot) {
        if (done || in.isEmpty()) return false;
        if (kind == Kind.POT && waited < WAIT) { waited++; return false; }
        if (!works() || !hot || ++cooked < (kind == Kind.PAN ? FRY : BOIL)) return false;
        List<Integer> food = kind == Kind.PAN ? in.stream().map(i -> Cooking.fried(i, golden)).toList() : Collections.nCopies(in.size(), Cooking.bowl(dish()));
        in.clear(); in.addAll(food); done = true; return true;
    }

    /** An empty hand takes one portion of what is done, or the last thing back out before it cooks; 0 if there is nothing to take now. */
    public int take() {
        if (in.isEmpty() || !done && cooked > 0) return 0;
        int item = in.removeLast(); waited = 0; if (in.isEmpty()) reset(); return item;
    }
    /** Empties it because it was dug up: food, or what went in as it was. */
    public List<Integer> spill() { List<Integer> out = List.copyOf(in); in.clear(); reset(); return out; }
    // ---- what everybody can see of it, in the note beside the block ----

    /** Bits 0-3 which kind, 4-5 which way, 6 working, 7-9 how many things, 10-12 how they look, 13 done, 14 greens in a pan. The kind starts at 1, so it is never 0. */
    public int note(int way) {
        int look = kind == Kind.PAN ? golden ? GOLDEN : done ? BROWN : cooked >= FLIP_FROM && cooked <= FLIP_TO ? FLIP_NOW : RAW : in.isEmpty() ? 0 : (done ? Cooking.inBowl(in.getFirst()) : dish()) instanceof Cooking.Dish d ? d.ordinal() + 1 : 0;
        boolean greens = kind == Kind.PAN && !in.isEmpty() && (Cooking.type(in.getFirst()) != null ? Cooking.type(in.getFirst()) != Cooking.Type.FRUIT : in.getFirst() == Items.of(Items.Material.FRIED_GREENS) || in.getFirst() == Items.of(Items.Material.GOLDEN_GREENS));
        return kind.ordinal() + 1 | way << 4 | (works() ? 1 << 6 : 0) | in.size() << 7 | look << 10 | (done ? 1 << 13 : 0) | (greens ? 1 << 14 : 0);
    }
    /** How the things in a pan look. */
    public static final int RAW = 0, FLIP_NOW = 1, GOLDEN = 2, BROWN = 3;
    /** A pan if the note says nothing. */
    public static Kind kind(int note) { return (note & 15) == 2 ? Kind.POT : Kind.PAN; }
    public static int way(int note) { return note >> 4 & 3; }
    public static boolean working(int note) { return (note & 1 << 6) != 0; }
    public static int count(int note) { return note >> 7 & 7; }
    public static int look(int note) { return note >> 10 & 7; }
    public static boolean done(int note) { return (note & 1 << 13) != 0; }
    public static boolean greens(int note) { return (note & 1 << 14) != 0; }
    /** What is or will be in a pot, or null. */
    public static Cooking.Dish dish(int note) { int d = look(note); return kind(note) != Kind.POT || d == 0 || d > Cooking.Dish.values().length ? null : Cooking.Dish.values()[d - 1]; }
    /** The thing that is put on a furnace and comes off again. */
    public static int item(Kind k) { return Items.of(k == Kind.PAN ? Items.Material.PAN : Items.Material.POT); }
    /** Which of them this is, or null. */
    public static Kind of(int item) { for (Kind k : Kind.values()) if (item(k) == item) return k; return null; }

    /** Everything about it, so that a restart changes nothing. */
    public void write(DataOutput out) throws IOException {
        out.writeByte(kind.ordinal()); out.writeByte(in.size()); for (int i : in) out.writeInt(i); out.writeShort(cooked); out.writeByte(waited); out.writeBoolean(golden); out.writeBoolean(done);
    }
    public static Cookware read(DataInput from) throws IOException {
        int k = from.readUnsignedByte(), n = from.readUnsignedByte(); if (k >= Kind.values().length || n > MOST) throw new IOException("Not a pan or pot: " + k + " with " + n);
        Cookware c = new Cookware(Kind.values()[k]); for (; n > 0; n--) c.in.add(from.readInt());
        c.cooked = from.readUnsignedShort(); c.waited = from.readUnsignedByte(); c.golden = from.readBoolean(); c.done = from.readBoolean(); return c;
    }
    private void reset() { cooked = waited = 0; golden = done = false; }
}
