package jaffa.client;

import jaffa.core.*;
import jaffa.core.loot.*;
import jaffa.core.loot.Gear.*;
import java.util.*;

/** What is said about a thing the mouse rests on: name first, then only facts that are true in the game, then what the buttons do. */
final class Tips {
    private Tips() {}

    /** What is worth knowing about this thing, a line each. */
    static List<String> facts(int item) {
        List<String> out = new ArrayList<>(); Items.Tool t = Items.tool(item); Block b = Items.block(item);
        if (t != Items.Tool.NONE) { out.add(switch (t) { case PICKAXE -> "Digs rock and metal"; case AXE -> "Fells trees, cuts wood"; case SHOVEL -> "Digs earth, sand and snow"; case HOE -> "Tills the ground"; case SWORD -> "Cuts leaves and jelly"; case HAMMER -> "Sets spring pads"; case NONE -> ""; }); out.add("Strength " + Items.tier(item) + " of 4"); }
        int fuel = Items.fuel(item), n = fuel / Items.SMELT_TICKS; if (fuel > 0) out.add(n == 0 ? "Fuel: " + (Items.SMELT_TICKS + fuel - 1) / fuel + " melt one thing" : "Fuel: melts " + n + (n == 1 ? " thing" : " things"));
        if (b != Block.AIR && b.light > 0) out.add("Gives light, " + b.light + " of 15");
        if (b != Block.AIR && !b.liquid()) { Items.Tool best = Digging.matter(b).tool; if (best != Items.Tool.NONE) out.add("Best dug with " + (best == Items.Tool.AXE ? "an " : "a ") + Ui.nice(best.name())); }
        return out;
    }
    /** @param have how many are in the bag  @param hint for {@link Theme#hint}, or null */
    static void thing(Ui ui, int item, int have, String hint, float mx, float my) {
        List<String> facts = facts(item); String name = Ui.title(Items.name(item)), sub = have == 0 ? "None in your bag" : have + " in your bag"; float w = Math.max(Ui.width(name), Ui.width(sub)) + 30; for (String f : facts) w = Math.max(w, Ui.width(f) + 12); if (hint != null) w = Math.max(w, Theme.hintWidth(hint) + 12);
        w = Math.min(w, ui.width() - 4); float h = 27 + facts.size() * Ui.LINE + (hint == null ? 0 : 14), x = beside(ui, mx, w), y = Math.max(2, Math.min(my + 6, ui.height() - h - 2));
        Theme.tip(ui, x, y, w, h, Theme.LIGHT); ui.icon(item, x + 13, y + 13, 16, 1); ui.text(Font.cut(name, w - 28), x + 24, y + 5, Theme.TEXT); ui.text(sub, x + 24, y + 15, Theme.QUIET);
        for (int i = 0; i < facts.size(); i++) ui.text(facts.get(i), x + 6, y + 26 + i * Ui.LINE, Theme.EXTRA); if (hint != null) Theme.hint(ui, hint, x + 6, y + h - 14, Theme.TEXT);
    }
    /** Right of the mouse, or left of it where there is no room. */
    private static float beside(Ui ui, float mx, float w) { float x = mx + 12; if (x + w > ui.width() - 2) x = mx - w - 6; return Math.max(2, Math.min(x, ui.width() - w - 2)); }
    static void words(Ui ui, String s, float mx, float my) { float w = Ui.width(s) + 12, x = beside(ui, mx, w), y = Math.min(my + 8, ui.height() - 17); Theme.tip(ui, x, y, w, 15, Theme.SOFT); ui.text(s, x + 6, y + 4, Theme.TEXT); }

