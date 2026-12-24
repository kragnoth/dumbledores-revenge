package jaffa.core;

/** What food does. There is no hunger: a meal only ever helps, one at a time. In order of strength; a weaker one is not eaten while a better one lasts. */
public enum Meal {
    /** Raw fruit, bread: just nice. */ BITE("bread and fruit", 0, 1, 1, 1),
    /** Only good for a laugh. */ ODD_BROTH("odd broth", .5, 1, 1, 1),
    FRIED("fried food", 2, 1.04, 1, 1), GOLDEN("golden food", 3, 1.06, 1, 1), JAM("jam", 5, 1, 1.1, 1), SOUP("soup", 5, 1.08, 1, 1), STEW("stew", 8, 1, 1, 1.1);

    public final String says;
    /** Ticks that it lasts; 0 if it is gone with the last bite. */
    public final int ticks;
    /** How much faster one walks, how much higher one jumps, and how much faster a tool swings. */
    public final double walk, jump, dig;
    /** Ticks to eat something. */
    public static final int BITING = 8;
    Meal(String says, double minutes, double walk, double jump, double dig) { this.says = says; ticks = (int) Math.round(minutes * 60 * Rules.TICKS_PER_SECOND); this.walk = walk; this.jump = jump; this.dig = dig; }

    /** Null for what cannot be eaten. */
    public static Meal of(int item) {
        if (item < Items.FIRST_MATERIAL || item >= Items.FIRST_MATERIAL + Items.Material.values().length) return null;
        return switch (Items.Material.values()[item - Items.FIRST_MATERIAL]) {
            case BREAD, APPLE, COOKED_MEAT, CABBAGE, TOMATO, BEANS, GRAPES -> BITE;
            case ODD_BROTH -> ODD_BROTH; case FRIED_GREENS, BAKED_APPLE -> FRIED; case GOLDEN_GREENS, GOLDEN_BAKED_APPLE -> GOLDEN;
            case JAM -> JAM; case PORRIDGE, SOUP -> SOUP; case HEARTY_STEW -> STEW;
            default -> null; // nobody bites into a whole pumpkin or raw grain
        };
    }
    /** Whether someone who had this last, or null for nothing, still has room for that. */
    public static boolean room(Meal had, Meal next) { return had == null || next.compareTo(had) >= 0; }
    /** Speed on take-off. */
    public static double leap(Meal m) { return Rules.JUMP_SPEED * (m == null ? 1 : Math.sqrt(m.jump)); }
    /** Seconds between two blows. */
    public static double swing(Meal m) { return Digging.SWING / (m == null ? 1 : m.dig); }
}
