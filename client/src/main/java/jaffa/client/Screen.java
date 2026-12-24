package jaffa.client;

import jaffa.core.*;
import java.util.*;
import java.util.function.Consumer;

/**
 * The inventory: the bag and hotbars on the left, the recipe of whatever was clicked in the middle, and everything that exists on
 * the right. Knows nothing about OpenGL or the window, so tests can click through it.
 */
final class Screen {
    static final int ROWS = 4, COLUMNS = 9, LEAST = 380;
    private static final int SLOT = Theme.SLOT, FEWEST = 5, MOST = 12, FOOT = 15, HIGH = 250;
    private enum Sort { FOUND, NAME, COUNT }
    private enum Place { BAG, LIST, RECIPE, HOTBAR, CHEST }
    /** What the list can be narrowed to. */
    enum Kind {
        MACHINES("Machines", Items.of(Block.COG)), TOOLS("Tools and armour", Items.of(Items.Material.IRON_PICKAXE)), FOOD("Food and seeds", Items.of(Items.Material.BREAD)), BLOCKS("Blocks", Items.of(Block.PLANKS)), STUFF("Materials", Items.of(Items.Material.IRON_INGOT));
        final String says; final int icon; Kind(String says, int icon) { this.says = says; this.icon = icon; }
        static Kind of(int item) {
            Block b = Items.block(item); if (b != Block.AIR) return b.machine() || b == Block.CHEST || b == Block.FURNACE ? MACHINES : BLOCKS; if (item >= Items.PIECES) return BLOCKS;
            return switch (Items.Material.values()[item - Items.FIRST_MATERIAL]) {
                case WHEAT, WHEAT_SEEDS, BARLEY, BARLEY_SEEDS, BREAD, CABBAGE, PUMPKIN, BEANS, TOMATO, GRAPES, APPLE, COOKED_MEAT -> FOOD; case CHISEL, SHEARS, RAFT, BUCKET, BUCKET_WATER, BUCKET_LAVA, IRON_HELMET, IRON_CHESTPLATE, IRON_LEGGINGS, IRON_BOOTS -> TOOLS;
                default -> Items.tool(item) != Items.Tool.NONE ? TOOLS : STUFF;
            };
        }
    }
    /** A thing in some place on the screen. */
    private record Thing(int item, Place place, int index) {}
    private static final Thing NOTHING = new Thing(0, null, 0);

    final int[][] hotbars;
    /** The building shape of each slot, a {@link Placing.Family} by number. */
    final int[][] families = new int[ROWS][COLUMNS];
    int[] shapes() { return Arrays.stream(families[row]).map(f -> Placing.Family.of(f).shape()).toArray(); }
    private void put(int r, int i, int item) { if (hotbars[r][i] != item) families[r][i] = 0; hotbars[r][i] = item; }
    private final Consumer<ToServer> send;
    /** Runs when a click hits something. */
    Runnable clicked = () -> { };
    /** Which hotbar is in use, and which slot of it. */
    int row, slot;
    private final Map<Integer, Integer> bag = new LinkedHashMap<>();
    private final Parts parts = new Parts();
    private Sort sort = Sort.FOUND; private int bagPage, listPage, which; private boolean craftableOnly, chosen, typing, uses, free = true; private Kind kind;
    private String search = ""; private int shown, held;
    private final Deque<Integer> history = new ArrayDeque<>();
    private String note = "";
    /** The chest being looked into, or null, and whether it is in view instead of a recipe. */
    private ToClient.Chest chest; private boolean inside; private int chestPage;
    /** The same for a furnace; never both. */
    private ToClient.Furnace furnace;

