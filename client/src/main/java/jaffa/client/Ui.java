package jaffa.client;

/** A flat drawing surface measured in chunky pixels. Within a layer, icons lie on fills and text lies on icons. */
interface Ui {
    int LINE = Theme.LINE;
    /** The most a letter takes. */
    int ADVANCE = 6;
    float width();
    float height();
    void fill(float x, float y, float w, float h, int argb);
    void text(String s, float x, float y, int argb);
    /** Without the shadow, for paper. */
    default void ink(String s, float x, float y, int argb) { text(s, x, y, argb); }
    void icon(int item, float cx, float cy, float size, float alpha);
    /** The same thing in another shape. */
    default void icon(int item, int shape, float cx, float cy, float size, float alpha) { icon(item, cx, cy, size, alpha); }
    /** Draws a player at once, on top of everything so far, and cuts off what leaves the box.
     *  @param size interface pixels for a sixteenth of a block; the whole figure is 28 high, 32 with a hat  @param middle which height of the figure, in sixteenths, is in the middle of the box  @param turn degrees; at 0 it looks out of the screen */
    default void avatar(jaffa.core.Avatar a, float x, float y, float w, float h, float size, float middle, double turn, Figure.Pose pose) { }
    /** Finishes what was drawn so far; whatever follows lies on top. */
    void layer();
    /** Letters without the shadow, for light ground. */
    default void bare(String s, float x, float y, int argb) { text(s, x, y, argb); }
    /** A number in small figures with a dark edge, ending at this place. */
    default void count(int n, float right, float y, int argb) { String s = Font.count(n); text(s, right - width(s), y, argb); }
    /** One of the signs of {@link Font} with a dark edge. */
    default void sign(char c, float x, float y, int argb) { text("" + c, x, y, argb); }
    /** Any shape of four corners: x and y of each, in turn. */
    default void quad(int argb, float... xy) { }
    /** The map from above, as last given to {@link Paint#map}. */
    default void map(float x, float y, float size) { }

    static float width(String s) { return Font.width(s); }
    /** Item and place names as people read them. */
    static String nice(String name) { return name.toLowerCase(java.util.Locale.ROOT).replace('_', ' '); }
    /** The same at the start of a line. */
    static String title(String name) { return first(nice(name)); }
    static String first(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }
    default void middle(String s, float x, float w, float y, int argb) { text(s, x + (float) Math.floor((w - width(s)) / 2), y, argb); }
    default void right(String s, float x, float y, int argb) { text(s, x - width(s), y, argb); }
    /** A frame round this space; it needs one pixel more on each side. */
    default void panel(float x, float y, float w, float h) { Theme.frame(this, x - 1, y - 1, w + 2, h + 2); }
    /** Breaks a text between words, or inside one that is too long for a line. */
    static java.util.List<String> wrap(String text, float w) {
        java.util.List<String> out = new java.util.ArrayList<>(); String line = "";
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && Ui.width(line + " " + word) > w) { out.add(line); line = ""; }
            line = line.isEmpty() ? word : line + " " + word; while (Ui.width(line) > w) { String cut = Font.cut(line, w); out.add(cut); line = line.substring(cut.length()); }
        }
        out.add(line); return out;
    }
}
