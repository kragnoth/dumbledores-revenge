package jaffa.client;

/** A flat drawing surface measured in chunky pixels. Within a layer, icons lie on fills and text lies on icons. */
interface Ui {
    int LINE = 9, ADVANCE = 6;
    float width();
    float height();
    void fill(float x, float y, float w, float h, int argb);
    void text(String s, float x, float y, int argb);
    void icon(int item, float cx, float cy, float size, float alpha);
    /** The same thing in another shape. */
    default void icon(int item, int shape, float cx, float cy, float size, float alpha) { icon(item, cx, cy, size, alpha); }
    /** Draws a player at once, on top of everything so far, and cuts off what leaves the box.
     *  @param size interface pixels for a sixteenth of a block; the whole figure is 28 high, 32 with a hat  @param middle which height of the figure, in sixteenths, is in the middle of the box  @param turn degrees; at 0 it looks out of the screen */
    default void avatar(jaffa.core.Avatar a, float x, float y, float w, float h, float size, float middle, double turn, Figure.Pose pose) { }
    /** Finishes what was drawn so far; whatever follows lies on top. */
    void layer();

    static float width(String s) { return s.length() * ADVANCE - 1; }
    /** Item and place names as people read them. */
    static String nice(String name) { return name.toLowerCase(java.util.Locale.ROOT).replace('_', ' '); }
    default void panel(float x, float y, float w, float h) { fill(x - 1, y - 1, w + 2, h + 2, 0xFF6B5A45); fill(x, y, w, h, 0xF01B1816); }
}