    private final ClientWorld cw;
    /** The best graded piece in the bag, or 0. */
    int finest() { return bag.keySet().stream().filter(i -> cw.piece(i) != null).max(Comparator.comparing(i -> cw.piece(i).grade())).orElse(0); }
    /** What is said about a graded piece, against the best other one of its kind in the bag. */
    private void about(Ui ui, int item, float mx, float my) {
        jaffa.core.loot.Gear.Piece p = cw.piece(item), than = bag.keySet().stream().filter(i -> i != item && cw.piece(i) != null && cw.piece(i).base().slot == p.base().slot).map(cw::piece).max(Comparator.comparing(jaffa.core.loot.Gear.Piece::grade)).orElse(null);
        Tips.gear(ui, item, p, than, 0, List.of(cw.gear.get(item).story()), mx, my);
    }
    Screen(ClientWorld cw, int[][] hotbars, Consumer<ToServer> send) { this.cw = cw; this.hotbars = hotbars; this.send = send; }

    /** In survival the list starts with what can be made now, until the player chooses otherwise. */
    void mode(Mode m) { free = m.free(); if (!chosen) { craftableOnly = m == Mode.SURVIVAL; listed = null; } }
    void bag(int[] items, int[] counts) { listed = null; bag.clear(); for (int i = 0; i < items.length; i++) bag.put(items[i], counts[i]); }
    Map<Integer, Integer> bag() { return bag; }
    boolean looksInside() { return chest != null || furnace != null; }
    int count(int item) { return bag.getOrDefault(item, 0); }
    void note(String text) { note = text; }
    void open() { held = 0; typing = false; note = ""; chest = null; furnace = null; inside = false; }
    void chest(ToClient.Chest c) { if (c.open()) { inside = true; chestPage = 0; furnace = null; } else if (chest == null || chest.x() != c.x() || chest.y() != c.y() || chest.z() != c.z()) return; chest = c; }
    void furnace(ToClient.Furnace f) { if (f.open()) { inside = true; chest = null; } else if (furnace == null || furnace.x() != f.x() || furnace.y() != f.y() || furnace.z() != f.z()) return; furnace = f; }
    private void stow(int item, int n, boolean in) { if (n > 0 && furnace != null) send.accept(new ToServer.Stow(furnace.x(), furnace.y(), furnace.z(), item, n, in)); else if (n > 0) send.accept(new ToServer.Stow(chest.x(), chest.y(), chest.z(), item, n, in)); }
    boolean typing() { return typing; }

    // ---- input ----

    void mouse(float x, float y) { parts.mouse(x, y); }
    /** The arrow keys: on to the next thing on that side. */
    void move(int dx, int dy) { parts.move(dx, dy); }
    private Thing under() { Parts.Spot s = parts.under(); return s != null && s.what() instanceof Thing t ? t : NOTHING; }

    /** Button 0 is left, 1 right, 2 middle. */
    void click(int button, boolean shift) {
        typing = false; Parts.Spot at = parts.under(); Thing s = under();
        if (at == null) { held = 0; return; }
        if (at.click() != null || s.item != 0 || held != 0 && s.place != null) clicked.run();
        if (at.click() != null) { at.click().run(); return; } if (s.place == null) return;
        switch (s.place) {
            case HOTBAR -> { int[] bar = hotbars[s.index / COLUMNS]; int i = s.index % COLUMNS, was = bar[i]; if (button == 0) { put(s.index / COLUMNS, i, held); held = was; } else if (was != 0) show(was, false); }
            case CHEST -> { if (button == 0) stow(s.item, shift ? 1 << 20 : 64, false); else show(s.item, false); }
            case BAG -> { if (shift && inside) stow(s.item, count(s.item), true); else if (shift) quick(s.item); else if (button == 0) held = s.item; else show(s.item, false); }
            case LIST, RECIPE -> { if (shift) send.accept(new ToServer.Give(s.item, 64)); else if (button == 0) show(s.item, false); else held = s.item; }
        }
    }
    /** To the first free slot of the hotbar in use, or over the chosen one. */
    private void quick(int item) {
        int[] bar = hotbars[row]; for (int b : bar) if (b == item) return;
        for (int i = 0; i < COLUMNS; i++) if (bar[i] == 0) { put(row, i, item); return; }
        put(row, slot, item);
    }
    void scroll(double by) {
        Thing s = under(); int d = by < 0 ? 1 : -1;
        if (s.place == Place.BAG || s.place == Place.HOTBAR) bagPage += d; else if (s.place == Place.CHEST) chestPage += d; else if (s.place == Place.RECIPE) which += d; else listPage += d;
    }
    void type(char c) { if (typing && c >= ' ' && search.length() < 18) { search += c; listPage = 0; listed = null; } }

