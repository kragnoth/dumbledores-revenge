package jaffa.client;

/**
 * The look of all that lies on the glass: colours, sizes, and the few shapes every screen is made of. Why it is so stands in research/design/EXPERT_UI.md.
 * Ink outside, a bronze rim lit from above, corners cut and never round. Red belongs to what is chosen, and no colour says anything without a sign or a word beside it.
 */
final class Theme {
    static final int INK = 0xFF14110F, BODY = 0xF61E1A17, WELL = 0xFF110F0D, LIGHT = 0xFFD8AA62, RIM = 0xFF9A7440, DARK = 0xFF5E4426, SOFT = 0xFF5C4E3E, SHADE = 0x90000000,
        TEXT = 0xFFF0E9DA, QUIET = 0xFFB2A691, GOLD = 0xFFF4C654, RED = 0xFFE23022, GOOD = 0xFF96D660, BAD = 0xFFFF8268, EXTRA = 0xFF9CC4FF, WHITE = 0xFFFFFFFF,
        /** Behind things: dark enough for light things, light enough for their dark outlines, and cool because nearly all of them are warm or grey. */
        PAD = 0xFF8E98B8, PAD_EDGE = 0xFF6C7594, PAD_OVER = 0xFFBEC6DE, PAD_NONE = 0xFF3A393E, FIRE = 0xFFF08A24, /** round an empty or ordinary slot */ EDGE = 0xFF463C32;
    static final int LINE = 10, SLOT = 18, BUTTON = 13;
    /** GRAVE is for what cannot be undone. */
    enum State { PLAIN, OVER, ON, OFF, GRAVE }
    private Theme() {}

    static void outline(Ui ui, float x, float y, float w, float h, int argb) { ui.fill(x + 1, y, w - 2, 1, argb); ui.fill(x + 1, y + h - 1, w - 2, 1, argb); ui.fill(x, y + 1, 1, h - 2, argb); ui.fill(x + w - 1, y + 1, 1, h - 2, argb); }
    /** The frame of a window. What is inside keeps 4 away from its edge. */
    static void frame(Ui ui, float x, float y, float w, float h) {
        ui.fill(x + 1, y + 1, w - 2, h - 2, INK); ui.fill(x + 2, y, w - 4, 1, INK); ui.fill(x + 2, y + h - 1, w - 4, 1, INK); ui.fill(x, y + 2, 1, h - 4, INK); ui.fill(x + w - 1, y + 2, 1, h - 4, INK);
        ui.fill(x + 2, y + 2, w - 4, h - 4, BODY); ui.fill(x + 1, y + 2, 1, h - 4, RIM); ui.fill(x + w - 2, y + 2, 1, h - 4, RIM); ui.fill(x + 2, y + 1, w - 4, 1, LIGHT); ui.fill(x + 2, y + h - 2, w - 4, 1, DARK);
        for (int i = 0; i < 2; i++) { ui.fill(i == 0 ? x + 2 : x + w - 3, y + 2, 1, 1, RIM); ui.fill(i == 0 ? x + 2 : x + w - 3, y + h - 3, 1, 1, DARK); }
    }
    /** The thin frame of what floats: names, tips, the bar. */
    static void plate(Ui ui, float x, float y, float w, float h, int rim) { ui.fill(x + 1, y + 1, w - 2, h - 2, 0xEB14110F); outline(ui, x, y, w, h, INK); outline(ui, x + 1, y + 1, w - 2, h - 2, rim); }
    /** A plate over other words: nothing shines through. */
    static void tip(Ui ui, float x, float y, float w, float h, int rim) { ui.fill(x + 1, y + 1, w - 2, h - 2, 0xFF14110F); outline(ui, x, y, w, h, INK); outline(ui, x + 1, y + 1, w - 2, h - 2, rim); }
    /** A dark strip behind loose words, strong enough to read them over snow. */
    static void strip(Ui ui, float x, float y, float w, float h) { ui.fill(x, y, w, h, 0xB414110F); }
    static void rule(Ui ui, float x, float y, float w) { ui.fill(x, y, w, 1, DARK); }

    static void button(Ui ui, String label, float x, float y, float w, float h, State s) {
        int face = switch (s) { case PLAIN, GRAVE -> 0xFF4A3B2E; case OVER -> 0xFF6C5742; case ON -> 0xFF965414; case OFF -> 0xFF26211D; }, top = switch (s) { case PLAIN, GRAVE -> 0xFF6C5742; case OVER -> 0xFF967A5C; case ON -> 0xFFD68830; case OFF -> 0xFF302A25; }, low = switch (s) { case PLAIN, GRAVE -> 0xFF32271E; case OVER -> 0xFF4A3B2E; case ON -> DARK; case OFF -> 0xFF1E1A17; };
        ui.fill(x + 1, y + 1, w - 2, h - 2, face); outline(ui, x, y, w, h, INK); ui.fill(x + 1, y + 1, w - 2, 1, top); ui.fill(x + 1, y + h - 2, w - 2, 1, low);
        if (!label.isEmpty()) ui.middle(Font.cut(label, w - 4), x, w, y + (float) Math.floor((h - 7) / 2), s == State.OFF ? 0xFF8C8273 : s == State.GRAVE ? BAD : s == State.PLAIN ? TEXT : WHITE);
    }
    /** The hollow that text is typed into, or a bar fills. */
    static void well(Ui ui, float x, float y, float w, float h, int edge) { ui.fill(x + 1, y + 1, w - 2, h - 2, WELL); outline(ui, x, y, w, h, edge); }
    /** @param full what fills it, 0 to 1 */
    static void bar(Ui ui, float x, float y, float w, float h, float full, int argb) { well(ui, x, y, w, h, INK); ui.fill(x + 1, y + 1, (w - 2) * Math.max(0, Math.min(1, full)), h - 2, argb); }

