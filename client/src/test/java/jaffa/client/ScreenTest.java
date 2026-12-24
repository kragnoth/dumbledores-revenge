package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import org.junit.jupiter.api.*;

class ScreenTest {
    /** Remembers where things were drawn, and that nothing left the screen. */
    private static final class Paper implements Ui {
        final Map<String, float[]> words = new LinkedHashMap<>(); final Map<Integer, List<float[]>> icons = new HashMap<>(); final float w, h;
        Paper(float w, float h) { this.w = w; this.h = h; }
        public float width() { return w; } public float height() { return h; } public void layer() { }
        public void fill(float x, float y, float fw, float fh, int c) { assertTrue(x >= 0 && y >= 0 && x + fw <= w && y + fh <= h, "box outside: " + x + "," + y + " " + fw + "x" + fh); }
        public void text(String s, float x, float y, int c) { words.put(s, new float[]{x, y}); assertTrue(x >= 0 && x + Ui.width(s) <= w && y + 7 <= h, "text outside: " + s); }
        public void icon(int i, float x, float y, float s, float a) { icons.computeIfAbsent(i, k -> new ArrayList<>()).add(new float[]{x, y}); }
    }
    private static final int PLANKS = Items.of(Block.PLANKS), LOG = Items.of(Block.LOG), PRESS = Items.of(Block.PRESS), PLATE = Items.of(Items.Material.IRON_PLATE);
    private final List<ToServer> sent = new ArrayList<>(); private final Screen s = new Screen(new int[4][9], sent::add); private Paper p;
    private void draw() { p = new Paper(398, 224); s.draw(p); }
    private void word(String w, boolean shift) { draw(); float[] at = p.words.get(w); assertNotNull(at, w + " not in " + p.words.keySet()); s.mouse(at[0] + 2, at[1] + 2); s.click(0, shift); draw(); }
    /** The n-th drawing of this thing, left to right by drawing order. */
    private void thing(int item, int n, int button, boolean shift) { draw(); float[] at = p.icons.get(item).get(n); s.mouse(at[0], at[1]); s.click(button, shift); draw(); }