    private void seek() { typing = true; search = ""; listPage = 0; listed = null; }

    enum Key { BACK, ENTER, RECIPE, USES, THROW, SEARCH, CLOSE }
    /** Returns true when the screen should close. */
    boolean key(Key k, boolean shift) {
        if (typing) {
            switch (k) { case BACK -> { if (!search.isEmpty()) search = search.substring(0, search.length() - 1); listPage = 0; listed = null; } case ENTER, CLOSE -> typing = false; default -> { } }
            return false;
        }
        Thing s = under(); int item = s.item;
        switch (k) {
            case BACK -> { if (history.isEmpty() && (chest != null || furnace != null)) inside = true; if (!history.isEmpty()) { shown = history.pop(); which = 0; uses = false; } }
            case RECIPE -> { if (item != 0) show(item, false); }
            case USES -> { if (item != 0) show(item, true); }
            case THROW -> { if (item != 0 && s.place != Place.LIST && count(item) > 0) send.accept(new ToServer.Throw(item, Math.min(count(item), shift ? 64 : 1), true)); }
            case SEARCH -> seek();
            case CLOSE -> { return true; }
            default -> { }
        }
        return false;
    }
    /** Number keys put whatever is under the mouse into that slot. */
    void number(int i) { if (typing) return; Thing s = under(); if (s.item != 0) put(row, i, s.item); else slot = i; }

    void show(int item, boolean usesOfIt) {
        if (item == 0) return;
        inside = false;
        if (shown != 0 && shown != item) { history.push(shown); if (history.size() > 50) history.removeLast(); }
        shown = item; uses = usesOfIt; which = 0;
        if (!uses && found().isEmpty()) { uses = true; if (found().isEmpty()) uses = false; } // things only found in the world open on their uses
    }
    private List<Integer> found() {
        List<Integer> out = new ArrayList<>(); var all = Items.recipes();
        for (int i = 0; i < all.size(); i++) if (uses ? all.get(i).needs().containsKey(shown) : all.get(i).out().item() == shown) out.add(i);
        return out;
    }

    // ---- drawing ----

    /** Left the bag and the bars, in the middle what is being looked at, right everything there is. */
    void draw(Ui ui) {
        parts.begin(ui); float w = ui.width(), h = ui.height(), low = h - FOOT - 2; ui.fill(0, 0, w, h, Theme.SHADE);
        bagSide(ui, low); float list = listSide(ui, low), x = 181, mid = list - x - 7, high = Math.min(low - 3, HIGH); Theme.frame(ui, x - 5, 3, mid + 10, high);
        if (inside && furnace != null) furnace(ui, x, mid); else if (inside && chest != null) contents(ui, x, mid, 3 + high); else recipe(ui, x, mid, 3 + high);
        Theme.strip(ui, 0, h - FOOT, w, FOOT); if (!note.isEmpty()) ui.text(Font.cut(note, w - 12), 6, h - 11, Theme.GOLD); else Theme.hint(ui, fitting(w - 12, "[left] take", "[right] recipe", "[1-9] to the bar", "[Q] throw", "[/] search", "[E] close"), 6, h - 13, Theme.QUIET);
        ui.layer(); float mx = parts.x(), my = parts.y(); if (held != 0) { ui.icon(held, Math.max(0, Math.min(w, mx + 4)), Math.max(0, Math.min(h, my + 4)), 16, 1); ui.layer(); return; }
        Thing s = under(); Parts.Spot at = parts.under();
        if (s.item != 0 && cw.piece(s.item) != null) about(ui, s.item, mx, my); else if (s.item != 0) Tips.thing(ui, s.item, count(s.item), hint(s), mx, my); else if (at != null && at.what() instanceof String t) Tips.words(ui, t, mx, my);
        ui.layer();
    }
    /** As many of these hints as there is room for. */
    private static String fitting(float w, String... parts) { String s = ""; for (String p : parts) { if (Theme.hintWidth(s + p) > w) break; s += p; } return s; }
    private String hint(Thing t) {
        return switch (t.place) {
            case BAG -> "[left] take [Shift] " + (!inside ? "to the bar" : furnace != null ? "to the furnace" : "to the chest"); case CHEST -> furnace != null ? "[left] take" : "[left] take 64 [Shift] all"; case HOTBAR -> "[left] move [right] recipe";
            case LIST, RECIPE -> free ? "[left] recipe [Shift] 64 to the bag" : t.place == Place.LIST ? "[left] recipe [right] take" : "[left] recipe";
        };
    }

