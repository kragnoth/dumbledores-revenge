package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import org.junit.jupiter.api.*;

class ScreenTest {
    private static final int PLANKS = Items.of(Block.PLANKS), LOG = Items.of(Block.LOG), PRESS = Items.of(Block.PRESS), PLATE = Items.of(Items.Material.IRON_PLATE);
    private final List<ToServer> sent = new ArrayList<>(); private final Screen s = new Screen(new ClientWorld(), new int[4][9], sent::add); private Paper p;
    private void draw() { p = new Paper(398, 224); s.draw(p); }
    private void word(String w, boolean shift) { draw(); float[] at = p.words.get(w); assertNotNull(at, w + " not in " + p.words.keySet()); s.mouse(at[0] + 2, at[1] + 2); s.click(0, shift); draw(); }
    /** Draws it for this window, without a tip, and wants no word over another. */
    private void fits(int[] window) { Paper q = Paper.of(window, Screen.LEAST, false); s.mouse(-9, -9); s.draw(q); q.clear(); }
    /** Clicks what says this when the mouse rests on it. */
    private void tab(String tip) { for (float x = 300; x < 398; x += 3) { s.mouse(x, 28); draw(); if (p.words.containsKey(tip)) { s.click(0, false); draw(); return; } } fail("no " + tip); }
    /** Points at a place of the hotbars, which lie below the bag. */
    private void place(int row, int slot) { int[] old = s.hotbars[row].clone(); s.hotbars[row][slot] = PRESS; s.mouse(-9, -9); draw(); float[] at = p.icons.get(PRESS).getFirst(); s.hotbars[row] = old; s.mouse(at[0], at[1]); }
    /** The n-th drawing of this thing, left to right by drawing order. */
    private void thing(int item, int n, int button, boolean shift) { draw(); float[] at = p.icons.get(item).get(n); s.mouse(at[0], at[1]); s.click(button, shift); draw(); }

