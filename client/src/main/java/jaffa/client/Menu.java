package jaffa.client;

import jaffa.core.*;
import jaffa.server.Worlds;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.function.*;

/** The menu before a world is opened, and the one that stops the game. Knows nothing about the window or files, so tests can click through it. */
final class Menu {
    /** What a button asks for. */
    sealed interface Act {
        record Play(String folder) implements Act {}
        record Create(String name, String seed, Mode mode) implements Act {}
        record Delete(String folder) implements Act {}
        record Resume() implements Act {}
        /** @param end where to go when it is saved, or null to stay */
        record Save(End end) implements Act {}
        record Abandon(End end) implements Act {}
        record Quit() implements Act {}
        record Volume(double to) implements Act {}
        record Look() implements Act {}
        /** The player looks like this from now on. */
        record Dress(Avatar as) implements Act {}
        record Letters(boolean small) implements Act {}
    }
    enum End { MENU, QUIT }
    enum Page { TITLE, WORLDS, CREATE, DELETE, FIGURE, PAUSE, SAVING, FAILED; boolean inGame() { return ordinal() >= PAUSE.ordinal(); } }
    enum Key { BACK, ENTER, NEXT, BEFORE, ERASE }
    /** Interface pixels it needs across. */
    static final int LEAST = 250;
    private static final int TALL = 14, STEP = 17, ROWS = 5, SIDE = 110;
    private static final String[] NAME = {"..##..##..####.####..##.", "...#.#..#.#....#....#..#", "...#.####.###..###..####", "#..#.#..#.#....#....#..#", ".##..#..#.#....#....#..#"};

    private final Consumer<Act> act; private final DoubleSupplier volume; private final Supplier<String> look; private final BooleanSupplier small; private final Supplier<Avatar> me; private final boolean inGame; private Wardrobe wardrobe;
    private Page page; private List<Worlds.World> worlds = List.of(); private int first; private String chosen, note = "";
    private String name = "", seed = ""; private int field; private Mode mode = Mode.SURVIVAL; private End end;
    private final Parts parts = new Parts();

    Menu(boolean inGame, DoubleSupplier volume, Supplier<String> look, BooleanSupplier small, Supplier<Avatar> me, Consumer<Act> act) { this.inGame = inGame; this.me = me; page = inGame ? Page.PAUSE : Page.TITLE; this.volume = volume; this.look = look; this.small = small; this.act = act; }

    Page page() { return page; }
    /** Interface pixels it needs across now. */
    int least() { return page == Page.FIGURE ? Wardrobe.WIDE : LEAST; }
    private Page home() { return inGame ? Page.PAUSE : Page.TITLE; }
    void worlds(List<Worlds.World> w) { worlds = List.copyOf(w); first = Math.max(0, Math.min(first, (worlds.size() - 1) / ROWS * ROWS)); if (worlds.stream().noneMatch(o -> o.folder().equals(chosen))) chosen = null; }
    /** As if the first world had been clicked. */
    void choose() { if (!worlds.isEmpty()) chosen = worlds.getFirst().folder(); }
    /** One line at the bottom. */
    void note(String text) { note = text; }
    void open(Page p) {
        if (p == Page.FIGURE) wardrobe = new Wardrobe(me.get(), new Random(), a -> { act.accept(new Act.Dress(a)); open(home()); }, () -> open(home()), () -> { });
        page = p; parts.unmark(); note = ""; if (p == Page.CREATE) { name = ""; seed = ""; field = 0; mode = Mode.SURVIVAL; }
    }
    /** Saving did not work: nothing is lost as long as the game stays open. */
    void failed(String why, End to) { open(Page.FAILED); note = Ui.first(why); end = to; }

    // ---- input ----