    private void slot(Ui ui, float x, float y, int item, Place place, int index, int number, boolean there, int edge) {
        Theme.slot(ui, x, y, SLOT, item != 0, there, parts.over(x, y, SLOT, SLOT), edge);
        if (item != 0) ui.icon(item, place == Place.HOTBAR && Items.block(item).shapeable() ? Placing.Family.of(families[index / COLUMNS][index % COLUMNS]).shape() : 0, x + 8.5f, y + 8.5f, 15, there ? 1 : .5f);
        if (number > 1) ui.count(number, x + SLOT - 2, y + SLOT - 7, Theme.WHITE); parts.spot(x, y, SLOT, SLOT, null, new Thing(item, place, index));
    }

    private void bagSide(Ui ui, float low) {
        int rows = (int) Math.max(FEWEST, Math.min(MOST, (low - 3 - 21 - 2 - ROWS * SLOT - 5) / SLOT)); float x = 7, high = 21 + rows * SLOT; Theme.frame(ui, 3, 3, 9 * SLOT + 7, high);
        List<Integer> items = new ArrayList<>(bag.keySet()); if (sort == Sort.NAME) items.sort(Comparator.comparing(Items::name)); else if (sort == Sort.COUNT) items.sort(Comparator.comparing((Integer i) -> -count(i)));
        int per = COLUMNS * rows, pages = Math.max(1, (items.size() + per - 1) / per); bagPage = Math.floorMod(bagPage, pages); ui.text("Bag", x + 1, 9, Theme.GOLD);
        parts.button(switch (sort) { case FOUND -> "By age"; case NAME -> "By name"; case COUNT -> "By number"; }, x + 24, 6, 60, () -> { sort = Sort.values()[(sort.ordinal() + 1) % 3]; bagPage = 0; }); if (pages > 1) parts.pager(x + 97, 6, 64, bagPage, pages, d -> bagPage += d);
        for (int i = 0; i < per; i++) { int n = bagPage * per + i, item = n < items.size() ? items.get(n) : 0; slot(ui, x + i % 9 * SLOT, 21 + i / 9 * SLOT, item, Place.BAG, n, count(item), true, Theme.EDGE); }
        float y = 3 + high + 2; Theme.frame(ui, 3, y, 9 * SLOT + 7, ROWS * SLOT + 5);
        for (int r = 0; r < ROWS; r++) for (int i = 0; i < COLUMNS; i++) { int item = hotbars[r][i]; slot(ui, x + i * SLOT, y + 3 + r * SLOT, item, Place.HOTBAR, r * COLUMNS + i, count(item), free || count(item) > 0, r != row ? Theme.EDGE : i == slot ? Theme.RED : Theme.LIGHT); }
    }

