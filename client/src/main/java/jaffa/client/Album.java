package jaffa.client;

import jaffa.core.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** The travel book as it lies open: a frame for each kind of place, with a stamp once the player has been there. */
final class Album {
    static final int SIZE = 16;
    private static final int PAPER = 0xFFE6D9B8, LINE = 0xFFB9A67C, INK = 0xFF3A4A6B, RED = 0xFFA8402E, TEXT = 0xFF4A3B28, FAINT = 0xFF9A8A66;
    /** Drawn with two inks, # and +. */
    static final Map<Landmark.Kind, List<String>> STAMPS = read();
    private Album() {}

    private static Map<Landmark.Kind, List<String>> read() {
        try (var in = new BufferedReader(new InputStreamReader(Objects.requireNonNull(Album.class.getResourceAsStream("/stamps.txt")), StandardCharsets.UTF_8))) {
            Map<Landmark.Kind, List<String>> out = new EnumMap<>(Landmark.Kind.class);
            for (String name; (name = in.readLine()) != null; ) { List<String> rows = new ArrayList<>(); for (int i = 0; i < SIZE; i++) rows.add(in.readLine()); out.put(Landmark.Kind.valueOf(name), rows); }
            return out;
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    static void draw(Ui ui, Map<Landmark.Kind, TravelBook.Page> pages) {
        Landmark.Kind[] all = Landmark.Kind.values(); int columns = 5, rows = (all.length + columns - 1) / columns; float cw = 66, ch = 62, w = columns * cw + 12, h = rows * ch + 30, x = (ui.width() - w) / 2, y = Math.max(4, (ui.height() - h) / 2);
        ui.fill(x - 3, y - 3, w + 6, h + 6, 0xFF5A3B22); ui.fill(x, y, w, h, PAPER); long been = pages.values().stream().filter(TravelBook.Page::stamped).count();
        ui.ink("TRAVEL BOOK", x + 8, y + 7, TEXT); String s = been + " OF " + all.length; ui.ink(s, x + w - 8 - Ui.width(s), y + 7, TEXT);
        // In the order they were met; what is missing is only an empty frame, so that nothing is given away.
        List<Landmark.Kind> kinds = new ArrayList<>(pages.keySet());
        for (int i = 0; i < all.length; i++) {
            float fx = x + 6 + i % columns * cw, fy = y + 20 + i / columns * ch, sx = fx + (cw - 36) / 2; Landmark.Kind k = i < kinds.size() ? kinds.get(i) : null; TravelBook.Page p = k == null ? null : pages.get(k);
            ui.fill(sx, fy, 36, 36, LINE); ui.fill(sx + 1, fy + 1, 34, 34, PAPER);
            if (p == null) continue;
            if (p.stamped()) { List<String> r = STAMPS.get(k); for (int v = 0; v < SIZE; v++) for (int u = 0, n; u < SIZE; u += n) { char c = r.get(v).charAt(u); n = 1; while (u + n < SIZE && r.get(v).charAt(u + n) == c) n++; if (c != '.') ui.fill(sx + 2 + u * 2, fy + 2 + v * 2, n * 2, 2, c == '#' ? INK : RED); } }
            String[] name = name(k); ui.ink(name[0], fx + (cw - Ui.width(name[0])) / 2, fy + 39, TEXT);
            String below = !name[1].isEmpty() ? name[1] : p.stamped() || p.from() < 0 ? "" : "SEEN"; if (!below.isEmpty()) ui.ink(below, fx + (cw - Ui.width(below)) / 2, fy + 48, name[1].isEmpty() ? FAINT : TEXT);
            if (!p.stamped() && p.from() >= 0) { String[] way = Skyline.WAYS[p.from()].toUpperCase(Locale.ROOT).split("-"); ui.ink("FROM", fx + (cw - Ui.width("FROM")) / 2, fy + 9, FAINT); for (int n = 0; n < way.length; n++) ui.ink(way[n], fx + (cw - Ui.width(way[n])) / 2, fy + 18 + n * 8, FAINT); }
        }
        ui.layer();
    }
    /** On two lines, as the frames are narrow. */
    static String[] name(Landmark.Kind k) {
        String s = Ui.nice(k.name()).toUpperCase(Locale.ROOT); if (Ui.width(s) <= 62) return new String[]{s, ""};
        int cut = s.lastIndexOf(' ', 10); return new String[]{s.substring(0, cut), s.substring(cut + 1)};
    }
}
