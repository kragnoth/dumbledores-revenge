package jaffa.core.loot;

import jaffa.core.loot.Gear.*;
import java.util.*;

/** What a player reads about a piece. Plain letters only; the first line is the name. */
public final class GearText {
    private static final int WHITE = 0xFFFFFFFF, GREY = 0xFF9A9A9A, BLUE = 0xFF9CC4FF, RED = 0xFFFF7070, GREEN = 0xFF5CE07A;
    /** The order is saved: only ever append. */
    private static final String[] FIRST = { "Ember", "Hollow", "Rust", "Lantern", "Salt", "Thunder", "Moss", "Copper", "Winter", "Gravel", "Raven", "Tallow", "Marrow", "River", "Cinder", "Bramble", "Iron", "Dusk", "Clay", "Storm" },
        SECOND = { "Vow", "Song", "Tooth", "Promise", "Hand", "Debt", "Whisper", "Crown", "Answer", "Oath", "Shift", "Bell", "Thorn", "Ledger", "Spark", "Grudge", "Mercy", "Wake", "Anvil", "Errand" };
    /** @param colour 0xAARRGGBB */
    public record Line(String text, int colour) {}
    private GearText() {}

    static int title(Random r) { return r.nextInt(FIRST.length) << 16 | r.nextInt(SECOND.length); }
    private static String words(int title) { int a = title >>> 16, b = title & 0xFFFF; return title < 0 || a >= FIRST.length || b >= SECOND.length ? null : FIRST[a] + " " + SECOND[b]; }

    public static String name(Piece p) {
        String base = p.base().title();
        if (p.has(Gear.UNAPPRAISED)) return "Unappraised " + base;
        if (p.unique() != null) return p.unique().title;
        if (p.set() != null) return p.set().title + " " + base;
        if (words(p.title()) != null) return words(p.title()) + ", " + base;
        String before = "", after = ""; // the altar can add to a name, but the first of each kind is enough
        for (Roll r : p.affixes()) if (r.affix().kind == Affix.Kind.SUFFIX) { if (after.isEmpty()) after = " " + r.affix().title; } else if (before.isEmpty()) before = r.affix().title + " ";
        return before + base + after;
    }
    /** @param together how many pieces of its set are in use, this one included; 0 if unknown */
    public static List<Line> lines(Piece p, int together) {
        List<Line> out = new ArrayList<>(); Base b = p.base(); int colour = p.grade().colour;
        out.add(new Line(name(p), colour)); out.add(new Line(p.grade().title() + " " + b.title() + ", workmanship " + p.workmanship(), colour));
        // its own numbers, without what else is worn
        if (b.slot.held()) {
            Sums s = new Sums(p.withWear(0), List.of()); out.add(new Line(number(b.damage * s.damage()) + " damage, " + number(b.swings * s.swing()) + " swings a second", WHITE));
            if (b.slot == Slot.DIGGER) out.add(new Line("Digs " + number(b.digging * new Sums(p.broken() ? p.withWear(0) : p, List.of()).digging(64)) + " times as fast as a hand" + (p.broken() ? ", once mended" : ""), p.broken() ? GREY : WHITE));
        } else out.add(new Line(number(new Sums(null, List.of(p.withWear(0))).armour()) + " armour", WHITE));
        if (p.has(Gear.UNAPPRAISED)) out.add(new Line("Bring it to a marking bench", GREY));
        else {
            for (int i = 0; i < p.affixes().size(); i++) {
                Affix a = p.affixes().get(i).affix(); out.add(new Line(a.title + ": " + a.stat.line(p.value(i)), a.kind == Affix.Kind.FLAW ? RED : BLUE));
                if (a.price != null) out.add(new Line(a.title + ": " + a.price.line(a.priceValue), RED));
            }
            if (p.unique() != null) { out.add(new Line(p.unique().effect, colour)); out.add(new Line(p.unique().lore, GREY)); }
            if (p.set() != null) {
                GearSet s = p.set(); out.add(new Line("2 pieces: " + s.second.line(s.secondValue), together >= 2 ? GREEN : GREY));
                out.add(new Line("3 pieces: " + s.third.line(s.thirdValue), together >= 3 ? GREEN : GREY)); out.add(new Line("4 pieces: " + s.ability, together >= 4 ? GREEN : GREY));
            }
        }
        int all = p.durability(); out.add(new Line(p.broken() ? "Broken: mend it at a bench" : "Durability " + (all - p.wear()) + " of " + all, p.broken() ? RED : GREY));
        if (p.has(Gear.TEMPERED)) out.add(new Line("Touched by the altar", GREY));
        return out;
    }
    /** What counts in the game as it is: how fast it digs and what else it helps with. Nothing wears out or fights yet. */
    public static List<Line> digger(Piece p) {
        List<Line> out = new ArrayList<>(); for (Line l : lines(p, 0)) if (!l.text.contains(" damage, ") && !l.text.startsWith("Durability ")) out.add(l); return out;
    }
    private static String number(double v) { return String.format(Locale.ROOT, "%.1f", v); }
}
