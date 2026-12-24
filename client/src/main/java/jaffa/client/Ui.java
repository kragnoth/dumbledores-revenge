package jaffa.client;

/** A flat drawing surface measured in chunky pixels. Within a layer, icons lie on fills and text lies on icons. */
interface Ui {
    int LINE = 9, ADVANCE = 6;
    float width();
    float height();
    void fill(float x, float y, float w, float h, int argb);
    void text(String s, float x, float y, int argb);
    /** Without the shadow, for paper. */
    default void ink(String s, float x, float y, int argb) { text(s, x, y, argb); }
    void icon(int item, float cx, float cy, float size, float alpha);
    /** The same thing in another shape. */
    default void icon(int item, int shape, float cx, float cy, float size, float alpha) { icon(item, cx, cy, size, alpha); }
    /** Finishes what was drawn so far; whatever follows lies on top. */
    void layer();

    static float width(String s) { return s.length() * ADVANCE - 1; }
    /** Item and place names as people read them. */
    static String nice(String name) { return name.toLowerCase(java.util.Locale.ROOT).replace('_', ' '); }
    default void panel(float x, float y, float w, float h) { fill(x - 1, y - 1, w + 2, h + 2, 0xFF6B5A45); fill(x, y, w, h, 0xF01B1816); }
}