    @Test void searchShowsARecipeAndHandCraftingAsksTheServer() {
        s.bag(new int[]{LOG}, new int[]{5}); word("SEARCH", false); assertTrue(s.typing()); for (char c : "plank".toCharArray()) s.type(c);
        assertEquals(List.of(PLANKS), s.listed()); draw(); assertFalse(s.key(Screen.Key.CLOSE, false)); assertFalse(s.typing());
        thing(PLANKS, 0, 0, false); word("MAKE ONE", false); ToServer.Craft c = (ToServer.Craft) sent.getLast();
        assertEquals(PLANKS, Items.recipes().get(c.recipe()).out().item()); assertFalse(c.crafters()); word("FILL CRAFTERS", false); assertTrue(((ToServer.Craft) sent.getLast()).crafters());
    }
    @Test void canMakeListsOnlyWhatTheBagAllows() {
        word("CAN MAKE", false); assertEquals(List.of(), s.listed());
        s.bag(new int[]{LOG, Items.of(Items.Material.IRON_INGOT)}, new int[]{1, 2}); assertEquals(Set.of(PLANKS, Items.of(Block.SHAFT), PLATE, Items.of(Items.Material.SHEARS)), new HashSet<>(s.listed()));
    }
    @Test void thingsMoveFromTheBagToTheHotbars() {
        s.bag(new int[]{LOG, PLATE}, new int[]{5, 1200}); thing(LOG, 0, 0, false); s.mouse(6 + 18 * 3 + 5, 121 + 18 + 5); s.click(0, false); assertEquals(LOG, s.hotbars[1][3]);
        thing(PLATE, 0, 0, true); assertEquals(PLATE, s.hotbars[0][0]); draw(); float[] at = p.icons.get(LOG).get(0); s.mouse(at[0], at[1]); s.number(6); assertEquals(LOG, s.hotbars[0][6]);
        assertTrue(p.words.containsKey("1K")); s.key(Screen.Key.THROW, true); assertEquals(new ToServer.Throw(LOG, 5, true), sent.getLast());
    }
    @Test void ingredientsLeadOnAndBackspaceReturns() {
        s.show(PRESS, false); draw(); assertTrue(p.words.containsKey("press")); thing(PLATE, 0, 0, false); assertTrue(p.words.containsKey("iron plate")); assertFalse(p.words.containsKey("IN A PRESS"), "by hand comes first");
        s.key(Screen.Key.BACK, false); draw(); assertTrue(p.words.containsKey("press")); s.show(Items.of(Block.SANDSTONE), false); draw(); assertTrue(p.words.containsKey("IN A PRESS")); s.show(Items.of(Block.GRASS), false); draw();
    }
    @Test void everythingFitsOnEveryLookAndEveryRecipeOpens() {
        int[] all = Items.all().stream().mapToInt(i -> i).toArray(); int[] many = new int[all.length]; Arrays.fill(many, 77777); s.bag(all, many);
        for (float[] size : new float[][]{{398, 224}, {427, 240}, {380, 285}, {560, 240}}) for (int item : all) for (boolean uses : new boolean[]{false, true}) { s.show(item, uses); s.scroll(-1); s.draw(new Paper(size[0], size[1])); s.chest(new ToClient.Chest(0, 0, 0, all, many, true)); s.draw(new Paper(size[0], size[1])); }
        assertTrue(s.key(Screen.Key.CLOSE, false));
    }
    @Test void aChestTakesAndGives() {
        s.bag(new int[]{LOG, PLATE}, new int[]{5, 3}); s.open(); s.chest(new ToClient.Chest(1, 2, 3, new int[]{PRESS}, new int[]{200}, true)); draw();
        thing(PRESS, 1, 0, false); assertEquals(new ToServer.Stow(1, 2, 3, PRESS, 64, false), sent.getLast()); thing(LOG, 0, 0, true); assertEquals(new ToServer.Stow(1, 2, 3, LOG, 5, true), sent.getLast());
        word("PUT ALL", false); assertEquals(new ToServer.Stow(1, 2, 3, PLATE, 3, true), sent.getLast()); word("TAKE ALL", false); assertEquals(new ToServer.Stow(1, 2, 3, PRESS, 200, false), sent.getLast());
        s.show(LOG, false); word("CHEST", false); assertTrue(p.words.containsKey("TAKE ALL")); s.chest(new ToClient.Chest(9, 9, 9, new int[0], new int[0], false)); draw(); assertTrue(p.words.containsKey("200"));
    }
    @Test void consoleCompletesCommandsItemsAndPlaces() {
        Console c = new Console(List.of("/give ITEM COUNT", "/visit PLACE")); c.open("/g"); c.complete(); assertEquals("/give ", c.input); c.type('i'); for (char k : "ron_pl".toCharArray()) c.type(k); c.complete(); assertEquals("/give iron_plate ", c.input);
        assertEquals("/give iron_plate", c.enter()); assertFalse(c.open()); c.open(""); c.recall(-1); assertEquals("/give iron_plate", c.input); c.input = "/visit volc"; c.complete(); assertEquals("/visit volcano ", c.input);
    }
    @Test void theFurnaceTakesFromTheBagAndGivesWhatIsDone() {
        int lump = Items.of(Items.Material.TIN_LUMP), ingot = Items.of(Items.Material.TIN_INGOT), coal = Items.of(Items.Material.COAL); s.bag(new int[]{lump}, new int[]{7});
        s.furnace(new ToClient.Furnace(1, 2, 3, new int[]{0, coal, ingot}, new int[]{0, 4, 9}, .5f, .25f, false)); draw(); assertFalse(p.words.containsKey("FURNACE"), "not opened yet");
        s.furnace(new ToClient.Furnace(1, 2, 3, new int[]{0, coal, ingot}, new int[]{0, 4, 9}, .5f, .25f, true)); thing(lump, 0, 0, true); assertEquals(new ToServer.Stow(1, 2, 3, lump, 7, true), sent.getLast());
        word("TAKE WHAT IS DONE", false); assertEquals(new ToServer.Stow(1, 2, 3, ingot, 9, false), sent.getLast());
        s.furnace(new ToClient.Furnace(9, 9, 9, new int[3], new int[3], 0, 0, false)); word("TAKE WHAT IS DONE", false); assertEquals(1, ((ToServer.Stow) sent.getLast()).x(), "another furnace does not get in the way");
    }
    @Test void theTravelBookHasAStampForEveryKindAndStaysOnThePage() {
        for (Landmark.Kind k : Landmark.Kind.values()) { List<String> r = Album.STAMPS.get(k); assertNotNull(r, k + " has no stamp"); for (String row : r) assertTrue(row.matches("[.#+]{16}"), k + ": " + row); for (String n : Album.name(k)) assertTrue(Ui.width(n) <= 64, n); }
        assertEquals(Landmark.Kind.values().length, new HashSet<>(Album.STAMPS.values()).size(), "all different");
        Map<Landmark.Kind, TravelBook.Page> pages = new LinkedHashMap<>(); p = new Paper(380, 210); Album.draw(p, pages); assertTrue(p.words.containsKey("0 OF 10")); assertEquals(2, p.words.size(), "empty frames give nothing away");
        for (Landmark.Kind k : Landmark.Kind.values()) pages.put(k, new TravelBook.Page(k.ordinal() % 9 - 1, k.ordinal() % 2 == 0)); p = new Paper(380, 210); Album.draw(p, pages); assertTrue(p.words.containsKey("5 OF 10"));
    }
    @Test void farShapesGrowFromTheHazeAndEndWithIt() {
        assertEquals(0, Horizon.strength(80, 88, 155)); assertEquals(0, Horizon.strength(Skyline.RANGE, 88, 155)); assertTrue(Horizon.strength(160, 88, 155) > .7); double before = 0;
        for (int d = 88; d <= 155; d++) { double a = Horizon.strength(d, 88, 155); assertTrue(a >= before); before = a; } for (int d = 156; d < Skyline.RANGE; d++) { double a = Horizon.strength(d, 88, 155); assertTrue(a <= before + 1e-6 && before - a < .03, "no jumps at " + d); before = a; }
    }
}