    /** Returns its left edge. */
    private float listSide(Ui ui, float low) {
        int columns = (int) Math.max(4, Math.min(10, (ui.width() - 330) / SLOT)), rows = (int) ((low - 3 - 38 - 17) / SLOT), per = columns * rows; float w = columns * SLOT - 1, x = ui.width() - w - 7; Theme.frame(ui, x - 4, 3, w + 8, low - 3);
        parts.field(search, "Search", typing, x, 6, w, this::seek); Kind[] k = Kind.values(); float each = (float) Math.floor(w / (k.length + 1));
        for (int i = 0; i <= k.length; i++) {
            boolean can = i == k.length, on = can ? craftableOnly : kind == k[i]; Kind to = can ? null : k[i]; float tx = x + i * each, tw = can ? w - i * each : each; Theme.button(ui, "", tx, 20, tw, 16, on ? Theme.State.ON : parts.over(tx, 20, tw, 16) ? Theme.State.OVER : Theme.State.PLAIN);
            if (can) ui.sign(Font.YES, tx + (float) Math.floor(tw / 2) - 2, 24, Theme.GOOD); else ui.icon(to.icon, tx + tw / 2, 28, 11, 1);
            parts.spot(tx, 20, tw, 16, () -> { if (can) { craftableOnly = !craftableOnly; chosen = true; } else kind = kind == to ? null : to; listPage = 0; listed = null; }, can ? "What you can make" : to.says);
        }
        List<Integer> items = listed(); int pages = Math.max(1, (items.size() + per - 1) / per); listPage = Math.floorMod(listPage, pages); parts.pager(x, low - 16, w, listPage, pages, d -> listPage += d);
        for (int i = 0; i < per && listPage * per + i < items.size(); i++) { int item = items.get(listPage * per + i); slot(ui, x + i % columns * SLOT, 38 + i / columns * SLOT, item, Place.LIST, i, 0, true, item == shown ? Theme.GOLD : Theme.EDGE); }
        if (items.isEmpty()) { List<String> t = Ui.wrap(craftableOnly && search.isEmpty() ? "Nothing yet. The green tick above shows everything." : "Nothing like that.", w - 4); for (int i = 0; i < t.size(); i++) ui.text(t.get(i), x + 2, 42 + i * Ui.LINE, Theme.QUIET); }
        return x - 4;
    }
    private List<Integer> listed;
    List<Integer> listed() {
        if (listed != null) return listed; Set<Integer> can = new HashSet<>(); if (craftableOnly) for (Items.Recipe r : Items.recipes()) if (r.method() == Items.Method.CRAFT && r.affordable(bag)) can.add(r.out().item());
        String q = search.trim().toLowerCase(Locale.ROOT); return listed = Items.all().stream().filter(i -> Ui.nice(Items.name(i)).contains(q) && (kind == null || Kind.of(i) == kind) && (!craftableOnly || can.contains(i))).toList();
    }

    private static void title(Ui ui, int icon, String s, float x, float room) { ui.icon(icon, x + 7, 13, 15, 1); ui.text(Font.cut(s, room - 18), x + 18, 9, Theme.GOLD); }
    private static Theme.State on(boolean yes) { return yes ? Theme.State.PLAIN : Theme.State.OFF; }

    private void contents(Ui ui, float x, float w, float low) {
        int[] items = chest.items(), counts = chest.counts(); String kinds = items.length + (items.length == 1 ? " kind" : " kinds"); title(ui, Items.of(Block.CHEST), "Chest", x, w); if (Ui.width(kinds) < w - 52) ui.right(kinds, x + w, 9, Theme.QUIET);
        Set<Integer> here = new HashSet<>(); for (int i : items) here.add(i); float half = (float) Math.floor((w - 2) / 2);
        parts.button("Take all", x, 21, half, Theme.BUTTON, on(items.length > 0), () -> { for (int i = 0; i < items.length; i++) stow(items[i], counts[i], false); });
        parts.button("Put all", x + half + 2, 21, w - half - 2, Theme.BUTTON, on(!bag.isEmpty()), () -> { for (int i : List.copyOf(bag.keySet())) stow(i, count(i), true); });
        parts.button("Put more of these", x, 36, w, Theme.BUTTON, on(bag.keySet().stream().anyMatch(here::contains)), () -> { for (int i : List.copyOf(bag.keySet())) if (here.contains(i)) stow(i, count(i), true); });
        int columns = (int) Math.min(12, w / SLOT), rows = (int) ((low - 18 - 52) / SLOT), per = columns * rows, pages = Math.max(1, (items.length + per - 1) / per); chestPage = Math.floorMod(chestPage, pages); float gx = x + (float) Math.floor((w - columns * SLOT + 1) / 2);
        for (int i = 0; i < per; i++) { int n = chestPage * per + i; slot(ui, gx + i % columns * SLOT, 52 + i / columns * SLOT, n < items.length ? items[n] : 0, Place.CHEST, n, n < items.length ? counts[n] : 0, true, Theme.EDGE); }
        if (pages > 1) parts.pager(x + (float) Math.floor((w - 64) / 2), low - 17, 64, chestPage, pages, d -> chestPage += d);
    }

