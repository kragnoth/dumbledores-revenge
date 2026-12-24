package jaffa.client;

import jaffa.core.*;
import java.util.*;
import java.util.function.Consumer;

/**
 * The inventory: the bag and hotbars on the left, the recipe of whatever was clicked in the middle, and everything that exists on
 * the right. Knows nothing about OpenGL or the window, so tests can click through it.
 */
final class Screen {
    static final int ROWS = 4, COLUMNS = 9;
    private static final int SLOT = 18, BAG_ROWS = 5, INK = 0xFFE9E2D2, DIM = 0xFF9A8F7E, GOLD = 0xFFF0C050, RED = 0xFFE0604A, GREEN = 0xFF9CCB5A;
    private enum Sort { FOUND, NAME, COUNT }
    private enum Place { BAG, LIST, RECIPE, HOTBAR, CHEST }
    /** Something on the screen that reacts to the mouse. */
    private record Spot(float x, float y, float w, float h, int item, Place place, int index, Runnable click) {
        boolean has(float mx, float my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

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
    private List<Spot> spots = new ArrayList<>();
    private float mx, my;
    private Sort sort = Sort.FOUND; private int bagPage, listPage, which; private boolean craftableOnly, typing, uses;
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
    Screen(ClientWorld cw, int[][] hotbars, Consumer<ToServer> send) { this.cw = cw; this.hotbars = hotbars; this.send = send; }

    void bag(int[] items, int[] counts) { bag.clear(); for (int i = 0; i < items.length; i++) bag.put(items[i], counts[i]); }
    int count(int item) { return bag.getOrDefault(item, 0); }
    void note(String text) { note = text; }
    void open() { held = 0; typing = false; note = ""; chest = null; furnace = null; inside = false; }
    void chest(ToClient.Chest c) { if (c.open()) { inside = true; chestPage = 0; furnace = null; } else if (chest == null || chest.x() != c.x() || chest.y() != c.y() || chest.z() != c.z()) return; chest = c; }
    void furnace(ToClient.Furnace f) { if (f.open()) { inside = true; chest = null; } else if (furnace == null || furnace.x() != f.x() || furnace.y() != f.y() || furnace.z() != f.z()) return; furnace = f; }
    private void stow(int item, int n, boolean in) { if (n > 0 && furnace != null) send.accept(new ToServer.Stow(furnace.x(), furnace.y(), furnace.z(), item, n, in)); else if (n > 0) send.accept(new ToServer.Stow(chest.x(), chest.y(), chest.z(), item, n, in)); }
    boolean typing() { return typing; }

    // ---- input ----

    void mouse(float x, float y) { mx = x; my = y; }
    private Spot under() { for (int i = spots.size() - 1; i >= 0; i--) if (spots.get(i).has(mx, my)) return spots.get(i); return null; }

    /** Button 0 is left, 1 right, 2 middle. */
    void click(int button, boolean shift) {
        typing = false; Spot s = under();
        if (s == null) { held = 0; return; }
        if (s.click != null || s.item != 0 || held != 0) clicked.run();
        if (s.click != null) { s.click.run(); return; }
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
        Spot s = under(); int d = by < 0 ? 1 : -1;
        if (s != null && (s.place == Place.BAG || s.place == Place.HOTBAR)) bagPage += d; else if (s != null && s.place == Place.CHEST) chestPage += d; else if (s != null && s.place == Place.RECIPE) which += d; else listPage += d;
    }
    void type(char c) { if (typing && c >= ' ' && search.length() < 18) { search += c; listPage = 0; } }

    enum Key { BACK, ENTER, RECIPE, USES, THROW, SEARCH, CLOSE }
    /** Returns true when the screen should close. */
    boolean key(Key k, boolean shift) {
        if (typing) {
            switch (k) { case BACK -> { if (!search.isEmpty()) search = search.substring(0, search.length() - 1); listPage = 0; } case ENTER, CLOSE -> typing = false; default -> { } }
            return false;
        }
        Spot s = under(); int item = s == null ? 0 : s.item;
        switch (k) {
            case BACK -> { if (history.isEmpty() && (chest != null || furnace != null)) inside = true; if (!history.isEmpty()) { shown = history.pop(); which = 0; uses = false; } }
            case RECIPE -> { if (item != 0) show(item, false); }
            case USES -> { if (item != 0) show(item, true); }
            case THROW -> { if (item != 0 && s.place != Place.LIST && count(item) > 0) send.accept(new ToServer.Throw(item, Math.min(count(item), shift ? 64 : 1), true)); }
            case SEARCH -> { typing = true; search = ""; listPage = 0; }
            case CLOSE -> { return true; }
            default -> { }
        }
        return false;
    }
    /** Number keys put whatever is under the mouse into that slot. */
    void number(int i) { if (typing) return; Spot s = under(); if (s != null && s.item != 0) put(row, i, s.item); else slot = i; }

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

    void draw(Ui ui) {
        spots = new ArrayList<>(); float w = ui.width(), h = ui.height();
        ui.fill(0, 0, w, h, 0x90000000);
        bagSide(ui); float list = listSide(ui); float mid = Math.max(60, list - 176 - 8); if (inside && furnace != null) furnace(ui, 176, mid); else if (inside) contents(ui, 176, mid); else recipe(ui, 176, mid);
        ui.text(note.isEmpty() ? "R RECIPE  U USES  1-9 TO HOTBAR  Q THROW" : note, 6, h - 10, note.isEmpty() ? DIM : GOLD);
        ui.layer();
        if (held != 0) ui.icon(held, mx + 4, my + 4, 15, 1);
        Spot s = under();
        if (s != null && s.item != 0 && held == 0) {
            if (cw.piece(s.item) != null) { about(ui, s.item, w, h); ui.layer(); return; }
            String name = Ui.nice(Items.name(s.item)) + (s.place == Place.LIST ? "" : count(s.item) > 0 ? "  " + count(s.item) + " IN BAG" : ""), hint = switch (s.place) { case BAG -> inside ? furnace != null ? "CLICK TAKE  SHIFT TO FURNACE" : "CLICK TAKE  SHIFT TO CHEST" : "CLICK TAKE  SHIFT TO BAR"; case CHEST -> "CLICK 64  SHIFT ALL"; case HOTBAR -> "CLICK TO MOVE"; default -> "RIGHT TAKE  SHIFT 64 TO BAG"; };
            float tw = Math.max(Ui.width(name), Ui.width(hint)) + 8, x = Math.min(mx + 10, w - tw - 2), y = my > h - 40 ? my - 26 : my + 12;
            ui.panel(x, y, tw, 23); ui.text(name, x + 4, y + 4, INK); ui.text(hint, x + 4, y + 13, DIM);
        }
        ui.layer();
    }

    /** Everything there is to say about a graded piece, wrapped: first what it does, then its story. */
    private List<jaffa.core.loot.GearText.Line> lines(int item, int letters) {
        List<jaffa.core.loot.GearText.Line> all = new ArrayList<>(jaffa.core.loot.GearText.digger(cw.piece(item))), out = new ArrayList<>();
        for (String s : cw.gear.get(item).story()) all.add(new jaffa.core.loot.GearText.Line(s, GOLD));
        for (var l : all) { StringBuilder row = new StringBuilder(); for (String word : l.text().split(" ")) { if (row.length() > 0 && row.length() + 1 + word.length() > letters) { out.add(new jaffa.core.loot.GearText.Line(row.toString(), l.colour())); row = new StringBuilder("  "); } else if (row.length() > 0) row.append(' '); row.append(word); } out.add(new jaffa.core.loot.GearText.Line(row.toString(), l.colour())); }
        return out;
    }
    private void about(Ui ui, int item, float w, float h) {
        var all = lines(item, 34); float tw = 0; for (var l : all) tw = Math.max(tw, Ui.width(l.text())); tw += 8; float th = 6 + all.size() * 10, x = Math.min(mx + 10, w - tw - 2), y = Math.max(2, Math.min(my + 12, h - th - 2));
        ui.panel(x, y, tw, th); for (int i = 0; i < all.size(); i++) ui.text(all.get(i).text(), x + 4, y + 4 + i * 10, all.get(i).colour());
    }

    private void slot(Ui ui, float x, float y, int item, Place place, int index, int number, float alpha, int frame) {
        boolean over = mx >= x && mx < x + SLOT && my >= y && my < y + SLOT;
        ui.fill(x, y, SLOT - 1, SLOT - 1, frame); ui.fill(x + 1, y + 1, SLOT - 3, SLOT - 3, over ? 0xFF57493A : 0xFF2B2622);
        if (item != 0) ui.icon(item, place == Place.HOTBAR && Items.block(item).shapeable() ? Placing.Family.of(families[index / COLUMNS][index % COLUMNS]).shape() : 0, x + 8.5f, y + 8.5f, 14, alpha);
        if (number > 1) { String s = number > 999 ? number / 1000 + "K" : "" + number; ui.text(s, x + SLOT - 2 - Ui.width(s), y + SLOT - 9, 0xFFFFFFFF); }
        spots.add(new Spot(x, y, SLOT, SLOT, item, place, index, null));
    }
    private void button(Ui ui, String label, float x, float y, float w, boolean on, Runnable click) {
        boolean over = mx >= x && mx < x + w && my >= y && my < y + 11;
        ui.fill(x, y, w, 11, on ? 0xFF8A5A24 : over ? 0xFF57493A : 0xFF3A322B); ui.text(label, x + (w - Ui.width(label)) / 2, y + 2, on || over ? 0xFFFFFFFF : INK);
        spots.add(new Spot(x, y, w, 11, 0, null, 0, click));
    }

    private void bagSide(Ui ui) {
        ui.panel(4, 3, 9 * SLOT + 4, 100 + 11);
        List<Integer> items = new ArrayList<>(bag.keySet());
        if (sort == Sort.NAME) items.sort(Comparator.comparing(Items::name)); else if (sort == Sort.COUNT) items.sort(Comparator.comparing((Integer i) -> -count(i)));
        int per = COLUMNS * BAG_ROWS, pages = Math.max(1, (items.size() + per - 1) / per); bagPage = Math.floorMod(bagPage, pages);
        ui.text("BAG", 7, 7, GOLD);
        button(ui, "BY " + sort, 30, 5, 58, false, () -> { sort = Sort.values()[(sort.ordinal() + 1) % 3]; bagPage = 0; });
        pager(ui, 98, 5, bagPage, pages, d -> bagPage += d);
        for (int i = 0; i < per; i++) { int n = bagPage * per + i, item = n < items.size() ? items.get(n) : 0; slot(ui, 6 + i % 9 * SLOT, 20 + i / 9 * SLOT, item, Place.BAG, n, count(item), 1, 0xFF4A4037); }
        ui.panel(4, 119, 9 * SLOT + 4, ROWS * SLOT + 3);
        for (int r = 0; r < ROWS; r++) for (int i = 0; i < COLUMNS; i++) slot(ui, 6 + i * SLOT, 121 + r * SLOT, hotbars[r][i], Place.HOTBAR, r * COLUMNS + i, count(hotbars[r][i]), 1, r != row ? 0xFF4A4037 : i == slot ? RED : 0xFFB08A4A);
    }
    private void pager(Ui ui, float x, float y, int page, int pages, java.util.function.IntConsumer turn) {
        button(ui, "<", x, y, 11, false, () -> turn.accept(-1)); String s = page + 1 + "/" + pages; ui.text(s, x + 13 + (30 - Ui.width(s)) / 2, y + 2, INK); button(ui, ">", x + 45, y, 11, false, () -> turn.accept(1));
    }

    /** Returns its left edge. */
    private float listSide(Ui ui) {
        int columns = (int) Math.max(4, Math.min(9, (ui.width() - 304) / SLOT)), rows = (int) ((ui.height() - 32 - 30) / SLOT), per = columns * rows; float x = ui.width() - 6 - columns * SLOT;
        ui.panel(x - 2, 3, columns * SLOT + 4, ui.height() - 18);
        boolean blink = typing && System.currentTimeMillis() / 400 % 2 == 0; float w = columns * SLOT - 1;
        ui.fill(x, 5, w, 11, typing ? 0xFF000000 : 0xFF2B2622); String s = search + (blink ? "_" : ""); int fit = (int) (w / Ui.ADVANCE) - 1;
        ui.text(s.isEmpty() ? "SEARCH" : s.substring(Math.max(0, s.length() - fit)), x + 2, 7, search.isEmpty() && !typing ? DIM : INK);
        spots.add(new Spot(x, 5, w, 11, 0, null, 0, () -> { typing = true; search = ""; listPage = 0; }));
        List<Integer> items = listed(); int pages = Math.max(1, (items.size() + per - 1) / per); listPage = Math.floorMod(listPage, pages);
        button(ui, "CAN MAKE", x, 18, w, craftableOnly, () -> { craftableOnly = !craftableOnly; listPage = 0; });
        pager(ui, x + (w - 56) / 2, ui.height() - 28, listPage, pages, d -> listPage += d);
        for (int i = 0; i < per && listPage * per + i < items.size(); i++) { int item = items.get(listPage * per + i); slot(ui, x + i % columns * SLOT, 32 + i / columns * SLOT, item, Place.LIST, i, 0, 1, item == shown ? GOLD : 0xFF2B2622); }
        if (items.isEmpty()) ui.text("NOTHING", x + 2, 38, DIM);
        return x - 2;
    }
    List<Integer> listed() {
        Set<Integer> can = new HashSet<>(); if (craftableOnly) for (Items.Recipe r : Items.recipes()) if (r.method() == Items.Method.CRAFT && r.affordable(bag)) can.add(r.out().item());
        String q = search.trim().toLowerCase(Locale.ROOT);
        return Items.all().stream().filter(i -> Ui.nice(Items.name(i)).contains(q) && (!craftableOnly || can.contains(i))).toList();
    }

    private void contents(Ui ui, float x, float w) {
        ui.panel(x - 2, 3, w + 2, ui.height() - 18); ui.icon(Items.of(Block.CHEST), x + 8, 11, 13, 1); ui.text("CHEST", x + 18, 8, GOLD);
        float half = (w - 6) / 2; int[] items = chest.items(), counts = chest.counts();
        button(ui, "TAKE ALL", x + 1, 20, half, false, () -> { for (int i = 0; i < items.length; i++) stow(items[i], counts[i], false); });
        button(ui, "PUT ALL", x + 3 + half, 20, half, false, () -> { for (int i : List.copyOf(bag.keySet())) stow(i, count(i), true); });
        int columns = (int) ((w - 2) / SLOT), rows = (int) Math.min(8, (ui.height() - 15 - 34 - 14) / SLOT), per = columns * rows, pages = Math.max(1, (items.length + per - 1) / per); chestPage = Math.floorMod(chestPage, pages); float gx = x + (w - 2 - columns * SLOT) / 2;
        for (int i = 0; i < per; i++) { int n = chestPage * per + i; slot(ui, gx + i % columns * SLOT, 34 + i / columns * SLOT, n < items.length ? items[n] : 0, Place.CHEST, n, n < items.length ? counts[n] : 0, 1, 0xFF6B5A45); }
        pager(ui, x + (w - 56) / 2, ui.height() - 28, chestPage, pages, d -> chestPage += d);
    }

    /** What goes in above the fire and fuel below it, what came out on the right. */
    private void furnace(Ui ui, float x, float w) {
        ui.panel(x - 2, 3, w + 2, ui.height() - 18); ui.icon(Items.of(Block.FURNACE), x + 8, 11, 13, 1); ui.text("FURNACE", x + 18, 8, GOLD);
        int[] items = furnace.items(), counts = furnace.counts(); float left = x + w / 2 - 34, right = x + w / 2 + 17, y = 44;
        slot(ui, left, y, items[0], Place.CHEST, 0, counts[0], 1, 0xFF6B5A45); slot(ui, left, y + 42, items[1], Place.CHEST, 1, counts[1], 1, 0xFF6B5A45); slot(ui, right, y + 21, items[2], Place.CHEST, 2, counts[2], 1, GOLD);
        // The fire burns down, the bar fills up.
        ui.fill(left + 3, y + 21, 11, 18, 0xFF2B2622); float fire = 18 * furnace.fire(); ui.fill(left + 3, y + 21 + 18 - fire, 11, fire, 0xFFF08A24); ui.fill(left + 21, y + 28, 26, 5, 0xFF2B2622); ui.fill(left + 21, y + 28, 26 * furnace.done(), 5, 0xFFE9E2D2);
        button(ui, "TAKE WHAT IS DONE", x + 1, 116, w - 4, false, () -> stow(furnace.items()[2], furnace.counts()[2], false));
        String[] t = {"SHIFT+CLICK IN", "THE BAG PUTS", "THINGS IN."}; for (int i = 0; i < t.length; i++) ui.text(t[i], x + 4, 134 + i * 11, DIM);
    }

    private void recipe(Ui ui, float x, float w) {
        ui.panel(x - 2, 3, w + 2, ui.height() - 18);
        if (chest != null) button(ui, "CHEST", x + w - 36, 6, 33, false, () -> inside = true); else if (furnace != null) button(ui, "FIRE", x + w - 36, 6, 33, false, () -> inside = true);
        if (shown == 0) { String[] t = {"CLICK A THING", "TO SEE HOW IT", "IS MADE AND", "WHAT IT IS", "GOOD FOR."}; for (int i = 0; i < t.length; i++) ui.text(t[i], x + 4, 40 + i * 11, DIM); return; }
        if (cw.piece(shown) != null) {
            ui.icon(shown, x + w / 2 - 1, 32, 32, 1); var all = lines(shown, (int) ((w - 8) / Ui.ADVANCE)); for (int i = 0; i < all.size(); i++) ui.text(all.get(i).text(), x + 3, 56 + i * 10, all.get(i).colour()); return;
        }
        String name = Ui.nice(Items.name(shown)); int fit = (int) ((w - (chest == null && furnace == null ? 18 : 56)) / Ui.ADVANCE); ui.icon(shown, x + 8, 11, 13, 1); ui.text(name.length() > fit ? name.substring(0, Math.max(1, fit)) : name, x + 18, 8, GOLD);
        float half = (w - 6) / 2; button(ui, "MADE BY", x + 1, 20, half, !uses, () -> { uses = false; which = 0; }); button(ui, "USED IN", x + 3 + half, 20, half, uses, () -> { uses = true; which = 0; });
        List<Integer> ways = found();
        if (ways.isEmpty()) { ui.text(uses ? "NO RECIPE" : "FOUND IN", x + 4, 60, DIM); ui.text(uses ? "USES IT YET." : "THE WORLD.", x + 4, 71, DIM); return; }
        which = Math.floorMod(which, ways.size()); int id = ways.get(which); Items.Recipe r = Items.recipes().get(id);
        if (ways.size() > 1) pager(ui, x + (w - 56) / 2, 34, which, ways.size(), d -> which += d);
        int rows = r.grid().length, columns = r.grid()[0].length; float gx = x + (w - columns * SLOT) / 2, gy = 48 + (90 - rows * SLOT) / 2f;
        Map<Integer, Integer> left = new HashMap<>(bag);
        for (int gyi = 0; gyi < rows; gyi++) for (int gxi = 0; gxi < columns; gxi++) {
            int item = r.grid()[gyi][gxi]; if (item == 0) continue;
            boolean have = left.merge(item, -1, Integer::sum) >= 0;
            slot(ui, gx + gxi * SLOT, gy + gyi * SLOT, item, Place.RECIPE, 0, 0, have ? 1 : .55f, have ? GREEN : 0xFF7A3A30);
        }
        String how = switch (r.method()) { case CRAFT -> r.byHand() ? "BY HAND OR CRAFTERS" : "IN CRAFTERS"; case PRESS -> "IN A PRESS"; case CRUSH -> "CRUSHING WHEELS"; case SMELT -> "IN A FURNACE"; case DIG -> "BY DIGGING"; };
        ui.text(how, x + (w - Ui.width(how)) / 2, 141, DIM);
        ui.text("GIVES", x + w / 2 - 38, 157, INK); slot(ui, x + w / 2 - 4, 152, r.out().item(), Place.RECIPE, 0, r.out().count(), 1, GOLD);
        if (r.out().chance() < 1) { String c = "LAST ONE " + Math.round(r.out().chance() * 100) + "%"; ui.text(c, x + (w - Ui.width(c)) / 2, 173, DIM); }
        if (r.method() != Items.Method.CRAFT) return;
        if (r.byHand()) { button(ui, "MAKE ONE", x + 1, 174, half, false, () -> send.accept(new ToServer.Craft(id, 1, false))); button(ui, "MAKE ALL", x + 3 + half, 174, half, false, () -> send.accept(new ToServer.Craft(id, 64, false))); }
        button(ui, "FILL CRAFTERS", x + 1, 188, w - 4, false, () -> send.accept(new ToServer.Craft(id, 1, true)));
    }
}
