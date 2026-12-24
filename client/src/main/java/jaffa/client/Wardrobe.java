package jaffa.client;

import jaffa.core.Avatar;
import jaffa.core.Avatar.Part;
import java.util.*;
import java.util.function.*;

/** The page on which players choose their look. Knows nothing about the window or files, so tests can click through it. */
final class Wardrobe {
    /** What belongs together; each page has one shape and the colours that go with it. */
    private enum Tab {
        SKIN(page(Part.SKIN)), HAIR(page(Part.HAIR, Part.HAIR_COLOUR)), FACE(page(Part.EYES, Part.EYE_COLOUR), page(Part.MOUTH), page(Part.EXTRA)), TOP(page(Part.TOP, Part.TOP_COLOUR, Part.TOP_TRIM)),
        LEGS(page(Part.LEGS, Part.LEGS_COLOUR), page(Part.BOOTS, Part.BOOTS_COLOUR)), HANDS(page(Part.GLOVES, Part.GLOVES_COLOUR)), HEAD(page(Part.HAT, Part.HAT_COLOUR), page(Part.GOGGLES)), BACK(page(Part.BACK, Part.BACK_COLOUR));
        final Part[][] pages; Tab(Part[]... pages) { this.pages = pages; }
        Part[] parts() { return Arrays.stream(pages).flatMap(Arrays::stream).toArray(Part[]::new); }
    }
    private static Part[] page(Part... parts) { return parts; }
    /** @param shown the look to try on while the mouse is here, or null @param click says whether it did anything */
    private record Spot(float x, float y, float w, float h, Avatar shown, BooleanSupplier click) { boolean has(float px, float py) { return px >= x && px < x + w && py >= y && py < y + h; } }
    /** How a tile shows its part, as in {@link Ui#avatar}. */
    private record View(float size, float middle, double turn) {}
    private static final int INK = 0xFFE9E2D2, DIM = 0xFF9A8F7E, GOLD = 0xFFF0C050, OPEN = 0xFF8A5A24, PLAIN = 0xFF3A322B, OVER = 0xFF57493A, DARK = 0xFF1B1816, EDGE = 0xFF6B5A45, GROUND = 0xFF625B50, LIT = 0xFF8A7F6C, TALL = 14, STEPS = 32;
    private static final float WIDE = 380, HIGH = 210;
    private static final Spot PREVIEW = new Spot(8, 18, 112, 146, null, () -> false);
    private static final Figure.Pose STILL = Figure.pose(Figure.Act.STAND, 0, Double.NaN, 0, 0);

    private final Random random; private final Consumer<Avatar> done; private final Runnable cancelled, sound;
    private Avatar now; private final Deque<Avatar> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    private Tab tab = Tab.SKIN; private int page; private boolean trim; private Figure.Act act = Figure.Act.STAND;
    private double turn = 25; private boolean dragging, keyed;
    private Ui ui; private float left, top; private List<Spot> spots = new ArrayList<>(); private float mx = -1, my = -1; private int marked = -1;

    Wardrobe(Avatar start, Random random, Consumer<Avatar> done, Runnable cancelled, Runnable sound) { now = start; this.random = random; this.done = done; this.cancelled = cancelled; this.sound = sound; }

    /** The look as chosen so far, without what is only tried on. */
    Avatar avatar() { return now; }

    // ---- input ----

