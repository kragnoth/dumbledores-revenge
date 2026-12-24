package jaffa.client;

import jaffa.core.*;
import java.util.*;
import java.util.stream.Stream;

/** Lines of text at the lower left, and the line being typed. */
final class Console {
    private static final int WIDE = 236;
    private record Line(String text, double at) {}
    private final List<Line> lines = new ArrayList<>(); private final List<String> sent = new ArrayList<>();
    private final List<String> commands; private int back; private double now; String input;

    Console(List<String> commands) { this.commands = commands; }
    /** Long text is broken between words, or inside one that does not fit a line. */
    void add(String text) {
        while (Ui.width(text) > WIDE) {
            int fit = Font.cut(text, WIDE).length(), cut = text.lastIndexOf(' ', fit); boolean space = cut > 0; if (!space) cut = fit;
            lines.add(new Line(text.substring(0, cut), now)); text = text.substring(space ? cut + 1 : cut);
        }
        lines.add(new Line(text, now)); while (lines.size() > 100) lines.removeFirst();
    }
    void clear() { lines.clear(); }
    boolean open() { return input != null; }
    void open(String start) { input = start; back = sent.size(); }
    void type(char c) { if (open() && c >= ' ' && input.length() < 120) input += c; }
    void erase() { if (!input.isEmpty()) input = input.substring(0, input.length() - 1); }
    void recall(int by) { if (sent.isEmpty()) return; back = Math.max(0, Math.min(sent.size(), back + by)); input = back == sent.size() ? "" : sent.get(back); }
    /** Closes and returns what was typed; empty if nothing. */
    String enter() { String s = input.trim(); input = null; if (!s.isEmpty()) sent.add(s); return s; }

    /** Tab: finishes a command, item or place, as far as all matches agree. */
    void complete() {
        int cut = input.lastIndexOf(' ') + 1; String word = input.substring(cut).toLowerCase(Locale.ROOT); String first = input.split(" ")[0];
        Stream<String> all = cut == 0 ? commands.stream().map(c -> c.split(" ")[0]) : first.equals("/give") || first.equals("/recipe") ? Items.all().stream().map(Items::name)
            : first.equals("/visit") ? Stream.concat(Stream.concat(Arrays.stream(Landmark.Kind.values()), Arrays.stream(Biome.values())).map(e -> e.name().toLowerCase(Locale.ROOT)), jaffa.core.ruins.RuinSet.standard().all().stream().map(r -> r.name())) : Stream.empty();
        List<String> fit = all.filter(s -> s.startsWith(word)).toList(); if (fit.isEmpty()) return;
        String same = fit.getFirst(); for (String s : fit) while (!s.startsWith(same)) same = same.substring(0, same.length() - 1);
        input = input.substring(0, cut) + same + (fit.size() == 1 ? " " : "");
        if (fit.size() > 1 && same.equals(word)) add(String.join(" ", fit.subList(0, Math.min(8, fit.size()))) + (fit.size() > 8 ? " ..." : ""));
    }

    void draw(Ui ui, double time) {
        now = time; float y = ui.height() - 50; int shown = 0;
        if (open()) { String s = input + ((int) (time * 2.5) % 2 == 0 ? "_" : ""); Theme.well(ui, 3, y - 3, ui.width() - 6, Theme.BUTTON, Theme.GOLD); while (Ui.width(s) > ui.width() - 16) s = s.substring(1); ui.text(s, 7, y, Theme.TEXT); y -= 4; }
        for (int i = lines.size() - 1; i >= 0 && shown < (open() ? 14 : 5); i--) {
            Line l = lines.get(i); if (!open() && time - l.at > 8) break;
            y -= Ui.LINE; shown++; Theme.strip(ui, 5, y - 1, Ui.width(l.text) + 6, Ui.LINE); ui.fill(3, y - 1, 2, Ui.LINE, Theme.GOLD); ui.text(l.text, 8, y, Theme.TEXT);
        }
        ui.layer();
    }
}
