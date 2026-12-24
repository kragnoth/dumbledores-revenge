package jaffa.client;

/** A console look. Everything that sets the mood of the picture is on one line here. */
enum Style {
    //     lines  colour steps  3-point  fog start/end (share of view distance)
    PS2("PS2", 448, 0, false, .55f, .97f),
    N64("N64", 240, 31, true, .25f, .75f),
    N3DS("3DS", 240, 63, false, .5f, .95f);

    final String label; final int lines, levels; final boolean threePoint; final float fogStart, fogEnd;
    Style(String label, int lines, int levels, boolean threePoint, float fogStart, float fogEnd) {
        this.label = label; this.lines = lines; this.levels = levels; this.threePoint = threePoint; this.fogStart = fogStart; this.fogEnd = fogEnd;
    }
    Style next() { return values()[(ordinal() + 1) % values().length]; }
}