    void mouse(float x, float y) { if (dragging) turn += (x - mx) * 1.5; if (x != mx || y != my) keyed = false; mx = x; my = y; }
    void click() {
        marked = -1; keyed = false; dragging = PREVIEW.has(mx - left, my - top); if (dragging) return;
        Spot s = under(); if (s != null) press(s);
    }
    void release() { dragging = false; }
    void scroll(double by) { if (by != 0) leaf(by < 0 ? 1 : -1); }
    void key(Menu.Key k) {
        switch (k) {
            case NEXT, BEFORE -> { if (!spots.isEmpty()) { marked = marked < 0 ? k == Menu.Key.NEXT ? 0 : spots.size() - 1 : Math.floorMod(marked + (k == Menu.Key.NEXT ? 1 : -1), spots.size()); keyed = true; } }
            case ENTER -> { if (marked >= 0 && marked < spots.size()) press(spots.get(marked)); }
            case BACK -> cancelled.run();
            case ERASE -> { }
        }
    }
    private void press(Spot s) { if (s.click.getAsBoolean()) sound.run(); }
    /** What the mouse is on; nothing while it turns the figure. */
    private Spot under() { if (!dragging) for (Spot s : spots) if (s.has(mx - left, my - top)) return s; return null; }
    private boolean open(Tab t) { if (t == tab) return false; tab = t; page = 0; trim = false; return true; }
    private boolean leaf(int by) { int to = page + by; if (to < 0 || to >= tab.pages.length) return false; page = to; return true; }
    private boolean wear(Avatar next) { if (next.equals(now)) return false; undo.addLast(now); if (undo.size() > STEPS) undo.removeFirst(); redo.clear(); now = next; return true; }
    /** Chance may hit on the same look again, which would seem like a dead button. */
    private boolean chance(Supplier<Avatar> from) { Avatar next = from.get(); for (int i = 0; i < 20 && next.equals(now); i++) next = from.get(); return wear(next); }
    private boolean step(Deque<Avatar> from, Deque<Avatar> to) { if (from.isEmpty()) return false; to.addLast(now); now = from.removeLast(); return true; }
    private boolean pose(int by) { Figure.Act[] all = Figure.Act.values(); act = all[Math.floorMod(act.ordinal() + by, all.length)]; return true; }

    // ---- drawing ----

