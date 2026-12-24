package jaffa.core.loot;

import static jaffa.core.loot.Need.*;
import java.util.*;

/** Something extra on a piece of gear. The order is saved: only ever append. Ranges and weights are section 4 of research/design/LOOT_AND_DUNGEONS.md. */
public enum Affix {
    HONED("Honed", Kind.PREFIX, "edge", "W", Stat.DAMAGE, .04, .14, 10, HEALTH), HEAVY("Heavy", Kind.PREFIX, "edge", "W", Stat.DAMAGE, .08, .22, 6, HEALTH),
    BALANCED("Balanced", Kind.PREFIX, "tempo", "WD", Stat.SWING, .03, .10, 8, Need.SWING),
    QUARRIERS("Quarrier's", Kind.PREFIX, "bite", "D", Stat.DIGGING, .08, .25, 10, Need.DIGGING),
    LONG_HAFTED("Long-hafted", Kind.PREFIX, "reach", "WD", Stat.REACH, .3, 1, 5),
    MAGPIES("Magpie's", Kind.PREFIX, "pick-up", "WDHBF", Stat.PICKUP, .5, 2, 5),
    LAMPLIT("Lamplit", Kind.PREFIX, "light", "DH", Stat.LIGHT, 4, 9, 5, Need.LIGHT),
    RIVETED("Riveted", Kind.PREFIX, "plate", "HBF", Stat.ARMOUR, .03, .10, 10, HEALTH), PADDED("Padded", Kind.PREFIX, "knock", "HB", Stat.KNOCK, .05, .15, 7, HEALTH),
    FLEET("Fleet", Kind.PREFIX, "walk", "F", Stat.WALK, .03, .09, 8, WORN), SPRUNG("Sprung", Kind.PREFIX, "jump", "F", Stat.JUMP, .15, .5, 6, WORN),

    KEEPING("of Keeping", Kind.SUFFIX, "wear", "WDHBF", Stat.DURABILITY, .15, .50, 8, WEAR), FORTUNE("of Fortune", Kind.SUFFIX, "luck", "WDHBF", Stat.FORTUNE, .2, .8, 4, LOOT),
    MOLE("of the Mole", Kind.SUFFIX, "deep", "D", Stat.DEEP, .10, .30, 8, Need.DIGGING), ECHOES("of Echoes", Kind.SUFFIX, "echo", "D", Stat.ECHO, 3, 8, 5, DUNGEONS, SOUND),
    EMBERS("of Embers", Kind.SUFFIX, "ignite", "W", Stat.IGNITE, .08, .20, 6, ENEMIES), BLEEDING("of Bleeding", Kind.SUFFIX, "bleed", "W", Stat.BLEED, .08, .20, 6, ENEMIES),
    REAPER("of the Reaper", Kind.SUFFIX, "leech", "W", Stat.LEECH, 1, 3, 4, ENEMIES), VIGOUR("of Vigour", Kind.SUFFIX, "health", "HBF", Stat.HEALTH, 1, 4, 9, HEALTH),
    TIDE("of the Tide", Kind.SUFFIX, "swim", "HF", Stat.SWIM, .10, .30, 6, WORN), SOFT_LANDING("of Soft Landing", Kind.SUFFIX, "fall", "F", Stat.FALL, .20, .50, 7, HEALTH),
    SALAMANDER("of the Salamander", Kind.SUFFIX, "burn", "HBF", Stat.BURN, .15, .40, 7, HEALTH), REPRISAL("of Reprisal", Kind.SUFFIX, "reprisal", "B", Stat.REPRISAL, .10, .25, 5, HEALTH),

    WARPED("Warped", Kind.FLAW, "warped", "W", Stat.DAMAGE, -.05, -.15, 10, HEALTH), DULL("Dull", Kind.FLAW, "dull", "D", Stat.DIGGING, -.08, -.20, 10, Need.DIGGING),
    BRITTLE("Brittle", Kind.FLAW, "brittle", "WDHBF", Stat.DURABILITY, -.20, -.40, 10, WEAR), LEADEN("Leaden", Kind.FLAW, "leaden", "HBF", Stat.WALK, -.02, -.06, 10, WORN),

    // Only the altar gives these. The design describes RAVENOUS; the other two are chosen so that every slot has one.
    RAVENOUS("Ravenous", Kind.FORBIDDEN, "forbidden", "D", Stat.DIGGING, .25, .25, 10, Stat.WEAR_RATE, 1, Need.DIGGING, WEAR),
    BLOODTHIRSTY("Bloodthirsty", Kind.FORBIDDEN, "forbidden", "W", Stat.DAMAGE, .25, .25, 10, Stat.WEAR_RATE, 1, HEALTH, WEAR),
    ENTOMBED("Entombed", Kind.FORBIDDEN, "forbidden", "HBF", Stat.ARMOUR, .25, .25, 10, Stat.WALK, -.08, HEALTH, WORN);

    public enum Kind { PREFIX, SUFFIX, FLAW, FORBIDDEN }
    public final String title, group; public final Kind kind; public final Stat stat; public final double min, max; public final int weight;
    /** What a forbidden affix costs, or null. */
    public final Stat price; public final double priceValue;
    public final Set<Need> needs;
    private final String slots;

    Affix(String title, Kind kind, String group, String slots, Stat stat, double min, double max, int weight, Need... needs) { this(title, kind, group, slots, stat, min, max, weight, null, 0, needs); }
    Affix(String title, Kind kind, String group, String slots, Stat stat, double min, double max, int weight, Stat price, double priceValue, Need... needs) {
        this.title = title; this.kind = kind; this.group = group; this.slots = slots; this.stat = stat; this.min = min; this.max = max; this.weight = weight;
        this.price = price; this.priceValue = priceValue; this.needs = Set.of(needs);
    }
    public boolean fits(Gear.Slot s) { return slots.indexOf(s.letter) >= 0; }
    public boolean ready(Set<Need> have) { return have.containsAll(needs); }
    /** The strength of a stored roll, 0 to 255. Only the roll is saved, so new ranges reach old gear too. */
    public double value(int roll) { double v = min + (max - min) * roll / 255; return stat.whole() ? Math.round(v) : v; }
}
