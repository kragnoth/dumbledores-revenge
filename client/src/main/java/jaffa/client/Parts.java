package jaffa.client;

import jaffa.client.Theme.State;
import java.util.*;
import java.util.function.*;

/**
 * Buttons, fields and lists for any screen, drawn and remembered in one go: call {@link #begin}, draw everything, and give the mouse and keys to it afterwards.
 * Without a mouse there are two ways: {@link #move} takes the pointer itself to the next thing on one side, {@link #step} marks one thing after the other in the order they were drawn, and {@link #enter} presses it.
 */
final class Parts {
    /** Something that reacts. What it stands for is up to the screen. */
    record Spot(float x, float y, float w, float h, Runnable click, Object what) { boolean has(float mx, float my) { return mx >= x && mx < x + w && my >= y && my < y + h; } }
    private Ui ui; private List<Spot> spots = new ArrayList<>(); private float mx = -1, my = -1; private int marked = -1;

    void begin(Ui ui) { this.ui = ui; spots = new ArrayList<>(); }
    void mouse(float x, float y) { mx = x; my = y; }
    float x() { return mx; }
    float y() { return my; }
    boolean over(float x, float y, float w, float h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    Spot under() { for (int i = spots.size() - 1; i >= 0; i--) if (spots.get(i).has(mx, my)) return spots.get(i); return null; }
    List<Spot> spots() { return Collections.unmodifiableList(spots); }
    /** Presses what is under the mouse; false if nothing there wants it. */
    boolean press() { Spot s = under(); if (s == null || s.click == null) return false; s.click.run(); return true; }
    void spot(float x, float y, float w, float h, Runnable click, Object what) { spots.add(new Spot(x, y, w, h, click, what)); }

    /** Moves the pointer to the nearest thing on that side; what lies straight ahead comes before what is closer but aside, and what lies mostly aside is not on that side. False if there is none. */
    boolean move(int dx, int dy) {
        Spot at = under(), best = null; float cx = at == null ? mx : at.x + at.w / 2, cy = at == null ? my : at.y + at.h / 2, least = Float.MAX_VALUE;
        for (Spot s : spots) {
            if (s == at || s.click == null && s.what == null) continue;
            float x = s.x + s.w / 2 - cx, y = s.y + s.h / 2 - cy, ahead = x * dx + y * dy, aside = Math.abs(dx != 0 ? y : x) - (dx != 0 ? s.h : s.w) / 2; if (ahead < 2 || aside > 2 * ahead) continue;
            float d = ahead + 3 * Math.max(0, aside); if (d < least) { least = d; best = s; }
        }
        if (best == null) return false; mouse(best.x + best.w / 2, best.y + best.h / 2); return true;
    }

    /** Marks the next thing that can be pressed, or the one before. */
    void step(int by) { for (int i = 0, n = spots.size(); i < n; i++) { marked = marked < 0 ? by > 0 ? 0 : n - 1 : Math.floorMod(marked + by, n); if (spots.get(marked).click != null) return; } marked = -1; }
    /** Presses what is marked; false if nothing is. */
    boolean enter() { if (marked < 0 || marked >= spots.size() || spots.get(marked).click == null) return false; spots.get(marked).click.run(); return true; }
    /** What {@link #step} marked, or null. */
    Spot marked() { return marked < 0 || marked >= spots.size() ? null : spots.get(marked); }
    void unmark() { marked = -1; }
    /** Call last: a golden line round what is marked. */
    void mark() { if (marked >= spots.size()) marked = -1; if (marked >= 0) { Spot s = spots.get(marked); ui.layer(); Theme.outline(ui, s.x, s.y, s.w, s.h, Theme.GOLD); } }

    /** Looks switched off, but a press says why. */
    void refused(String label, float x, float y, float w, float h, Runnable why) { Theme.button(ui, label, x, y, w, h, State.OFF); spots.add(new Spot(x, y, w, h, why, null)); }
    void button(String label, float x, float y, float w, float h, State s, Runnable click) {
        Theme.button(ui, label, x, y, w, h, (s == State.PLAIN || s == State.GRAVE) && over(x, y, w, h) ? State.OVER : s); spots.add(new Spot(x, y, w, h, s == State.OFF ? null : click, null));
    }
    void button(String label, float x, float y, float w, Runnable click) { button(label, x, y, w, Theme.BUTTON, State.PLAIN, click); }
    /** Side by side, one of them on. */
    void tabs(String[] labels, int on, float x, float y, float w, IntConsumer choose) {
        float each = (float) Math.floor((w - 2 * (labels.length - 1)) / labels.length); for (int i = 0; i < labels.length; i++) { int k = i; button(labels[i], x + i * (each + 2), y, i == labels.length - 1 ? w - i * (each + 2) : each, Theme.BUTTON, i == on ? State.ON : State.PLAIN, () -> choose.accept(k)); }
    }
    /** Back, where we are, on. 60 wide or more. */
    void pager(float x, float y, float w, int page, int pages, IntConsumer turn) {
        State s = pages > 1 ? State.PLAIN : State.OFF; button("<", x, y, 14, Theme.BUTTON, s, () -> turn.accept(-1)); ui.middle(page + 1 + "/" + pages, x + 14, w - 28, y + 3, Theme.QUIET); button(">", x + w - 14, y, 14, Theme.BUTTON, s, () -> turn.accept(1));
    }
    /** A line to type into. @param empty what it says while there is nothing in it */
    void field(String text, String empty, boolean typing, float x, float y, float w, Runnable click) {
        Theme.well(ui, x, y, w, Theme.BUTTON, typing ? Theme.GOLD : Theme.INK); String s = text + (typing && System.currentTimeMillis() / 400 % 2 == 0 ? "_" : ""); while (Ui.width(s) > w - 8) s = s.substring(1);
        ui.text(text.isEmpty() && !typing ? empty : s, x + 4, y + 3, text.isEmpty() && !typing ? Theme.QUIET : Theme.TEXT); spots.add(new Spot(x, y, w, Theme.BUTTON, click, null));
    }
    /** Rows of words, one of them chosen. @param right a second word at the end of each row, or null */
    void list(List<String> rows, List<String> right, int chosen, float x, float y, float w, float high, IntConsumer choose) {
        for (int i = 0; i < rows.size(); i++) {
            int k = i; float at = y + i * high; boolean on = i == chosen; Theme.button(ui, "", x, at, w, high - 1, on ? State.ON : over(x, at, w, high - 1) ? State.OVER : State.PLAIN); float ty = at + (float) Math.floor((high - 8) / 2), room = w - 10;
            if (right != null) { ui.right(right.get(i), x + w - 5, ty, on ? Theme.WHITE : Theme.QUIET); room -= Ui.width(right.get(i)) + 6; } ui.text(Font.cut(rows.get(i), room), x + 5, ty, on ? Theme.WHITE : Theme.TEXT); spots.add(new Spot(x, at, w, high - 1, () -> choose.accept(k), null));
        }
    }
}