    @Test void searchShowsARecipeAndHandCraftingAsksTheServer() {
        s.bag(new int[]{LOG}, new int[]{5}); word("Search", false); assertTrue(s.typing()); for (char c : "plank".toCharArray()) s.type(c);
        assertEquals(List.of(PLANKS), s.listed()); draw(); assertFalse(s.key(Screen.Key.CLOSE, false)); assertFalse(s.typing());
        thing(PLANKS, 1, 0, false); word("Make one", false); ToServer.Craft c = (ToServer.Craft) sent.getLast();
        assertEquals(PLANKS, Items.recipes().get(c.recipe()).out().item()); assertFalse(c.crafters()); word("Fill crafters", false); assertTrue(((ToServer.Craft) sent.getLast()).crafters());
    }
    @Test void canMakeListsOnlyWhatTheBagAllows() {
        tab("What you can make"); assertEquals(List.of(), s.listed());
        s.bag(new int[]{LOG, Items.of(Items.Material.IRON_INGOT)}, new int[]{1, 2}); assertEquals(Set.of(PLANKS, Items.of(Block.SHAFT), PLATE, Items.of(Items.Material.SHEARS)), new HashSet<>(s.listed()));
    }
    @Test void thingsMoveFromTheBagToTheHotbars() {
        s.bag(new int[]{LOG, PLATE}, new int[]{5, 1200}); thing(LOG, 0, 0, false); place(1, 3); s.click(0, false); assertEquals(LOG, s.hotbars[1][3]);
        thing(PLATE, 0, 0, true); assertEquals(PLATE, s.hotbars[0][0]); draw(); float[] at = p.icons.get(LOG).get(0); s.mouse(at[0], at[1]); s.number(6); assertEquals(LOG, s.hotbars[0][6]);
        assertTrue(p.words.containsKey("1200")); s.key(Screen.Key.THROW, true); assertEquals(new ToServer.Throw(LOG, 5, true), sent.getLast());
    }
    @Test void ingredientsLeadOnAndBackspaceReturns() {
        s.show(PRESS, false); draw(); assertTrue(p.words.containsKey("Press")); thing(PLATE, 0, 0, false); assertTrue(p.words.containsKey("Iron plate")); assertFalse(p.words.containsKey("In a press"), "by hand comes first");
        s.key(Screen.Key.BACK, false); draw(); assertTrue(p.words.containsKey("Press")); s.show(Items.of(Block.SANDSTONE), false); draw(); assertTrue(p.words.containsKey("In a press")); s.show(Items.of(Block.GRASS), false); draw();
    }
    @Test void everythingFitsOnEveryLookAndEveryRecipeOpens() {
        int[] all = Items.all().stream().mapToInt(i -> i).toArray(); int[] many = new int[all.length]; Arrays.fill(many, 77777); s.bag(all, many);
        for (int[] size : Paper.WINDOWS) {
            for (int item : all) for (boolean uses : new boolean[]{false, true}) { s.open(); s.show(item, uses); s.scroll(-1); fits(size); }
            s.chest(new ToClient.Chest(0, 0, 0, all, many, true)); fits(size); s.show(PRESS, false); fits(size); s.furnace(new ToClient.Furnace(0, 0, 0, new int[]{LOG, LOG, PLANKS}, new int[]{64, 64, 64}, .5f, .5f, true)); fits(size); s.bag(new int[0], new int[0]); fits(size); s.bag(all, many);
        }
        assertTrue(s.key(Screen.Key.CLOSE, false));
    }
    @Test void aChestTakesAndGives() {
        s.bag(new int[]{LOG, PLATE}, new int[]{5, 3}); s.open(); s.chest(new ToClient.Chest(1, 2, 3, new int[]{PRESS}, new int[]{200}, true)); draw();
        thing(PRESS, 1, 0, false); assertEquals(new ToServer.Stow(1, 2, 3, PRESS, 64, false), sent.getLast()); thing(LOG, 0, 0, true); assertEquals(new ToServer.Stow(1, 2, 3, LOG, 5, true), sent.getLast());
        word("Put all", false); assertEquals(new ToServer.Stow(1, 2, 3, PLATE, 3, true), sent.getLast()); word("Take all", false); assertEquals(new ToServer.Stow(1, 2, 3, PRESS, 200, false), sent.getLast());
        s.show(LOG, false); word("Chest", false); assertTrue(p.words.containsKey("Take all")); s.chest(new ToClient.Chest(9, 9, 9, new int[0], new int[0], false)); draw(); assertTrue(p.words.containsKey("200"));
    }
    @Test void consoleCompletesCommandsItemsAndPlaces() {
        Console c = new Console(List.of("/give ITEM COUNT", "/visit PLACE")); c.open("/g"); c.complete(); assertEquals("/give ", c.input); c.type('i'); for (char k : "ron_pl".toCharArray()) c.type(k); c.complete(); assertEquals("/give iron_plate ", c.input);
        assertEquals("/give iron_plate", c.enter()); assertFalse(c.open()); c.open(""); c.recall(-1); assertEquals("/give iron_plate", c.input); c.input = "/visit volc"; c.complete(); assertEquals("/visit volcano ", c.input);
    }
    @Test void theFurnaceTakesFromTheBagAndGivesWhatIsDone() {
        int lump = Items.of(Items.Material.TIN_LUMP), ingot = Items.of(Items.Material.TIN_INGOT), coal = Items.of(Items.Material.COAL); s.bag(new int[]{lump}, new int[]{7});
        s.furnace(new ToClient.Furnace(1, 2, 3, new int[]{0, coal, ingot}, new int[]{0, 4, 9}, .5f, .25f, false)); draw(); assertFalse(p.words.containsKey("Furnace"), "not opened yet");
        s.furnace(new ToClient.Furnace(1, 2, 3, new int[]{0, coal, ingot}, new int[]{0, 4, 9}, .5f, .25f, true)); thing(lump, 0, 0, true); assertEquals(new ToServer.Stow(1, 2, 3, lump, 7, true), sent.getLast());
        word("Take what is done", false); assertEquals(new ToServer.Stow(1, 2, 3, ingot, 9, false), sent.getLast());
        s.furnace(new ToClient.Furnace(9, 9, 9, new int[3], new int[3], 0, 0, false)); word("Take what is done", false); assertEquals(1, ((ToServer.Stow) sent.getLast()).x(), "another furnace does not get in the way");
    }
    @Test void theBookSaysWhatIsMissingAndMakesNothingThen() {
        s.show(PLANKS, false); draw(); assertTrue(p.says("Missing 1 "), p.words.keySet().toString()); int before = sent.size(); word("Make one", false); assertEquals(before, sent.size());
        s.bag(new int[]{LOG}, new int[]{12}); draw(); while (!p.icons.get(LOG).stream().anyMatch(a -> a[0] > 180 && a[0] < 300)) word(">", false); assertTrue(p.says("Enough for 12")); word("Make 12", false); assertEquals(64, ((ToServer.Craft) sent.getLast()).times());
    }
    @Test void theListIsSortedByKind() {
        Set<Integer> seen = new HashSet<>(); int n = 0; for (Screen.Kind k : Screen.Kind.values()) { tab(k.says); assertFalse(s.listed().isEmpty()); for (int i : s.listed()) assertEquals(k, Screen.Kind.of(i)); seen.addAll(s.listed()); n += s.listed().size(); }
        assertEquals(new HashSet<>(Items.all()), seen); assertEquals(Items.all().size(), n); tab(Screen.Kind.STUFF.says); assertEquals(Items.all(), s.listed(), "a second click shows all again");
    }
    @Test void survivalStartsWithWhatCanBeMadeUntilThePlayerChooses() {
        s.mode(Mode.SURVIVAL); assertEquals(List.of(), s.listed()); draw(); assertTrue(p.says("Nothing yet.")); s.mode(Mode.CREATIVE); assertEquals(Items.all(), s.listed()); s.mode(Mode.SURVIVAL); tab("What you can make"); s.mode(Mode.CREATIVE); s.mode(Mode.SURVIVAL); assertEquals(Items.all(), s.listed());
    }
    @Test void onlyMoreOfWhatIsInTheChestGoesIn() {
        s.open(); s.chest(new ToClient.Chest(1, 2, 3, new int[]{LOG}, new int[]{1}, true)); s.bag(new int[]{LOG, PLATE}, new int[]{5, 3}); sent.clear(); word("Put more of these", false); assertEquals(List.of(new ToServer.Stow(1, 2, 3, LOG, 5, true)), sent);
    }
    @Test void aTipSaysWhatAThingIsGoodFor() {
        int pick = Items.of(Items.Material.IRON_PICKAXE), coal = Items.of(Items.Material.COAL); s.bag(new int[]{pick, coal}, new int[]{1, 30}); draw(); thing(pick, 0, 1, false); assertTrue(p.words.containsKey("Digs rock and metal")); assertTrue(p.words.containsKey("Strength 3 of 4")); assertEquals(List.of("Fuel: melts 8 things"), Tips.facts(coal));
        for (int item : Items.all()) for (int[] size : Paper.WINDOWS) { Paper q = Paper.of(size, Screen.LEAST, false); Tips.thing(q, item, 99999, "[left] recipe [Shift] 64 to the bag", q.w - 3, q.h - 3); q.clear(); }
    }
    @Test void foundGearIsComparedWithWhatIsUsed() {
        var than = jaffa.core.loot.Loot.roll(1, jaffa.core.loot.Gear.FIRST, jaffa.core.loot.Gear.Base.IRON_PICKAXE, 0);
        for (var b : jaffa.core.loot.Gear.Base.values()) for (int seed = 0; seed < 60; seed++) { var g = jaffa.core.loot.Loot.roll(seed, jaffa.core.loot.Gear.FIRST + 1, b, 8); for (var one : List.of(g, g.appraised().withWear(9), g.appraised().withWear(99999))) for (int[] size : new int[][]{{1280, 720}, {1920, 1080}, {500, 700}}) { Paper q = Paper.of(size, Screen.LEAST, false); Tips.gear(q, PRESS, one, than, 2, seed * 7, 200); q.clear(); } }
    }
    @Test void theArrowKeysReachTheRecipeButtons() {
        s.bag(new int[]{LOG}, new int[]{5}); s.show(PLANKS, false); draw(); s.mouse(210, 60); s.move(0, 1); for (int i = 0; i < 12; i++) { draw(); s.move(0, 1); } s.click(0, false); assertInstanceOf(ToServer.Craft.class, sent.getLast());
    }
    /** The player's figure is not built yet, but it must find its place here. */
    @Test void thereIsRoomForTheFigure() { for (int[] size : Paper.WINDOWS) { float w = Paper.of(size, Screen.LEAST, false).w, h = Paper.of(size, Screen.LEAST, false).h; assertNotNull(Theme.figure(181, 21, w - 7 - 4 - 181 - 7 - (Math.max(4, Math.min(10, (int) ((w - 330) / 18))) * 18 - 1), h - 17 - 25), w + "x" + h); } }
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
