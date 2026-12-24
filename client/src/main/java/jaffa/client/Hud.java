package jaffa.client;

import jaffa.core.*;
import java.util.*;

/**
 * What lies on the view while playing. Quiet when all is well: only the bar, the aim and the map are always there, the rest comes when it has something to say and goes again.
 * Knows nothing of the window, so that tests can lay it out in any size.
 */
final class Hud {
    /** @param counts how many of each are left, or null when building for free  @param unusual what is switched on and changes how placing works; empty most of the time */
    record State(int[] bar, int[] shapes, int[] counts, int row, int slot, Mode mode, List<String> unusual) {}
    /** Interface pixels it needs across. */
    static final int LEAST = 250;
    private static final int STEP = 20, BAR = Screen.COLUMNS * STEP + 6;
    /** Seconds: a name stays, a plain block stays named, a find stays, finds of one kind add up, a new recipe stays. */
    private static final double NAME = 2, PLAIN = 2.5, FIND = 2.5, RECIPE = 4;
    private static final int FINDS = 3;
    private static final class Find { int item, count; double at; }
    private final List<Find> finds = new ArrayList<>(); private String name = "", under = "", hint, looked = ""; private double nameAt = -9, lookedAt, recipeAt = -9, last; private int recipe; private float marker = -1;

    /** Where the player aims, from -1 to 1 across the view and upwards; null if that cannot be seen. */
    float[] aim = {0, 0};

    /** Something came into the bag. */
    void found(int item, int count, double now) {
        for (Find f : finds) if (f.item == item && now - f.at < FIND) { f.count += count; f.at = now; return; }
        Find f = new Find(); f.item = item; f.count = count; f.at = now; finds.add(f); if (finds.size() > FINDS) finds.removeFirst();
    }
    /** What is held now. @param with a hint below the name, or null */
    void holds(String s, String with, double now) { name = s; under = with == null ? "" : with; nameAt = now; }
    /** One line of help above the bar until told otherwise; null takes it away. See {@link Theme#hint}. */
    void hint(String s) { hint = s; }
    void canMake(int item, double now) { recipe = item; recipeAt = now; }

    void draw(Ui ui, State s, double now) {
        float w = ui.width(), h = ui.height(); double dt = Math.max(0, Math.min(.1, now - last)); last = now;
        if (s.mode.touches() && aim != null) Theme.pentagon(ui, w / 2 * (1 + aim[0]), h / 2 * (1 - aim[1]), 4.3f, 1.1f, 0xF0FFFFFF);
        if (s.bar.length > 0) bar(ui, s, dt); modes(ui, s);
        if (now - nameAt < NAME && !name.isEmpty()) { ui.middle(Font.cut(name, w - 8), 0, w, h - (under.isEmpty() ? 38 : 50), Theme.WHITE); if (!under.isEmpty()) Theme.hint(ui, under, (float) Math.floor((w - Theme.hintWidth(under)) / 2), h - 39, Theme.TEXT); }
        if (hint != null) { float hw = Theme.hintWidth(hint) + 12, x = (float) Math.floor((w - hw) / 2); Theme.plate(ui, x, h - 68, hw, 15, Theme.SOFT); Theme.hint(ui, hint, x + 6, h - 66, Theme.TEXT); }
        finds.removeIf(f -> now - f.at > FIND); boolean narrow = w < 380;
        for (int i = 0; i < finds.size(); i++) { Find f = finds.get(i); String t = "+" + f.count + " " + Ui.title(Items.name(f.item)); float fw = Ui.width(t) + 25, y = narrow ? Minimap.SIZE + 40 + i * 17 : h - 48 - (finds.size() - i) * 17; Theme.plate(ui, w - fw - 4, y, fw, 16, Theme.SOFT); ui.icon(f.item, w - fw + 6, y + 8, 12, 1); ui.text(t, w - fw + 16, y + 4, Theme.TEXT); }
        if (now - recipeAt < RECIPE && recipe != 0) {
            String t = "You can make this now", n = Ui.title(Items.name(recipe)); float tw = Math.max(Ui.width(t), Ui.width(n) + 12) + 34, y = 66; Theme.plate(ui, 4, y, tw, 30, Theme.GOLD);
            Theme.slot(ui, 10, y + 6, Theme.SLOT, true, true, false, Theme.SOFT); ui.icon(recipe, 18.5f, y + 14.5f, 14, 1); ui.text(t, 32, y + 5, Theme.GOLD); Theme.key(ui, "E", 32, y + 15); ui.text(n, 44, y + 17, Theme.TEXT);
        }
        ui.layer();
    }

