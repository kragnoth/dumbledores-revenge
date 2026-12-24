package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class HudTest {
    private static final int LOG = Items.of(Block.LOG), COAL = Items.of(Items.Material.COAL);
    private static final int[] BAR = {LOG, COAL, LOG, LOG, LOG, LOG, LOG, LOG, LOG}, COUNTS = {9999, 0, 1, 12, 123456, 5, 6, 7, 8};
    private static Hud.State state(Mode m, String... unusual) { return new Hud.State(m.touches() ? BAR : new int[0], new int[9], COUNTS, 1, 8, m, List.of(unusual)); }

    @Test void everythingFitsInEveryWindow() {
        for (int[] size : Paper.WINDOWS) for (boolean small : new boolean[]{false, true}) for (Mode m : Mode.values()) {
            Paper p = Paper.of(size, Hud.LEAST, small); Hud h = new Hud(); Minimap map = new Minimap(); for (int i : new int[]{COAL, LOG, Items.of(Items.Material.IRON_PICKAXE), Items.of(Block.COBBLESTONE), Items.of(Block.SAND)}) h.found(i, 64, 0);
            h.holds("Cobblestone, small corner", "[C] hold to choose a shape", 0); h.canMake(Items.of(Items.Material.WOODEN_PICKAXE), 0); h.hint("Hold [left] on a tree."); h.draw(p, state(m, Font.ENDLESS + " Free", "Precise", "Exact"), 0);
            float right = map.draw(p, 33, "Snowy mountains", "-12345 120 -12345"); h.looks(p, new Hover.Info(LOG, List.of("press", "needs water below or on one side")), 0, false, right);
            p.clear();
            assertTrue(p.says("Precise") == m.touches()); if (m.touches()) assertEquals(9, p.icons.get(LOG).size(), "eight in the bar and the one looked at");
        }
        Paper narrow = Paper.of(new int[]{500, 700}, Hud.LEAST, false); assertEquals(250, narrow.w, "the bar is 186 wide");
    }
    @Test void onlyWhatIsUnusualIsSaid() {
        Paper p = new Paper(426, 240); new Hud().draw(p, new Hud.State(BAR, new int[9], new int[]{1, 1, 1, 1, 1, 1, 1, 1, 1}, 0, 0, Mode.SURVIVAL, List.of()), 5); assertEquals(Set.of(), p.words.keySet());
        p = new Paper(426, 240); new Hud().draw(p, state(Mode.SPECTATOR), 5); assertEquals(Set.of("Spectator"), p.words.keySet()); assertTrue(p.icons.isEmpty());
    }
    @Test void findsAddUpAndGo() {
        Hud h = new Hud(); h.found(COAL, 1, 0); h.found(COAL, 2, 1); h.found(LOG, 1, 1); Paper p = new Paper(426, 240); h.draw(p, state(Mode.SURVIVAL), 1.5); assertTrue(p.says("+3 Coal")); assertTrue(p.says("+1 Log"));
        p = new Paper(426, 240); h.draw(p, state(Mode.SURVIVAL), 9); assertFalse(p.says("Coal"));
    }
    @Test void aPlainBlockIsNamedForAMomentAndAMachineAllTheTime() {
        Hud h = new Hud(); Hover.Info stone = new Hover.Info(LOG, List.of("stone")), press = new Hover.Info(LOG, List.of("press", "not turning"));
        assertTrue(looks(h, stone, 1, false)); assertTrue(looks(h, stone, 3, false)); assertFalse(looks(h, stone, 4, false)); assertTrue(looks(h, press, 5, true)); assertTrue(looks(h, press, 50, true)); assertFalse(looks(h, stone, 51, true)); assertTrue(looks(h, stone, 51.5, false));
    }
    @Test void anAnimalHasNoPictureAndStaysNamed() { Hud h = new Hud(); Hover.Info sheep = new Hover.Info(0, List.of("sheep")); assertTrue(looks(h, sheep, 1, true)); assertTrue(looks(h, sheep, 60, false)); Paper p = new Paper(426, 240); Hover.draw(p, sheep, 340); assertTrue(p.icons.isEmpty()); }
    private static boolean looks(Hud h, Hover.Info i, double now, boolean busy) { Paper p = new Paper(426, 240); h.looks(p, i, now, busy, 340); return !p.words.isEmpty(); }
    @Test void lettersAreReadableAtEverySize() {
        // Guides for readable text ask for 18 dots at a height of 1080, and 26 is better.
        for (int[] s : Paper.WINDOWS) if (s[1] >= 720 && s[0] >= 1024) { assertTrue(9 * Paint.unit(s[0], s[1], Screen.LEAST, true) / s[1] * 1080 >= 18, "small in " + s[0] + "x" + s[1]); assertTrue(9 * Paint.unit(s[0], s[1], Screen.LEAST, false) / s[1] * 1080 >= 25, "large in " + s[0] + "x" + s[1]); }
        assertEquals("12K", Font.count(12345)); assertEquals("9999", Font.count(9999)); for (char c : Font.signs()) { boolean any = false; for (int y = 0; y < 9; y++) for (int x = 0; x < Font.width(c); x++) any |= Font.dot(c, x, y); assertTrue(any, "nothing to see of " + c); assertTrue(Font.width(c) >= 1 && Font.width(c) < Ui.ADVANCE); }
    }
}