    /** What goes in above the fire and fuel below it, what came out on the right. */
    private void furnace(Ui ui, float x, float w) {
        title(ui, Items.of(Block.FURNACE), "Furnace", x, w); int[] items = furnace.items(), counts = furnace.counts(); float mid = x + (float) Math.floor(w / 2), left = mid - 40, right = mid + 22, y = 42, wide = SLOT + 24;
        ui.middle("Goes in", left - 12, wide, y - 11, Theme.QUIET); slot(ui, left, y, items[0], Place.CHEST, 0, counts[0], true, Theme.EDGE); slot(ui, left, y + 40, items[1], Place.CHEST, 1, counts[1], true, Theme.EDGE); ui.middle("Fuel", left - 12, wide, y + 60, Theme.QUIET); ui.middle("Done", right - 12, wide, y + 9, Theme.QUIET); slot(ui, right, y + 20, items[2], Place.CHEST, 2, counts[2], true, Theme.GOLD);
        // The fire burns down, the bar fills up.
        int lit = (int) Math.ceil(furnace.fire() * FLAME.length); for (int i = 0; i < FLAME.length; i++) for (int k = 0; k < 9; k++) if ((FLAME[i] >> 8 - k & 1) != 0) ui.fill(left + 4 + k, y + 20 + i * 1.7f, 1, 1.75f, FLAME.length - i <= lit ? Theme.FIRE : Theme.EDGE); Theme.bar(ui, mid - 16, y + 26, 32, 7, furnace.done(), Theme.TEXT);
        int more = items[1] == 0 ? 0 : (int) ((long) counts[1] * Items.fuel(items[1]) / Items.SMELT_TICKS); boolean burns = furnace.fire() > 0; ui.middle(more > 0 ? "Fuel for " + more + " more" : burns ? "The last fuel burns" : "It needs fuel", x, w, y + 74, more > 0 || burns ? Theme.QUIET : Theme.BAD);
        parts.button("Take what is done", x, y + 88, w, Theme.BUTTON, on(items[2] != 0), () -> stow(furnace.items()[2], furnace.counts()[2], false)); String s = "[Shift] [left] puts things in"; if (Theme.hintWidth(s) > w) s = "[Shift] puts in"; Theme.hint(ui, s, x + (float) Math.floor((w - Theme.hintWidth(s)) / 2), y + 106, Theme.QUIET);
    }
    private static final int[] FLAME = {0b000010000, 0b000110000, 0b000111000, 0b010111000, 0b011111010, 0b011111110, 0b111111110, 0b111111111, 0b111011111, 0b011001110, 0b001000100};

