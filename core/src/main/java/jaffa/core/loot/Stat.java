package jaffa.core.loot;

import java.util.Locale;

/** What an affix changes. Shares are fractions: .1 is ten percent. */
public enum Stat {
    DAMAGE("%s damage", true), SWING("%s swing speed", true), DIGGING("%s digging speed", true), DEEP("%s digging speed below y 30", true),
    REACH("%s blocks reach", false), PICKUP("%s blocks pick-up range", false), LIGHT("Shines with light %s", false), ARMOUR("%s armour", true),
    KNOCK("%s less knock-back", true), WALK("%s walking speed", true), JUMP("%s blocks jump height", false), DURABILITY("%s durability", true),
    FORTUNE("%s danger for what you find", false), ECHO("Hollow sound within %s blocks of a secret", false), IGNITE("%s chance to set alight", true),
    BLEED("%s chance to cause bleeding", true), LEECH("Heals %s for each kill", false), HEALTH("%s health", false), SWIM("%s swimming speed", true),
    FALL("%s less fall damage", true), BURN("%s less fire damage", true), REPRISAL("%s of damage returned", true), WEAR_RATE("Wears out %s faster", true);

    final String text; final boolean share;
    Stat(String text, boolean share) { this.text = text; this.share = share; }
    /** These come in whole numbers. */
    boolean whole() { return this == LIGHT || this == ECHO || this == LEECH || this == HEALTH; }
    /** Two sources do not add up: the stronger one counts. */
    boolean strongest() { return this == LIGHT || this == ECHO; }
    /** One line for the player, in plain characters. */
    public String line(double v) {
        String n = share ? Math.round(Math.abs(v) * 100) + "%" : whole() ? "" + Math.round(Math.abs(v)) : String.format(Locale.ROOT, "%.1f", Math.abs(v));
        return String.format(Locale.ROOT, text, (!text.startsWith("%s") || text.contains("less") || text.contains("chance") || text.contains("returned") ? "" : v < 0 ? "-" : "+") + n);
    }
}
