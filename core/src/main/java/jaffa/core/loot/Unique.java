package jaffa.core.loot;

/** One of a kind, with a rule of its own. The order is saved: only ever append. The game carries the effects out. */
public enum Unique {
    FOREMANS_WHISTLE("The Foreman's Whistle", Gear.Base.IRON_HAMMER, "Belts you stand on run twice as fast", "Nobody ever saw the foreman. Everybody heard."),
    WELLSPOKEN("Wellspoken", Gear.Base.IRON_SHOVEL, "Digging next to water keeps the water out for 10 seconds", "It asks the river nicely."),
    LAST_SHIFT("Last Shift", Gear.Base.IRON_PICKAXE, "The more worn it is, the faster it digs, up to +40%", "One more seam, then home."),
    QUIET_FUSE("Quiet Fuse", Gear.Base.IRON_SWORD, "Right click puts out lit TNT", "The bang that never came.");
    public final String title, effect, lore; public final Gear.Base base;
    Unique(String title, Gear.Base base, String effect, String lore) { this.title = title; this.base = base; this.effect = effect; this.lore = lore; }
    public static Unique of(Gear.Base b) { for (Unique u : values()) if (u.base == b) return u; return null; }
}
