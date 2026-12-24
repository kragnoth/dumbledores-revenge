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
    /** How a tile shows its part, as in {@link Ui#avatar}. */
    private record View(float size, float middle, double turn) {}
    /** Interface pixels it needs across. */
    static final int WIDE = 380;
    private static final int TALL = 14, STEPS = 32, SEE_X = 9, SEE_Y = 18, SEE_W = 112, SEE_H = 146;
    private static final Figure.Pose STILL = Figure.pose(Figure.Act.STAND, 0, Double.NaN, 0, 0);

    private final Random random; private final Consumer<Avatar> done; private final Runnable cancelled, sound;
    private Avatar now; private final Deque<Avatar> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    private Tab tab = Tab.SKIN; private int page; private boolean trim; private Figure.Act act = Figure.Act.STAND;
    private double turn = 25; private boolean dragging, keyed;
    private Ui ui; private float left, top; private final Parts parts = new Parts();

    Wardrobe(Avatar start, Random random, Consumer<Avatar> done, Runnable cancelled, Runnable sound) { now = start; this.random = random; this.done = done; this.cancelled = cancelled; this.sound = sound; }

    /** The look as chosen so far, without what is only tried on. */
    Avatar avatar() { return now; }

    // ---- input ----

    void mouse(float x, float y) { if (dragging) turn += (x - parts.x()) * 1.5; if (x != parts.x() || y != parts.y()) keyed = false; parts.mouse(x, y); }
    void click() {
        parts.unmark(); keyed = false; dragging = parts.over(left + SEE_X, top + SEE_Y, SEE_W, SEE_H); if (!dragging) parts.press();
    }
    void release() { dragging = false; }
    void scroll(double by) { if (by != 0) leaf(by < 0 ? 1 : -1); }
    void key(Menu.Key k) {
        switch (k) {
            case NEXT, BEFORE -> { parts.step(k == Menu.Key.NEXT ? 1 : -1); keyed = true; }
            case ENTER -> parts.enter();
            case BACK -> cancelled.run();
            case ERASE -> { }
        }
    }
    /** A click that changes nothing makes no sound. */
    private Runnable does(BooleanSupplier click) { return () -> { if (click.getAsBoolean()) sound.run(); }; }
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
        ui = to; left = (float) Math.floor((ui.width() - WIDE) / 2); top = (float) Math.floor(Math.max(0, ui.height() - 210) / 2); parts.begin(ui); Theme.frame(ui, left + 2, top + 1, 376, 207); text("Your look", 9, 7, Theme.GOLD); Theme.well(ui, left + SEE_X, top + SEE_Y, SEE_W, SEE_H, Theme.INK);
        for (Tab t : Tab.values()) button(Ui.title(t.name()), 126, 18 + t.ordinal() * 17, 56, TALL, t == tab ? Theme.State.ON : Theme.State.PLAIN, () -> open(t));
        Part[] of = tab.pages[page]; Part shape = of[0]; int n = tab.pages.length; String name = shape.colour() ? now.get(shape) + 1 + " of " + shape.count() : Ui.nice(shape.name(now.get(shape))), head = Ui.title(shape.name()) + ": " + name;
        // The longest names leave no room for the part beside the arrows.
        text(n > 1 && Ui.width(head) > 117 ? Ui.first(name) : head, 192, 23, Theme.GOLD);
        if (n > 1) { button("<", 311, 20, TALL, 12, page > 0 ? Theme.State.PLAIN : Theme.State.OFF, () -> leaf(-1)); ui.middle(page + 1 + "/" + n, left + 325, 30, top + 23, Theme.QUIET); button(">", 355, 20, TALL, 12, page < n - 1 ? Theme.State.PLAIN : Theme.State.OFF, () -> leaf(1)); }
        tiles(shape);
        if (of.length > 1) {
            text("Colour", 192, 118, Theme.QUIET); if (of.length > 2) { button("Main", 283, 114, 42, 13, trim ? Theme.State.PLAIN : Theme.State.ON, () -> trim && !(trim = false)); button("Trim", 327, 114, 42, 13, trim ? Theme.State.ON : Theme.State.PLAIN, () -> !trim && (trim = true)); }
            Part colour = of[trim ? 2 : 1]; for (int i = 0; i < colour.count(); i++) swatch(colour, i, 191 + i % 8 * 22, 128 + i / 8 * 16, 20, 14);
        }
        button("<", 9, 168, 20, TALL, Theme.State.PLAIN, () -> pose(-1)); ui.middle(Ui.title(act.name()), left + 30, 70, top + 171, Theme.TEXT); button(">", 101, 168, 20, TALL, Theme.State.PLAIN, () -> pose(1));
        button("Random all", 9, 188, 69, TALL, Theme.State.PLAIN, () -> chance(() -> Avatar.random(random))); button("Mix this", 82, 188, 70, TALL, Theme.State.PLAIN, () -> chance(() -> now.mix(random, tab.parts())));
        button("Undo", 156, 188, 46, TALL, undo.isEmpty() ? Theme.State.OFF : Theme.State.PLAIN, () -> step(undo, redo)); button("Redo", 206, 188, 46, TALL, redo.isEmpty() ? Theme.State.OFF : Theme.State.PLAIN, () -> step(redo, undo));
        button("Cancel", 256, 188, 52, TALL, Theme.State.PLAIN, () -> { cancelled.run(); return true; }); button("Done", 312, 188, 60, TALL, Theme.State.ON, () -> { done.accept(now); return true; });
        Parts.Spot at = keyed ? parts.marked() : dragging ? null : parts.under(); double round = seconds * switch (act) { case WALK -> 1.1; case RUN -> 1.6; case SWIM -> .8; default -> 1; };
        ui.avatar(at != null && at.what() instanceof Avatar tried ? tried : now, left + SEE_X, top + SEE_Y, SEE_W, SEE_H, 4, 15.5f, turn, Figure.pose(act, round, Double.NaN, 0, 0)); parts.mark(); ui.layer();
    }
    /** All choices of a part: first every box, then the figures, which cover whatever is there already. */
    private void tiles(Part p) {
        if (p.colour()) { for (int i = 0; i < p.count(); i++) swatch(p, i, 191 + i % 5 * 36, 35 + i / 5 * 40, 34, 38); return; }
        for (int i = 0; i < p.count(); i++) { float x = left + 191 + i % 5 * 36, y = top + 35 + i / 5 * 40; ground(x, y, 34, 38, now.get(p) == i); ui.fill(x + 2, y + 2, 30, 34, parts.over(x, y, 34, 38) ? Theme.PAD_OVER : Theme.PAD); choice(p, i, x, y, 34, 38); }
        for (int i = 0; i < p.count(); i++) {
            View v = view(p, i); Avatar a = now.with(p, i); if (p == Part.HAIR) a = a.with(Part.HAT, 0); if (p == Part.EYES) a = a.with(Part.GOGGLES, 0); // nothing hides what the tile is about
            ui.avatar(a, left + 193 + i % 5 * 36, top + 37 + i / 5 * 40, 30, 34, v.size, v.middle, v.turn, STILL);
        }
    }
    /** A braid hangs down behind, so it is seen from there; dark hair needs a lighter ground than the panel. */
    private static View view(Part p, int choice) {
        return switch (p) {
            case HAIR -> p.name(choice).equals("braid") ? new View(2, 21, 140) : new View(2, 25, 25); case EYES, MOUTH, EXTRA -> new View(2.6f, 24, 15); case HAT, GOGGLES -> new View(1.9f, 25, 25);
            case TOP -> new View(1.8f, 14, 25); case LEGS -> new View(2.2f, 6, 25); case BOOTS -> new View(2.4f, 5, 25); case GLOVES -> new View(2.6f, 11.5f, 60); default -> new View(1.8f, 14, 205);
        };
    }
    private void swatch(Part p, int i, float x, float y, float w, float h) { x += left; y += top; ground(x, y, w, h, now.get(p) == i); ui.fill(x + 2, y + 2, w - 4, h - 4, 0xFF000000 | p.rgb(i)); choice(p, i, x, y, w, h); }
    private void choice(Part p, int i, float x, float y, float w, float h) { parts.spot(x, y, w, h, does(() -> wear(now.with(p, i))), now.with(p, i)); }
    /** Red round what is worn, light round what the mouse is on. */
    private void ground(float x, float y, float w, float h, boolean on) { Theme.well(ui, x, y, w, h, on ? Theme.RED : parts.over(x, y, w, h) ? Theme.TEXT : Theme.INK); }
    private void button(String label, float x, float y, float w, float h, Theme.State s, BooleanSupplier click) { parts.button(label, left + x, top + y, w, h, s, does(click)); }
    private void text(String s, float x, float y, int ink) { ui.text(s, left + x, top + y, ink); }
}
