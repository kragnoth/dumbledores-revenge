package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;

/** Remembers where things were drawn, and that nothing left the screen. */
final class Paper implements Ui {
    /** Windows people play in, wide, tall and narrow. */
    static final int[][] WINDOWS = {{1280, 720}, {1920, 1080}, {2560, 1440}, {3840, 2160}, {3440, 1440}, {1024, 768}, {1920, 1200}, {854, 480}, {640, 360}, {500, 700}, {380, 285}, {360, 640}};
    /** The surface the game makes of such a window. */
    static Paper of(int[] window, int need, boolean small) { float u = Paint.unit(window[0], window[1], need, small); return new Paper(window[0] / u, window[1] / u); }

    record Word(String s, float x, float y) {}
    final Map<String, float[]> words = new LinkedHashMap<>(); final Map<Integer, List<float[]>> icons = new HashMap<>(); final List<Word> all = new ArrayList<>(); final float w, h; private static final float E = .01f;
    Paper(float w, float h) { this.w = w; this.h = h; }
    private void in(float x, float y, String what) { assertTrue(x >= -E && y >= -E && x <= w + E && y <= h + E, what + " outside " + w + "x" + h + ": " + x + "," + y); }
    public float width() { return w; } public float height() { return h; } public void layer() { }
    public void fill(float x, float y, float fw, float fh, int c) { assertTrue(fw >= 0 && fh >= 0, "box of " + fw + "x" + fh); in(x, y, "box"); in(x + fw, y + fh, "box"); }
    public void text(String s, float x, float y, int c) { words.put(s, new float[]{x, y}); all.add(new Word(s, x, y)); in(x, y, s); in(x + Ui.width(s), y + 7, s); }
    public void count(int n, float right, float y, int c) { String s = Font.count(n); words.put(s, new float[]{right - 4 * s.length(), y}); in(right - 4 * s.length(), y - 1, s); in(right + 1, y + 6, s); }
    public void quad(int c, float... xy) { for (int i = 0; i < 8; i += 2) in(xy[i], xy[i + 1], "corner"); }
    public void map(float x, float y, float size) { fill(x, y, size, size, 0); }
    public void icon(int i, float x, float y, float s, float a) { in(x, y, "icon"); icons.computeIfAbsent(i, k -> new ArrayList<>()).add(new float[]{x, y}); }
    boolean says(String part) { return words.keySet().stream().anyMatch(s -> s.contains(part)); }
    /** No words may lie on others. Only for screens where nothing is meant to cover something. */
    void clear() { for (int i = 0; i < all.size(); i++) for (int j = 0; j < i; j++) { Word a = all.get(i), b = all.get(j); assertFalse(!a.s.isEmpty() && !b.s.isEmpty() && Math.abs(a.y - b.y) < 8 && a.x < b.x + Ui.width(b.s) && b.x < a.x + Ui.width(a.s), "'" + a.s + "' over '" + b.s + "' at " + w + "x" + h); } }
}