    void mouse(float x, float y) { parts.mouse(x, y); if (page == Page.FIGURE) wardrobe.mouse(x, y); }
    void release() { if (page == Page.FIGURE) wardrobe.release(); }
    void click() { if (page == Page.FIGURE) { wardrobe.click(); return; } parts.unmark(); parts.press(); }
    void type(char c) {
        if (page != Page.CREATE) return;
        if (field == 0) { if (name.length() < Worlds.LONGEST && (c == ' ' || Worlds.named("" + c))) name += c; } else if (c >= ' ' && c <= '~' && seed.length() < Worlds.LONGEST) seed += c;
    }
    void scroll(double by) { if (page == Page.FIGURE) wardrobe.scroll(by); else if (page == Page.WORLDS) turn(by < 0 ? 1 : -1); }
    void key(Key k) {
        if (page == Page.FIGURE) { wardrobe.key(k); return; }
        switch (k) {
            case NEXT, BEFORE -> parts.step(k == Key.NEXT ? 1 : -1);
            case ENTER -> { if (!parts.enter() && page == Page.CREATE) create(); }
            case ERASE -> { if (page != Page.CREATE) return; if (field == 0) name = shorter(name); else seed = shorter(seed); }
            case BACK -> { switch (page) { case WORLDS -> open(Page.TITLE); case CREATE -> open(worlds.isEmpty() ? Page.TITLE : Page.WORLDS); case DELETE -> open(Page.WORLDS); case PAUSE, FAILED -> act.accept(new Act.Resume()); case TITLE, SAVING, FIGURE -> { } } }
        }
    }
    private static String shorter(String s) { return s.isEmpty() ? s : s.substring(0, s.length() - 1); }
    private void turn(int by) { int to = first + by * ROWS; if (to >= 0 && to < worlds.size()) first = to; }
    private void create() { act.accept(new Act.Create(name, seed, mode)); }
    private void save(End to) { open(Page.SAVING); act.accept(new Act.Save(to)); }

    // ---- drawing ----

    static String title(String folder) { return folder.replace('_', ' '); }