    /** @param seconds a running clock, for movement */
    void draw(Ui to, double seconds) {
        ui = to; left = (ui.width() - WIDE) / 2; top = Math.min(20, (ui.height() - HIGH) / 2); spots = new ArrayList<>(); text("YOUR LOOK", 8, 6, GOLD);
        ui.panel(left + PREVIEW.x, top + PREVIEW.y, PREVIEW.w, PREVIEW.h); ui.panel(left + 188, top + 18, 184, 146);
        for (Tab t : Tab.values()) button(t.name(), 126, 18 + t.ordinal() * 17, 56, TALL, INK, t == tab, () -> open(t));
        Part[] parts = tab.pages[page]; Part shape = parts[0]; int n = tab.pages.length;
        String name = shape.colour() ? now.get(shape) + 1 + " OF " + shape.count() : shape.name(now.get(shape)).toUpperCase(Locale.ROOT), head = shape.name() + ": " + name;
        // The longest names leave no room for the part beside the arrows.
        text(n > 1 && Ui.width(head) > 117 ? name : head, 192, 23, GOLD);
        if (n > 1) { button("<", 311, 20, TALL, 12, page > 0 ? INK : DIM, false, () -> leaf(-1)); text(page + 1 + "/" + n, 331.5f, 23, INK); button(">", 355, 20, TALL, 12, page < n - 1 ? INK : DIM, false, () -> leaf(1)); }
        tiles(shape);
        if (parts.length > 1) {
            text("COLOUR", 192, 117, DIM); if (parts.length > 2) { button("MAIN", 283, 115, 42, 11, INK, !trim, () -> trim && !(trim = false)); button("TRIM", 327, 115, 42, 11, INK, trim, () -> !trim && (trim = true)); }
            Part colour = parts[trim ? 2 : 1]; for (int i = 0; i < colour.count(); i++) swatch(colour, i, 191 + i % 8 * 22, 128 + i / 8 * 16, 20, 14);
        }
        button("<", 8, 168, 20, TALL, INK, false, () -> pose(-1)); fill(30, 168, 68, TALL, 0xFF2B2622); middle(act.name(), 30, 172, 68, INK); button(">", 100, 168, 20, TALL, INK, false, () -> pose(1));
        button("RANDOM ALL", 8, 188, 70, TALL, INK, false, () -> chance(() -> Avatar.random(random))); button("MIX THIS", 82, 188, 70, TALL, INK, false, () -> chance(() -> now.mix(random, tab.parts())));
        button("UNDO", 156, 188, 46, TALL, undo.isEmpty() ? DIM : INK, false, () -> step(undo, redo)); button("REDO", 206, 188, 46, TALL, redo.isEmpty() ? DIM : INK, false, () -> step(redo, undo));
        button("CANCEL", 256, 188, 52, TALL, INK, false, () -> { cancelled.run(); return true; }); button("DONE", 312, 188, 60, TALL, GOLD, false, () -> { done.accept(now); return true; });
        if (marked >= spots.size()) marked = -1;
        Spot at = !keyed ? under() : marked < 0 ? null : spots.get(marked); double round = seconds * switch (act) { case WALK -> 1.1; case RUN -> 1.6; case SWIM -> .8; default -> 1; };
        ui.avatar(at == null || at.shown == null ? now : at.shown, left + PREVIEW.x, top + PREVIEW.y, PREVIEW.w, PREVIEW.h, 4, 15.5f, turn, Figure.pose(act, round, Double.NaN, 0, 0));
        if (marked >= 0) { Spot s = spots.get(marked); frame(s.x, s.y, s.w, s.h, GOLD); }
        ui.layer();
    }
    /** All choices of a part: first every box, then the figures, which cover whatever is there already, then the frame. */
    private void tiles(Part p) {
        if (p.colour()) { for (int i = 0; i < p.count(); i++) swatch(p, i, 191 + i % 5 * 36, 35 + i / 5 * 40, 34, 38); return; }
        int from = spots.size(); for (int i = 0; i < p.count(); i++) { int c = i; spot(191 + i % 5 * 36, 35 + i / 5 * 40, 34, 38, GROUND, now.with(p, i), () -> wear(now.with(p, c))); }
        for (int i = 0; i < p.count(); i++) { Spot s = spots.get(from + i); View v = view(p, i); Avatar bare = p == Avatar.Part.HAIR ? s.shown.with(Avatar.Part.HAT, 0) : p == Avatar.Part.EYES ? s.shown.with(Avatar.Part.GOGGLES, 0) : s.shown; // nothing hides what the tile is about
            ui.avatar(bare, left + s.x, top + s.y, s.w, s.h, v.size, v.middle, v.turn, STILL); }
        Spot s = spots.get(from + now.get(p)); frame(s.x, s.y, s.w, s.h, GOLD);
    }
    /** A braid hangs down behind, so it is seen from there; dark hair needs a lighter ground than the panel. */
    private static View view(Part p, int choice) {
        return switch (p) {
            case HAIR -> p.name(choice).equals("braid") ? new View(2, 21, 140) : new View(2, 25, 25); case EYES, MOUTH, EXTRA -> new View(2.6f, 24, 15); case HAT, GOGGLES -> new View(1.9f, 25, 25);
            case TOP -> new View(1.8f, 14, 25); case LEGS -> new View(2.2f, 6, 25); case BOOTS -> new View(2.4f, 5, 25); case GLOVES -> new View(2.6f, 11.5f, 60); default -> new View(1.8f, 14, 205);
        };
    }
    private void swatch(Part p, int i, float x, float y, float w, float h) {
        boolean on = now.get(p) == i; Spot s = new Spot(x, y, w, h, now.with(p, i), () -> wear(now.with(p, i))); spots.add(s);
        fill(x, y, w, h, on ? GOLD : s == under() ? INK : EDGE); if (on) fill(x + 1, y + 1, w - 2, h - 2, DARK); float in = on ? 2 : 1; fill(x + in, y + in, w - 2 * in, h - 2 * in, 0xFF000000 | p.rgb(i));
    }
    private void spot(float x, float y, float w, float h, int argb, Avatar shown, BooleanSupplier click) { Spot s = new Spot(x, y, w, h, shown, click); spots.add(s); fill(x, y, w, h, s != under() ? argb : argb == GROUND ? LIT : OVER); }
    private void button(String label, float x, float y, float w, float h, int ink, boolean on, BooleanSupplier click) { spot(x, y, w, h, on ? OPEN : PLAIN, null, click); middle(label, x, y + (int) ((h - 7) / 2 + .5f), w, ink); }
    private void middle(String s, float x, float y, float w, int ink) { text(s, x + (w - Ui.width(s)) / 2, y, ink); }
    private void text(String s, float x, float y, int ink) { ui.text(s, left + x, top + y, ink); }
    private void fill(float x, float y, float w, float h, int argb) { ui.fill(left + x, top + y, w, h, argb); }
    private void frame(float x, float y, float w, float h, int argb) { fill(x, y, w, 1, argb); fill(x, y + h - 1, w, 1, argb); fill(x, y, 1, h, argb); fill(x + w - 1, y, 1, h, argb); }
}