    /** @param before the same of what is in use, or NaN */
    private record Number(String what, double now, double before, boolean whole) {}
    private static List<Number> numbers(Piece p, Piece than) {
        List<Number> out = new ArrayList<>(); Piece n = p.withWear(0), o = than != null && than.base().slot == p.base().slot ? than.withWear(0) : null;
        if (p.base().slot.held()) {
            Sums a = new Sums(n, List.of()), b = o == null ? null : new Sums(o, List.of());
            out.add(new Number("Damage", n.base().damage * a.damage(), b == null ? Double.NaN : o.base().damage * b.damage(), false)); out.add(new Number("Swings a second", n.base().swings * a.swing(), b == null ? Double.NaN : o.base().swings * b.swing(), false));
            if (p.base().slot == Slot.DIGGER) out.add(new Number("Digging, times a hand", n.base().digging * a.digging(64), b == null ? Double.NaN : o.base().digging * b.digging(64), false));
        } else out.add(new Number("Armour", new Sums(null, List.of(n)).armour(), o == null ? Double.NaN : new Sums(null, List.of(o)).armour(), false));
        out.add(new Number("Durability", p.durability(), o == null ? Double.NaN : o.durability(), true)); return out;
    }
    private static String say(double v, boolean whole) { return whole ? "" + Math.round(v) : String.format(Locale.ROOT, "%.1f", v); }
    /**
     * A found piece: grade in frame, word and pentagons, its numbers against those of what is used now, then what is special about it. Its story, if it has one, comes last.
     * @param item its picture  @param than what is in use in its place, or null  @param together see {@link GearText#lines}
     */
    static void gear(Ui ui, int item, Piece p, Piece than, int together, float mx, float my) { gear(ui, item, p, than, together, List.of(), mx, my); }
    static void gear(Ui ui, int item, Piece p, Piece than, int together, List<String> story, float mx, float my) {
        List<GearText.Line> all = GearText.lines(p, together); List<Number> n = numbers(p, than); int colour = p.grade().colour, stars = 1 + Math.min(4, p.grade().ordinal());
        // Its numbers and durability stand in the rows above, except that a broken piece says so.
        List<GearText.Line> said = all.subList(p.base().slot == Slot.DIGGER ? 4 : 3, all.size()).stream().filter(l -> !l.text().startsWith("Durability ")).collect(java.util.stream.Collectors.toCollection(ArrayList::new)); for (String s : story) said.add(new GearText.Line(s, Theme.QUIET)); String name = all.getFirst().text(), kind = all.get(1).text();
        float w = Math.min(Math.max(200, Math.max(Ui.width(name) + 80, Ui.width(kind) + 40)), ui.width() - 4); List<GearText.Line> lines = new ArrayList<>(); List<Boolean> starts = new ArrayList<>();
        for (GearText.Line l : said) { boolean first = true; for (String s : Ui.wrap(l.text(), w - 24)) { lines.add(new GearText.Line(s, l.colour())); starts.add(first); first = false; } }
        float h = 38 + n.size() * Ui.LINE + (lines.isEmpty() ? 0 : 5 + lines.size() * Ui.LINE), x = beside(ui, mx, w), y = Math.max(2, Math.min(my - 10, ui.height() - h - 2)), at = y + 34;
        Theme.tip(ui, x, y, w, h, colour); ui.icon(item, x + 16, y + 16, 21, 1); ui.text(Font.cut(name, w - 76), x + 30, y + 7, colour); ui.text(Font.cut(kind, w - 36), x + 30, y + 17, Theme.QUIET); for (int i = 0; i < 5; i++) ui.text("" + Font.PENTAGON, x + w - 42 + i * 7, y + 7, i < stars ? colour : Theme.SOFT); Theme.rule(ui, x + 6, y + 30, w - 12);
        for (Number k : n) {
            ui.text(k.what, x + 8, at, Theme.TEXT); String v = say(k.now, k.whole); if (k.whole && p.wear() > 0) v = Math.max(0, p.durability() - p.wear()) + " of " + v; ui.right(v, x + w - 44, at, p.broken() ? Theme.BAD : Theme.TEXT);
            double d = k.now - k.before; if (Math.abs(d) >= (k.whole ? .5 : .05)) ui.text((d > 0 ? Font.UP : Font.DOWN) + " " + say(Math.abs(d), k.whole), x + w - 38, at, d > 0 ? Theme.GOOD : Theme.BAD); at += Ui.LINE;
        }
        if (lines.isEmpty()) return; Theme.rule(ui, x + 6, at, w - 12); at += 5;
        for (int i = 0; i < lines.size(); i++) { if (starts.get(i)) ui.text("" + Font.PENTAGON, x + 8, at, lines.get(i).colour()); ui.text(lines.get(i).text(), x + 16, at, lines.get(i).colour()); at += Ui.LINE; }
    }
}