    void draw(Ui ui) {
        parts.begin(ui); float w = ui.width(), h = ui.height(), wide = 190, x = (float) Math.floor((w - wide) / 2), top = (float) Math.floor(Math.max(0, h - 210) / 2), y; boolean beside = w >= 2 * SIDE + 170; if (page.inGame() || inGame && page == Page.FIGURE) ui.fill(0, 0, w, h, Theme.SHADE);
        switch (page) {
            case FIGURE -> { wardrobe.draw(ui, seconds()); return; }
            case TITLE -> {
                logo(ui, w / 2, top + 22); y = top + 80; Worlds.World last = worlds.stream().filter(Worlds.World::fits).findFirst().orElse(null);
                if (last != null) { main("Continue " + title(last.folder()), x, y, wide, () -> act.accept(new Act.Play(last.folder()))); y += STEP; }
                if (!worlds.isEmpty()) { button("Worlds", x, y, wide, () -> open(Page.WORLDS)); y += STEP; }
                if (last == null) main("New world", x, y, wide, () -> open(Page.CREATE)); else button("New world", x, y, wide, () -> open(Page.CREATE)); settings(ui, x, y + STEP, wide); float half = beside ? 0 : (wide + 2) / 2; if (beside) figure(ui, x + wide / 2 + SIDE, top + 80); else button("Your look", x, y + 3 * STEP, half - 2, () -> open(Page.FIGURE)); button("Quit", x + half, y + 3 * STEP, wide - half, () -> act.accept(new Act.Quit()));
            }
            case WORLDS -> {
                float big = Math.min(320, w - 16); x = (float) Math.floor((w - big) / 2); Theme.frame(ui, x - 6, top + 8, big + 12, 152); ui.text("Worlds", x, top + 16, Theme.GOLD);
                for (int i = 0; i < ROWS && first + i < worlds.size(); i++) {
                    Worlds.World o = worlds.get(first + i); boolean on = o.folder().equals(chosen); float at = top + 28 + i * 21; int faint = on ? Theme.WHITE : Theme.QUIET;
                    parts.button("", x, at, big, 20, on ? Theme.State.ON : Theme.State.PLAIN, () -> { if (o.folder().equals(chosen) && o.fits()) act.accept(new Act.Play(chosen)); chosen = o.folder(); });
                    String when = new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date(o.played())), name = title(o.folder()); float room = big - 14 - Ui.width(when); ui.right(when, x + big - 5, at + 2, faint);
                    ui.text(Ui.width(name) <= room ? name : Font.cut(name, room - 9) + "...", x + 5, at + 2, o.fits() ? Theme.TEXT : Theme.QUIET); ui.text(!o.fits() ? "Older land, cannot be opened" : o.mode() == null ? "New" : Ui.title(o.mode().name()), x + 5, at + 11, faint);
                }
                if (worlds.isEmpty()) ui.text("There is no world yet.", x, top + 34, Theme.QUIET);
                int pages = (worlds.size() + ROWS - 1) / ROWS; if (pages > 1) parts.pager(x + big - 70, top + 13, 70, first / ROWS, pages, this::turn);
                Worlds.World c = worlds.stream().filter(o -> o.folder().equals(chosen)).findFirst().orElse(null); float q = (float) Math.floor((big - 6) / 4); y = top + 139;
                if (c != null && c.fits()) main("Play", x, y, q, () -> act.accept(new Act.Play(c.folder()))); else parts.refused("Play", x, y, q, TALL, () -> note = c == null ? "Choose a world first." : "An older version made its land. It is kept as it is.");
                button("New world", x + q + 2, y, q, () -> open(Page.CREATE)); button("Back", x + 2 * (q + 2), y, q, () -> open(Page.TITLE));
                if (c != null) grave("Delete", x + 3 * (q + 2), y, q, () -> open(Page.DELETE)); else parts.refused("Delete", x + 3 * (q + 2), y, q, TALL, () -> note = "Choose a world first.");
            }
            case CREATE -> {
                Theme.frame(ui, x - 8, top + 18, wide + 16, 160); ui.text("New world", x, top + 26, Theme.GOLD); ui.text("Name", x, top + 41, Theme.QUIET); parts.field(name, "world", field == 0, x, top + 51, wide, () -> field = 0); ui.text("Seed, a number or a word", x, top + 70, Theme.QUIET); parts.field(seed, "any", field == 1, x, top + 80, wide, () -> field = 1);
                parts.tabs(new String[]{"Survival", "Creative"}, mode == Mode.CREATIVE ? 1 : 0, x, top + 100, wide, i -> mode = i == 0 ? Mode.SURVIVAL : Mode.CREATIVE);
                lines(ui, mode == Mode.SURVIVAL ? "Digging takes its time. You build from your bag." : "Blocks break at once and are free. You can fly.", x, top + 119, wide, Theme.QUIET); float half = (wide - 2) / 2; main("Create", x, top + 154, half, this::create); button("Back", x + half + 2, top + 154, half, () -> key(Key.BACK));
            }
            case DELETE -> {
                float big = Math.min(250, w - 8); x = (float) Math.floor((w - big) / 2); Theme.frame(ui, x, top + 46, big, 96); lines(ui, "Delete " + title(chosen) + "?", x + 8, top + 54, big - 16, Theme.GOLD); lines(ui, "Everything built there is gone for good. Nothing can bring it back.", x + 8, top + 78, big - 16, Theme.TEXT);
                // Not where the mouse is after the first click.
                String was = chosen; float half = (float) Math.floor((big - 18) / 2); grave("Yes, delete it", x + 8, top + 120, half, () -> { open(Page.WORLDS); act.accept(new Act.Delete(was)); }); button("Keep it", x + big - 8 - half, top + 120, half, () -> open(Page.WORLDS));
            }
            case PAUSE -> {
                y = top + 44; Theme.frame(ui, x - 8, top + 20, wide + 16, 6 * STEP + 32); ui.middle("The game is stopped", x, wide, top + 29, Theme.GOLD); main("Back to the game", x, y, wide, () -> act.accept(new Act.Resume())); float half = beside ? 0 : (wide + 2) / 2; button("Save", x, y + STEP, beside ? wide : half - 2, () -> save(null)); if (!beside) button("Your look", x + half, y + STEP, wide - half, () -> open(Page.FIGURE));
                settings(ui, x, y + 2 * STEP, wide); if (beside) { Theme.frame(ui, x + wide / 2 + SIDE - 4, top + 20, 84, 134); figure(ui, x + wide / 2 + SIDE, top + 32); } button("Save and leave to the menu", x, y + 4 * STEP, wide, () -> save(End.MENU)); button("Save and quit", x, y + 5 * STEP, wide, () -> save(End.QUIT));
            }
            case SAVING -> { Theme.frame(ui, x + 45, h / 2 - 10, 100, 21); ui.middle("Saving...", x + 45, 100, (float) Math.floor(h / 2) - 3, Theme.GOLD); }
            case FAILED -> {
                float big = Math.min(320, w - 8); x = (float) Math.floor((w - big) / 2); List<String> why = wrap(note, big - 16); float down = why.size() * Ui.LINE; y = top + 16; Theme.frame(ui, x, y, big, down + 52 + (end != null ? 3 : 2) * STEP); ui.text("The world could not be saved", x + 8, y + 9, Theme.BAD);
                lines(ui, note, x + 8, y + 23, big - 16, Theme.TEXT); lines(ui, "Nothing is lost while the game stays open.", x + 8, y + 27 + down, big - 16, Theme.QUIET); y += down + 44; x += 8; big -= 16;
                main("Try again", x, y, big, () -> save(end)); button("Back to the game", x, y + STEP, big, () -> act.accept(new Act.Resume())); if (end != null) grave("Leave without saving", x, y + 2 * STEP, big, () -> act.accept(new Act.Abandon(end)));
            }
        }
        if (!note.isEmpty() && page != Page.FAILED) { List<String> l = wrap(note, w - 20); y = h - 5 - l.size() * Ui.LINE; for (int i = 0; i < l.size(); i++) { Theme.strip(ui, 4, y + i * Ui.LINE - 1, Ui.width(l.get(i)) + 8, Ui.LINE); ui.text(l.get(i), 8, y + i * Ui.LINE, Theme.GOLD); } }
        parts.mark(); ui.layer();
    }
    /** The name of the game, laid out of its own blocks. */
    private static void logo(Ui ui, float middle, float top) {
        Block[] rows = {Block.GRASS, Block.DIRT, Block.STONE, Block.STONE, Block.COBBLESTONE}; float size = 9, left = middle - (NAME[0].length() - 1) * size / 2;
        for (int r = NAME.length - 1; r >= 0; r--) for (int c = 0; c < NAME[r].length(); c++) if (NAME[r].charAt(c) == '#') ui.icon(Items.of(rows[r]), left + c * size, top + r * size, size + 4, 1);
    }
    private static double seconds() { return System.nanoTime() / 1e9 % 86400; }
    /** The player, looking about, and the way to another look. */
    private void figure(Ui ui, float x, float y) { ui.avatar(me.get(), x, y, 76, 88, 2.6f, 15.5f, 25 * Math.sin(seconds() / 3), Figure.pose(Figure.Act.STAND, seconds(), Double.NaN, 0, 0)); button("Your look", x, y + 100, 76, () -> open(Page.FIGURE)); }
    private void button(String label, float x, float y, float w, Runnable click) { parts.button(label, x, y, w, TALL, Theme.State.PLAIN, click); }
    /** What most people want here. */
    private void main(String label, float x, float y, float w, Runnable click) { parts.button(label, x, y, w, TALL, Theme.State.ON, click); }
    private void grave(String label, float x, float y, float w, Runnable click) { parts.button(label, x, y, w, TALL, Theme.State.GRAVE, click); }
    /** Two rows: how loud, and which look and letters. */
    private void settings(Ui ui, float x, float y, float w) {
        long v = Math.round(volume.getAsDouble() * 10); float half = (w - 2) / 2; Theme.bar(ui, x + 22, y, w - 44, TALL, v / 10f, Theme.DARK); ui.middle(v == 0 ? "No sound" : "Volume " + v, x, w, y + 3, Theme.TEXT);
        button("-", x, y, 20, () -> act.accept(new Act.Volume(Math.max(0, v - 1) / 10.0))); button("+", x + w - 20, y, 20, () -> act.accept(new Act.Volume(Math.min(10, v + 1) / 10.0)));
        button("Picture: " + look.get(), x, y + STEP, half, () -> act.accept(new Act.Look())); button("Letters: " + (small.getAsBoolean() ? "small" : "large"), x + half + 2, y + STEP, half, () -> act.accept(new Act.Letters(!small.getAsBoolean())));
    }
    private static void lines(Ui ui, String text, float x, float y, float w, int argb) { for (String s : wrap(text, w)) { ui.text(s, x, y, argb); y += Ui.LINE; } }
    /** Breaks a text between words, or inside one that is too long for a line. */
    static List<String> wrap(String text, float w) {
        List<String> out = new ArrayList<>(); String line = "";
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && Ui.width(line + " " + word) > w) { out.add(line); line = ""; }
            line = line.isEmpty() ? word : line + " " + word; while (Ui.width(line) > w) { String cut = Font.cut(line, w); out.add(cut); line = line.substring(cut.length()); }
        }
        out.add(line); return out;
    }
}