    private void bar(Ui ui, State s, double dt) {
        float x = (float) Math.floor((ui.width() - BAR) / 2), y = ui.height() - 26; Theme.plate(ui, x, y, BAR, 23, Theme.SOFT);
        for (int i = 0; i < s.bar.length; i++) {
            float sx = x + 4 + i * STEP; int item = s.bar[i]; boolean there = s.counts == null || s.counts[i] > 0;
            ui.fill(sx, y + 3, 18, 17, item == 0 ? 0xFF28241F : there ? Theme.PAD : Theme.PAD_NONE); ui.fill(sx, y + 3, 18, 1, item != 0 && there ? Theme.PAD_EDGE : Theme.INK); if (item != 0) ui.icon(item, s.shapes[i], sx + 9, y + 11.5f, 16, there ? 1 : .4f);
        }
        for (int i = 0; i < Screen.ROWS; i++) { ui.fill(x - 6, y + 2 + i * 5, 4, 4, Theme.INK); ui.fill(x - 5, y + 3 + i * 5, 2, 2, i == s.row ? Theme.GOLD : 0xFF786E60); }
        ui.layer(); marker = marker < 0 ? s.slot : marker + (float) ((s.slot - marker) * Math.min(1, dt / .04)); if (Math.abs(marker - s.slot) < .02f) marker = s.slot;
        Theme.pentagon(ui, x + 13 + marker * STEP, y + 12, 13.4f, 2, Theme.RED); ui.layer();
        if (s.counts != null) for (int i = 0; i < s.bar.length; i++) if (s.bar[i] != 0 && s.counts[i] != 1) ui.count(s.counts[i], x + 22 + i * STEP, y + 15, s.counts[i] == 0 ? Theme.BAD : Theme.WHITE);
    }
    /** Survival with plain placing is the usual thing and needs no sign. */
    private void modes(Ui ui, State s) {
        float w = ui.width(), h = ui.height(), left = (w - BAR) / 2 - 10, right = (w + BAR) / 2 + 4; String m = Ui.title(s.mode.name()), t = String.join("  ", s.unusual);
        if (s.mode != Mode.SURVIVAL) { if (s.bar.length == 0) ui.middle(m, 0, w, h - 16, Theme.GOLD); else if (Ui.width(m) + 4 <= left) ui.right(m, left, h - 18, Theme.GOLD); else ui.text(m, 4, h - 37, Theme.GOLD); }
        if (!t.isEmpty() && s.bar.length > 0) { float tw = Ui.width(t) + 11; boolean beside = right + tw + 2 <= w; float x = beside ? right : 4, y = beside ? h - 22 : h - 86; Theme.plate(ui, x, y, tw, 15, Theme.SOFT); ui.text(t, x + 6, y + 4, Theme.TEXT); }
    }

    /** What the player looks at. A plain block is only named for a moment; what turns, grows, opens or lives stays. @param busy laying blocks, when names only get in the way  @param right where the map begins */
    void looks(Ui ui, Hover.Info i, double now, boolean busy, float right) {
        String is = i == null ? "" : i.lines().getFirst(); if (!is.equals(looked)) { looked = is; lookedAt = now; } if (i == null || i.item() != 0 && i.lines().size() == 1 && (busy || now - lookedAt > PLAIN)) return; Hover.draw(ui, i, right);
    }
}
