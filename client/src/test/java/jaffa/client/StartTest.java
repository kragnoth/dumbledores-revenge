package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import org.junit.jupiter.api.*;

class StartTest {
    private static final int LOG = Items.of(Block.LOG), PLANKS = Items.of(Block.PLANKS), STICK = Items.of(Items.Material.STICK), WOOD = Items.of(Items.Material.WOODEN_PICKAXE), IRON = Items.of(Items.Material.IRON_PICKAXE), DIRT = Items.of(Block.DIRT), COAL = Items.of(Items.Material.COAL);
    private final Settings settings = new Settings(null); private final Hud hud = new Hud(); private final Start start = new Start(settings, hud);
    private final int[][] bars = new int[Screen.ROWS][Screen.COLUMNS], shapes = new int[Screen.ROWS][Screen.COLUMNS]; private final Map<Integer, Integer> bag = new LinkedHashMap<>(); private double now = 1000;

    private void has(int... itemAndCount) { bag.clear(); for (int i = 0; i < itemAndCount.length; i += 2) bag.put(itemAndCount[i], itemAndCount[i + 1]); start.bag(bag, bars, shapes, false); }
    /** Plays on and returns all that was said meanwhile. */
    private Set<String> play(double seconds) {
        Set<String> out = new LinkedHashSet<>(); for (double t = 0; t < seconds; t += .5) { now += .5; start.update(.5, now, false); Paper p = new Paper(426, 240); hud.draw(p, new Hud.State(bars[0], new int[9], new int[9], 0, 0, Mode.SURVIVAL, List.of()), now); out.addAll(p.words.keySet()); } return out;
    }
    private static boolean said(Set<String> all, String part) { return all.stream().anyMatch(s -> s.contains(part)); }

    @Test void newThingsComeIntoTheBarInTheirOrder() {
        start.begin("", bag); has(LOG, 1); has(LOG, 3); has(PLANKS, 12); has(PLANKS, 10, STICK, 4); has(PLANKS, 7, STICK, 2, WOOD, 1); assertArrayEquals(new int[]{LOG, PLANKS, STICK, WOOD, 0, 0, 0, 0, 0}, bars[0]);
        has(IRON, 1, WOOD, 1); assertArrayEquals(new int[]{LOG, PLANKS, STICK, IRON, 0, 0, 0, 0, 0}, bars[0], "a better one takes its place"); for (int r = 1; r < 4; r++) assertArrayEquals(new int[9], bars[r]);
    }
    @Test void whatThePlayerPutThereStays() {
        start.begin("", bag); Arrays.fill(bars[0], DIRT); int[] before = bars[0].clone(); has(LOG, 1, COAL, 1); assertArrayEquals(before, bars[0]);
        bars[0][4] = 0; has(LOG, 1, COAL, 1, PLANKS, 4); assertEquals(PLANKS, bars[0][4]); bars[0][4] = 0; has(); has(PLANKS, 1); assertEquals(0, bars[0][4], "taken out of the bar it does not come back"); bars[2][3] = STICK; has(STICK, 1); assertEquals(0, bars[0][4], "it has a place already");
    }
    @Test void itCanBeSwitchedOffAndChestsAndCreativeFillNothing() {
        has(LOG, 1); assertEquals(0, bars[0][0], "not in survival"); start.begin("", new HashMap<>()); bag.clear(); bag.put(LOG, 1); start.bag(bag, bars, shapes, true); assertEquals(0, bars[0][0]); has(); has(LOG, 1); assertEquals(LOG, bars[0][0]); settings.fill = false; has(COAL, 1); assertEquals(0, bars[0][1]);
    }
    @Test void recipesArePointedOutOnceAndNotAllTogether() {
        settings.learned.add("dig"); settings.learned.add("bag"); start.begin("", bag); has(LOG, 2, PLANKS, 9); Set<String> first = play(5); assertTrue(first.contains("You can make this now")); assertTrue(first.contains("Stick") || first.contains("Sticks"), first.toString()); assertFalse(said(play(14), "You can make"), "gone after four seconds, and quiet after that");
        assertTrue(play(8).contains("Chest")); assertFalse(said(play(60), "You can make")); Start again = new Start(settings, hud); again.begin(String.join(" ", start.known), bag); again.update(30, now += 30, false); assertFalse(said(play(1), "You can make"), "not in the next game either");
    }
    @Test void onlyTheStuckGetHelp() {
        start.begin("", bag); assertFalse(said(play(89), "tree")); assertTrue(said(play(3), "on a tree. It won't mind.")); start.broke(); assertFalse(said(play(200), "tree")); has(LOG, 1, DIRT, 1, COAL, 1, STICK, 1, PLANKS, 1); assertTrue(said(play(2), "opens your bag.")); play(12); assertFalse(said(play(60), "opens your bag."), "once is enough");
    }
    @Test void whoeverKnowsHowSeesNoHelp() {
        start.begin("", bag); play(20); start.broke(); start.opened(); has(LOG, 1, DIRT, 1, COAL, 1, STICK, 1, PLANKS, 1); Set<String> all = play(300); assertFalse(said(all, "tree")); assertFalse(said(all, "opens your bag"));
        Settings off = new Settings(null); off.tips = false; Hud h = new Hud(); Start s = new Start(off, h); s.begin("", bag); for (int i = 0; i < 400; i++) s.update(1, i, false); Paper p = new Paper(426, 240); h.draw(p, new Hud.State(bars[0], new int[9], new int[9], 0, 0, Mode.SURVIVAL, List.of()), 400); assertFalse(said(p.words.keySet(), "tree"));
    }
    @Test void barsSurviveBeingWrittenDown() {
        Bars b = new Bars(); b.items[0][0] = LOG; b.items[3][8] = IRON; b.items[1][2] = Items.of(Block.STONE); b.families[1][2] = 3; Bars c = new Bars().read(b.lines()); assertTrue(Arrays.deepEquals(b.items, c.items)); assertTrue(Arrays.deepEquals(b.families, c.families));
        assertTrue(Arrays.deepEquals(new int[4][9], new Bars().read(List.of("")).items), "a new player has 36 empty places"); b.read(List.of("dirt no_such_thing", "")); assertEquals(DIRT, b.items[0][0]); assertEquals(0, b.items[0][1]); assertEquals(IRON, b.items[3][8]);
    }
}
