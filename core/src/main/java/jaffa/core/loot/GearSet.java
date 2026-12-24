package jaffa.core.loot;

import java.util.List;

/** Four pieces that help each other. The order is saved: only ever append. The design describes only the Forge so far. */
public enum GearSet {
    FORGE("Forgekeeper's", List.of(Gear.Base.IRON_PICKAXE, Gear.Base.IRON_HELMET, Gear.Base.IRON_CHESTPLATE, Gear.Base.IRON_BOOTS), Stat.LIGHT, 7, Stat.BURN, .30, "Walk on lava for 3 seconds");
    public final String title, ability; public final List<Gear.Base> pieces;
    /** The bonus from two pieces, and from three. */
    public final Stat second, third; public final double secondValue, thirdValue;
    GearSet(String title, List<Gear.Base> pieces, Stat second, double secondValue, Stat third, double thirdValue, String ability) {
        this.title = title; this.pieces = pieces; this.second = second; this.secondValue = secondValue; this.third = third; this.thirdValue = thirdValue; this.ability = ability;
    }
}