    /** The ground of one slot; size counts the gap after it. Filled slots are light, so that a glance tells what is there. */
    static void slot(Ui ui, float x, float y, float size, boolean filled, boolean there, boolean over, int edge) {
        float s = size - 1; boolean lit = filled && there && !over; ui.fill(x, y, s, s, edge);
        ui.fill(x + 1, y + 1, s - 2, s - 2, lit ? PAD_EDGE : over ? filled ? PAD_OVER : 0xFF4A3E32 : filled ? PAD_NONE : WELL); if (lit) ui.fill(x + 1, y + 2, s - 2, s - 3, PAD);
    }

    /** A key as it looks on the keyboard. Returns its width. */
    static float key(Ui ui, String name, float x, float y) {
        float w = Math.max(9, Ui.width(name) + 6); ui.fill(x + 1, y + 1, w - 2, 8, 0xFFE2D9C6); outline(ui, x, y, w, 11, INK); ui.fill(x + 1, y + 9, w - 2, 1, 0xFF968A74); ui.bare(name, x + (float) Math.floor((w - Ui.width(name)) / 2), y + 1, INK); return w;
    }
    /** A mouse with one button marked: 0 left, 1 right. */
    static float mouse(Ui ui, int button, float x, float y) {
        ui.fill(x + 1, y + 1, 7, 9, 0xFFE2D9C6); outline(ui, x, y, 9, 11, INK); ui.fill(x + 1, y + 4, 7, 1, INK); ui.fill(x + 4, y + 1, 1, 3, INK); ui.fill(button == 0 ? x + 1 : x + 5, y + 1, 3, 3, RED); return 9;
    }
    /** A line of words with keys in it: "[E]" is a key, "[left]" and "[right]" are mouse buttons. Eleven high. Returns where it ends. */
    static float hint(Ui ui, String s, float x, float y, int argb) {
        for (String p : s.split("(?=\\[)|(?<=\\])")) {
            if (p.startsWith("[")) { String k = p.substring(1, p.length() - 1); x += (k.equals("left") ? mouse(ui, 0, x, y) : k.equals("right") ? mouse(ui, 1, x, y) : key(ui, k, x, y)) + 3; }
            else if (!p.isBlank()) { ui.text(p.strip(), x, y + 2, argb); x += Ui.width(p.strip()) + 6; }
        }
        return x;
    }
    static float hintWidth(String s) { float w = 0; for (String p : s.split("(?=\\[)|(?<=\\])")) if (p.startsWith("[")) { String k = p.substring(1, p.length() - 1); w += (k.equals("left") || k.equals("right") ? 9 : Math.max(9, Ui.width(k) + 6)) + 3; } else if (!p.isBlank()) w += Ui.width(p.strip()) + 6; return Math.max(0, w - 3); }

    /** The pentagon, our mark for what is chosen, with a dark line on both sides so that it shows on snow and in caves. */
    static void pentagon(Ui ui, float cx, float cy, float r, float thick, int argb) { ring(ui, cx, cy, r - thick - .8f, r + .8f, INK); ring(ui, cx, cy, r - thick, r, argb); }
    private static void ring(Ui ui, float cx, float cy, float in, float out, int argb) {
        for (int i = 0; i < 5; i++) {
            double a = (i * .4 - .5) * Math.PI, b = a + .4 * Math.PI; float ax = (float) Math.cos(a), ay = (float) Math.sin(a), bx = (float) Math.cos(b), by = (float) Math.sin(b);
            ui.quad(argb, cx + ax * in, cy + ay * in, cx + ax * out, cy + ay * out, cx + bx * out, cy + by * out, cx + bx * in, cy + by * in);
        }
    }

    /**
     * The room kept for the player's figure, the same in the bag and in a menu for looks: the figure, a column of four places for what is worn on its left, and under that a small button that shows or hides it.
     * Nothing draws it yet.
     */
    record Figure(float x, float y, float w, float h, float slotX, float slotY, float buttonY) {
        static final float WIDE = 72, HIGH = 100, LEAST_WIDE = 48, LEAST_HIGH = 68;
    }
    /** Null if there is too little room. */
    static Figure figure(float x, float y, float w, float h) {
        float fw = Math.min(Figure.WIDE, w - SLOT - 4), fh = Math.min(Figure.HIGH, h); if (fw < Figure.LEAST_WIDE || fh < Math.max(Figure.LEAST_HIGH, 4 * SLOT + 2 + BUTTON)) return null;
        float left = x + (float) Math.floor((w - fw - SLOT - 4) / 2); return new Figure(left + SLOT + 4, y, fw, fh, left, y, y + 4 * SLOT + 2);
    }
}