    private void recipe(Ui ui, float x, float w, float low) {
        boolean back = chest != null || furnace != null; String to = chest != null ? "Chest" : "Furnace"; float bw = back ? Ui.width(to) + 10 : 0; if (back) parts.button(to, x + w - bw, 6, bw, () -> inside = true);
        if (shown == 0) { ui.text("Recipes", x + 2, 9, Theme.GOLD); float y = 28; for (String s : Ui.wrap("Click a thing to see how it is made and what it is good for.", w - 4)) { ui.text(s, x + 2, y, Theme.QUIET); y += Ui.LINE; } return; }
        title(ui, shown, Ui.title(Items.name(shown)), x, w - bw - 2); parts.tabs(new String[]{"Made by", "Used in"}, uses ? 1 : 0, x, 21, w, i -> { uses = i == 1; which = 0; }); List<Integer> ways = found();
        if (ways.isEmpty()) { float y = 60; for (String s : Ui.wrap(uses ? "Nothing is made from it yet." : "It is found in the world.", w - 4)) { ui.middle(s, x, w, y, Theme.QUIET); y += Ui.LINE; } return; }
        which = Math.floorMod(which, ways.size()); int id = ways.get(which); Items.Recipe r = Items.recipes().get(id); if (ways.size() > 1) parts.pager(x + (float) Math.floor((w - 70) / 2), 36, 70, which, ways.size(), d -> which += d);
        // The result lies beside the grid, or below it where that is too wide.
        boolean craft = r.method() == Items.Method.CRAFT, status = craft && r.byHand(); int rows = r.grid().length, columns = r.grid()[0].length; boolean wide = w >= columns * SLOT + 38;
        float end = low - 5 - Theme.BUTTON - (status ? 15 : 0), says = !craft ? low - 16 : end - (status ? 23 : 11), across = columns * SLOT + (wide ? 38 : 0), tall = rows * SLOT + (wide ? 0 : 19), gx = x + (float) Math.floor((w - across) / 2), gy = 50 + Math.max(0, (float) Math.floor((says - 50 - tall) / 2));
        Map<Integer, Integer> left = new HashMap<>(bag); List<float[]> signs = new ArrayList<>();
        for (int j = 0; j < rows; j++) for (int i = 0; i < columns; i++) {
            int item = r.grid()[j][i]; if (item == 0) continue; boolean have = left.merge(item, -1, Integer::sum) >= 0; float sx = gx + i * SLOT, sy = gy + j * SLOT; slot(ui, sx, sy, item, Place.RECIPE, 0, 0, have, have ? Theme.GOOD : Theme.BAD); signs.add(new float[]{have ? 1 : 0, sx + 11, sy + 2});
        }
        float ox = wide ? gx + columns * SLOT + 20 : x + (float) Math.floor(w / 2) - 2, oy = wide ? gy + (float) Math.floor((rows - 1) * SLOT / 2f) : gy + rows * SLOT + 1; ui.text("" + Font.TO, ox - 13, oy + 5, Theme.QUIET); slot(ui, ox, oy, r.out().item(), Place.RECIPE, 0, r.out().count(), true, Theme.GOLD);
        ui.layer(); for (float[] s : signs) ui.sign(s[0] > 0 ? Font.YES : Font.NO, s[1], s[2], s[0] > 0 ? Theme.GOOD : Theme.BAD);
        String how = switch (r.method()) { case CRAFT -> r.byHand() ? "By hand or crafters" : "In crafters, " + columns + " by " + rows; case PRESS -> "In a press"; case CRUSH -> "Between crushing wheels"; case SMELT -> "In a furnace"; case DIG -> "By digging"; }; if (r.out().chance() < 1) how += ", last " + Math.round(r.out().chance() * 100) + "%"; ui.middle(Font.cut(how, w), x, w, says, Theme.QUIET);
        if (!craft) return; int most = Integer.MAX_VALUE, lack = 0, lacks = 0, kinds = 0; for (var e : r.needs().entrySet()) { most = Math.min(most, count(e.getKey()) / e.getValue()); int miss = e.getValue() - count(e.getKey()); if (miss > 0 && kinds++ == 0) { lack = e.getKey(); lacks = miss; } }
        if (status) ui.middle(Font.cut(most > 0 ? "Enough for " + Font.count(most) : "Missing " + lacks + " " + Ui.nice(Items.name(lack)) + (kinds > 1 ? ", more" : ""), w), x, w, says + 11, most > 0 ? Theme.GOOD : Theme.BAD); float half = (float) Math.floor((w - 2) / 2);
        if (r.byHand()) { parts.button("Make one", x, end, half, Theme.BUTTON, on(most > 0), () -> send.accept(new ToServer.Craft(id, 1, false))); parts.button(most > 1 ? "Make " + Math.min(64, most) : "Make all", x + half + 2, end, w - half - 2, Theme.BUTTON, on(most > 0), () -> send.accept(new ToServer.Craft(id, 64, false))); }
        parts.button("Fill crafters", x, low - 5 - Theme.BUTTON, w, Theme.BUTTON, on(most > 0), () -> send.accept(new ToServer.Craft(id, 1, true)));
    }
}
