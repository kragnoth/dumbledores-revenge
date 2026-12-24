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
        List<String> l = shown("No structure here. The nearest is a slime island, 189 blocks north-east."); assertEquals(2, l.size()); assertEquals("No structure here. The nearest is a slime island, 189 blocks north-east.", String.join(" ", l)); for (String s : l) assertTrue(Ui.width(s) <= 236);
    }
    @Test void aWordLongerThanTheLineIsCut() { List<String> l = shown("x".repeat(70)); assertEquals(2, l.size()); assertEquals("x".repeat(70), String.join("", l)); assertEquals(List.of(""), shown("")); }
    @Test void linesAndTypingFitInEveryWindow() {
        for (int[] size : Paper.WINDOWS) { Console c = new Console(List.of()); for (int i = 0; i < 20; i++) c.add("The nearest geyser is " + i + " blocks away, over the mountains and past the lake."); c.draw(Paper.of(size, Hud.LEAST, false), 0); c.open("/" + "say something long ".repeat(6)); c.draw(Paper.of(size, Hud.LEAST, true), 0); }
    }
}
