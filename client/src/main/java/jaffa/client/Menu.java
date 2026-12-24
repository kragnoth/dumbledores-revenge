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
    }
    enum End { MENU, QUIT }
    enum Page { TITLE, WORLDS, CREATE, DELETE, FIGURE, PAUSE, SAVING, FAILED }
    enum Key { BACK, ENTER, NEXT, BEFORE, ERASE }
    private record Spot(float x, float y, float w, float h, Runnable click) { boolean has(float mx, float my) { return mx >= x && mx < x + w && my >= y && my < y + h; } }
    private static final int INK = 0xFFE9E2D2, DIM = 0xFF9A8F7E, GOLD = 0xFFF0C050, RED = 0xFFE0604A, TALL = 14, STEP = 17, ROWS = 5;
    private static final String[] NAME = {"..##..##..####.####..##.", "...#.#..#.#....#....#..#", "...#.####.###..###..####", "#..#.#..#.#....#....#..#", ".##..#..#.#....#....#..#"};

    private final Consumer<Act> act; private final DoubleSupplier volume; private final Supplier<String> look; private final Supplier<Avatar> me; private final boolean inGame; private Wardrobe wardrobe;
    private Page page; private List<Worlds.World> worlds = List.of(); private int first; private String chosen, note = "";
    private String name = "", seed = ""; private int field; private Mode mode = Mode.SURVIVAL; private End end;
    private List<Spot> spots = new ArrayList<>(); private float mx = -1, my = -1; private int marked = -1;

    Menu(boolean inGame, DoubleSupplier volume, Supplier<String> look, Supplier<Avatar> me, Consumer<Act> act) { this.inGame = inGame; this.me = me; page = inGame ? Page.PAUSE : Page.TITLE; this.volume = volume; this.look = look; this.act = act; }

    Page page() { return page; }
    void worlds(List<Worlds.World> w) { worlds = List.copyOf(w); first = Math.max(0, Math.min(first, (worlds.size() - 1) / ROWS * ROWS)); if (worlds.stream().noneMatch(o -> o.folder().equals(chosen))) chosen = null; }
    /** One line at the bottom. */
    void note(String text) { note = text; }
    void open(Page p) { if (p == Page.FIGURE) wardrobe = new Wardrobe(me.get(), new Random(), a -> { act.accept(new Act.Dress(a)); open(home()); }, () -> open(home()), () -> { }); page = p; marked = -1; note = ""; if (p == Page.CREATE) { name = ""; seed = ""; field = 0; mode = Mode.SURVIVAL; } }
    private Page home() { return inGame ? Page.PAUSE : Page.TITLE; }
    /** Saving did not work: nothing is lost as long as the game stays open. */
    void failed(String why, End to) { open(Page.FAILED); note = why; end = to; }

    // ---- input ----

    void mouse(float x, float y) { mx = x; my = y; if (page == Page.FIGURE) wardrobe.mouse(x, y); }
    void release() { if (page == Page.FIGURE) wardrobe.release(); }
    void click() { if (page == Page.FIGURE) { wardrobe.click(); return; } marked = -1; for (int i = spots.size() - 1; i >= 0; i--) if (spots.get(i).has(mx, my)) { spots.get(i).click.run(); return; } }
    void type(char c) {
        if (page != Page.CREATE) return;
        if (field == 0) { if (name.length() < Worlds.LONGEST && (c == ' ' || Worlds.named("" + c))) name += c; } else if (c >= ' ' && c <= '~' && seed.length() < Worlds.LONGEST) seed += c;
    }
    void scroll(double by) { if (page == Page.FIGURE) wardrobe.scroll(by); else if (page == Page.WORLDS) turn(by < 0 ? 1 : -1); }
    void key(Key k) {
        if (page == Page.FIGURE) { wardrobe.key(k); return; }
        switch (k) {
            case NEXT, BEFORE -> { if (!spots.isEmpty()) marked = marked < 0 ? k == Key.NEXT ? 0 : spots.size() - 1 : Math.floorMod(marked + (k == Key.NEXT ? 1 : -1), spots.size()); }
            case ENTER -> { if (marked >= 0 && marked < spots.size()) spots.get(marked).click.run(); else if (page == Page.CREATE) create(); }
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
        spots = new ArrayList<>(); float w = ui.width(), h = ui.height(), wide = 190, x = (w - wide) / 2, y;
        if (inGame) ui.fill(0, 0, w, h, 0x90000000);
        switch (page) {
            case FIGURE -> { wardrobe.draw(ui, seconds()); return; }
            case TITLE -> {
                figure(ui, 74);                logo(ui, w / 2, 20); y = 78; Worlds.World last = worlds.stream().filter(Worlds.World::fits).findFirst().orElse(null);
                if (last != null) { button(ui, "CONTINUE " + title(last.folder()), x, y, wide, GOLD, () -> act.accept(new Act.Play(last.folder()))); y += STEP; }
                if (!worlds.isEmpty()) { button(ui, "WORLDS", x, y, wide, INK, () -> open(Page.WORLDS)); y += STEP; }
                button(ui, "NEW WORLD", x, y, wide, INK, () -> open(Page.CREATE)); y += STEP; settings(ui, x, y, wide); button(ui, "QUIT", x, y + 2 * STEP, wide, INK, () -> act.accept(new Act.Quit()));
            }
            case WORLDS -> {
                float big = 320; x = (w - big) / 2; ui.panel(x - 4, 14, big + 8, 142); ui.text("WORLDS", x, 20, GOLD);
                for (int i = 0; i < ROWS && first + i < worlds.size(); i++) {
                    Worlds.World o = worlds.get(first + i); boolean on = o.folder().equals(chosen); float at = 32 + i * 21;
                    spot(ui, x, at, big, 19, on ? 0xFF6B4A22 : 0xFF2B2622, () -> { if (o.folder().equals(chosen) && o.fits()) act.accept(new Act.Play(chosen)); chosen = o.folder(); });
                    ui.text(title(o.folder()), x + 4, at + 2, o.fits() ? INK : DIM); String when = new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date(o.played())); ui.text(when, x + big - 4 - Ui.width(when), at + 2, DIM);
                    ui.text(!o.fits() ? "older land, cannot be opened" : o.mode() == null ? "new" : Ui.nice(o.mode().name()), x + 4, at + 11, DIM);
                }
                int pages = (worlds.size() + ROWS - 1) / ROWS; if (pages > 1) { button(ui, "<", x, 138, 20, INK, () -> turn(-1)); String s = first / ROWS + 1 + "/" + pages; ui.text(s, x + 40 - Ui.width(s) / 2, 142, INK); button(ui, ">", x + 60, 138, 20, INK, () -> turn(1)); }
                Worlds.World c = worlds.stream().filter(o -> o.folder().equals(chosen)).findFirst().orElse(null); float q = (big - 6) / 4;
                button(ui, "PLAY", x, 164, q, c != null && c.fits() ? GOLD : DIM, () -> { if (c == null) note = "Choose a world first."; else if (!c.fits()) note = "An older version made its land. It is kept as it is."; else act.accept(new Act.Play(c.folder())); });
                button(ui, "NEW WORLD", x + q + 2, 164, q, INK, () -> open(Page.CREATE)); button(ui, "BACK", x + 2 * (q + 2), 164, q, INK, () -> open(Page.TITLE));
                button(ui, "DELETE", x + 3 * (q + 2), 164, q, c != null ? RED : DIM, () -> { if (c == null) note = "Choose a world first."; else open(Page.DELETE); });
            }
            case CREATE -> {
                ui.panel(x - 6, 22, wide + 12, 146); ui.text("NEW WORLD", x, 28, GOLD); input(ui, "NAME", name, "world", 0, x, 42, wide); input(ui, "SEED, A NUMBER OR A WORD", seed, "any", 1, x, 72, wide);
                float half = (wide - 4) / 2; choice(ui, "SURVIVAL", Mode.SURVIVAL, x, 104, half); choice(ui, "CREATIVE", Mode.CREATIVE, x + half + 4, 104, half);
                String[] says = mode == Mode.SURVIVAL ? new String[]{"Digging takes its time.", "You build from your bag."} : new String[]{"Blocks break at once and are", "free. You can fly."}; for (int i = 0; i < 2; i++) ui.text(says[i], x, 122 + i * 10, DIM);
                button(ui, "CREATE", x, 148, half, GOLD, this::create); button(ui, "BACK", x + half + 4, 148, half, INK, () -> key(Key.BACK));
            }
            case DELETE -> {
                ui.panel(x - 30, 50, wide + 60, 86); lines(ui, "Delete " + title(chosen) + "?", x - 24, 58, wide + 48, GOLD); lines(ui, "Everything built there is gone for good. Nothing can bring it back.", x - 24, 74, wide + 48, INK);
                // Not where the mouse is after the first click.
                String was = chosen; button(ui, "YES, DELETE IT", x - 24, 114, 116, RED, () -> { open(Page.WORLDS); act.accept(new Act.Delete(was)); }); button(ui, "KEEP IT", x + wide + 24 - 116, 114, 116, INK, () -> open(Page.WORLDS));
            }
            case PAUSE -> {
                figure(ui, 40); y = 40; String s = "THE GAME IS STOPPED"; ui.text(s, (w - Ui.width(s)) / 2, 26, GOLD); button(ui, "BACK TO THE GAME", x, y, wide, GOLD, () -> act.accept(new Act.Resume())); button(ui, "SAVE", x, y += STEP, wide, INK, () -> save(null));
                settings(ui, x, y += STEP, wide); button(ui, "SAVE AND LEAVE TO THE MENU", x, y += 2 * STEP, wide, INK, () -> save(End.MENU)); button(ui, "SAVE AND QUIT", x, y + STEP, wide, INK, () -> save(End.QUIT));
            }
            case SAVING -> { String s = "SAVING..."; ui.text(s, (w - Ui.width(s)) / 2, h / 2 - 4, GOLD); }
            case FAILED -> {
                ui.panel(x - 30, 24, wide + 60, 140); ui.text("THE WORLD COULD NOT BE SAVED", x - 24, 30, RED); float down = lines(ui, note, x - 24, 44, wide + 48, INK); lines(ui, "Nothing is lost while the game stays open.", x - 24, down + 4, wide + 48, DIM);
                button(ui, "TRY AGAIN", x, 110, wide, GOLD, () -> save(end)); button(ui, "BACK TO THE GAME", x, 110 + STEP, wide, INK, () -> act.accept(new Act.Resume())); if (end != null) button(ui, "LEAVE WITHOUT SAVING", x, 110 + 2 * STEP, wide, RED, () -> act.accept(new Act.Abandon(end)));
            }
        }
        if (!note.isEmpty() && page != Page.FAILED) lines(ui, note, 8, h - 20, w - 16, GOLD);
        if (marked >= spots.size()) marked = -1;
        if (marked >= 0) { Spot s = spots.get(marked); for (float[] e : new float[][]{{s.x, s.y, s.w, 1}, {s.x, s.y + s.h - 1, s.w, 1}, {s.x, s.y, 1, s.h}, {s.x + s.w - 1, s.y, 1, s.h}}) ui.fill(e[0], e[1], e[2], e[3], GOLD); }
        ui.layer();
    }
    private static double seconds() { return System.nanoTime() / 1e9 % 86400; }
    /** The player, beside the buttons, and the way to change them. */
    private void figure(Ui ui, float y) { float x = ui.width() / 2 + 101, w = 80; ui.avatar(me.get(), x, y, w, 92, 2.6f, 15.5f, 25 * Math.sin(seconds() / 3), Figure.pose(Figure.Act.STAND, seconds(), Double.NaN, 0, 0)); button(ui, "YOUR LOOK", x, y + 94, w, INK, () -> open(Page.FIGURE)); }
    /** The name of the game, laid out of its own blocks. */
    private static void logo(Ui ui, float middle, float top) {
        Block[] rows = {Block.GRASS, Block.DIRT, Block.STONE, Block.STONE, Block.COBBLESTONE}; float size = 9, left = middle - (NAME[0].length() - 1) * size / 2;
        for (int r = NAME.length - 1; r >= 0; r--) for (int c = 0; c < NAME[r].length(); c++) if (NAME[r].charAt(c) == '#') ui.icon(Items.of(rows[r]), left + c * size, top + r * size, size + 1, 1);
    }
    private void spot(Ui ui, float x, float y, float w, float h, int argb, Runnable click) { boolean over = mx >= x && mx < x + w && my >= y && my < y + h; ui.fill(x, y, w, h, over ? 0xFF57493A : argb); spots.add(new Spot(x, y, w, h, click)); }
    private void button(Ui ui, String label, float x, float y, float w, int ink, Runnable click) { spot(ui, x, y, w, TALL, 0xFF3A322B, click); String s = cut(label, w - 4); ui.text(s, x + (w - Ui.width(s)) / 2, y + 4, ink); }
    private static String cut(String s, float w) { int fit = (int) ((w + 1) / Ui.ADVANCE); return s.length() <= fit ? s : s.substring(0, fit); }
    /** Two rows: how loud, and which look. */
    private void settings(Ui ui, float x, float y, float w) {
        long v = Math.round(volume.getAsDouble() * 10); ui.fill(x + 22, y, w - 44, TALL, 0xFF2B2622); String s = v == 0 ? "NO SOUND" : "VOLUME " + v; ui.text(s, x + (w - Ui.width(s)) / 2, y + 4, INK);
        button(ui, "-", x, y, 20, INK, () -> act.accept(new Act.Volume(Math.max(0, v - 1) / 10.0))); button(ui, "+", x + w - 20, y, 20, INK, () -> act.accept(new Act.Volume(Math.min(10, v + 1) / 10.0)));
        button(ui, "PICTURE: " + look.get(), x, y + STEP, w, INK, () -> act.accept(new Act.Look()));
    }
    private void choice(Ui ui, String label, Mode m, float x, float y, float w) { spot(ui, x, y, w, TALL, mode == m ? 0xFF8A5A24 : 0xFF3A322B, () -> mode = m); ui.text(label, x + (w - Ui.width(label)) / 2, y + 4, INK); }
    private void input(Ui ui, String label, String text, String empty, int which, float x, float y, float w) {
        ui.text(label, x, y, DIM); spot(ui, x, y + 10, w, TALL, 0xFF000000, () -> field = which); boolean on = field == which, blink = on && System.currentTimeMillis() / 400 % 2 == 0;
        ui.text(text.isEmpty() && !on ? empty : text + (blink ? "_" : ""), x + 4, y + 14, text.isEmpty() && !on ? DIM : INK);
    }
    /** Breaks a text into lines; returns where the next one would go. */
    private static float lines(Ui ui, String text, float x, float y, float w, int ink) {
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) { if (line.length() > 0 && Ui.width(line + " " + word) > w) { ui.text(line.toString(), x, y, ink); y += 10; line.setLength(0); } if (line.length() > 0) line.append(' '); line.append(cut(word, w)); }
        ui.text(line.toString(), x, y, ink); return y + 10;
    }
}
