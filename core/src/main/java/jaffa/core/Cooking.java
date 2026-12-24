package jaffa.core;

import jaffa.core.Items.Material;
import java.util.*;

/** What food is made of and what it turns into. The pot goes by kinds of food, not by fixed lists, so a new crop only needs its line in {@link #type}. */
public final class Cooking {
    public enum Type { GRAIN, VEG, HEARTY, FRUIT, SPICE }
    public enum Dish { JAM, EMBER_STEW, HEARTY_STEW, PORRIDGE, SOUP, ODD_BROTH }
    private Cooking() {}

    /** Null for what does not belong into a pot. */
    public static Type type(int item) {
        if (item == of(Material.WHEAT) || item == of(Material.BARLEY)) return Type.GRAIN;
        if (item == of(Material.COOKED_MEAT)) return Type.HEARTY;
        return item == of(Material.APPLE) ? Type.FRUIT : null;
    }

    /** What a pot with these becomes: the first rule that fits. */
    public static Dish dish(Collection<Type> in) {
        int[] n = new int[Type.values().length]; for (Type t : in) n[t.ordinal()]++;
        int all = in.size(), grain = n[Type.GRAIN.ordinal()], veg = n[Type.VEG.ordinal()], hearty = n[Type.HEARTY.ordinal()];
        if (n[Type.FRUIT.ordinal()] == all) return Dish.JAM;
        if (n[Type.SPICE.ordinal()] > 0 && grain + veg + hearty >= 2) return Dish.EMBER_STEW;
        if (hearty > 0 && veg > 0) return Dish.HEARTY_STEW;
        if (2 * grain >= all) return Dish.PORRIDGE;
        return 2 * (veg + hearty) >= all ? Dish.SOUP : Dish.ODD_BROTH;
    }
    /** A bowl of it, or 0 for a dish that nothing we have can make yet. */
    public static int bowl(Dish d) {
        return switch (d) { case JAM -> of(Material.JAM); case PORRIDGE -> of(Material.PORRIDGE); case SOUP -> of(Material.SOUP); case ODD_BROTH -> of(Material.ODD_BROTH); case EMBER_STEW, HEARTY_STEW -> 0; };
    }
    /** What a piece in the pan becomes, better if it was flipped in time; 0 for what does not belong there. */
    public static int fried(int item, boolean golden) { return item == of(Material.APPLE) ? of(golden ? Material.GOLDEN_BAKED_APPLE : Material.BAKED_APPLE) : 0; }

    private static int of(Material m) { return Items.of(m); }
}
