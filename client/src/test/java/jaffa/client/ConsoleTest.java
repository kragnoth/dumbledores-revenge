package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class ConsoleTest {
    private static List<String> shown(String text) {
        List<String> out = new ArrayList<>(); Console c = new Console(List.of()); c.add(text);
        c.draw(new Ui() {
            public float width() { return 398; } public float height() { return 224; } public void layer() { } public void fill(float x, float y, float w, float h, int argb) { }
            public void text(String s, float x, float y, int argb) { out.addFirst(s); } public void icon(int item, float cx, float cy, float size, float alpha) { }
        }, 0);
        return out;
    }
    @Test void longLinesBreakBetweenWords() {
        assertEquals(List.of("No structure here. The nearest is a slime island, 189 blocks", "north-east."), shown("No structure here. The nearest is a slime island, 189 blocks north-east."));
    }
    @Test void aWordLongerThanTheLineIsCut() { assertEquals(List.of("x".repeat(62), "x".repeat(8)), shown("x".repeat(70))); assertEquals(List.of(""), shown("")); }
}
