package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class PartsTest {
    private final Parts parts = new Parts(); private final List<String> said = new ArrayList<>(); private final Paper paper = new Paper(200, 100);
    /** Two rows of two, the last one off. */
    private void draw() {
        parts.begin(paper); String[] n = {"a", "b", "c"}; for (int i = 0; i < 3; i++) { String s = n[i]; parts.button(s, i % 2 * 50, i / 2 * 20, 40, () -> said.add(s)); } parts.button("off", 50, 20, 40, 13, Theme.State.OFF, () -> said.add("off")); parts.mark();
    }
    @Test void aPressHitsWhatIsUnderIt() {
        draw(); parts.mouse(55, 5); assertTrue(parts.press()); parts.mouse(45, 5); assertFalse(parts.press(), "the gap"); parts.mouse(55, 25); assertFalse(parts.press(), "off"); assertEquals(List.of("b"), said);
    }
    @Test void stepsGoRoundAndPassWhatIsOff() {
        draw(); assertFalse(parts.enter()); for (int i = 0; i < 4; i++) { parts.step(1); draw(); assertTrue(parts.enter()); } parts.step(-1); assertTrue(parts.enter()); parts.unmark(); assertFalse(parts.enter()); assertEquals(List.of("a", "b", "c", "a", "c"), said);
    }
    @Test void arrowsMoveThePointerToTheNearestOnThatSide() {
        draw(); parts.mouse(20, 6); assertTrue(parts.move(1, 0)); assertTrue(parts.press()); assertTrue(parts.move(-1, 0)); assertTrue(parts.move(0, 1)); assertTrue(parts.press()); assertFalse(parts.move(0, 1)); assertEquals(List.of("b", "c"), said);
    }
    @Test void tabsPagesAndRowsGiveTheirNumber() {
        List<Integer> got = new ArrayList<>(); parts.begin(paper); parts.tabs(new String[]{"x", "y", "z"}, 0, 0, 0, 90, got::add); parts.pager(100, 0, 60, 0, 2, got::add); parts.list(List.of("one", "a very long name for a row"), List.of("1", "22"), 0, 0, 20, 90, 15, got::add); parts.pager(100, 20, 60, 0, 1, got::add);
        for (float[] at : new float[][]{{80, 5}, {105, 5}, {155, 5}, {10, 40}, {155, 25}}) { parts.mouse(at[0], at[1]); parts.press(); } assertEquals(List.of(2, -1, 1, 1), got, "one page has nowhere to go");
    }
    @Test void aFieldShowsTheEndOfALongText() { parts.begin(paper); parts.field("abcdefghijklmnopqrstuvwxyz", "Name", false, 0, 0, 60, () -> { }); assertTrue(paper.says("xyz")); assertFalse(paper.says("abc")); parts.field("", "Name", false, 0, 20, 60, () -> { }); assertTrue(paper.says("Name")); }
}
